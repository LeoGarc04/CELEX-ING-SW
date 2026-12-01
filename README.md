# CELEX · ESIME Culhuacán

Sistema de control y gestión de inscripciones a cursos de idiomas. Permite crear cuentas, entrar a la sala de espera y fila virtual, registrar preferencias, enviar pagos y descargar comprobantes. También incluye herramientas para administración y profesores.

![Java 17](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.2-green)
![MySQL](https://img.shields.io/badge/MySQL-8.0-blue)
![Thymeleaf](https://img.shields.io/badge/Interfaz-Thymeleaf%20%2B%20Bootstrap-teal)

## Documentación

| Necesito… | Consultar |
|---|---|
| Instalar o actualizar el sistema, configurar correo y base de datos | [Manual de instalación](docs/INSTALACION.md) |
| Inscribirme, revisar pagos, administrar convocatorias o consultar grupos como profesor | [Manual de uso por roles](docs/MANUAL_USO.md) |
| Entender dónde modificar el código | [Organización del proyecto](#organización-del-proyecto) |
| Solucionar un problema de arranque o inscripción | [Errores frecuentes](docs/INSTALACION.md#problemas-frecuentes) y [ayuda de uso](docs/MANUAL_USO.md#problemas-al-usar-el-sistema) |

> [!IMPORTANT]
> GitHub contiene el código. Las cuentas, contraseñas de conexión, inscripciones, documentos y respaldos se trasladan por separado y de forma privada. Descargar el proyecto no copia la base llena.

## Instalar y abrir

Necesitas **JDK 17**, **MySQL 8.0**, una cuenta de correo para enviar los códigos y acceso a internet para la primera compilación. La versión usada en el proyecto es MySQL 8.0.46. No necesitas instalar Maven por separado.

1. Descarga el ZIP desde **Code → Download ZIP** y extráelo, o clona el proyecto:

   ```sh
   git clone https://github.com/LeoGarc04/CELEX-ING-SW.git
   cd CELEX-ING-SW
   ```

2. Sigue el [manual de instalación](docs/INSTALACION.md) para crear la base y completar `application-local.properties`.
3. Compila desde la carpeta principal:

   **Windows (PowerShell):**

   ```powershell
   .\mvnw.cmd clean package
   ```

   **macOS o Linux:**

   ```sh
   chmod +x mvnw
   ./mvnw clean package
   ```

4. Inicia el sistema:

   ```sh
   java -jar target/celex-0.0.1-SNAPSHOT.jar --spring.profiles.active=local --spring.config.additional-location=file:./application-local.properties
   ```

5. Abre [CELEX local](http://localhost:8080/login). Mantén la aplicación en ejecución. Para detenerla usa **Ctrl+C**.

También puedes abrir la carpeta en **Visual Studio Code → Ejecutar y depurar → CELEX · Ejecutar y depurar localmente → F5**, una vez completada la configuración. Necesitas la extensión **Extension Pack for Java**. VS Code sigue mostrando los mensajes en su terminal integrada.

## Qué incluye el sistema

- **Alumno:** registro y código de seis dígitos, perfil, sala de espera, fila, preferencias de inscripción, colocación, pagos, beca, trámites, calendario, mapa curricular y comprobantes propios.
- **Administrador:** convocatorias y grupos, activación o desactivación, niveles, resultados de colocación, becas, revisión de pagos por estado, perfiles, reportes y respaldos según sus permisos.
- **Profesor:** grupos asignados, horarios, alumnos confirmados y registro de calificaciones.

En la versión actual, cada convocatoria permite definir cuántas personas pueden inscribirse al mismo tiempo. Ese número **no limita a quienes esperan**. La sala muestra la cuenta regresiva antes de abrir; después organiza la fila por intervalos de cinco segundos y aplica la prioridad registrada. Se puede salir voluntariamente y volver al panel; al regresar se conserva el folio y se recibe una nueva posición.

La inscripción termina de capturarse al enviar el comprobante de pago. Administración revisa en un plazo de 48 horas y confirma la asignación. El estado se puede consultar siempre. Si rechaza el pago, el plazo para corregir es de 48 horas desde el rechazo.

## Organización del proyecto

```text
CELEX-ING-SW/
├── src/main/java/mx/ipn/esime/celex/
│   ├── web/               # Recibe las acciones de las pantallas
│   ├── service/           # Reglas de inscripción, fila, pagos y permisos
│   ├── repository/        # Consultas a la base de datos
│   └── config/            # Seguridad y configuración general
├── src/main/resources/
│   ├── templates/         # Pantallas HTML
│   ├── static/            # Estilos, JavaScript e imágenes
│   └── application.properties
├── src/test/              # Pruebas del sistema
├── database/              # Tablas y cambios para bases antiguas
├── scripts/               # Asistentes de inicio, correo y restauración
├── docs/                  # Manuales de instalación y uso
├── .vscode/               # Opciones para ejecutar desde VS Code
├── application-local.example.properties # Plantilla sin contraseñas reales
├── pom.xml                # Herramientas y dependencias del proyecto
└── mvnw / mvnw.cmd        # Compila y ejecuta las pruebas
```

```mermaid
flowchart LR
    A[Navegador] --> B[Pantallas HTML]
    B --> C[Acciones y reglas en Java]
    C --> D[(MySQL)]
    C --> E[Documentos privados y PDF]
    C --> F[Correo de notificaciones]
```

Java y Spring Boot ejecutan el servidor; Thymeleaf, Bootstrap y JavaScript forman la interfaz; MySQL guarda los datos. OpenPDF genera comprobantes y ZXing crea los códigos QR. Maven descarga las dependencias y compila el proyecto.

## Modificar el código

- **Texto o diseño:** busca la pantalla en `templates/` y los estilos en `static/`.
- **Botón o pantalla nueva:** agrega su HTML y la acción correspondiente en `web/`. Coloca las reglas en `service/` y comprueba los permisos.
- **Reglas de fila, inscripción o pago:** revisa `QueueService`, `IntakeService`, `EnrollmentService` y `PaymentService` en `service/`.
- **Cambios a la base:** prepara una migración en `database/migrations/`. El sistema valida la estructura; no agrega columnas automáticamente.

Usa nombres claros y sigue el estilo de los archivos existentes. Antes de compartir cambios ejecuta `./mvnw test` o `.\mvnw.cmd test` en Windows. Las pruebas generales usan una base temporal y correo simulado: no prueban por sí solas la instalación en otro equipo ni el correo real. Las pruebas MySQL requieren una base desechable y configuración aparte; nunca deben apuntar a datos reales.

> [!WARNING]
> No publiques `application-local.properties`, `.env`, `.celex-setup.json`, `storage/` ni `backups/`. No borres documentos ni ejecutes el esquema inicial sobre una base llena. Las contraseñas de alumnos se guardan protegidas y no se pueden consultar en texto original.

## Acceso por internet

GitHub guarda el proyecto; no aloja este servidor Java y MySQL. `Publicar-CELEX.command` utiliza **TryCloudflare** en macOS y necesita `.tools/cloudflared`, MySQL y la configuración local. No utiliza ngrok ni su authtoken. El enlace es temporal y requiere que la computadora y la aplicación sigan encendidas con internet.

Para una dirección permanente y acceso con la computadora apagada se necesita un servidor independiente. El alojamiento definitivo y su disponibilidad deben validarse por separado.
