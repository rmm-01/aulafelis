# Auth — Contexto del módulo

## Endpoint móvil (distinto al web)

```
POST /api/auth/mobile/login
```

**Request:**
```json
{ "dni": "12345678", "contrasena": "...", "rol": "Profesor" }
```

**Response:** Bearer token (3h) en el body, NO en cookies.

```json
{
  "token": "eyJ...",
  "expira": "2024-01-15T11:00:00Z",
  "usuario": { "id": 123, "nombreCompleto": "Juan Pérez", "rol": "Profesor", "sedeId": 1 }
}
```

> **No hay `refreshToken` en móvil.** `AuthController.MobileLogin` lo dice explícitamente:
> *"No cookies, no CSRF, no refresh tokens — mobile stores the JWT directly"*, y `LoginResponseDto`
> ni siquiera declara el campo. El JWT vive 3h (`CookieConfig.MobileAccessTokenExpiry`) y **no se
> puede renovar**: al vencer, la única salida es volver a iniciar sesión.

## Otros endpoints

```
POST /api/auth/refresh              → renovar token — solo web: lee cookie HttpOnly + deviceId,
                                      NO el body. Inalcanzable desde la app (ver nota arriba).
POST /api/auth/logout               → revocar token en servidor
GET  /api/auth/perfil               → perfil del usuario actual
PUT  /api/auth/perfil/contrasena    → cambiar contraseña
POST /api/auth/recuperar/solicitar-otp → envía OTP al email
POST /api/auth/recuperar/verificar-otp → verifica OTP, retorna resetToken JWT
POST /api/auth/recuperar/resetear      → nueva contraseña con resetToken
```

## Claims en el JWT

```
NameIdentifier → DNI del usuario
Role           → nombre del rol (ej: "Profesor")
EntityId       → PK en su tabla correspondiente
SedeId         → sede/campus asignada
Name           → nombre completo
```

## Reglas de sesión

- Refresh token: 7 días normal, 30 días con "recordarme" — **solo web** (cookie HttpOnly + deviceId)
- Device binding: cada dispositivo tiene su propia sesión
- **INV-AUTH08**: Logout siempre revoca en servidor — no solo borrar token local

## Fin de sesión — flujo implementado

El JWT móvil caduca a las 3h sin posibilidad de renovación, así que la expiración es un evento
**normal y frecuente**, no un caso de error. Se detecta por dos caminos independientes:

```
(a) Proactivo — TokenStorage guarda `token_expira_local` al guardar el token
    (now + (exp - iat) del JWT, vía JwtUtils)
    → isLoggedIn() = hay token && !tokenExpirado()  → arranque en frío va directo a Login
    → watchdog en ui/App.kt (repeatOnLifecycle RESUMED) → onSessionExpired(EXPIRADA)

(b) Reactivo — 401 del backend → plugin Ktor SesionExpirada
    → ruta pública (login / recuperar / refresh): se propaga, NO cierra sesión
    → errorCode de identidad (AUTH_*_NOT_IDENTIFIED): se propaga, NO cierra sesión
    → sin refreshToken (siempre, en móvil): onSessionExpired(EXPIRADA | NO_AUTORIZADA)
    → con refreshToken (hoy inalcanzable): POST /api/auth/refresh y reintento

SessionManager → SharedFlow(replay = 1) → ui/App.kt limpia token y navega a Login
              → deja un aviso que LoginViewModel consume una sola vez y muestra en pantalla
```

La expiración se mide contra el **reloj local desde que se guardó el token**, no contra el `exp`
absoluto: un dispositivo con la hora desajustada rompería sesiones válidas. El servidor sigue
siendo la autoridad; esto solo sirve para fallar de forma ordenada.

**Archivos clave** (en `:shared` salvo donde se indique):
- `core/session/JwtUtils.kt` — decodifica el payload del JWT (sin validar firma) para leer `exp`/`iat`
- `core/session/TokenStorage.kt` — `tokenExpirado()`, `msRestantesSesion()`
- `core/session/SessionManager.kt` — evento + `MotivoCierreSesion` + aviso para el login
- `data/network/ktor/SesionExpirada.kt` — el plugin y su `ManejoSesion`. Era `TokenAuthenticator`,
  un `okhttp3.Authenticator` en `:app`, y con él la cadena de red dejó de tener nada de Android:
  iOS hereda el mismo cierre ordenado sin escribir una línea.
- `core/di/koin/ModulosKoin.kt` (Android) y `core/di/ModulosIos.kt` — cada plataforma construye su
  `ManejoSesion(tokenStorage, sessionManager)` y se lo pasa a `crearAulaFelisHttpClient`
- `ui/App.kt` — observa `sessionExpired` y corre el watchdog de expiración (era `MainActivity`)
- `ui/auth/LoginViewModel.kt` — consume el aviso; `onSesionIniciada()` rearma la detección

Detalles que no son obvios:
- `replay = 1` en el SharedFlow: sin él, un 401 que llega con la Activity recreándose se pierde.
- Dedup con un `MutableStateFlow<Boolean>` + `getAndUpdate`, no con `AtomicBoolean`: una ráfaga de
  401 (varias pantallas cargando) cierra sesión una vez. `java.util.concurrent.atomic` no existe
  en Kotlin/Native, y `getAndUpdate` da el mismo compare-and-set sin salir de `commonMain`.
- Exclusión de rutas públicas: sin ella, un login con contraseña mala mostraría "sesión expirada".
- `X-Retry-After-Refresh` previene loops infinitos de retry.
- **No todo 401 es la sesión.** El backend usa 401 también para "no pude resolver qué entidad eres
  para *este* recurso" (`BaseApiController.Require*Id()`), que semánticamente es un 403 y solo
  afecta a esa pantalla. Caso real: un Director recibe 401 `AUTH_USER_NOT_IDENTIFIED` en
  `GET /api/conversaciones/listar` mientras el mismo token da 200 en `capabilities`, `perfil` y
  `conversaciones/destinatarios` — tratarlo como sesión caída expulsaba al usuario al login recién
  logueado. El plugin lee el `errorCode` sobre `HttpClientCall.save()` (el `peekBody` de Ktor: sin
  él, el cuerpo llegaría vacío a quien hizo la llamada) y propaga esos códigos sin cerrar sesión.
  Un 401 **sin cuerpo** —el que emite el middleware JWT— sí cierra sesión.

## Capabilities — carga post-login

```
GET /api/auth/capabilities
```

Retorna `ApiResponse<List<CapabilityAuthDto>>` (`{codigo, ruta}`) con las capabilities efectivas del usuario.
El backend calcula: `Effective = (RolCapabilities ∪ UserGrants) - UserDenies`.

> **Cambio de contrato (2026-07-01)**: antes era `List<String>` plano. `AuthApi.kt` ya está actualizado —
> `PermisosRepositoryImpl`/`AuthRepositoryImpl` mapean `.codigo` al borde de red, así que el resto del
> pipeline (`PermisosStorage`, `tieneCapability`, filtrado de menú) sigue trabajando con `List<String>`.
> El campo `ruta` no se usa todavía en Kotlin (sí en el web, para navegación dirigida por ruta).

- **INV-PERM01**: Si usuario tiene overrides (grants/denies), se aplican sobre las capabilities del rol
- **INV-PERM02**: Verificación exacta por código, case-insensitive
- Cachear localmente (1h TTL en PermisosStorage). Backend siempre valida — app solo oculta UI.

### Sin fail-open

`tieneCapability()` devuelve `false` cuando no hay capabilities cacheadas. **No** hay fallback
"si no sé, muestro todo": eso convertía un fallo de red en un menú completo cuyas pantallas
responden 403 una por una — el síntoma de "vistas que arrojan errores de permisos".

Para poder distinguir los dos casos que producen una lista vacía, `PermisosStorage` expone
`hayCache()` (mira el timestamp, que solo escribe `saveCapabilities`):

| Situación | `hayCache()` | Menú en Home |
|---|---|---|
| Backend respondió, rol sin capabilities | `true` | vacío, sin error |
| Carga falló (red / 401 / 500) | `false` | vacío + aviso con **Reintentar** |

`HomeViewModel.reintentarMenu()` fuerza la recarga. La caché se limpia en los **tres** caminos de
cierre de sesión: logout manual (`HomeViewModel.logout()`), Settings, y expiración
(el `limpiarCachesDeSesion` de `ui/App.kt`) — si no, el siguiente usuario hereda permisos ajenos.

### Fuente de verdad de las capabilities (backend)

Los códigos válidos **no** salen del `enum Capability` de C#: ese enum es lo que exigen los
`[RequireCapability]`, y no coincide con la tabla. Lo que el backend devuelve y compara sale de
la tabla `Capability` en BD, que se llena en dos lugares:

- `Data/Configurations/CapabilityConfiguration.cs` (seed EF)
- `Migrations/Manual/*.sql` — 8 scripts; `20260611_W0_TruncateReseedFoundation.sql` **borra todo**
  y re-siembra, así que el estado real es W0 + los scripts posteriores

Al verificar un código de `MenuItem.kt` hay que mirar los `.sql`, no el enum.

## Recuperar contraseña — flujo implementado

3 pasos lineales, sin autenticación. Accesible desde link "¿Olvidaste tu contraseña?" en LoginScreen.

```
Paso 1: Solicitar OTP
  POST /api/auth/recuperar/solicitar-otp
  Body: { dni, rol }
  Resp: { success, mensaje, emailEnmascarado }
  → Backend envía código de 6 dígitos al email (expira en 10 min)
  → No revela si el usuario existe (anti-enumeración)

Paso 2: Verificar OTP
  POST /api/auth/recuperar/verificar-otp
  Body: { dni, rol, otp }
  Resp: { success, mensaje, resetToken }
  → Máximo 5 intentos por OTP
  → resetToken es JWT con 5 min de expiración y purpose="password-reset"

Paso 3: Resetear contraseña
  POST /api/auth/recuperar/resetear
  Body: { resetToken, nuevaContrasena }
  Resp: { success, mensaje }
  → Validación: `PoliticaContrasena` (6-100 caracteres, se guarda en MAYÚSCULAS)
  → App valida confirmación de contraseña client-side
```

**Archivos clave:**
- `data/network/api/PasswordRecoveryApi.kt` — interfaz de la API (3 endpoints), implementada por
  `data/network/ktor/api/PasswordRecoveryApiKtor.kt`
- `data/network/dto/auth/PasswordRecoveryDtos.kt` — 6 DTOs (request/response)
- `ui/auth/RecuperarContrasenaViewModel.kt` — ViewModel con enum `RecuperarPaso`
- `ui/auth/RecuperarContrasenaScreen.kt` — UI Compose (4 sub-composables por paso)

### Las respuestas vienen envueltas

Desde 2026-06-22 (`AulaFelis.API` `1e09b42f`) los seis endpoints de `api/auth/recuperar/*` responden
`ApiResponse<T>`, y `tiene-backup` es `ApiResponse<bool>`. Hasta 2026-11-12 la app los leía como
DTO plano: `ignoreUnknownKeys` hacía que el JSON parseara sin error, pero `resetToken` quedaba
`null` y el flujo se cortaba en el paso 2. Sin fallo visible en los tests, porque los mocks devolvían
la misma forma plana que la interfaz.

`verificar-otp` y `backup-code` responden **200 con `success = false`** cuando el código no sirve;
el VM mira `data.success`, no solo el HTTP.

### Código de respaldo (sin acceso al correo)

En el paso 1, "No tengo acceso a mi correo: usar código de respaldo" pide uno de los códigos que el
usuario generó en Sesiones. `POST /api/auth/recuperar/backup-code` `{ dni, rol, code }` devuelve el
mismo `resetToken` que `verificar-otp`, así que se salta directo al paso 3. Cada código sirve una vez.

