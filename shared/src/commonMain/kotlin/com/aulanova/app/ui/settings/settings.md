# Settings — Contexto del módulo

Pantalla de configuración accesible desde el ícono de engranaje en Home.

## Funcionalidades

- **Perfil del usuario**: card con nombre, rol y sede
- **Modo oscuro/claro**: toggle que persiste en `ThemePreference` (DataStore)
- **Cambiar contraseña**: navega a `CambiarContrasenaScreen`
- **Logout**: botón con diálogo de confirmación, revoca token en servidor (INV-AUTH08)

## Archivos

- `SettingsViewModel.kt` — expone `isDarkMode`, `userInfo`, `toggleDarkMode()`, `logout()`
- `SettingsScreen.kt` — UI Compose con card de perfil, switches y botones
- `ui/theme/ThemePreference.kt` — persistencia del tema via DataStore
