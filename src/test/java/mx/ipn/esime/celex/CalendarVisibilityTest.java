package mx.ipn.esime.celex;

import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import java.util.*;
import mx.ipn.esime.celex.repository.Db;
import mx.ipn.esime.celex.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:calendar_visibility;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
@Transactional
class CalendarVisibilityTest {
  @Autowired Db db;
  @Autowired StudentPortalService portal;
  @Autowired CallSettings settings;

  private int student() {
    return db.id("INSERT INTO usuarios(nombre_completo,curp,telefono,correo,password_hash,tipo_usuario,estado_cuenta,intentos_fallidos) VALUES('Alumno Calendario','GAML000101HDFRNS01','5555555555','calendar@example.invalid','test','Público general','Activa',0)");
  }

  private int call(String name, String state, LocalDateTime start, LocalDateTime end) {
    return db.id("INSERT INTO convocatorias(nombre,fecha_inicio_fila,fecha_fin_fila,capacidad_n_fila,estado) VALUES(?,?,?,10,?)", name, start, end, state);
  }

  @SuppressWarnings("unchecked")
  private List<StudentPortalService.Event> events(int user, YearMonth month) {
    return (List<StudentPortalService.Event>) portal.calendar(user, month.toString()).get("agenda");
  }

  @Test
  void calendarIncludesClassStartAndHidesDraftClosedAndExpiredCalls() {
    int user = student();
    LocalDateTime now = LocalDateTime.now();
    LocalDateTime start = now.plusDays(1), end = now.plusDays(2), classes = now.plusDays(3);
    int visible = call("Vigente", "Programada", start, end);
    settings.configure(user, visible, classes, 25);
    int draft = call("Borrador oculto", "Borrador", start, end);
    settings.configure(user, draft, classes, 25);
    call("Cerrada oculta", "Cerrada", start, end);
    call("Vencida oculta", "Programada", now.minusDays(2), now.minusDays(1));
    var agenda = events(user, YearMonth.from(classes));
    assertTrue(agenda.stream().anyMatch(e -> e.titulo().equals("Inicio de clases · Vigente") && e.fecha().equals(classes.toLocalDate())));
    assertTrue(agenda.stream().noneMatch(e -> e.titulo().contains("ocult")));
    assertTrue(events(user, YearMonth.from(start)).stream().anyMatch(e -> e.titulo().equals("Apertura · Vigente")));
    assertTrue(events(user, YearMonth.from(end)).stream().anyMatch(e -> e.titulo().equals("Cierre · Vigente")));
  }

  @Test
  void closedCallClassStartIsKeptOnlyForItsConfirmedStudentEvenInLaterMonth() {
    int user = student();
    LocalDateTime classes = YearMonth.now().plusMonths(1).atDay(5).atTime(9, 0);
    int c = call("Mi curso", "Cerrada", classes.minusMonths(1).minusDays(2), classes.minusMonths(1).minusDays(1));
    settings.configure(user, c, classes, 25);
    int language = db.id("INSERT INTO idiomas(nombre) VALUES('Italiano')");
    int g = db.id("INSERT INTO grupos(id_convocatoria,id_idioma,nivel,modalidad,profesor,aula,dias,horario,cupo_total,cupo_disponible) VALUES(?,?,'Básico 1','Sabatino','Docente','301','6','09:00-11:00',2,1)", c, language);
    assertTrue(events(user, YearMonth.from(classes)).isEmpty());
    db.update("INSERT INTO fila_virtual(folio,id_usuario,id_convocatoria,posicion_actual,nivel_prioridad_calculado,estado_turno,reserva_expira_en,fecha_ingreso) VALUES('CALTEST1',?,?,0,1,'Inscrito',NULL,?)", user, c, classes.minusMonths(1));
    db.update("INSERT INTO solicitudes_inscripcion(folio,id_usuario,id_grupo,estado_inscripcion,monto_calculado,estado_beca) VALUES('CALTEST1',?,?,'Confirmada',1280.00,'No solicitado')", user, g);
    var agenda = events(user, YearMonth.from(classes));
    assertEquals(1, agenda.stream().filter(e -> e.titulo().equals("Inicio de clases · Mi curso")).count());
  }
}
