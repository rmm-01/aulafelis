# Cursos — Contexto del módulo

## Endpoints

```
GET    /api/sistema/cursos/listar                → lista (?search=&estado=&nivel=&pageSize=)
GET    /api/sistema/cursos/{id}                  → detalle
GET    /api/sistema/cursos/estadisticas          → total/activos/inactivos
POST   /api/sistema/cursos/crear                 → crear (body: nombre, gradosIds[])
PUT    /api/sistema/cursos/{id}/actualizar        → actualizar (body: nombre, estado, gradosIds[], rowVersion)
DELETE /api/sistema/cursos/{id}/eliminar          → eliminar
GET    /api/cursos/{id}/contenido                → contenido del curso (sin /sistema/)
```

**CRÍTICO**: sufijos obligatorios (`/listar`, `/crear`, `/{id}/actualizar`, `/{id}/eliminar`).

`PUT` requiere `rowVersion` — viene en la respuesta de `listar`/`getDetalle`.

## DTO real del backend

```kotlin
data class CursoListaDto(
    id, nombre, estado, usuarioReg, fechaReg, usuarioMod, fechaMod,
    grados: List<GradoSimpleDto>,  // { id, nombre }
    rowVersion: String?
)
// NO tiene: descripcion, nivel
```

## UI implementada

- Stats: Total / Activos / Inactivos
- Búsqueda por nombre + filtro estado
- Tabla: ID | Nombre | Grados (chip abre detalle) | Estado | Acciones
- Toggle activo/inactivo, eliminar con confirmación, crear/editar (dialog)
