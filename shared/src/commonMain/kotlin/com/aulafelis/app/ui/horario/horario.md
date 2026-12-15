# Horario — Contexto del módulo

## Endpoints

```
GET    /api/horario          → lista
POST   /api/horario          → crear
PUT    /api/horario/{id}     → actualizar
DELETE /api/horario/{id}     → eliminar
GET    /api/grados           → grados con secciones (para dropdown salones)
```

## TRAMPA: DayOfWeek

BD almacena `Sunday=7`. Android usa `Sunday=0`. Corregir al leer:

```kotlin
fun fixDayOfWeek(dbValue: Int): Int = if (dbValue == 7) 0 else dbValue
```

En **writes** (crear/actualizar): `diaSemana` 1=Lunes...6=Sábado — sin conversión, el backend usa este formato.

## CRUD

Solo Director/AA/Coordinador/Promotor pueden crear/editar/eliminar.

Request crear/actualizar:
```json
{ "id": 0, "diaSemana": 1, "horaInicio": "07:30", "horaFin": "08:15", "salonId": 5, "cursoId": 3, "rowVersion": "..." }
```

- Editar: busca `rowVersion` con `GET /api/horario/{id}` si no viene en la lista
- Horas en formato `HH:mm`, validado antes de enviar

## Videoconferencia Jitsi (todos los roles)

```
GET /api/videoconferencia/token?roomName=salon-{salonId}
→ retorna { jwt, appId }
```

Abre `https://8x8.vc/{appId}/{roomName}?jwt={jwt}` con `Intent.ACTION_VIEW`.

- Profesor/Admin → moderador (el backend lo determina por rol en el JWT)
- roomName fallback: `horario-{id}` si no hay salonId
- **NOTA**: endpoint es GET, no POST
