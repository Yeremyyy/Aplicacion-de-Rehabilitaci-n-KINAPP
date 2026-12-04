# 🩺 KinApp: rehabilitación kinésica guiada por visión artificial

> Aplicación Android nativa (Java) que acompaña al paciente en rutinas de rehabilitación en casa: detecta su postura con la cámara, cuenta las repeticiones, corrige la técnica por voz y conecta al paciente con su especialista mediante Firebase.

![Plataforma](https://img.shields.io/badge/Plataforma-Android-3DDC84?logo=android&logoColor=white)
![Lenguaje](https://img.shields.io/badge/Lenguaje-Java-ED8B00?logo=openjdk&logoColor=white)
![Base local](https://img.shields.io/badge/BD%20local-SQLite-003B57?logo=sqlite&logoColor=white)
![Nube](https://img.shields.io/badge/Nube-Firebase-FFCA28?logo=firebase&logoColor=black)
![Arquitectura](https://img.shields.io/badge/Arquitectura-MVC-blue)
![Visión](https://img.shields.io/badge/Visi%C3%B3n-ML%20Kit%20Pose-orange)
![API mínima](https://img.shields.io/badge/API%20m%C3%ADnima-29-brightgreen)

---

## Tabla de contenidos

1. [Resumen y alcance](#1-resumen-y-alcance)
2. [Arquitectura MVC](#2-arquitectura-mvc)
3. [Visión por computador y sensores](#3-visión-por-computador-y-sensores)
4. [Concurrencia](#4-concurrencia)
5. [Seguridad](#5-seguridad)
6. [Datos: SQLite y Firebase](#6-datos-sqlite-y-firebase)
7. [Manual de usuario](#7-manual-de-usuario)
8. [Documentación visual](#8-documentación-visual)
9. [Especificaciones técnicas](#9-especificaciones-técnicas)
10. [Instalación](#10-instalación)
11. [Control de versiones](#11-control-de-versiones)

---

## 1. Resumen y alcance

**KinApp** es un "kinesiólogo digital" pensado para mejorar la adherencia a terapias de rehabilitación física realizadas en el hogar. El paciente ejecuta la rutina frente a la cámara del teléfono y la aplicación analiza su movimiento en tiempo real, sin enviar imágenes a ningún servidor. El alcance del proyecto se concentró, de común acuerdo con el docente, en el ejercicio de **sentadilla** y en la experiencia del paciente.

### Funcionalidades implementadas

- **Autenticación con Firebase Authentication**: registro e inicio de sesión con correo y contraseña, sesión persistente y cambio de contraseña con reautenticación.
- **Perfil y rol en Firebase Realtime Database**: cada usuario es paciente o especialista y su perfil se guarda en la nube. Al registrarse como especialista se piden además **RUT** (validado con el dígito verificador, módulo 11), **N.º de registro SIS** e **institución**.
- **Funcionamiento sin conexión**: la persistencia en disco de Realtime Database está activa (`KinappApplication`), por lo que los datos ya consultados siguen disponibles y las escrituras pendientes se envían al recuperar la red.
- **Geolocalización por hardware** (GPS / red + `Geocoder`) para obtener la ciudad al registrarse.
- **Calibración con acelerómetro**: verifica que el teléfono esté en posición vertical antes de comenzar.
- **Rutina guiada de sentadillas**: CameraX + Google ML Kit Pose Detection, conteo automático, esqueleto 2D superpuesto y feedback por voz (TextToSpeech). La meta de repeticiones es configurable (12 por defecto).
- **Rutina asignada en tiempo real**: el Panel escucha con un `ValueEventListener` la rutina pendiente del paciente y la cámara usa sus repeticiones.
- **Pantalla de rutinas**: historial de todas las rutinas asignadas (pendientes y completadas), actualizado en tiempo real; al tocar una pendiente se inicia la calibración y la sesión.
- **Resumen con métricas reales**: tiempo, repeticiones y correcciones de profundidad de la sesión.
- **Historial local con CRUD completo en SQLite** ("Mis sesiones"): guardar, listar, valorar con estrellas y eliminar sesiones.
- **Sincronización con la nube**: cada sesión se guarda también en Realtime Database con clave `push().getKey()`.
- **Progreso**: sesiones totales, racha de días consecutivos, adherencia mensual, calendario real del mes y barra de avance hacia la siguiente meta de repeticiones.
- **Vínculo con el especialista**: el paciente elige a su especialista desde el Perfil.
- **Panel del especialista**: lista en tiempo real de los pacientes vinculados, detalle con adherencia y rutina pendiente, y asignación de rutinas de sentadillas con la cantidad de repeticiones que el especialista elija.
- **Chat paciente-especialista en tiempo real** (`ChildEventListener`): cada pareja paciente-especialista tiene su propia conversación; al cambiar de especialista se abre un chat distinto y los historiales no se mezclan.
- **Perfil**: edición de teléfono, notificación local de recordatorio (prueba) y cierre de sesión.
- **Experiencia de uso**: pantalla de carga al restaurar la sesión, indicador de progreso en operaciones de red, animaciones breves (que respetan la escala de animación del sistema), navegación inferior unificada y tema azul con modo claro y oscuro.
- **Accesibilidad**: descripciones de contenido para lectores de pantalla, íconos decorativos marcados como ignorables, áreas táctiles de 48 dp y etiquetas asociadas a sus campos.

### Alcance y próximas etapas

La capa de datos del especialista (directorio, vínculo con pacientes, lista reactiva de pacientes y asignación de rutinas), su interfaz y el chat paciente-especialista están implementados y protegidos por reglas de seguridad. Quedan fuera del alcance: recordatorios programados, ejercicios adicionales a las sentadillas y foto de perfil con `FileProvider`.

---

## 2. Arquitectura MVC

```text
[ Vista (Activities / XML / PoseOverlayView) ]
               │  eventos del usuario / callbacks
               ▼
[ Controlador (UsuarioController, RutinaController, EspecialistaController,
               ChatController, SesionController, ProgresoController, SentadillaAnalizador,
               ValidacionUtil, AppExecutors) ]
               │                                   │
               ▼ consultas parametrizadas          ▼ listeners y escrituras
        [ SQLite (DatabaseHelper) ]        [ Firebase Auth + Realtime Database ]
```

| Capa | Paquete | Responsabilidad |
|---|---|---|
| Modelo | `modelo/` | Entidades (`Usuario`, `RutinaAsignada`, `Sesion`, `UsuarioResumen`, `Rutina`, `Mensaje`) y clases contrato (`UsuarioContract`, `RutinaContract`). |
| Vista | `vista/` | Activities, layouts XML, `PoseOverlayView` y adaptadores. `ActividadAutenticada` es la clase base de las pantallas que exigen sesión y restaura al usuario si Android recrea el proceso. Utilidades de interfaz: `NavegacionInferior` (barra inferior y pila de pantallas), `PantallaCarga`, `IndicadorCarga`, `Animaciones` y `ColoresTema`. |
| Controlador | `controlador/` | Lógica de negocio y acceso a datos: `UsuarioController` (Firebase Auth y perfil), `RutinaController` (rutina asignada y sesiones en la nube), `EspecialistaController` (vínculo y pacientes), `ChatController` (salas de chat por pareja paciente-especialista), `SesionController` (CRUD en SQLite), `ProgresoController` (estadísticas), `ValidacionUtil` (RUT chileno), `DatabaseHelper`, `SentadillaAnalizador` y `AppExecutors`. |
| Aplicación | raíz del paquete | `KinappApplication` se ejecuta antes que cualquier Activity y activa la persistencia en disco de Firebase Realtime Database. |

---

## 3. Visión por computador y sensores

### Rutina guiada (`CalibracionSensorActivity` → `CamaraGuiadaActivity`)

1. **Calibración**: el acelerómetro mide la gravedad en el eje Y; cuando el teléfono está vertical (≈ 9,8 m/s²) se habilita el inicio. Los listeners se registran en `onResume` y se liberan en `onPause`.
2. **Cámara**: CameraX (`Preview` + `ImageAnalysis`) con la cámara frontal. Los frames se analizan en un hilo dedicado y se descartan después del análisis; nunca se guardan.
3. **Detección**: `SentadillaAnalizador` usa ML Kit Pose Detection (modelo preciso, `STREAM_MODE`) y ubica cadera, rodilla y tobillo de ambas piernas, trabajando con la de mayor confianza.
4. **Ángulo de rodilla**: se calcula con `atan2` en el plano 2D. Solo se consideran detecciones con confianza ≥ 0,6.
5. **Repetición válida**: se registra al pasar de ángulo < 110° (abajo) a > 150° (de pie). La meta de repeticiones llega desde la rutina asignada (12 por defecto).
6. **Feedback**: si el usuario permanece en la zona intermedia más de 1,5 s, se emite "Baja un poco más la cadera" por voz (máximo un aviso cada 4 s). Cada aviso cuenta como una corrección.
7. **Resumen**: al completar la meta se muestran tiempo, repeticiones y precisión, calculada como `100 % − 10 % por corrección` (mínimo 0 %).

### Sensores y hardware utilizados

| Hardware | Uso | Clase |
|---|---|---|
| Cámara | Análisis de postura en tiempo real | `CamaraGuiadaActivity` |
| Acelerómetro | Calibración de orientación del teléfono | `CalibracionSensorActivity` |
| GPS / red | Ciudad del usuario al registrarse | `RegistroActivity` |

---

## 4. Concurrencia

`AppExecutors` (patrón **Singleton**) evita bloquear el hilo principal y reúne tres ejecutores:

| Ejecutor | Descripción |
|---|---|
| `diskIO()` | Un único hilo en segundo plano para todas las consultas y escrituras SQLite. Serializar el acceso evita condiciones de carrera al crear o migrar la base de datos. |
| `networkIO()` | Grupo de 3 hilos para operaciones bloqueantes que no son de base de datos, como la geocodificación (`Geocoder`) del registro. |
| `mainThread()` | Entrega los resultados al hilo de interfaz (`Looper.getMainLooper()`) mediante callbacks. |

El análisis de fotogramas de la cámara corre en su propio hilo (`cameraExecutor`). Las operaciones de Firebase (`Task`, `ValueEventListener`) son asíncronas y entregan sus resultados en el hilo principal. Los escuchadores en tiempo real se registran en `onStart` y se liberan en `onStop` para evitar fugas.

---

## 5. Seguridad

| Medida | Implementación |
|---|---|
| **Consultas parametrizadas** | Todas las operaciones SQLite usan `selectionArgs`, `?` y `ContentValues`; los nombres de tablas y columnas provienen de las clases contrato. |
| **Autenticación gestionada** | Firebase Authentication almacena y verifica las credenciales en el servidor; la app nunca guarda contraseñas. El cambio de contraseña exige reautenticación con la actual. |
| **Reglas de Realtime Database** | Versionadas en `database.rules.json`. Acceso denegado por defecto; cada paciente accede solo a sus datos; el especialista solo a los de sus pacientes vinculados; el rol no puede modificarse después del registro; los datos profesionales del especialista (RUT, registro SIS, institución) se validan en formato y largo; solo el especialista asignado crea rutinas y el paciente solo puede pasar una rutina de pendiente a completada; cada sala de chat solo admite al paciente y a su especialista vinculado y los mensajes son inmutables; todos los campos tienen validación de tipo y longitud. |
| **`FLAG_SECURE`** | Activo en `LoginActivity`, `RegistroActivity`, `PerfilActivity`, `CamaraGuiadaActivity`, `ResumenRutinaActivity`, `SesionesActivity`, `ChatActivity`, `EspecialistaActivity` y `DetallePacienteActivity`: bloquea capturas y grabaciones de pantalla. |
| **Componentes privados** | Todas las Activities tienen `android:exported="false"`, excepto `LoginActivity` (launcher). |
| **Respaldo desactivado** | `android:allowBackup="false"`: la base de datos local no se incluye en copias de seguridad. |
| **Permisos mínimos** | Cámara, ubicación (fina y aproximada), notificaciones, e internet y estado de red para Firebase; todos usados por la app. |
| **Validación de datos** | El RUT del especialista se valida con su dígito verificador (módulo 11, `ValidacionUtil`) antes de registrarlo. |
| **Privacidad de imágenes** | Los frames de la cámara se procesan en memoria y se descartan. La app no guarda ni comparte fotos ni archivos. |
| **Sesión** | La conserva Firebase Authentication; al cerrar sesión se invalida y se elimina el usuario en memoria. |

### Limitaciones conocidas y mejoras previstas

- El rol (paciente o especialista) y los datos profesionales se declaran al registrarse: se valida el formato y el dígito verificador del RUT, pero no se contrastan con el registro oficial. En producción se verificarían con credenciales profesionales y *custom claims*.
- La base de datos SQLite local no está cifrada.
- Foto de perfil con `FileProvider` y Firebase Storage.

---

## 6. Datos: SQLite y Firebase

KinApp usa **dos almacenes con funciones distintas**:

| Almacén | Rol | Por qué |
|---|---|---|
| **SQLite** (local) | Historial de sesiones del paciente con CRUD completo | Funciona sin conexión, es inmediato y mantiene los datos de salud en el dispositivo. |
| **Firebase Authentication + Realtime Database** (nube) | Cuenta, perfil y rol, vínculo con el especialista, rutinas asignadas, sesiones sincronizadas | Permite que el especialista vea y asigne rutinas en tiempo real y que la sesión persista entre dispositivos. |

### SQLite: tabla `historial_rutinas` (`DatabaseHelper`, versión 5)

```mermaid
erDiagram
    HISTORIAL_RUTINAS {
        INTEGER _id PK "AUTOINCREMENT"
        TEXT correo "propietario de la sesión"
        TEXT fecha "yyyy-MM-dd"
        TEXT tipo "Sentadillas"
        INTEGER repeticiones
        INTEGER duracion_seg
        INTEGER valoracion "0 a 5"
    }
```

| Operación | Método (`SesionController`) | Pantalla |
|---|---|---|
| Crear | `guardarSesion` | Resumen: *Finalizar y guardar* |
| Leer | `listarSesiones` | Mis sesiones |
| Actualizar | `actualizarValoracion` | Mis sesiones: estrellas |
| Eliminar | `eliminarSesion` | Mis sesiones: papelera |

> La tabla `usuarios` de SQLite quedó sin uso al migrar la autenticación a Firebase; la migración a la versión 5 (`onUpgrade`) la elimina. La identidad y el perfil viven ahora en la nube.

### Realtime Database: modelo de datos

```mermaid
erDiagram
    USUARIOS ||--o| ESPECIALISTAS : "si es especialista"
    USUARIOS ||--o{ RUTINAS_ASIGNADAS : "recibe"
    USUARIOS ||--o{ SESIONES : "realiza"
    USUARIOS ||--o{ MENSAJES : "chat"
    ESPECIALISTAS ||--o{ MENSAJES : "chat"
    ESPECIALISTAS ||--o{ PACIENTES_DE_ESPECIALISTA : "supervisa"
    USUARIOS {
        string uid PK
        string nombre
        string correo
        string rol
        string fechaNac
        string telefono
        string ubicacion
        string especialistaId FK
        string rut "solo especialistas"
        string registroSis "solo especialistas"
        string institucion "solo especialistas"
    }
    ESPECIALISTAS {
        string uid PK
        string nombre
    }
    PACIENTES_DE_ESPECIALISTA {
        string especialistaId FK
        string pacienteId FK
        string nombre
    }
    RUTINAS_ASIGNADAS {
        string rutinaId PK
        string pacienteId FK
        string ejercicio
        int repeticiones
        string estado
    }
    SESIONES {
        string sesionId PK
        string pacienteId FK
        int repeticiones
        int duracionSeg
        int correcciones
    }
    MENSAJES {
        string mensajeId PK
        string pacienteId FK
        string especialistaId FK
        string autorId
        string texto
    }
```

```text
usuarios/{uid}                                   perfil y rol
especialistas/{uid}/nombre                       directorio de especialistas
pacientesDeEspecialista/{espUid}/{pacUid}/nombre pacientes vinculados
rutinasAsignadas/{pacUid}/{rutinaId}             rutinas (clave push().getKey())
sesiones/{pacUid}/{sesionId}                     sesiones sincronizadas (clave push().getKey())
chats/{pacUid}/{espUid}/mensajes/{mensajeId}     mensajes del chat (una sala por pareja)
```

---

## 7. Manual de usuario

### Autenticación

- **Inicio de sesión** (`LoginActivity`): si Firebase conserva una sesión, entra directo al panel; si no, se ingresan correo y contraseña.
- **Registro** (`RegistroActivity`): nombre, fecha de nacimiento (calendario nativo), correo, contraseña (mínimo 6 caracteres), rol (paciente o especialista) y ubicación opcional con el botón de GPS. Si el rol es especialista, además se piden RUT (validado), N.º de registro SIS e institución.

| Inicio de sesión | Registro (paciente) | Registro (especialista) |
|---|---|---|
| ![Inicio de sesión](app/src/main/assets/capturas/Login.jpg) | ![Registro (paciente)](app/src/main/assets/capturas/registro_paciente.jpg) | ![Registro (especialista)](app/src/main/assets/capturas/registro_especialista.jpg) |

### Rutina de sentadillas

1. En el **Panel** (`PanelActivity`) o en la pestaña **Rutinas** (`RutinasActivity`), iniciar la rutina. Si el especialista asignó una, se muestra su meta de repeticiones en tiempo real; en Rutinas también se ve el historial de rutinas pendientes y completadas.
2. **Calibración**: sostener el teléfono vertical hasta que se confirme.
3. **Cámara guiada**: tras la cuenta regresiva, hacer las sentadillas de lado a la cámara. La app cuenta y corrige por voz.
4. **Resumen** (`ResumenRutinaActivity`): revisar tiempo, repeticiones y precisión, y pulsar **Finalizar y guardar**. La sesión se guarda en SQLite y se sincroniza con Firebase.

| Panel | Rutinas | Rutina completada |
|---|---|---|
| ![Panel](app/src/main/assets/capturas/panel_paciente.jpg) | ![Rutinas](app/src/main/assets/capturas/mis_rutinas.jpg) | ![Rutina completada](app/src/main/assets/capturas/foto_exito.jpg) |

### Historial, progreso y perfil

- **Mis sesiones** (`SesionesActivity`): lista del historial local, valoración con estrellas y eliminación de sesiones.
- **Progreso** (`ProgresoActivity`): sesiones totales, racha de días consecutivos con al menos una sesión (vigente si entrenó hoy o ayer), adherencia mensual (días con rutina respecto a los días transcurridos del mes, con tope del 100 %), calendario del mes y barra de avance hacia la siguiente meta (próximo múltiplo de 50 repeticiones).
- **Perfil** (`PerfilActivity`): actualizar teléfono, cambiar contraseña, elegir o cambiar de especialista, activar o silenciar notificaciones y cerrar sesión.

| Mis sesiones | Progreso | Perfil | Política de privacidad |
|---|---|---|---|
| ![Mis sesiones](app/src/main/assets/capturas/sesiones_paciente.jpg) | ![Progreso](app/src/main/assets/capturas/progreso_paciente.jpg) | ![Perfil](app/src/main/assets/capturas/perfil_paciente.jpg) | ![Política de privacidad](app/src/main/assets/capturas/politica_privacidad.jpg) |

### Chat y panel del especialista

- **Paciente**: en el Panel, la opción **Mensajes** abre el chat con su especialista (`ChatActivity`). Si aún no eligió uno, la app lo invita a hacerlo desde el Perfil. Cada especialista tiene su propia conversación: al cambiar de especialista el chat parte vacío y, al volver al anterior, reaparece su historial.
- **Especialista** (`EspecialistaActivity`): lista en tiempo real de los pacientes que lo eligieron. Al abrir un paciente (`DetallePacienteActivity`) ve su adherencia y su rutina pendiente, puede asignarle una rutina de sentadillas con las repeticiones que decida y abrir el chat con él.

| Panel del especialista | Asignar rutina | Chat (vista del paciente) | Chat (vista del especialista) |
|---|---|---|---|
| ![Panel del especialista](app/src/main/assets/capturas/panel_especialista.jpg) | ![Asignar rutina](app/src/main/assets/capturas/asign_rutina.jpg) | ![Chat (vista del paciente)](app/src/main/assets/capturas/chat_vista_pacient.jpg) | ![Chat (vista del especialista)](app/src/main/assets/capturas/chat_vstesp.jpg) |

---

## 8. Documentación visual

| Diagrama | Archivo |
|---|---|
| Arquitectura MVC | `app/src/main/assets/Diagrama de Arquitectura/Diagrama de Arquitectura MVC.jpg` |
| Casos de uso (Paciente y Especialista) | `app/src/main/assets/Diagrama de caso de uso UML/UML general Paciente y Especialista.jpg` |
| Flujo de registro y geolocalización | `app/src/main/assets/Diagrama de Flujo_Actividad/Diagrama de Flujo Geolocalizacion registro.jpg` |
| Flujo de navegación y progreso | `app/src/main/assets/Diagrama de Flujo_Actividad/Diagrama de Flujo navegacion y progreso.jpg` |
| Flujo de rutinas | `app/src/main/assets/Diagrama de Flujo_Actividad/Diagrama de Flujo Rutinas.jpg` |
| Modelo entidad-relación inicial | `app/src/main/assets/MER/MER V0.jpg` |

> Los diagramas de registro y el MER inicial corresponden al diseño original con SQLite; el modelo de datos vigente (SQLite más Firebase) está en la [sección 6](#6-datos-sqlite-y-firebase).

### Arquitectura MVC
![Arquitectura MVC](app/src/main/assets/Diagrama%20de%20Arquitectura/Diagrama%20de%20Arquitectura%20MVC.jpg)

### Casos de uso
![Casos de uso](app/src/main/assets/Diagrama%20de%20caso%20de%20uso%20UML/UML%20general%20Paciente%20y%20Especialista.jpg)

### Flujo de registro y geolocalización
![Flujo de registro](app/src/main/assets/Diagrama%20de%20Flujo_Actividad/Diagrama%20de%20Flujo%20Geolocalizacion%20registro.jpg)

### Flujo de navegación y progreso
![Flujo de navegación](app/src/main/assets/Diagrama%20de%20Flujo_Actividad/Diagrama%20de%20Flujo%20navegacion%20y%20progreso.jpg)

### Flujo de rutinas
![Flujo de rutinas](app/src/main/assets/Diagrama%20de%20Flujo_Actividad/Diagrama%20de%20Flujo%20Rutinas.jpg)

La documentación JavaDoc (`@param`, `@return`, `@throws`) está integrada en el código fuente de las clases de modelo, controlador y vista.

---

## 9. Especificaciones técnicas

| Componente | Detalle |
|---|---|
| Lenguaje | Java 11 |
| IDE / build | Android Studio, Gradle (Kotlin DSL) |
| SDK | `minSdk` 29 · `targetSdk` y `compileSdk` 37 |
| Persistencia local | SQLite nativo con clases contrato |
| Nube | Firebase BoM 35.1.0: Authentication y Realtime Database (plan gratuito), con persistencia en disco habilitada |
| Cámara | CameraX 1.3.0 (`core`, `camera2`, `lifecycle`, `view`) |
| Visión artificial | Google ML Kit Pose Detection 17.0.0 (modelo `accurate`) |
| Interfaz | Material 3 (paleta azul, modo claro y oscuro), ConstraintLayout, RecyclerView, `BottomNavigationView` |
| Control de versiones | Git y GitHub |

---

## 10. Instalación

1. Clonar el repositorio:
   ```bash
   git clone https://github.com/Yeremyyy/Aplicacion-de-Rehabilitaci-n-KINAPP.git
   ```
2. Abrir **Android Studio** y elegir **Open** sobre la carpeta del proyecto. El repositorio incluye `app/google-services.json` del proyecto Firebase de demostración.
3. Ejecutar **Sync Project with Gradle Files**.
4. Ejecutar la app en un emulador con **API 29 o superior** (con cámara virtual habilitada) o en un dispositivo físico con depuración USB y conexión a internet. Para probar la rutina completa se recomienda un dispositivo físico.
5. Las reglas de seguridad de Realtime Database están en `database.rules.json`; se publican desde la pestaña *Reglas* de la consola de Firebase.

---

## 11. Control de versiones

El proyecto se desarrolló de forma incremental en GitHub, con más de 70 commits siguiendo convenciones semánticas (`feat`, `fix`, `docs`, `refactor`), que reflejan las etapas de configuración, interfaz, base de datos, seguridad, sensores, Firebase y documentación.
