# CELEX ESIME Culhuacán

Sistema para gestionar inscripciones a cursos de idiomas: registro de alumnos, sala de espera, fila virtual, pagos, examen de colocación y comprobantes. Incluye paneles para administración y profesores.

## Empieza aquí

| Quiero… | Abrir |
|---|---|
| Descargar el proyecto | [Descargar ZIP](https://github.com/LeoGarc04/CELEX-ING-SW/archive/refs/heads/main.zip) |
| Instalarlo por primera vez | [Manual de instalación](docs/INSTALACION.md#instalación-por-primera-vez) |
| Abrir una instalación que ya funciona | [Encender CELEX](docs/INSTALACION.md#abrir-celex-otro-día) |
| Usarlo como alumno | [Guía del alumno](docs/MANUAL_USO.md#alumno) |
| Administrar inscripciones | [Guía del administrador](docs/MANUAL_USO.md#administrador) |
| Consultar mis grupos como profesor | [Guía del profesor](docs/MANUAL_USO.md#profesor) |
| Actualizarlo o comprobar respaldos | [Mantenimiento](docs/INSTALACION.md#mantenimiento) |
| Modificar el código | [Guía para el equipo](#para-modificar-el-código) |

Lee solo la guía que corresponda a tu tarea. Cada procedimiento indica dónde entrar, qué hacer y qué resultado debes obtener.

## Qué necesitas para instalarlo

**Java JDK 17**, **MySQL Server 8.0** y una cuenta de correo para enviar verificaciones. El manual incluye los enlaces oficiales de descarga. Maven ya viene preparado en el proyecto; no se instala por separado.

> [!IMPORTANT]
> GitHub contiene el código, no la base llena. Los usuarios, inscripciones, documentos y contraseñas de conexión se trasladan mediante una copia privada. Las cuentas CELEX y las cuentas MySQL tienen contraseñas diferentes.

## Cómo funciona la inscripción

1. El alumno crea y verifica su cuenta.
2. Entra a la sala de espera y pasa a la fila al abrir la convocatoria.
3. Cuando se habilita su atención, elige idioma, vía de ingreso, modalidad y horario disponibles.
4. Envía el comprobante de pago.
5. Administración revisa y confirma la asignación; el alumno consulta su estado y descarga el comprobante final.

El examen de colocación tiene su propio pago, cita y resultado. Después, la inscripción al curso se realiza por separado. La cantidad de personas que pueden inscribirse al mismo tiempo se configura por convocatoria; no limita a quienes esperan.

## Para modificar el código

| Quiero cambiar… | Carpeta o archivo |
|---|---|
| Una pantalla o sus textos | `src/main/resources/templates/` |
| Estilos, botones o comportamiento visual | `src/main/resources/static/` |
| Las acciones que recibe el servidor | `src/main/java/mx/ipn/esime/celex/web/` |
| Reglas de fila, inscripción, pagos o permisos | `src/main/java/mx/ipn/esime/celex/service/` |
| Consultas a la base | `src/main/java/mx/ipn/esime/celex/repository/` |
| Cambios a las tablas | `database/migrations/` |
| Herramientas y dependencias | `pom.xml` |

El servidor usa Java 17 y Spring Boot 4.1.2. Las pantallas usan Thymeleaf, Bootstrap y JavaScript; los datos se guardan en MySQL. OpenPDF genera comprobantes y ZXing crea los QR.

Usa nombres claros y conserva el estilo del proyecto. Revisa los permisos al agregar una acción. Para validar cambios, ejecuta `./mvnw test` o `.\mvnw.cmd test` en Windows. Las pruebas generales usan una base temporal y correo simulado; las de MySQL requieren configuración separada y una base desechable.

> [!WARNING]
> No publiques `application-local.properties`, `.env`, `.celex-setup.json`, `storage/` ni `backups/`. No ejecutes el esquema inicial sobre una base con información. El sistema valida las tablas y no agrega columnas automáticamente.

## Acceso por internet

GitHub guarda el proyecto; no ejecuta este servidor Java y MySQL. El asistente macOS `Publicar-CELEX.command` usa TryCloudflare y requiere `.tools/cloudflared`, la configuración local y MySQL. El enlace cambia al reiniciar y funciona mientras el equipo y la aplicación sigan encendidos con internet. No usa ngrok ni su authtoken.

Para una dirección permanente y acceso con el equipo apagado se necesita alojamiento independiente. Su disponibilidad y rendimiento deben comprobarse en ese entorno.
