# Mensajería y Foro — Contexto del módulo

## Endpoints (compartidos con Foro)

```
GET  /api/conversaciones/listar          → lista conversaciones con badge no leídos
GET  /api/conversaciones/{id}            → detalle + mensajes
GET  /api/conversaciones/destinatarios   → destinatarios disponibles según rol
POST /api/conversaciones/crear           → nueva conversación
     body: { asunto, destinatariosDni[], mensajeInicial, horarioId? }
POST /api/conversaciones/mensaje         → enviar mensaje
     body: { conversacionId, contenido }
PUT  /api/conversaciones/{id}/leido      → marcar conversación como leída
```

## Mensajería — flujo de UI

- Lista conversaciones con badge no leídos + avatar con inicial
- Tap → chat view (mismo screen, sin navegación separada)
- Auto-scroll al último mensaje
- Botón "+" → `NuevaConversacionDialog`: checkboxes destinatarios, asunto, mensaje inicial
- Al abrir conversación: llama `marcarLeido` automáticamente, actualiza badge localmente
- Destinatarios agrupados: profesores / estudiantes / compañeros (backend filtra por rol)

## Foro — flujo de UI

- Lista horarios del usuario → selecciona curso → lista hilos → chat
- Crear hilo (Profesor + Admin): FAB → diálogo → `POST /api/conversaciones/crear` con `horarioId`
- Estudiante: solo responde en hilos existentes (sin FAB)
- `destinatariosDni = emptyList()` al crear — backend distribuye a participantes del salón via horarioId
- Chat idéntico al de Mensajería

## Real-time — SignalR (implementado en `commonMain`)

```
/chathub  → SignalR hub para mensajería y foro
```

**El protocolo se habla a mano sobre Ktor, sin librería de cliente.** `ClienteSignalR.kt`
reemplazó a `ChatHubManager` (que usaba `com.microsoft.signalr`, Java puro sin equivalente en
Kotlin/Native): con eso `CanalChat` bajó del todo a `commonMain` y ya no hace falta escribir nada
específico de iOS para tener mensajería en vivo.

Auth: mismo `Authorization: Bearer <token>` que el resto de la app (el `HttpClient` compartido lo
agrega vía `defaultRequest`) — no query param.
Transporte: WebSocket si el `negotiate` lo ofrece; si no (Azure App Service trae los WebSockets
desactivados por defecto), cae a long polling. No hay SSE.

**Archivos clave (todos en `:shared`):**
- `core/mensajeria/CanalChat.kt` — la interfaz que ve el ViewModel
- `core/mensajeria/ClienteSignalR.kt` — implementación única, válida para Android e iOS. Habla el
  protocolo JSON v1 de SignalR (`ProtocoloSignalR.kt`) directamente sobre `HttpClient.webSocket` o
  sobre tres verbos REST (`POST`/`GET`/`DELETE`) para el fallback de long polling

**Eventos recibidos:**
- `NuevoMensaje` → agrega mensaje a conversación activa (deduplicación por ID)
- `UserTyping` → muestra indicador "X está escribiendo..." (auto-clear 3s)

**Conexión:**
- Reconexión automática con backoff (0s, 2s, 5s, 10s, 30s, 60s — máx 10 reintentos)
- Estados expuestos: `conectado`, `reconectando`, `recienReconectado`
- UI muestra banner de estado de conexión
- Al reconectar exitosamente, recarga la conversación activa

**Trampa del long polling — `expectSuccess = false` es global.** El `HttpClient` de la app no
lanza excepción ante 4xx/5xx a propósito (`AulaFelisHttpClient.kt`), porque en el resto de la app el
código HTTP es parte del contrato de negocio. `sesionLongPolling` hereda esa config sin darse
cuenta: si no revisa `respuesta.status` a mano, un `connectionId` vencido (404 con cuerpo vacío) se
confunde con "poll normal sin mensajes" y el bucle gira sin espera — se midió en vivo a más de 800
requests/min contra Azure antes del fix. La lección: cuando el framework decide no lanzar por
diseño, quien lee esa respuesta tiene que asumir la validación que el framework dejó de hacer.
