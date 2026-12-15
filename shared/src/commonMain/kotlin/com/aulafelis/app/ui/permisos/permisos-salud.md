# Permisos Salud — Contexto del módulo

## Endpoints

```
GET    /api/permisos-salud/salones                  → salones (solo administrativos)
GET    /api/permisos-salud/estudiantes?salonId=     → estudiantes del salón
GET    /api/permisos-salud/sintomas                 → catálogo de síntomas
GET    /api/permisos-salud/resumen?salonId=         → salidas + justificaciones del día
POST   /api/permisos-salud/salida                   → crear permiso de salida (JSON)
DELETE /api/permisos-salud/salida/{id}
POST   /api/permisos-salud/justificacion            → crear justificación (multipart/form-data)
DELETE /api/permisos-salud/justificacion/{id}
```

## Flujo

- **Admin**: selector de salón → tabs Salidas / Justificaciones
- **Profesor**: auto-detecta su `salonId` desde `GET /api/horario`
- Tab Salidas: lista del día + FAB crear (dropdown estudiante, checkboxes síntomas, detalle, observación)
- Tab Justificaciones: lista + FAB crear (dropdown estudiante, fechas CSV, observación, file picker)

## Multipart justificación

Campos individuales + fechas como `fechas[0]`, `fechas[1]`... + archivo como `MultipartBody.Part` con key `documento`.

```kotlin
// Ejemplo de construcción
val body = MultipartBody.Builder()
    .setType(MultipartBody.FORM)
    .addFormDataPart("estudianteId", id.toString())
    .addFormDataPart("observacion", obs)
    .addFormDataPart("fechas[0]", fecha1)
    .addFormDataPart("fechas[1]", fecha2)
    .addFormDataPart("documento", fileName, fileBody)
    .build()
```
