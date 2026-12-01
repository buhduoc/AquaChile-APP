# AquaCheck — AquaChile APP

**Versión 1.0.5 | Entrega EFT | Android · Kotlin · Spring Boot · MySQL**

> **Caso académico:** AquaCheck Buceo / AquaChile APP  
> **Asignatura:** Desarrollo de Aplicaciones Móviles  
> **Institución:** Duoc UC Sede Puerto Montt  
> **Socio Formador:** AquaChile  


AquaCheck es una aplicación móvil orientada al registro y seguimiento preventivo de las actividades de buceo. Permite gestionar prechequeos, evidencias fotográficas, evaluaciones de seguridad y bitácoras post-inmersión, con soporte para trabajo sin conexión.

El proyecto es un prototipo académico destinado exclusivamente a datos ficticios. Sus evaluaciones no constituyen autorización médica ni operacional para realizar inmersiones.

## Descarga e instalación

**Versión actual de la entrega: 1.0.5**

[**Descargar AquaCheck desde GitHub Releases**](https://github.com/buhduoc/AquaChile-APP/releases)

1. Abrir GitHub Releases y seleccionar la versión correspondiente a la entrega.
2. Descargar el archivo `.apk` desde **Assets**.
3. Abrir el archivo en un dispositivo Android 8.1 (API 27) o superior.
4. Autorizar temporalmente la instalación desde el origen utilizado, si Android lo solicita.
5. Instalar AquaCheck e iniciar sesión con una cuenta de demostración autorizada.

No se necesita Android Studio para instalar la aplicación.

## Servicios en línea

| Servicio | Acceso |
|---|---|
| Código fuente | [GitHub](https://github.com/buhduoc/AquaChile-APP) |
| Distribución Android | [GitHub Releases](https://github.com/buhduoc/AquaChile-APP/releases) |
| Backend REST | [Railway](https://aquachile-app-production.up.railway.app/) |
| Documentación API | [Swagger UI](https://aquachile-app-production.up.railway.app/swagger-ui/index.html) |

La APK utiliza el backend HTTPS desplegado en Railway. Spring Boot y MySQL funcionan en la nube, independientemente del computador del desarrollador. No es necesario iniciar Laragon ni un servidor local para utilizar esta versión.

La disponibilidad depende de Internet, del estado de los servicios y del crédito o plan de Railway. Los volúmenes persistentes están destinados a conservar los datos de MySQL y las fotografías entre reinicios; la persistencia de fotografías debe comprobarse en el despliegue final.

## Funcionalidades

| Módulo | Descripción |
|---|---|
| Autenticación | Inicio de sesión mediante JWT y perfiles de buzo y supervisor. |
| Prechequeo | Formularios de seguridad, salud, equipos y registro de faena. |
| Semáforos | Evaluación preventiva verde, amarilla y roja, con bloqueo de condiciones críticas en la interfaz. |
| Evidencias | Fotografías de equipos y comparación con línea base. |
| Historial | Consulta de registros y gestión según el perfil. |
| Bitácora | Registro post-inmersión de profundidad, tiempo de fondo y velocidades. |
| Meteorología | Consulta de información meteorológica mediante Open-Meteo. |
| Modo offline | Almacenamiento local de prechequeos y evidencias pendientes. |
| Sincronización | Envío de registros pendientes cuando se recupera la conexión. |
| Supervisión | Gestión de cuentas, solicitudes y prechequeos. |

## Manual de usuario

### Buzo

1. Instalar la APK o ejecutar el módulo `app` desde Android Studio.
2. Registrarse con datos ficticios, RUT chileno válido de demostración y teléfono con prefijo +569. Esperar aprobación del supervisor.
3. Iniciar sesión y completar el perfil: datos personales, información biométrica y antecedentes simulados solicitados.
4. Consultar disponibilidad y crear un prechequeo. Seleccionar centro, fecha, hora, supervisor, profundidad y buzo de emergencia distinto del principal.
5. Completar antecedentes, AST, estado del puerto simulado, checklist de seguridad y evidencias. Adjuntar fotografía de equipo cuando corresponda.
6. Revisar alertas y resultado preventivo. No interpretar un registro pendiente como aprobación.
7. Consultar el historial propio y abrir el detalle para generar, guardar o compartir el PDF. La inclusión de fotografías depende de que estén accesibles localmente.
8. Desde Inicio, abrir la tarjeta meteorológica, buscar una ciudad chilena, seleccionarla y consultar el pronóstico de siete días.

### Supervisor

1. Iniciar sesión con una cuenta de supervisor autorizada, proporcionada por el equipo por un canal privado.
2. Revisar solicitudes y aprobar cuentas ficticias.
3. Consultar prechequeos e historial según los permisos del perfil.
4. Registrar o revisar bitácoras post-inmersión, asociando el buzo y la fecha y hora de término.
5. Consultar disponibilidad de buzos y revisar los registros y alertas. La aprobación de una cuenta no equivale a una certificación profesional.

### Reglas preventivas EFT

| Regla | Comportamiento esperado |
|---|---|
| Profundidad | Rango de 1 a 40 m; tramos 1–10, 11–20, 21–30 y 31–40 m. |
| Evidencia | Sobre 20 m se exige fotografía del equipo de seguridad. |
| Buzo principal | Debe estar identificado, habilitado y contar con antecedentes simulados exigidos. |
| Evaluación | Puntaje válido de 70 a 100; entre 70 y 84 genera advertencia. |
| Emergencia | Buzo distinto del principal, habilitado y disponible. |
| Descanso | Mínimo 24 horas desde el término de la última inmersión; se informa próxima disponibilidad. |
| Historial | Si no se puede verificar, no se considera disponibilidad confirmada. |
| Puerto | Estado cerrado o desconocido bloquea la evaluación favorable. El estado es simulado. |
| Documentos | AST y antecedentes médicos simulados vigentes. |
| Checklist | Condiciones ambientales, señalización, equipos, compresores, oxígeno, emergencia y observaciones. |
| Resultado | Aprobado para revisión, observado o bloqueado; no es autorización real. |

### PDF

Desde el detalle del historial se puede generar un informe con identificación de la faena, profundidad, buzos, checklist, alertas, observaciones, evidencias disponibles y estado del registro. Usar las opciones de guardar o compartir del sistema Android. Las fotografías remotas no disponibles localmente pueden no aparecer en el PDF.

## Arquitectura

La aplicación Android utiliza MVVM (Model–View–ViewModel), separando la interfaz, el estado y la lógica de acceso a datos. El backend utiliza una arquitectura monolítica por capas.

```mermaid
flowchart TD
    UI[Jetpack Compose] --> VM[ViewModel]
    VM --> R[Repository]
    R --> ROOM[(Room)]
    R --> API[Retrofit / OkHttp]
    WM[WorkManager] --> ROOM
    WM --> API
    API -->|HTTPS / JWT| SB[Spring Boot REST]
    SB --> S[Servicios]
    S --> JPA[Repositorios JPA]
    JPA --> DB[(MySQL)]
    SB --> F[Almacenamiento de fotografías]
    R --> WEATHER[Open-Meteo]
```

## Tecnologías

| Android | Backend e infraestructura |
|---|---|
| Kotlin, Jetpack Compose, Material 3 | Java 17, Spring Boot |
| ViewModel, Coroutines | Spring Web, Spring Data JPA |
| Retrofit, OkHttp | Spring Security, JWT |
| Room, DataStore, WorkManager | MySQL, Swagger / OpenAPI |
| Coil | Docker, Railway |
| JUnit, MockK, JaCoCo, Compose UI Test | Git, GitHub |

## Componentes de código

- `app/src/main/java/com/duoc/aquachileapp/ui`: pantallas y componentes Compose.
- `viewmodel`: estado y acciones de interfaz; `repository`: acceso a servicios y datos.
- `data/Remote`: contratos Retrofit, DTO y clientes HTTP.
- `domain`: reglas de negocio y validaciones; `util`: utilidades, incluida generación PDF.
- `AquaCheck-Backend/src/main`: controladores, servicios, repositorios JPA, modelos, DTO y seguridad.
- `app/src/test`, `app/src/androidTest` y `AquaCheck-Backend/src/test`: pruebas automatizadas.

## Modo offline y sincronización

Room permite conservar registros localmente. WorkManager procesa la cola persistente cuando existe conectividad y una sesión válida. La interfaz distingue el modo offline y los registros pendientes de sincronización de los registros sincronizados.

Las evaluaciones locales no representan una aprobación definitiva. El flujo de sincronización utiliza identificadores UUID para reducir duplicados y conserva los registros pendientes cuando se producen errores recuperables. Las fotografías se envían al backend como parte del proceso.

### Comprobación manual del modo offline

1. Iniciar sesión con conexión y cargar los datos necesarios.
2. Desactivar Wi-Fi y datos del emulador o dispositivo.
3. Crear un registro local y comprobar el indicador Modo Offline y estado pendiente.
4. Cerrar y volver a abrir la aplicación para comprobar persistencia local.
5. Recuperar Internet y mantener una sesión válida. Consultar el estado del registro y comprobar en el servidor si se sincronizó.

Un registro bloqueado o rechazado por el servidor no debe tratarse como aprobado. La sincronización completa, incluyendo fotografías y revalidación de registros históricos, requiere comprobación de extremo a extremo; los tests unitarios no certifican ese comportamiento.

## API externa: Open-Meteo

[Open-Meteo](https://open-meteo.com/) proporciona información meteorológica contextual mediante una API HTTP. La aplicación presenta información del tiempo para apoyar la consulta de condiciones ambientales. Esta información no autoriza inmersiones ni sustituye una evaluación profesional de seguridad.

## API REST

El contrato completo, los esquemas y las operaciones disponibles se encuentran en [Swagger UI](https://aquachile-app-production.up.railway.app/swagger-ui/index.html).

Principales rutas conocidas:

| Método | Ruta | Función |
|---|---|---|
| POST | `/api/auth/login` | Autenticación y obtención del token JWT |
| POST | `/api/usuarios` | Registro de usuario |
| GET | `/api/usuarios` | Listado de usuarios (supervisor) |
| GET | `/api/usuarios/{id}` | Consulta de usuario |
| PUT | `/api/usuarios/{id}` | Actualización de usuario |
| PATCH | `/api/usuarios/{id}/aprobar` | Aprobación de cuenta |
| DELETE | `/api/usuarios/{id}` | Eliminación de usuario |
| GET | `/api/prechequeos` | Consulta de prechequeos |
| POST | `/api/prechequeos` | Creación de prechequeo |
| DELETE | `/api/prechequeos/{id}` | Eliminación por supervisor |
| POST | `/api/fotos` | Carga multipart de fotografía (`archivo`) |
| GET | `/api/fotos/{nombre}` | Recuperación de fotografía |

Las operaciones protegidas requieren el encabezado `Authorization: Bearer <token>`. La API distingue solicitudes sin autenticación (401) de accesos sin permisos suficientes (403). Consultar Swagger para las demás operaciones y sus restricciones.

## Estructura del repositorio

```text
AquaChile-APP/
├── app/
│   ├── src/main/                 # Aplicación Android
│   ├── src/test/                 # Pruebas unitarias
│   ├── src/androidTest/          # Pruebas instrumentadas
│   └── build.gradle.kts
├── AquaCheck-Backend/            # Backend Spring Boot
├── evidencias/                   # Capturas de funcionamiento y pruebas
├── gradlew.bat
└── README.md
```

## Ejecutar desde el código fuente

### Requisitos

- Git y Android Studio con Android SDK 36.
- JDK 17 para Gradle y el backend.
- Emulador o dispositivo Android API 27 o superior.
- MySQL únicamente si se desea ejecutar el backend local.

### Clonar y ejecutar Android

```powershell
git clone https://github.com/buhduoc/AquaChile-APP.git
cd AquaChile-APP
.\gradlew.bat :app:assembleDebug
```

Abrir la raíz del repositorio en Android Studio, sincronizar Gradle, seleccionar el módulo `app` y ejecutar en un dispositivo o emulador. Por defecto se utiliza la URL de Railway configurada en `app/build.gradle.kts`.

### Backend local (opcional)

Iniciar MySQL y crear una base de datos `aquachile`. Configurar las variables de entorno con las credenciales de la instalación local. No publicar sus valores.

```powershell
cd AquaCheck-Backend
$env:AQUA_DB_URL = 'jdbc:mysql://127.0.0.1:3306/aquachile'
$env:AQUA_DB_USER = Read-Host 'Usuario MySQL'
$env:AQUA_DB_PASSWORD = Read-Host 'Clave MySQL'
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:AQUA_JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
.\gradlew.bat bootRun
```

Para inicializar cuentas ficticias, configurar antes de arrancar el perfil `demo-local` y las variables `AQUA_BUZO1_CLAVE`, `AQUA_BUZO2_CLAVE` y `AQUA_ADMIN_CLAVE` con claves propias de al menos seis caracteres. Mantener el secreto JWT estable entre reinicios si se desea conservar la validez de las sesiones.

Swagger local: <http://localhost:8080/swagger-ui/index.html>.

Desde la raíz del repositorio, compilar Android contra el backend local del emulador:

```powershell
.\gradlew.bat :app:assembleDebug -PAQUA_API_URL=http://10.0.2.2:8080/
```

La conexión HTTP local requiere que la configuración de seguridad de red de la variante utilizada permita tráfico sin cifrar. En un dispositivo físico, `10.0.2.2` no apunta al computador: utilizar la dirección de red correspondiente y configurar el acceso local. Para distribución se recomienda HTTPS.

### Ejecutar en otro computador

1. Instalar o abrir Android Studio. En SDK Manager instalar Android SDK Platform 36, Platform Tools y Android Emulator.
2. En Device Manager crear un dispositivo virtual (por ejemplo Pixel 7 Pro), con imagen Android 15 (API 35). No se necesita el mismo nombre de emulador del equipo original.
3. Clonar el repositorio o descargar el ZIP de la rama `main` después de fusionar la entrega. Extraerlo y abrir la carpeta que contiene `settings.gradle.kts` y `app/`.
4. En Settings > Build, Execution, Deployment > Build Tools > Gradle seleccionar un JDK compatible con el proyecto (Java 17 para el toolchain). Dejar que Android Studio genere `local.properties` con el SDK de ese computador.
5. Esperar Gradle Sync. Iniciar el emulador y seleccionar `app` y Run.
6. Verificar conexión a Internet y abrir Swagger de Railway. Iniciar sesión con una cuenta de demostración autorizada.

No copiar `local.properties`, cachés Gradle, claves de firma ni credenciales desde otro computador. La primera compilación puede tardar por la descarga de dependencias. Para ejecutar únicamente la app contra Railway no se necesita iniciar Spring Boot ni MySQL local.

## Pruebas automatizadas

Ejecutar desde la raíz del repositorio:

```powershell
# Pruebas unitarias
.\gradlew.bat :app:testDebugUnitTest

# Cobertura de ViewModel y Repository
.\gradlew.bat :app:jacocoDebugReport

# Pruebas instrumentadas (requiere dispositivo o emulador activo)
.\gradlew.bat :app:connectedDebugAndroidTest
```

| Reporte | Ubicación |
|---|---|
| JUnit | `app/build/reports/tests/testDebugUnitTest/index.html` |
| JaCoCo | `app/build/reports/jacoco/jacocoDebugReport/html/index.html` |
| Compose UI | `app/build/reports/androidTests/connected/debug/index.html` |

Las pruebas instrumentadas se ejecutaron en un emulador Android 15. Las capturas de las pruebas sirven como evidencia de los resultados.

### Ejecutar pruebas del backend (sin MySQL)

Desde la raíz, en PowerShell:

```powershell
cd AquaCheck-Backend
.\gradlew.bat clean test bootJar
cd ..
```

El test `contextLoads()` utiliza el perfil `test`, H2 en memoria y un secreto JWT Base64 ficticio definido en `src/test/resources/application-test.properties`. No requiere credenciales de Railway ni modifica la base de datos de producción. Comprueba el arranque del contexto Spring, no la totalidad de endpoints ni la compatibilidad integral con MySQL.

Reporte: `AquaCheck-Backend/build/reports/tests/test/index.html`.

### Ejecutar una clase de pruebas específica

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*WeatherViewModelAvanzadoTest"
.\gradlew.bat :app:testDebugUnitTest --tests "*GeocodingRepositoryTest"
```

### Resultados registrados el 30 de noviembre de 2026

| Prueba | Aprobadas | Fallidas |
|---|---:|---:|
| Android JUnit / MockK | 120 | 0 |
| Compose UI (Android 15) | 2 | 0 |
| Spring Boot / H2 | 1 | 0 |
| Total | 123 | 0 |

Las 120 pruebas unitarias Android registraron además cero errores y cero omitidas. Las pruebas de interfaz incluyen el flujo de formulario, alerta y bloqueo crítico. Los resultados corresponden a las ejecuciones locales registradas.

| Paquete | Instrucciones | Ramas | Líneas |
|---|---:|---:|---:|
| ViewModel | 94,46 % (9178/9716) | 78,60 % (683/869) | 94,61 % (1422/1503) |
| Repository | 100 % (214/214) | 100 % (2/2) | 100 % (53/53) |
| Ambos, instrucciones ponderadas | 94,58 % (9392/9930) | — | — |

JaCoCo muestra porcentajes enteros en su tabla; los decimales anteriores se calculan a partir de los contadores. Se supera el 90 % de instrucciones en ambos paquetes; esto no significa 100 % de cobertura de ramas o de toda la aplicación.

Abrir informes específicos desde PowerShell:

```powershell
Invoke-Item .\app\build\reports\jacoco\jacocoDebugReport\html\com.duoc.aquachileapp.viewmodel\index.html
Invoke-Item .\app\build\reports\jacoco\jacocoDebugReport\html\com.duoc.aquachileapp.repository\index.html
```

### Solución de problemas frecuentes

| Problema | Acción |
|---|---|
| SDK o JDK no encontrado | Revisar SDK Manager, Gradle JDK y toolchain Java 17. |
| No se encuentra `gradlew.bat` | Entrar en la raíz del proyecto correspondiente (Android o backend). |
| Compose UI Test falla por proceso de instrumentación | Reiniciar el emulador, ejecutar `gradlew.bat --stop`, `gradlew.bat clean` y repetir el test; regenerar JaCoCo después. |
| No se genera JaCoCo | Ejecutar primero todas las pruebas unitarias y luego `:app:jacocoDebugReport`. |
| Error JWT en pruebas Spring | Verificar perfil `test` y secreto ficticio Base64 de los recursos de test. |
| Login o conexión falla | Revisar Internet, Swagger, disponibilidad y crédito de Railway; verificar aprobación de cuenta. |
| No se instala APK | Revisar versión Android, permisos de instalación y firma; no desinstalar sin respaldar registros locales. |

## Seguridad y alcance

- Utilizar únicamente cuentas y datos ficticios.
- No publicar secretos JWT, credenciales de base de datos ni claves privadas de firma (`.jks`).
- La aplicación utiliza autenticación JWT y permisos por perfil; no constituye una solución certificada de seguridad operacional ni de gestión de datos médicos reales.
- La disponibilidad de los servicios externos depende de sus respectivos proveedores.

## Equipo de Desarrollo

- **Sección:** 002D
- **Equipo:** Equipo NAM - 6

| Nombre y Apellido | Rol en el Proyecto |
|---|---|
| Nicolas Oyarzo | Desarrollo Móvil |
| Alexander Gutierrez | Desarrollo Móvil |
| Matias Mansilla | Desarrollo Móvil |
