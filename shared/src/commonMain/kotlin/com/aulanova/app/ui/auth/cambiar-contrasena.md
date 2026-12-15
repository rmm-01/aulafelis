# Cambiar Contraseña — Contexto del módulo

Permite al usuario autenticado cambiar su contraseña desde Settings.

## Endpoint

```
PUT /api/auth/perfil/contrasena
Body: { contrasenaActual, nuevaContrasena }
```

## Flujo de UI

- 3 campos: contraseña actual, nueva contraseña, confirmar nueva
- Toggle de visibilidad en cada campo
- Validación client-side: campos no vacíos + nueva == confirmación
- Al éxito: muestra card de confirmación y permite volver

## UiState

```kotlin
data class CambiarContrasenaUiState(
    val guardando: Boolean = false,
    val error: String? = null,
    val exito: Boolean = false,
)
```

## Archivos

- `CambiarContrasenaViewModel.kt` — llama `authRepository.cambiarContrasena()`
- `CambiarContrasenaScreen.kt` — UI Compose con formulario y mensaje de éxito
