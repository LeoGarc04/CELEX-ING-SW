package mx.ipn.esime.celex;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import mx.ipn.esime.celex.service.MailService;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:matrix_readiness;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class MatrixReadinessTest {
  @Autowired WebApplicationContext context;
  @MockitoBean MailService mail;

  @Test
  void invalidRegistrationShowsErrorsBesideEachFieldWithoutCreatingAccount() throws Exception {
    MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    mvc.perform(post("/registro").with(csrf())
        .param("nombre", "").param("tipoRegistro", "IPN").param("boleta", "123")
        .param("fechaNacimiento", LocalDate.now().minusYears(14).toString())
        .param("telefono", "invalido").param("correo", "prueba@example.invalid").param("password", "abcdefgh"))
      .andExpect(status().isOk()).andExpect(view().name("registro"))
      .andExpect(model().attributeHasFieldErrors("registration", "nombre", "boleta", "fechaNacimiento", "telefono", "correo", "password"))
      .andExpect(content().string(containsString("data-field-error=\"nombre\"")))
      .andExpect(content().string(containsString("data-field-error=\"boleta\"")))
      .andExpect(content().string(containsString("data-field-error=\"fechaNacimiento\"")))
      .andExpect(content().string(containsString("data-field-error=\"password\"")));
    org.mockito.Mockito.verifyNoInteractions(mail);
  }
}
