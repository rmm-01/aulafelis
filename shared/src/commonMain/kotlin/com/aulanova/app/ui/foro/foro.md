# Foro — Contexto del módulo

Hilos de discusión por curso/horario. Reutiliza los endpoints de Mensajería con `horarioId`.

## Endpoints (compartidos con Mensajería)

```
GET  /api/conversaciones/listar?horarioId={id}  → hilos del curso
GET  /api/conversaciones/{id}                    → detalle + mensajes
POST /api/conversaciones/crear                   → nuevo hilo (Profesor/Admin)
     body: { asunto, destinatariosDni: [], mensajeInicial, horarioId }
POST /api/conversaciones/mensaje                 → responder en hilo
     body: { conversacionId, contenido }
```

## Flujo de UI — 3 niveles

1. **Lista horarios**: cursos del usuario filtrados por rol
   - Estudiante: `GET /api/horario/mis-horarios`
   - Profesor/Admin: `GET /api/horario` (todos los horarios)
2. **Lista hilos**: conversaciones filtradas por `horarioId`
3. **Chat**: mensajes del hilo, idéntico a Mensajería

## Permisos por rol

- **Profesor/Admin**: pueden crear hilos (FAB + diálogo con asunto y mensaje)
- **Estudiante**: solo responde en hilos existentes (sin FAB)
- `destinatariosDni = emptyList()` al crear — backend distribuye via membresía del salón

## Real-time

SignalR via `ClienteSignalR` — mismo hub que Mensajería (`/chathub`), protocolo hablado a mano sobre el WebSocket de Ktor desde `commonMain`.
Typing indicators y mensajes en tiempo real.

## Archivos

- `ForoViewModel.kt` — carga horarios, hilos, mensajes; gestiona envío
- `ForoScreen.kt` — UI Compose con navegación jerárquica (3 niveles)
