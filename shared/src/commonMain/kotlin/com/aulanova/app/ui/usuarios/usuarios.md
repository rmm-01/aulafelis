# Usuarios — Contexto del módulo

CRUD de usuarios del sistema. Solo accesible para Director y roles administrativos.

## Endpoints

```
GET   /api/sistema/usuarios/listar                → lista con filtros opcionales (pageSize=500)
GET   /api/sistema/usuarios/{rol}/{id}            → detalle (Strategy pattern por rol)
PATCH /api/sistema/usuarios/{rol}/{id}/estado     → toggle estado activo/inactivo
GET   /api/sistema/usuarios/estadisticas          → stats por rol (opcional, fallback computado)
```

## Flujo de UI

- Lista con filtros client-side reactivos:
  - `busqueda` (debounced 300ms) — busca por nombre, DNI, email o ID
  - `rolFiltro` — filtro por rol (null = todos)
  - `estadoFiltro` — filtro por estado activo/inactivo (null = todos)
- Card de estadísticas con conteo por rol (usa endpoint o computa desde lista)
- Tap usuario → diálogo de detalle con info completa
- Toggle de estado con deduplicación via `toggleando: Set<Int>`

## UiState

```kotlin
data class UsuariosUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val todos: List<UsuarioListItemDto> = emptyList(),
    val stats: UsuariosStatsDto? = null,
    val toggleando: Set<Int> = emptySet(),
    val detalleUsuario: UsuarioDetalleDto? = null,
    val cargandoDetalle: Boolean = false,
)
```

## Archivos

- `UsuariosViewModel.kt` — lista, filtros, detalle, toggle estado
- `UsuariosScreen.kt` — UI Compose con filtros, stats card, lista y diálogo detalle
