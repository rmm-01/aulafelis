# Notificaciones — Contexto del módulo

## Endpoints

```
GET  /api/notificaciones           → lista de notificaciones del usuario
PUT  /api/notificaciones/{id}/leer → marcar notificación como leída
```

## Flujo de UI

- Lista ordenada por fecha descendente
- Badge con contador de no leídas en TopAppBar
- Tap individual marca como leída
- Acción "marcar todas como leídas" (itera `marcarLeida` por cada una)
- Pull-to-refresh para recargar
- Deduplicación via `marcandoLeida: Set<Int>` para evitar requests duplicados

## UiState

```kotlin
data class NotificacionesUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val notificaciones: List<NotificacionDto> = emptyList(),
    val marcandoLeida: Set<Int> = emptySet(),   // IDs en proceso
    val noLeidas: Int = 0,                       // contador computado
)
```

## Archivos

- `NotificacionesViewModel.kt` — carga lista, marca leídas
- `NotificacionesScreen.kt` — UI Compose con lista y badge
