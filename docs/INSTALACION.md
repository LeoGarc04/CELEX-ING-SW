# Manual de instalación de CELEX

Actualizado el 1 de diciembre de 2026. Sigue los pasos en orden si es una instalación nueva. Si ya funciona, ve a [Abrir CELEX otro día](#abrir-celex-otro-día). Para aprender a usarlo, consulta el [manual de uso](MANUAL_USO.md).

## Índice

- [Descargas necesarias](#descargas-necesarias)
- [Instalación por primera vez](#instalación-por-primera-vez)
- [Primer administrador](#primer-administrador)
- [Abrir CELEX otro día](#abrir-celex-otro-día)
- [Mantenimiento](#mantenimiento)
- [Problemas frecuentes](#problemas-frecuentes)

## Descargas necesarias

Los enlaces llevan a las páginas oficiales, para elegir el archivo adecuado para tu equipo.

| Programa | Para qué sirve | Descarga |
|---|---|---|
| Java JDK 17 | Ejecuta el sistema. Selecciona **JDK 17** y tu sistema operativo. | [Eclipse Temurin](https://adoptium.net/temurin/releases/?version=17) |
| MySQL Server 8.0 | Guarda los datos. La versión usada en el proyecto es 8.0.46. | [Instalador para Windows](https://dev.mysql.com/downloads/installer/) / [Otros sistemas](https://dev.mysql.com/downloads/mysql/8.0.html) |
| MySQL Workbench | Permite crear y consultar la base visualmente. | [Workbench](https://dev.mysql.com/downloads/workbench/) |
| Python 3 | Ejecuta el asistente del primer administrador. | [Python](https://www.python.org/downloads/) |
| Visual Studio Code | Permite editar el proyecto y abrirlo con F5. Es opcional. | [VS Code](https://code.visualstudio.com/download) |
| Extension Pack for Java | Permite ejecutar Java desde VS Code. | [Extensión de Microsoft](https://marketplace.visualstudio.com/items?itemName=vscjava.vscode-java-pack) |
| Git | Permite descargar y actualizar con comandos. Es opcional si usas ZIP. | [Git](https://git-scm.com/downloads/) |

**Antes de continuar:** instala MySQL Server además de Workbench, guarda la contraseña MySQL que establezcas y comprueba que el servicio esté encendido. No existe una contraseña MySQL universal de CELEX.

## Instalación por primera vez

### 1. Descargar y abrir la carpeta

1. [Descarga el proyecto ZIP](https://github.com/LeoGarc04/CELEX-ING-SW/archive/refs/heads/main.zip) y extráelo.
2. Abre la carpeta que contiene `pom.xml`, `mvnw.cmd` y `README.md`.
3. Si usas VS Code, selecciona **Archivo → Abrir carpeta** y elige esa carpeta.

**Resultado esperado:** puedes ver los archivos del proyecto. Trabaja desde la carpeta extraída, no desde el ZIP.

### 2. Crear la base de datos

**Dónde:** MySQL Workbench, conectado a tu servidor local.

1. Abre una pestaña SQL y ejecuta:

   ```sql
   CREATE DATABASE celex CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

2. Ve a **File → Open SQL Script**, abre `database/celex.sql` y ejecuta el script completo con el botón del rayo.
3. Actualiza **SCHEMAS** y revisa `celex → Tables`.

**Resultado esperado:** aparecen las 13 tablas del sistema, todavía sin usuarios ni inscripciones.

> [!WARNING]
> Este paso es solo para una base nueva. Si vas a recibir una base llena, usa el procedimiento de traslado en [Mantenimiento](#mantenimiento). No ejecutes el esquema inicial sobre los datos existentes.

### 3. Completar la configuración privada

**Dónde:** carpeta principal del proyecto.

1. Duplica `application-local.example.properties` y llama a la copia `application-local.properties`.
2. Ábrela y sustituye estos valores:

   | Campo | Qué escribir |
   |---|---|
   | `spring.datasource.url` | `jdbc:mysql://localhost:3306/celex` para la instalación local habitual. |
   | `spring.datasource.username` | Tu usuario MySQL con acceso a `celex`. |
   | `spring.datasource.password` | La contraseña de ese usuario MySQL. |
   | `spring.mail.username` y `celex.mail-from` | El correo que enviará los códigos. |
   | `spring.mail.password` | La contraseña de aplicación de ese correo. |

3. Para Gmail conserva `smtp.gmail.com`, puerto `587` y TLS. Crea la clave en [Contraseñas de aplicación](https://myaccount.google.com/apppasswords). Se necesita verificación en dos pasos y que la cuenta permita esta opción; consulta la [ayuda oficial](https://support.google.com/accounts/answer/185833?hl=es).
4. Guarda el archivo. No debe quedar ningún valor `CAMBIAR` ni una extensión adicional `.txt`.

**Resultado esperado:** conexión y correo configurados para este equipo. En esta instalación no necesitas crear `.env`: CELEX no lo carga automáticamente.

**Recuerda:** la clave MySQL, la clave de aplicación del correo y la contraseña de tu cuenta CELEX son tres cosas distintas. No compartas este archivo en GitHub. Si ya existe, consérvalo y edítalo; no lo reemplaces con la plantilla.

### 4. Compilar el proyecto

**Dónde:** una terminal abierta en la carpeta principal. En VS Code: **Terminal → Nueva terminal**.

En Windows, ejecuta:

```powershell
java -version
.\mvnw.cmd clean package
```

`java -version` debe mostrar Java 17. El segundo comando descarga lo necesario, ejecuta pruebas y prepara el archivo de la aplicación. La primera vez necesita internet.

<details>
<summary>Uso macOS o Linux: comandos equivalentes</summary>

```sh
java -version
chmod +x mvnw
./mvnw clean package
```

</details>

**Resultado esperado:** aparece `BUILD SUCCESS` y se crea `target/celex-0.0.1-SNAPSHOT.jar`.

### 5. Encender y comprobar CELEX

En la misma terminal, ejecuta:

```sh
java -jar target/celex-0.0.1-SNAPSHOT.jar --spring.profiles.active=local --spring.config.additional-location=file:./application-local.properties
```

1. Espera a que termine el arranque.
2. Abre [http://localhost:8080/login](http://localhost:8080/login).
3. Registra una cuenta de prueba y verifica que reciba su código por correo.

**Resultado esperado:** abre la pantalla de acceso y puedes activar tu cuenta. Mantén la aplicación en ejecución. **Ctrl+C** la detiene y conserva los datos.

### 6. Preparar la administración

Sigue [Primer administrador](#primer-administrador) y después [Crear y habilitar una convocatoria](MANUAL_USO.md#crear-y-habilitar-una-convocatoria).

**Resultado esperado:** una cuenta administrativa puede preparar la oferta y una cuenta de alumno puede consultar la convocatoria habilitada.

## Primer administrador

**Antes de empezar:** debes tener una cuenta CELEX registrada y verificada. Esto se hace una sola vez cuando todavía no existe administrador.

1. Detén CELEX con **Ctrl+C**.
2. En Windows ejecuta `py scripts/crear_admin_local.py`. En macOS o Linux usa `python3 scripts/crear_admin_local.py`.
3. Escribe el correo de la cuenta verificada y confirma con `DESIGNAR`.
4. Vuelve a encender CELEX e inicia sesión con esa misma cuenta.

**Resultado esperado:** entras directamente al panel administrativo. El asistente no crea una cuenta ni cambia su contraseña. Si ya existe administrador, los perfiles se gestionan desde su panel.

## Abrir CELEX otro día

No repitas la creación de tablas ni la configuración del primer administrador.

1. Comprueba que MySQL esté encendido.
2. Abre el proyecto. En VS Code, con la extensión Java instalada, ve a **Ejecutar y depurar → CELEX · Ejecutar y depurar localmente** y pulsa **F5**. Otra opción es repetir el comando de Java del paso 5.
3. Entra a [http://localhost:8080/login](http://localhost:8080/login).

**Resultado esperado:** ves las cuentas y datos que ya estaban guardados. El botón **Detener** de VS Code o **Ctrl+C** termina la ejecución.

<details>
<summary>Opciones de macOS y acceso desde otros dispositivos</summary>

- `Abrir-CELEX.command` usa el asistente local de macOS; requiere las herramientas MySQL en `/usr/local/mysql/bin`.
- `Publicar-CELEX.command` y la opción **CELEX · Publicar en internet (Mac)** usan TryCloudflare. Requieren `.tools/cloudflared`, que no se incluye en Git, además de MySQL y configuración local.
- El enlace público es temporal. El equipo y la aplicación deben seguir encendidos con internet; al reiniciar el túnel cambia el enlace. Los QR anteriores conservan el enlace con el que se emitieron.
- `localhost` solo abre en el equipo servidor. Para otro dispositivo de la misma red usa la dirección IP del servidor y configura el cortafuegos según corresponda. No publiques el puerto MySQL.
- Para acceso permanente con el equipo apagado se necesita un servidor independiente.

</details>

## Mantenimiento

Abre únicamente el procedimiento que necesites.

<details>
<summary>Actualizar una instalación existente</summary>

1. Detén CELEX y conserva una copia privada de la base y documentos.
2. Si usaste Git, ejecuta `git pull --ff-only`. Conserva y resuelve cualquier cambio local antes de actualizar. Si descargaste ZIP, extrae la nueva versión en otra carpeta y traslada configuración y documentos de forma privada, conservando las mismas rutas y base.
3. Revisa las migraciones de la versión. No recrees la base.
4. Compila de nuevo con el comando del paso 4 y vuelve a encenderla.

**Resultado esperado:** abre la versión nueva y conserva los datos anteriores. Una base antigua sin `usuarios.boleta` requiere `database/migrations/20261117_boleta.sql` una sola vez, con respaldo y servicio detenido. El esquema actual ya la incluye. Para comprobarlo usa `SHOW COLUMNS FROM celex.usuarios;`: debe existir `boleta` y `curp` debe permitir valores vacíos.

</details>

<details>
<summary>Cambiar el correo, las rutas o el puerto</summary>

Detén CELEX, edita `application-local.properties` y reinicia. Para cambiar el remitente actualiza los tres valores de correo del paso 3. En macOS también existe `scripts/actualizar_correo.py`.

En rutas Windows dentro de `.properties`, usa `/`, por ejemplo `C:/CELEX/storage`. `celex.storage` indica dónde guardar documentos. Si cambias a `--server.port=8081`, actualiza también `celex.public-url=http://localhost:8081` y abre ese puerto en el navegador. No muevas documentos existentes sin ajustar su ubicación.

</details>

<details>
<summary>Activar y comprobar los respaldos</summary>

1. Instala `mysqldump`, incluido en las herramientas MySQL, y localiza su ejecutable.
2. Añade o ajusta en `application-local.properties`:

   ```properties
   celex.backup.enabled=true
   celex.backup.cron=0 0 18 * * SAT
   celex.backup.database=celex
   celex.backup.directory=./backups
   ```

3. En Windows, configura la ruta real. Ejemplo:

   ```properties
   celex.backup.mysqldump=C:/Program Files/MySQL/MySQL Server 8.0/bin/mysqldump.exe
   ```

   En macOS la ruta predeterminada es `/usr/local/mysql/bin/mysqldump`. En Linux escribe la ruta instalada. El usuario MySQL debe tener los permisos que requiere la exportación. En Windows usa una carpeta privada en NTFS.

4. Reinicia, entra a **Respaldos** con permiso de Configuración y pulsa **Ejecutar respaldo ahora**.
5. Descarga el archivo y comprueba `database.sql` y los documentos existentes en `documents/`.

**Resultado esperado:** aparece un ZIP nuevo con fecha y tamaño. Esto comprueba el respaldo manual. El panel muestra la próxima ejecución y una cuenta regresiva con el horario configurado.

Para comprobar el semanal, deja CELEX, MySQL y el equipo activos el sábado a las **18:00, hora de Ciudad de México**. Después revisa que exista otro archivo y el mensaje `Respaldo semanal CELEX completado` en los mensajes del servidor. La ejecución manual no prueba la programación semanal.

En un entorno de prueba puedes usar temporalmente `celex.backup.cron=0 */5 * * * *`, reiniciar y esperar la siguiente marca de cinco minutos. Después elimina ese ajuste y reinicia. No cambies el reloj del equipo ni presentes esta prueba como una semana completa.

Finalmente restaura una copia en otro servidor MySQL de prueba, con documentos independientes, y comprueba registros y archivos. Ver un ZIP no demuestra por sí solo que la restauración funciona. La programación no enciende la computadora ni recupera automáticamente una ejecución perdida por estar apagada. Guarda otra copia fuera del equipo y revisa el espacio disponible.

</details>

<details>
<summary>Trasladar una base llena a otro equipo</summary>

1. Obtén un respaldo privado completo del equipo de origen. El ZIP de CELEX incluye `database.sql` y `documents/`; una exportación SQL de Workbench no incluye los documentos.
2. Detén CELEX en el equipo destino y conserva primero su información, si ya la tiene.
3. En Windows, extrae el ZIP en privado, importa `database.sql` desde Workbench y copia el contenido de `documents/` a la carpeta de `celex.storage`. La importación puede reemplazar registros existentes.
4. Revisa usuario, contraseña y permisos MySQL de ese equipo en `application-local.properties`. El respaldo de la base no crea por sí solo los usuarios de acceso a MySQL.
5. Enciende CELEX y comprueba cuentas, solicitudes, grupos y apertura de comprobantes.

**Resultado esperado:** el sistema abre los registros y archivos trasladados. Conserva también la bitácora: contiene configuración operativa. No publiques el respaldo ni la configuración privada en GitHub.

En macOS existe `python3 scripts/restaurar_respaldo.py RUTA_DEL_RESPALDO.zip`. Solicita confirmación y reemplaza datos; no es una restauración automática para Windows porque utiliza rutas y herramientas de macOS.

</details>

## Problemas frecuentes

| Me pasa esto… | Revisar o hacer |
|---|---|
| No se reconoce `java`, `py` o Git | Instalar el programa, revisar PATH y abrir otra terminal. Java debe ser JDK 17. En Windows usa `.\mvnw.cmd`. |
| No conecta a MySQL | Servicio encendido, servidor, puerto, usuario y contraseña del paso 3. Workbench y CELEX deben apuntar a la base correcta. |
| Workbench pide contraseña de `celex_app` | Es la contraseña de ese usuario MySQL; no la cuenta CELEX. No hay una clave universal. |
| Error de tablas o columnas | Revisar el esquema y, si es una base antigua, la migración de boleta. No recrear tablas para intentar arreglarlo. |
| No llega el código | Revisar correo, spam, contraseña de aplicación y conexión. Si hay un correo devuelto, leer la causa del rechazo del destinatario. |
| El puerto 8080 está ocupado | Detener la otra instancia o cambiar puerto y dirección pública como se explica en Mantenimiento. |
| Error 1033 en el enlace público | Comprobar que CELEX y TryCloudflare sigan activos y usar el último enlace generado. |

Si el programa abre pero falla una tarea de inscripción, consulta [Problemas de uso](MANUAL_USO.md#problemas-de-uso).
