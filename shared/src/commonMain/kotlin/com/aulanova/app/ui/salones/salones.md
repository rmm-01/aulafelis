# Salones — Contexto del módulo

## Endpoints

```
GET    /api/sistema/salones/listar               → lista
GET    /api/sistema/salones/{id}                 → detalle
POST   /api/sistema/salones/crear                → crear
PUT    /api/sistema/salones/{id}/actualizar      → actualizar
DELETE /api/sistema/salones/{id}/eliminar        → eliminar
GET    /api/grados                               → grados con secciones (para dropdowns)
```

## DTO

```kotlin
data class SalonListDto(
    salonId, gradoId, grado, gradoOrden, seccionId, seccion,
    sedeId, sede, nombreSalon, anio, estado,
    totalProfesores, totalEstudiantes, tutorNombre?
)
```

## Request crear/actualizar

```json
{ "gradoId": 1, "seccionId": 2, "sedeId": 3, "anio": 2026 }
```

Sin `rowVersion` — salones no lo requieren.

`sedeId` tomado automáticamente del token JWT — el usuario no lo selecciona.

## Control de acceso

- Director/AA/Coordinador/Promotor → CRUD completo (FAB + editar + eliminar)
- Profesor/Estudiante → solo lectura (sin FAB ni botones de edición)
