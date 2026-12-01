# Instalación de CELEX en otro equipo

Manual de instalación y mantenimiento, actualizado el 30 de noviembre de 2026. Esta guía instala la aplicación real con una base nueva. El repositorio no incluye cuentas, contraseñas, pagos, documentos ni respaldos del servidor de origen.

## Índice

- [Programas necesarios](#requisitos)
- [Descargar y compilar](#descargar-y-compilar)
- [Crear una base vacía](#crear-una-base-vacía)
- [Configuración privada](#configuración-privada)
- [Encender el servidor](#encender-el-servidor)
- [Primer administrador](#primer-administrador)
- [Actualizar una instalación](#actualizar-una-instalación-existente)
- [Respaldos](#respaldos-y-traslado-de-datos)
- [Problemas frecuentes](#problemas-frecuentes)

Para los pasos de inscripción, pagos y operación diaria consulta el [manual de uso](MANUAL_USO.md). El [README](../README.md) resume el proyecto.

## Requisitos

- JDK 17 y la variable JAVA_HOME configurada. Comprobar con `java -version`.
- MySQL 8.0.46 encendido y un usuario con acceso a la base `celex`.
- Git si vas a clonar el repositorio. También puedes descargar **Code → Download ZIP** y extraerlo. Maven se descarga mediante los archivos `mvnw` y `mvnw.cmd` incluidos; se requiere internet durante la primera compilación.
- Una cuenta SMTP para enviar verificaciones. Para Gmail se necesita contraseña de aplicación, ingresada solo en la configuración local.
- Python 3 si se utilizan los asistentes de configuración o de primer administrador.

MySQL **Server** guarda los datos. MySQL **Workbench** es la aplicación visual para consultarlos; instalar solamente Workbench no instala necesariamente el servidor. Guarda la contraseña que establezcas para MySQL. CELEX no tiene una contraseña MySQL universal y descargar GitHub no traslada una de otro equipo.

Para comprobar Java, abre una terminal y ejecuta `java -version`: debe indicar 17. En Windows puedes verificar Python con `py --version`; en macOS y Linux con `python3 --version`.

## Descargar y compilar

```sh
git clone https://github.com/LeoGarc04/CELEX-ING-SW.git
cd CELEX-ING-SW
```

En Windows, desde PowerShell:

```powershell
.\mvnw.cmd clean package
```

En macOS o Linux:

```sh
chmod +x mvnw
./mvnw clean package
```

Las pruebas generales usan una base H2 aislada y correo simulado; no necesitan las credenciales de la base real. No activar el perfil `test` para usar el sistema normalmente.

## Actualizar una instalación existente

Actualizar el código no debe borrar ni reinicializar la base de datos. Revisa las migraciones incluidas en la versión que recibes.

1. Detén CELEX y conserva un respaldo privado de la base y de los documentos.
2. Desde el repositorio ejecuta `git pull --ff-only`. Si hay cambios locales o una divergencia, consérvalos y resuélvelos antes de actualizar; no los sobrescribas.
3. Compila de nuevo con `./mvnw clean package` o `.\mvnw.cmd clean package` en Windows.
4. Inicia con el mismo comando de Java y tu archivo `application-local.properties` existente.

No vuelvas a crear la base ni ejecutes el esquema inicial sobre información existente. La única migración previa sigue siendo la de boleta para bases antiguas que aún no la tengan.

## Crear una base vacía

Conéctate desde MySQL Workbench o el cliente MySQL. Ejecuta esto únicamente si no existe la base:

```sql
CREATE DATABASE celex CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

En Workbench abre **File → Open SQL Script**, selecciona `database/celex.sql` y ejecuta el script completo con el botón del rayo. Contiene la estructura de las 13 tablas, sin usuarios ni datos de ejemplo. No ejecutes este archivo sobre una base con información existente.

Configura un usuario MySQL para la aplicación con acceso a esa base, o utiliza el que ya haya preparado el responsable de la instalación. Esos datos se escribirán en `application-local.properties`. No son el correo y contraseña con los que se inicia sesión en CELEX.

Antes de arrancar puedes comprobar la identificación de alumnos con:

```sql
SHOW COLUMNS FROM celex.usuarios;
```

Debe existir `boleta` y `curp` debe permitir valores vacíos (`Null: YES`). Si `boleta` no existe, aplica la migración indicada a continuación; si ya existe, no la repitas. Esta comprobación también sirve cuando recibes una copia del esquema por USB.

Si trasladas los datos del equipo anterior, utiliza un respaldo privado de base y documentos en lugar de inicializar tablas vacías. Un respaldo antiguo que aún no incluya `usuarios.boleta` requiere la migración `database/migrations/20261117_boleta.sql`, una sola vez y con respaldo previo. El esquema publicado en GitHub ya incorpora ese cambio. Una copia anterior o modificada puede requerir la migración; comprueba las columnas antes de aplicarla.

## Configuración privada

Copia `application-local.example.properties` a `application-local.properties` en la raíz del proyecto. Sustituye todos los valores que dicen CAMBIAR y guarda el archivo. En Windows comprueba que no se haya guardado con extensión `.txt`.

- Usuario y contraseña MySQL: corresponden a este equipo, no a una cuenta de CELEX.
- Correo y contraseña SMTP: corresponden al remitente que enviará los códigos a los alumnos.
- Para Gmail, conserva `smtp.gmail.com`, puerto 587 y TLS. No utilices la contraseña normal del correo.
- `celex.storage` apunta a la carpeta privada de documentos; no debe publicarse como carpeta estática.
- `celex.public-url` debe ser la dirección por la que se accede al sistema. Para pruebas locales conserva `http://localhost:8080`.

En Windows puedes crear la copia desde PowerShell:

```powershell
Copy-Item application-local.example.properties application-local.properties
```

En macOS o Linux:

```sh
cp application-local.example.properties application-local.properties
```

Ejecuta la copia solo si todavía no existe tu configuración privada, para conservar los datos que ya guardaste. Ábrela en un editor y cambia `spring.datasource.username`, `spring.datasource.password`, `spring.mail.username`, `spring.mail.password` y `celex.mail-from`. No dejes valores `CAMBIAR`.

Si Windows instala MySQL en otra carpeta, no es necesario moverlo: la conexión utiliza servidor, puerto, usuario y contraseña. Para rutas de documentos o respaldos dentro de `.properties`, usa barras `/`, por ejemplo `C:/CELEX/storage`.

> [!IMPORTANT]
> Para esta instalación usa `application-local.properties`. El archivo `.env.example` es otra referencia de variables; copiarlo como `.env` no basta, porque CELEX no lo carga automáticamente.

Para actualizar después el correo, edita estos mismos valores con el servidor detenido y vuelve a iniciarlo. El asistente `scripts/actualizar_correo.py` fue preparado para macOS.

El archivo privado está excluido de Git. No subas capturas que muestren su contenido ni lo compartas en GitHub.

## Encender el servidor

Desde la raíz del proyecto, en cualquier sistema operativo con Java instalado:

```sh
java -jar target/celex-0.0.1-SNAPSHOT.jar --spring.profiles.active=local --spring.config.additional-location=file:./application-local.properties
```

Mantén esa terminal abierta. Cuando termine el arranque entra a:

```text
http://localhost:8080/login
```

Control+C detiene la aplicación y conserva la información en MySQL y en la carpeta de documentos. Para encenderla nuevamente repite el comando. Si el puerto 8080 está ocupado puedes añadir `--server.port=8081` y ajustar `celex.public-url` al mismo puerto antes de emitir comprobantes.

En macOS también puedes usar el asistente `python3 scripts/arrancar_local.py`; requiere el cliente MySQL instalado en `/usr/local/mysql/bin`. Los asistentes de inicio, reinicio y publicación fueron preparados para macOS. La ruta manual de Java anterior permite ejecutar la aplicación en Windows y Linux.

## Ejecutar desde Visual Studio Code

Abre la carpeta raíz `CELEX-ING-SW` y entra en **Ejecutar y depurar** (el icono de triángulo con un insecto). Las configuraciones ya están incluidas:

- **CELEX · Publicar en internet (Mac):** pulsa el triángulo verde o F5. Compila el proyecto sin repetir la suite de pruebas, inicia el servidor real con su configuración local y abre el enlace temporal de Cloudflare. Requiere la configuración privada, MySQL encendido y `.tools/cloudflared`, como el asistente de publicación habitual. Cierra cualquier publicación anterior antes de iniciarla.
- **CELEX · Ejecutar y depurar localmente:** inicia Spring Boot con la configuración privada y permite usar puntos de interrupción. Requiere Extension Pack for Java de Microsoft y JDK 17 seleccionado en VS Code. Abre `http://localhost:8080/login`; esta opción no crea un enlace público.

No necesitas escribir comandos. VS Code muestra los mensajes en su terminal integrada. El botón Detener termina la ejecución iniciada desde VS Code. La publicación pública sigue requiriendo el equipo encendido y conexión a internet.

## Primer administrador

1. Registra y verifica tu cuenta desde la página. Las cuentas nuevas empiezan como Usuario.
2. Detén el servidor con Control+C.
3. Desde la raíz ejecuta `python3 scripts/crear_admin_local.py`. En Windows utiliza `py scripts/crear_admin_local.py` si Python está instalado mediante ese lanzador.
4. Escribe el correo de la cuenta verificada y confirma con DESIGNAR. Solo funciona cuando la base aún no tiene administrador; no crea una cuenta ni cambia su contraseña.
5. Enciende CELEX de nuevo e inicia sesión. La cuenta entrará al panel administrativo.

Después, los perfiles y permisos se gestionan desde administración. Para que un profesor vea su grupo debes vincular su cuenta desde Oferta académica: escribir su nombre en el grupo no sustituye esa vinculación.

## Preparar una convocatoria

1. Crear idiomas y grupos, o seleccionar grupos anteriores como plantillas al crear una convocatoria.
2. Registrar apertura, cierre, número de personas que pueden inscribirse al mismo tiempo, inicio de clases y cupo de examen. La espera no tiene límite de usuarios. Guardar y habilitar la convocatoria.
3. Registrar prioridades y becas aplicables antes de la selección.
4. Probar con otra cuenta de Usuario: sala antes de abrir, cuenta regresiva, organización de la fila, preferencias, pago y consulta de estado. Probar también salir voluntariamente de la sala o fila y volver al panel.
5. Desde administración asignar grupo definitivo y aprobar o rechazar el pago. El plazo de revisión es de 48 horas; no se aprueba automáticamente al vencer.

Las listas docentes de nuevas convocatorias requieren cierre de convocatoria y que los grupos ya estén habilitados desde 48 horas antes de clases. Solo incluyen inscripciones confirmadas.

## Acceso desde otros dispositivos

`localhost` solo funciona en el equipo donde está el servidor. Para probar dentro de la misma red se necesita su dirección IP y permitir el puerto en el cortafuegos. No abras el puerto de MySQL a internet.

TryCloudflare permite un enlace temporal mientras ese equipo permanezca encendido; el asistente `scripts/publicar_pruebas.py` es para macOS y requiere `cloudflared` en `.tools/cloudflared`. No se incluye ese ejecutable en Git. Para una dirección estable y acceso con el equipo apagado se necesita alojamiento independiente.

## Respaldos y traslado de datos

Para disponer de los usuarios e inscripciones actuales en otro equipo, el código de GitHub no basta: se necesita un respaldo privado de la base y de la carpeta de documentos, incluida la bitácora que conserva configuración operativa. No guardes ese respaldo en el repositorio.

Un respaldo completo creado por CELEX es un ZIP con `database.sql` y los archivos en `documents/`. Si utilizas solo una exportación SQL de Workbench, debes copiar además la carpeta configurada en `celex.storage`; el SQL no contiene los comprobantes adjuntos. Copia también la configuración privada por un medio seguro si deseas conservarla, y revísala para el equipo nuevo.

El asistente `scripts/restaurar_respaldo.py` está preparado para macOS y utiliza rutas de herramientas de ese sistema. No es un instalador ni una restauración automática para Windows. En Windows, un operador debe detener CELEX, extraer el ZIP en privado, importar `database.sql` desde Workbench, copiar el contenido de `documents/` a la carpeta de `celex.storage` y revisar usuario, permisos y configuración antes de iniciar. Hazlo sobre una instalación de prueba o después de conservar un respaldo: la importación puede reemplazar datos existentes.

Configura la ruta de `mysqldump` antes de habilitar respaldos automáticos. La plantilla los deja desactivados hasta configurar esa herramienta; en el servidor habitual pueden permanecer habilitados. La restauración reemplaza información: revisa el procedimiento y conserva una copia antes de ejecutarla.

## Comprobar los respaldos

1. Instala las herramientas de MySQL que incluyen `mysqldump`. Localiza el ejecutable real.
2. En `application-local.properties`, añade o ajusta:

   ```properties
   celex.backup.enabled=true
   celex.backup.database=celex
   celex.backup.directory=./backups
   ```

   En Windows, añade la ruta correspondiente a tu instalación, por ejemplo:

   ```properties
   celex.backup.mysqldump=C:/Program Files/MySQL/MySQL Server 8.0/bin/mysqldump.exe
   ```

   En macOS, la ruta usada por defecto es `/usr/local/mysql/bin/mysqldump`. En Linux, escribe la ruta real de tu instalación. El usuario MySQL configurado debe tener los permisos que requiere la exportación. En Windows usa una carpeta privada en NTFS.

3. Reinicia CELEX y entra como administrador con permiso de Configuración. En **Respaldos**, pulsa **Ejecutar respaldo ahora**.
4. Comprueba que se agregó un archivo, que su fecha y tamaño aparecen y que puedes descargarlo. Revisa dentro del ZIP la presencia de `database.sql` y de los documentos existentes. Esto comprueba la ejecución manual.
5. Para comprobar la programación, mantén CELEX, MySQL y la computadora activos el **domingo a las 03:00, hora de Ciudad de México**, que es el horario predeterminado. Revisa que después aparezca un archivo nuevo y el mensaje `Respaldo semanal CELEX completado` en los mensajes del servidor. Una ejecución manual no demuestra la programación semanal.
6. Para una prueba breve en un entorno de prueba puedes configurar temporalmente `celex.backup.cron=0 */5 * * * *`, reiniciar y esperar la siguiente marca de cinco minutos. Después elimina ese ajuste y reinicia para recuperar el horario semanal. No cambies el reloj del equipo ni presentes esta prueba como evidencia de una semana completa.
7. Restaura una copia en **otro servidor MySQL de prueba**, con una carpeta de documentos independiente. Compara usuarios, solicitudes, grupos y apertura de archivos. No pruebes la restauración sobre la base que están usando los alumnos.

La programación funciona mientras el proceso está encendido; no enciende el equipo ni recupera por sí sola una ejecución perdida por estar apagado. Conserva otra copia privada fuera de la computadora. Comprueba también el espacio disponible y las fechas de los respaldos.

## Problemas frecuentes

- No se reconoce `java`, `py` o Git: comprobar su instalación, revisar PATH y abrir otra terminal. En Windows ejecuta Maven con `.\mvnw.cmd`.
- Java incorrecto: configurar JAVA_HOME para JDK 17 y abrir otra terminal.
- Acceso MySQL rechazado: revisar usuario, contraseña, puerto y que el servicio esté encendido. Si Workbench pide la contraseña de `celex_app`, es la del usuario MySQL configurado; no la contraseña de tu cuenta CELEX. No hay una clave predeterminada compartida.
- Error de validación de tablas: falta ejecutar el esquema inicial o la migración correspondiente a una base antigua. Hibernate valida; no crea ni cambia tablas automáticamente.
- No llega el código: revisar SMTP, contraseña de aplicación, spam y conexión de red. Usa el reenvío desde verificación.
- Profesor sin grupo: revisar la vinculación de cuenta, convocatoria y fecha de inicio de clases.
- Fila muestra una inscripción ya iniciada: al volver al folio debe abrir su solicitud; no es necesario crear otra ni consumir un segundo cupo.

- Filtros sin opciones: revisar grupos en la misma convocatoria, idioma activo, estado del grupo, cupo y nivel compatible. En colocación, pagar el examen no crea automáticamente un grupo del nivel asignado.
- Respaldo desactivado o fallido: revisar `celex.backup.enabled`, ruta de `mysqldump`, permisos MySQL y permisos de la carpeta. La versión del programa también debe incluir el soporte de permisos para Windows.
- Error 1033 en TryCloudflare: revisar que el túnel y CELEX sigan activos y utilizar el último enlace generado. No se necesita un authtoken de ngrok.
