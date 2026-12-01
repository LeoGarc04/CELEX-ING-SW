package mx.ipn.esime.celex;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.Map;
import mx.ipn.esime.celex.repository.Db;
import mx.ipn.esime.celex.service.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:waiting_room_workflow;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000")
@ActiveProfiles("test")
@Import(WaitingRoomWorkflowTest.ClockConfiguration.class)
@Transactional
class WaitingRoomWorkflowTest {
  static final ZoneId ZONE = ZoneId.of("America/Mexico_City");
  static final LocalDateTime OPENING = LocalDateTime.of(2030, 4, 10, 10, 0);
  @Autowired Db db;
  @Autowired QueueService queue;
  @Autowired EnrollmentService enrollments;
  @Autowired CallSettings settings;
  @Autowired AgePolicy ages;
  @Autowired AdjustableClock clock;
  @Autowired WebApplicationContext context;
  @MockitoBean MailService mail;
  MockMvc mvc;

  @TestConfiguration(proxyBeanMethods = false)
  static class ClockConfiguration {
    @Bean @Primary AdjustableClock waitingRoomClock() { return new AdjustableClock(); }
  }

  static final class AdjustableClock extends Clock {
    private volatile Instant value = OPENING.minusMinutes(1).atZone(ZONE).toInstant();
    void set(LocalDateTime local) { value = local.atZone(ZONE).toInstant(); }
    @Override public ZoneId getZone() { return ZONE; }
    @Override public Clock withZone(ZoneId zone) { return Clock.fixed(value, zone); }
    @Override public Instant instant() { return value; }
  }

  @BeforeEach
  void prepare() {
    clock.set(OPENING.minusMinutes(1));
    mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
  }

  private int student(int n) {
    int id = db.id("INSERT INTO usuarios(nombre_completo,curp,telefono,correo,password_hash,tipo_usuario,estado_cuenta,intentos_fallidos) VALUES(?,?,?,?,?,'Público general','Activa',0)",
        "Alumno Sala " + n, String.format("ROOM%014d", n), "5555555555", email(n), "unused-test-password-hash");
    ages.record(id, LocalDate.of(2000, 1, 1));
    return id;
  }

  private static String email(int n) { return "sala" + n + "@example.invalid"; }

  private int call(int actor, int slots) {
    int id = db.id("INSERT INTO convocatorias(nombre,fecha_inicio_fila,fecha_fin_fila,capacidad_n_fila,estado) VALUES('Sala de prueba',?,?,?,'Programada')",
        OPENING, OPENING.plusHours(2), slots);
    settings.configure(actor, id, OPENING.plusDays(2), 25);
    return id;
  }

  private int group(int call) {
    int language = db.id("INSERT INTO idiomas(nombre) VALUES('Inglés')");
    return db.id("INSERT INTO grupos(id_convocatoria,id_idioma,nivel,modalidad,profesor,aula,dias,horario,cupo_total,cupo_disponible,estado) VALUES(?,?,'Introductorio','Sabatino','Profesor Prueba','101','6','09:00-11:00',10,10,'Activo')", call, language);
  }

  private void priority(int user, boolean scholar, int score, String average, boolean newcomer) {
    db.update("INSERT INTO prioridades_usuario(id_usuario,es_becario,puntaje_beca,promedio_anterior,es_alumno_nuevo) VALUES(?,?,?,?,?)",
        user, scholar, score, new BigDecimal(average), newcomer);
  }

  private String preview(String name, String folio, int accountNumber) throws Exception {
    String html = mvc.perform(get("/fila/" + folio).with(user(email(accountNumber)).authorities(new SimpleGrantedAuthority("USUARIO"))))
        .andExpect(status().isOk()).andExpect(view().name("fila")).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    Path folder = Path.of("target/test-preview");
    Files.createDirectories(folder);
    Files.writeString(folder.resolve(name + ".html"), html);
    return html;
  }

  @Test
  void preOpeningRoomBecomesQueueAutomaticallyWithoutReservingOrDuplicating() throws Exception {
    int user = student(1), call = call(user, 1), group = group(call);
    String folio = queue.join(user, call);
    Map<String, Object> before = queue.heartbeat(user, folio);
    assertEquals("SALA_ESPERA", before.get("fase"));
    assertNull(before.get("posicion_visible"));
    assertEquals(false, before.get("puede_continuar"));
    assertEquals(8, folio.length());
    assertThrows(IllegalArgumentException.class, () -> enrollments.select(user, folio, group));
    assertTrue(db.rows("SELECT id_solicitud FROM solicitudes_inscripcion").isEmpty());
    assertEquals(10, Db.number(db.one("SELECT * FROM grupos WHERE id_grupo=?", group), "cupo_disponible"));
    String room = preview("sala-espera", folio, 1);
    assertTrue(room.contains("Sala de espera"));
    assertTrue(room.matches("(?s).*data-active-queue[^>]*hidden.*"));
    assertTrue(room.matches("(?s).*data-offers[^>]*hidden.*"));

    clock.set(OPENING);
    Map<String, Object> opening = queue.heartbeat(user, folio);
    assertEquals("ORGANIZANDO", opening.get("fase"));
    assertNull(opening.get("posicion_visible"));
    assertEquals(false, opening.get("puede_continuar"));
    assertThrows(IllegalArgumentException.class, () -> enrollments.select(user, folio, group));
    preview("organizando", folio, 1);

    clock.set(OPENING.plusSeconds(5));
    Map<String, Object> ready = queue.heartbeat(user, folio);
    assertEquals("FILA", ready.get("fase"));
    assertEquals("Atendiendo", ready.get("estado_turno"));
    assertEquals(1, Db.number(ready, "posicion_visible"));
    assertEquals(true, ready.get("puede_continuar"));
    assertEquals(folio, ready.get("folio"));
    assertEquals(1, db.rows("SELECT * FROM fila_virtual WHERE id_usuario=? AND id_convocatoria=?", user, call).size());
    preview("fila-activa", folio, 1);
    int request = enrollments.select(user, folio, group);
    assertEquals(group, Db.number(db.one("SELECT * FROM solicitudes_inscripcion WHERE id_solicitud=?", request), "id_grupo"));
    assertEquals(9, Db.number(db.one("SELECT * FROM grupos WHERE id_grupo=?", group), "cupo_disponible"));
  }

  @Test
  void firstBatchUsesPrioritiesAndLaterScholarDoesNotJumpEarlierWaitingUsers() throws Exception {
    int general = student(1), newcomer = student(2), external = student(3), scholar = student(4), late = student(5);
    int call = call(general, 2), group = group(call);
    priority(general, false, 0, "0", false);
    priority(newcomer, false, 0, "0", true);
    priority(external, false, 0, "9.50", false);
    priority(scholar, true, 95, "0", false);
    priority(late, true, 100, "0", false);
    String generalFolio = queue.join(general, call), newFolio = queue.join(newcomer, call),
        externalFolio = queue.join(external, call), scholarFolio = queue.join(scholar, call);
    clock.set(OPENING.plusSeconds(5));
    assertEquals(1, Db.number(queue.heartbeat(scholar, scholarFolio), "posicion_visible"));
    assertEquals(2, Db.number(queue.heartbeat(external, externalFolio), "posicion_visible"));
    assertEquals(3, Db.number(queue.heartbeat(newcomer, newFolio), "posicion_visible"));
    assertEquals(4, Db.number(queue.heartbeat(general, generalFolio), "posicion_visible"));
    assertEquals("En espera", queue.heartbeat(general, generalFolio).get("estado_turno"));
    preview("fila-en-espera", generalFolio, 1);
    assertEquals(2, db.rows("SELECT * FROM fila_virtual WHERE id_convocatoria=? AND estado_turno='Atendiendo'", call).size());

    clock.set(OPENING.plusSeconds(6));
    String lateFolio = queue.join(late, call);
    assertEquals("ORGANIZANDO", queue.heartbeat(late, lateFolio).get("fase"));
    clock.set(OPENING.plusSeconds(10));
    assertEquals(5, Db.number(queue.heartbeat(late, lateFolio), "posicion_visible"));
    enrollments.select(scholar, scholarFolio, group);
    assertEquals("Atendiendo", queue.heartbeat(newcomer, newFolio).get("estado_turno"));
    assertEquals("En espera", queue.heartbeat(late, lateFolio).get("estado_turno"));
    assertTrue(Db.number(queue.heartbeat(late, lateFolio), "posicion_visible") > Db.number(queue.heartbeat(general, generalFolio), "posicion_visible"));
    assertEquals(2, db.rows("SELECT * FROM fila_virtual WHERE id_convocatoria=? AND estado_turno='Atendiendo'", call).size());
  }

  @Test
  void expiredRoomReservationCanRejoinWithSameFolio() throws Exception {
    clock.set(OPENING.minusMinutes(10));
    int user = student(1), call = call(user, 1);
    String folio = queue.join(user, call);
    clock.set(OPENING.minusMinutes(6));
    Map<String, Object> expired = queue.heartbeat(user, folio);
    assertEquals("Expirado", expired.get("estado_turno"));
    assertEquals("INACTIVO", expired.get("fase"));
    assertNull(expired.get("posicion_visible"));
    assertEquals(false, expired.get("puede_continuar"));
    assertTrue(preview("reserva-vencida", folio, 1).contains("Volver a entrar"));
    assertEquals(folio, queue.join(user, call));
    assertEquals("SALA_ESPERA", queue.heartbeat(user, folio).get("fase"));
    assertEquals(1, db.rows("SELECT * FROM fila_virtual WHERE id_usuario=? AND id_convocatoria=?", user, call).size());
  }

  @Test
  void manualAndScheduledClosurePreventAdmissionAndStopAdvancingTheQueue() throws Exception {
    int user = student(1), call = call(user, 1), group = group(call);
    String folio = queue.join(user, call);
    db.update("UPDATE convocatorias SET estado='Cerrada' WHERE id_convocatoria=?", call);
    mvc.perform(post("/fila/" + folio + "/latido").with(user(email(1)).authorities(new SimpleGrantedAuthority("USUARIO"))).with(csrf()))
        .andExpect(status().isOk()).andExpect(jsonPath("$.fase").value("CERRADA"))
        .andExpect(jsonPath("$.puede_continuar").value(false));
    queue.order(call);
    assertEquals("Expirado", db.one("SELECT * FROM fila_virtual WHERE folio=?", folio).get("estado_turno"));
    assertThrows(IllegalArgumentException.class, () -> queue.join(user, call));
    assertThrows(IllegalArgumentException.class, () -> enrollments.select(user, folio, group));
    assertTrue(db.rows("SELECT id_solicitud FROM solicitudes_inscripcion").isEmpty());
    db.update("UPDATE convocatorias SET estado='Programada' WHERE id_convocatoria=?", call);
    String resumed = queue.join(user, call);
    clock.set(OPENING.plusHours(2));
    queue.order(call);
    assertEquals("Expirado", db.one("SELECT * FROM fila_virtual WHERE folio=?", resumed).get("estado_turno"));
    assertThrows(IllegalArgumentException.class, () -> queue.heartbeat(user, resumed));
    assertThrows(IllegalArgumentException.class, () -> queue.join(user, call));
    assertEquals(0, db.rows("SELECT * FROM fila_virtual WHERE id_convocatoria=? AND estado_turno='Atendiendo'", call).size());
  }
  @Test
  void voluntaryExitBeforeOpeningRestoresNavigationAndPreservesFolio() throws Exception {
    int learner = student(1), c = call(learner, 1), g = group(c);
    String folio = queue.join(learner, c);
    mvc.perform(post("/fila/" + folio + "/salir").with(user(email(1)).authorities(new SimpleGrantedAuthority("USUARIO"))))
        .andExpect(status().isForbidden());
    assertEquals("En espera", db.one("SELECT * FROM fila_virtual WHERE folio=?", folio).get("estado_turno"));
    mvc.perform(post("/fila/" + folio + "/salir").with(user(email(1)).authorities(new SimpleGrantedAuthority("USUARIO"))).with(csrf()))
        .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/panel"));
    assertEquals("Expirado", db.one("SELECT * FROM fila_virtual WHERE folio=?", folio).get("estado_turno"));
    assertNull(db.one("SELECT * FROM fila_virtual WHERE folio=?", folio).get("reserva_expira_en"));
    assertEquals(10, Db.number(db.one("SELECT * FROM grupos WHERE id_grupo=?", g), "cupo_disponible"));
    mvc.perform(get("/perfil").with(user(email(1)).authorities(new SimpleGrantedAuthority("USUARIO"))))
        .andExpect(status().isOk());
    clock.set(OPENING.minusSeconds(30));
    assertEquals(folio, queue.join(learner, c));
    assertEquals(1, db.rows("SELECT * FROM fila_virtual WHERE id_usuario=? AND id_convocatoria=?", learner, c).size());
  }

  @Test
  void leavingActiveQueueAdmitsNextUserAndCannotAffectAnotherAccountOrSubmittedRequest() throws Exception {
    int first = student(1), second = student(2), c = call(first, 1), g = group(c);
    String f = queue.join(first, c), next = queue.join(second, c);
    clock.set(OPENING.plusSeconds(5));
    assertEquals("Atendiendo", queue.heartbeat(first, f).get("estado_turno"));
    mvc.perform(post("/fila/" + f + "/salir").with(user(email(2)).authorities(new SimpleGrantedAuthority("USUARIO"))).with(csrf()))
        .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/fila/" + next));
    assertEquals("Atendiendo", queue.heartbeat(first, f).get("estado_turno"));
    mvc.perform(post("/fila/" + f + "/salir").with(user(email(1)).authorities(new SimpleGrantedAuthority("USUARIO"))).with(csrf()))
        .andExpect(redirectedUrl("/panel"));
    assertEquals("Atendiendo", queue.heartbeat(second, next).get("estado_turno"));
    queue.leave(first, f);
    assertEquals(1, db.rows("SELECT * FROM bitacora_acciones WHERE accion='Salida voluntaria de fila' AND detalles=?", f).size());
    int request = enrollments.select(second, next, g);
    mvc.perform(post("/fila/" + next + "/salir").with(user(email(2)).authorities(new SimpleGrantedAuthority("USUARIO"))).with(csrf()))
        .andExpect(redirectedUrl("/solicitud/" + request));
    assertEquals(9, Db.number(db.one("SELECT * FROM grupos WHERE id_grupo=?", g), "cupo_disponible"));
    assertEquals("Pendiente", db.one("SELECT * FROM solicitudes_inscripcion WHERE id_solicitud=?", request).get("estado_inscripcion"));
  }

}
