# Rúbricas

App móvil (Android, Kotlin + Jetpack Compose) para docentes e instructores: gestión de rúbricas, evaluación de alumnos desde el teléfono, calificaciones, documentos y soporte sin conexión.

**Asignatura:** DSY1105 – Desarrollo de Aplicaciones Móviles · Proyecto Final  
**Estudiantes:** Bruno Castro - Vicente Vásquez

**Servicios desplegados en Render:**
- **Calificaciones y Rúbricas:** https://calificaciones-service.onrender.com
- **Usuarios:** https://usuarios-service-pb3t.onrender.com

---

## Funcionalidades implementadas

### Autenticación y gestión de usuarios
- **Pantalla de bienvenida** (`BienvenidaActivity`) con acceso al inicio de sesión.
- **Login y Registro** (`LoginScreen`, `RegistroScreen`) con validación por campo, íconos y mensajes animados (`animateColorAsState`, `AnimatedVisibility`), correo único y protección de contraseñas.
- **Edición de perfil** (`EditarActivity`, `EditarScreen`): actualización de nombre y contraseña opcional.
- **Soporte técnico:** botón "Llamar a soporte" con solicitud de permiso `CALL_PHONE`.

### Rúbricas y evaluaciones
- **Gestión de rúbricas** (`RubricasScreen`, `RubricasViewModel`, `RubricaLogica`): creación, visualización y administración de rúbricas conectadas al backend.
- **Evaluación con rúbricas** (`EvaluarRubricaDialogo`, `EvaluarRubricaViewModel`): aplicación de rúbricas directamente a los alumnos para calcular y registrar su evaluación.

### Alumnos, calificaciones y pruebas
- **Gestión de alumnos y notas** (`CalificacionesScreen`, `CalificacionesViewModel`, `CalificacionLogica`): registro y edición de alumnos, ingreso de calificaciones (escala 1,0 a 7,0) con comentarios, sección de pruebas (`SeccionPruebas`, `PruebaLogica`), promedio con indicador visual y eliminación con confirmación.
- **Foto de perfil de alumnos** (`DialogoFotoAlumno`, `AvatarAlumno`, `FotoAlumnoViewModel`, `ProcesadorFoto`, `FotoLogica`): captura/selección, procesamiento y visualización de avatares para cada alumno.

### Documentos y utilidades
- **Gestión de documentos** (`DocumentosScreen`, `PantallaDocumentos`, `DocumentosViewModel`): carga mediante el selector de archivos del sistema, apertura con aplicaciones externas y eliminación con confirmación, persistidos localmente en Room.
- **Consulta de feriados** (`TarjetaFeriados`, `FeriadosViewModel`, `FeriadoRepository`, `FeriadoLogica`): consumo de API externa de feriados para mostrar fechas relevantes en la pantalla de inicio.

### Modo sin conexión (Offline) y sincronización
- **Trabajo offline** (`ServicioOffline`, `ModoSinConexion`, `OfflineRoom`, `AlmacenLocal`): almacenamiento local de datos y cola de operaciones pendientes (`OperacionPendiente`) para seguir operando sin internet (incluyendo inicio de sesión offline).
- **Indicador de sincronización** (`BannerSincronizacion`, `SincronizacionViewModel`): banner en interfaz que informa el estado de conexión y sincroniza automáticamente los cambios pendientes al recuperar la red.

---

## Conexión con microservicios y red

La capa de red (`network/`) utiliza **Retrofit** (`RetrofitClient.kt`) y un manejador centralizado de llamadas (`LlamadaApi.kt`) para comunicarse con:
- **Usuarios (`UsuarioApi`)**: login, registro y edición de perfil.
- **Calificaciones (`CalificacionApi`)**: alumnos, pruebas y notas.
- **Rúbricas (`RubricaApi`)**: creación, consulta y evaluación de rúbricas.
- **Feriados (`FeriadoApi`)**: consulta de días feriados.

La configuración de endpoints se encuentra en `network/ApiConfig.kt`:
- **Producción:** servicios desplegados en Render.
- **Desarrollo local:** IP del PC en red WiFi (teléfono físico) o `10.0.2.2` (emulador).

---

## Usuarios ficticios de prueba

| Correo | Contraseña |
|---|---|
| docente.demo@gmail.com | docente123 |
| instructor.demo@gmail.com | instructor123 |

---

## Arquitectura (MVVM + Repositorios)

La aplicación separa responsabilidades en capas independientes para mantener la interfaz libre de lógica de negocio y facilitar las pruebas unitarias:

- **Vista (`ui/`)**: pantallas y componentes en Jetpack Compose; solo renderizan el estado y notifican eventos.
- **ViewModel (`viewmodel/`)**: gestiona el estado de cada pantalla, sobrevive a cambios de configuración y coordina los repositorios y la lógica.
- **Lógica (`logic/`)**: validaciones y reglas de negocio puras en Kotlin (sin dependencias de Compose ni Android).
- **Datos y Red (`data/` y `network/`)**: repositorios que combinan llamadas Retrofit, almacenamiento local con Room (`AppDatabase`, `BaseDatos`), caché offline y sincronización.

```text
app/src/main/java/com/example/appprueba/
├── App.kt                        Inicialización global de la aplicación
├── BienvenidaActivity.kt         Pantalla inicial de bienvenida
├── MainActivity.kt               Activity de login
├── RegistroActivity.kt           Activity de registro
├── EditarActivity.kt             Activity de edición de usuario
├── InicioActivity.kt             Activity principal (navegación y ViewModels)
├── data/                         Repositorios, Room y soporte offline
│   ├── AppDatabase.kt / BaseDatos.kt
│   ├── Documento.kt / DocumentoDAO.kt
│   ├── UsuarioRepository.kt
│   ├── CalificacionRepository.kt
│   ├── RubricaRepository.kt
│   ├── FeriadoRepository.kt
│   ├── LlamadaApi.kt
│   ├── ProcesadorFoto.kt
│   └── AlmacenLocal.kt / OfflineRoom.kt / OperacionPendiente.kt / ServicioLocal.kt / ServicioOffline.kt
├── logic/                        Reglas de negocio y validaciones puras
│   ├── LoginLogica.kt
│   ├── CalificacionLogica.kt
│   ├── PruebaLogica.kt
│   ├── RubricaLogica.kt
│   ├── DocumentoLogica.kt
│   ├── FotoLogica.kt
│   └── FeriadoLogica.kt
├── network/                      Clientes Retrofit y manejo de conectividad
│   ├── ApiConfig.kt / RetrofitClient.kt
│   ├── UsuarioApi.kt / CalificacionApi.kt / RubricaApi.kt / FeriadoApi.kt
│   └── ModoSinConexion.kt
├── viewmodel/                    Estado y acciones por módulo
│   ├── LoginViewModel.kt / RegistroViewModel.kt / EditarViewModel.kt
│   ├── InicioViewModel.kt / SincronizacionViewModel.kt
│   ├── CalificacionesViewModel.kt / FotoAlumnoViewModel.kt
│   ├── RubricasViewModel.kt / EvaluarRubricaViewModel.kt
│   ├── DocumentosViewModel.kt / FeriadosViewModel.kt
└── ui/                           Interfaz Jetpack Compose
    ├── components/               AvatarAlumno, BannerSincronizacion, CampoFormulario, TarjetaFeriados, etc.
    ├── screens/                  Login, Registro, Editar, Inicio, Calificaciones, Rubricas, Documentos y diálogos
    └── theme/                    Colores, tema y tipografía
