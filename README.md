# AulaNova

App **Android** de **gestión académica** para instituciones educativas, escrita con **Kotlin Multiplatform + Compose Multiplatform**. El foco del proyecto es Android; el módulo `:shared` concentra la lógica multiplataforma para mantener el código desacoplado de la plataforma.

Proyecto de portafolio con marca genérica, arquitectura propia y sin datos ni servicios de una institución real.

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

## Estructura

| Módulo | Contenido |
|---|---|
| `:shared` | Dominio, DTOs, API, sesión, Room, ViewModels, pantallas Compose, tema, navegación y `App.kt` |
| `:app` | `MainActivity`, `AulaNovaApp`, Koin Android, servicios de plataforma, widget y recursos Android |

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
./gradlew assembleDebug -PAULANOVA_API_URL=http://10.0.2.2:5090/
```

En un dispositivo físico usa la IP de tu máquina o una URL HTTPS de tu backend (`-PAULANOVA_API_URL=https://tu-api.example/`). El backend no forma parte de este repositorio de portafolio; las pruebas unitarias usan mocks y no requieren servidor.

## Notas de portafolio

- No hay credenciales, claves de firma, `google-services.json` ni historial de un entorno real.
- Se retiró el push remoto de terceros; `LocalTopicManager` implementa la interfaz de suscripciones en memoria y las constantes de deep links quedan listas para conectar un proveedor propio.
- La URL base es configurable por Gradle y no está atada a ningún dominio de terceros.
- El ícono y el tema visual son genéricos de AulaNova.

## Licencia

MIT.
