# AulaFelis

App **Android** de **gestión académica** para instituciones educativas, escrita con **Kotlin Multiplatform + Compose Multiplatform**. El foco del proyecto es Android; el módulo `:shared` concentra la lógica multiplataforma para mantener el código desacoplado de la plataforma.

Proyecto de portafolio con marca genérica, arquitectura propia y sin datos ni servicios de una institución real.

[![CI](https://github.com/rmm-01/aulafelis/actions/workflows/ci.yml/badge.svg)](https://github.com/rmm-01/aulafelis/actions/workflows/ci.yml)

## Probar ahora

- **APK demo (Android 8+)**: [descargar la última release](https://github.com/rmm-01/aulafelis/releases/latest). Corre 100 % local con datos ficticios, sin backend ni API keys.
- **Credenciales demo**: elige cualquier rol y escribe un DNI y una contraseña no vacíos. Ejemplos: `70000001 / demo1234` (Estudiante), `70000002 / demo1234` (Profesor), `70000003 / demo1234` (Director).
- **Desde código**: `./gradlew assembleDebug -PAULAFELIS_DEMO=true` (requisitos y detalles más abajo).

## Vista rápida

![Navegación de AulaFelis](docs/demo.gif)

_GIF capturado desde el emulador Android con el modo demo (`-PAULAFELIS_DEMO=true`)._

### Capturas

| Onboarding | Inicio de sesión | Inicio · Estudiante |
|---|---|---|
| <img src="docs/screenshots/00-onboarding.png" width="240" alt="Onboarding"> | <img src="docs/screenshots/01-login.png" width="240" alt="Login"> | <img src="docs/screenshots/02-home-estudiante.png" width="240" alt="Inicio del estudiante"> |
| **Inicio · Profesor** | **Inicio · Director** | **Asistencia** |
| <img src="docs/screenshots/09-home-profesor.png" width="240" alt="Inicio del profesor"> | <img src="docs/screenshots/10-home-director.png" width="240" alt="Inicio del director"> | <img src="docs/screenshots/03-asistencia.png" width="240" alt="Asistencia"> |
| **Calificaciones** | **Horario** | **Contenido del curso** |
| <img src="docs/screenshots/04-calificaciones.png" width="240" alt="Calificaciones"> | <img src="docs/screenshots/05-horario.png" width="240" alt="Horario"> | <img src="docs/screenshots/06-contenido.png" width="240" alt="Contenido del curso"> |
| **Mensajería** | **Conversación** | |
| <img src="docs/screenshots/07-mensajeria.png" width="240" alt="Mensajería"> | <img src="docs/screenshots/08-chat.png" width="240" alt="Conversación"> | |

Todas las capturas usan datos ficticios generados por el modo demo; no hay información de una institución real.

## Descargar demo (Android)

[Última release](https://github.com/rmm-01/aulafelis/releases/latest)

- **`AulaFelis-1.1.0-demo.apk`**: APK de demostración para Android 8+ (minSdk 26), compilado con `-PAULAFELIS_DEMO=true`. No requiere backend, API keys ni conexión externa.
- Es un APK firmado con clave de depuración; Android puede pedir permitir la instalación de aplicaciones desconocidas. Todos los datos son ficticios.

## Funcionalidades

- Autenticación con JWT, refresh, sesiones activas y recuperación de contraseña.
- Home con menú dinámico según rol y permisos.
- Roles: administrador, dirección, profesorado, alumnado, familias y asistencia administrativa.
- Asistencia: calendario del alumnado, vista de dirección, registro por curso/horario y cierre mensual.
- Calificaciones: notas, boletín PDF, simulador de promedio ponderado y configuración de escala.
- Horarios, agenda/eventos, videoconferencias por enlace externo y contenido de curso (semanas, tareas, archivos y entregas).
- Mensajería y foro con tiempo real mediante protocolo SignalR sobre WebSockets de Ktor.
- Administración: usuarios, cursos, salones, periodos académicos, permisos y aprobación de estudiantes.
- Perfil, cambio de contraseña, modo oscuro/claro, onboarding y modo “ver como” (solo para roles autorizados).
- Widget de inicio con el resumen del día, caché offline con Room y soporte multiformato.

## Stack

| Capa | Tecnología |
|---|---|
| UI | Compose Multiplatform + Material 3 |
| Estado | ViewModel + StateFlow |
| Red | Ktor Client + kotlinx.serialization |
| DI | Koin |
| Navegación | Navigation Compose multiplataforma |
| Offline | Room KMP + DataStore |
| Tiempo real | SignalR sobre WebSocket de Ktor (fallback long polling) |
| Push | Interfaz desacoplada; implementación local en memoria para la demo |
| Fechas | kotlinx-datetime |
| Testing | JUnit4 + MockK + Turbine + Ktor MockEngine |

## Arquitectura

![Arquitectura de AulaFelis](docs/arquitectura.svg)

| Módulo | Contenido |
|---|---|
| `:shared` | Dominio, DTOs, API, sesión, Room, ViewModels, pantallas Compose, tema, navegación y `App.kt` |
| `:app` | `MainActivity`, `AulaFelisApp`, Koin Android, servicios de plataforma, widget y recursos Android |

La app consume una API REST y un hub SignalR mediante Ktor. La URL base entra por configuración de Gradle; la implementación concreta del backend no forma parte de este repositorio de portafolio.

## Cómo correrlo

Requisitos: Android Studio reciente, JDK 17, Android SDK 37 (compileSdk) y minSdk 26.

```bash
# Compilar la capa común (red de seguridad KMP)
./gradlew :shared:compileCommonMainKotlinMetadata

# Pruebas unitarias
./gradlew testDebugUnitTest

# APK debug
./gradlew assembleDebug
```

La app cliente espera una API compatible configurada por URL base. Por defecto apunta al host del emulador:

```bash
./gradlew assembleDebug -PAULAFELIS_API_URL=http://10.0.2.2:5090/
```

En un dispositivo físico usa la IP de tu máquina o una URL HTTPS de tu backend (`-PAULAFELIS_API_URL=https://tu-api.example/`). El backend no forma parte de este repositorio de portafolio; las pruebas unitarias usan mocks y no requieren servidor.

### Modo demo sin backend

Para probar la app completa y generar capturas sin levantar un servidor:

```bash
./gradlew assembleDebug -PAULAFELIS_DEMO=true
```

En ese build:

- `com.aulafelis.app.demo.DemoBackend` responde en memoria con datos ficticios a través de Ktor `MockEngine`; no hay llamadas de red reales.
- Cualquier DNI y contraseña no vacíos inician sesión. El rol seleccionado en el login define el perfil y el home: por ejemplo `70000001 / demo1234` como Estudiante, `70000002 / demo1234` como Profesor y `70000003 / demo1234` como Director.
- El canal de mensajería se sustituye por una implementación local sin WebSocket y el indicador de conexión asume conectividad.
- Sin `-PAULAFELIS_DEMO=true` el APK usa el cliente HTTP normal y la URL configurada; el backend simulado queda inactivo.

## Notas de portafolio

- No hay credenciales, claves de firma, `google-services.json` ni historial de un entorno real.
- Se retiró el push remoto de terceros; `LocalTopicManager` implementa la interfaz de suscripciones en memoria y las constantes de deep links quedan listas para conectar un proveedor propio.
- La URL base es configurable por Gradle y no está atada a ningún dominio de terceros.
- El ícono, la paleta azul y el tema visual son genéricos de AulaFelis.

## Licencia

MIT.
