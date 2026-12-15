# Asistencia — Contexto del módulo

## TRAMPA: Horas vienen como ISO DateTime completo

```
"horaEntrada": "2026-05-04T07:30:00"   ← NO es solo "07:30"
```

**NUNCA** usar `.take(5)` — daría `"2026-"`. Usar helper:

```kotlin
private fun formatearHora(isoDateTime: String?): String {
    if (isoDateTime.isNullOrBlank()) return "-"
    val tIdx = isoDateTime.indexOf('T')
    return if (tIdx >= 0 && tIdx + 6 <= isoDateTime.length)
        isoDateTime.substring(tIdx + 1, tIdx + 6)  // → "07:30"
    else "-"
}
```

Helper implementado en `DirectorAsistenciaScreen.kt`. Aplica en cualquier pantalla con entrada/salida.

## TRAMPA: DayOfWeek

BD usa `Sunday=7`. Android usa `Sunday=0`. Corregir al recibir:

```kotlin
fun fixDayOfWeek(dbValue: Int): Int = if (dbValue == 7) 0 else dbValue
```

## Colores de estado (toda la app)

```kotlin
"A" → Color(0xFF2F80ED)  // azul    — Asistió
"T" → Color(0xFFFF9800)  // naranja — Tardanza
"F" → Color(0xFFF44336)  // rojo    — Falta
"J" → Color(0xFF9C27B0)  // violeta — Justificado
"X" → Color(0xFF757575)  // gris    — Sin registro (antes del inicio)
"-" → Color(0xFF9E9E9E)  // gris    — Pendiente
```

---

## 1. Asistencia Diaria (biométrica / CrossChex)

- Registro automático via CrossChex. Hangfire job cada 5 min: 8:00-10:59 AM y 12:30-1:30 PM.
- **INV-C11**: Solo grados ≥ 5 (2do Primaria en adelante) tienen biométrico. Era ≥ 8 (5to Primaria) hasta que el backend bajó `UmbralGradoAsistenciaDiaria`.

**Ventanas (Mar-Dic):**
```
Estudiante:  05:00-07:46 → A | 07:46-09:30 → T | ≥09:30 → F
Profesor:    05:00-07:31 → A | 07:31-09:30 → T | ≥09:30 → F
```

**Verano (Ene-Feb):**
```
08:30-09:20 → A | 09:20-10:30 → T | >10:30 → F
```

---

## 2. Asistencia por Curso (in-class)

```
POST /api/asistenciacurso          → registrar
GET  /api/asistenciacurso          → consultar
PUT  /api/asistenciacurso/{id}     → corregir
```

---

## 3. Asistencia Admin (edición formal)

Solo Director/AsistenteAdministrativo:
```
GET    /api/asistenciaadmin            → listar con filtros
POST   /api/asistenciaadmin            → crear registro
PUT    /api/asistenciaadmin/{id}       → editar
DELETE /api/asistenciaadmin/{id}       → eliminar
POST   /api/cierre-asistencia          → cerrar mes (bloquea ediciones)
POST   /api/cierre-asistencia/{id}/revertir
```

---

## 4. Reportes

```
GET /api/asistencia/reporte-pdf    → PDF
GET /api/consultaasistencia        → consulta con filtros (por rol)
```

---

## Roles y vistas de asistencia

| Rol | Pantalla | Ruta |
|---|---|---|
| Estudiante | Vista propia mensual | `ASISTENCIA` |
| Apoderado | Lista hijos → detalle | `ASISTENCIA` |
| Profesor | Mensaje orientativo | `ASISTENCIA` |
| Director | Panel admin completo | `ASISTENCIA_DIRECTOR` |
| AsistenteAdministrativo | Panel admin completo | `ASISTENCIA_DIRECTOR` |
| Promotor | Panel admin completo | `ASISTENCIA_DIRECTOR` |
| CoordinadorAcademico | Panel admin completo | `ASISTENCIA_DIRECTOR` |

**Brief 143 (2026-05-13):** AA, Promotor y CoordinadorAcademico unificados con Director — usan `ASISTENCIA_DIRECTOR`. Endpoints `api/asistente-administrativo/me/*` eliminados del backend (brief 145) y del cliente.

---

## Vista Director — endpoints

```
GET /api/consultaasistencia/director/salones                    → lista salones de la sede
GET /api/consultaasistencia/director/estadisticas               → stats globales (?fecha=YYYY-MM-DD)
GET /api/consultaasistencia/director/asistencia-dia             → tabla día (?grado=&seccion=&fecha=)
GET /api/consultaasistencia/director/grado                      → tabla mes (?grado=&seccion=&mes=&anio=)
GET /api/consultaasistencia/director/profesores                 → profesores por sede
GET /api/consultaasistencia/director/profesores-asistencia-dia  → asistencia diaria profesores (?fecha=)
```

**No existe endpoint mensual de profesores** — tab Profesores solo tiene vista Día.

### Bug conocido del backend — NO TOCAR

`GET /api/consultaasistencia/director/salones` retorna `GraOrden = 0` siempre (campo no asignado en proyección LINQ). Workaround en cliente:

```kotlin
fun inferirOrden(nombre: String): Int {
    val n = nombre.lowercase()
    return when {
        "inicial"    in n -> when { "1ro" in n -> 1; "2do" in n -> 2; "3ro" in n -> 3; else -> 0 }
        "primaria"   in n -> when { "1ro" in n -> 4; "2do" in n -> 5; "3ro" in n -> 6;
                                    "4to" in n -> 7; "5to" in n -> 8; "6to" in n -> 9; else -> 0 }
        "secundaria" in n -> when { "1ro" in n -> 10; "2do" in n -> 11; "3ro" in n -> 12;
                                    "4to" in n -> 13; "5to" in n -> 14; else -> 0 }
        else -> 0
    }
}
// tieneBiometrico = inferirOrden(grado) >= 8  (INV-C11)
```

Campo `grado` puede venir en cualquier capitalización — `lowercase()` + `in` lo maneja.

### UI Director

- Toggle Día/Mes en TopAppBar — solo visible tab Estudiantes (Profesores no tiene vista mensual)
- Leyenda scrolleable horizontal
- Modo Día: `# | Estudiante | DNI | Entrada | Salida | Estado` con badges
- Modo Mes: nombre fijo 160dp + chips de días scrolleables horizontal
- Banner INV-C11 para grados sin cobertura biométrica
- Selector mes: grid 4×3 + flechas de año (solo tab Estudiantes)
- Tab Profesores: `cambiarFecha(tabIndex)` — si tab==1 recarga `profesores-asistencia-dia`

---

## Vista Estudiante — calendario mensual

**Endpoint:** `GET /api/consultaasistencia/estudiante/mis-asistencias?mes=&anio=`

**DTO real:**
```kotlin
data class ResumenAsistenciaDto(
    totalDias, diasAsistidos, faltas, tardanzas, porcentajeAsistencia,
    detalle: List<AsistenciaDetalleDto>,   // ← "detalle", NO "registros"
    conteoEstados: ConteoEstadosMensualDto,
    graOrden: Int?
)

data class AsistenciaDetalleDto(
    asistenciaId, fecha,       // ISO DateTime "2026-05-04T07:30:00"
    horaEntrada, horaSalida,
    estado,                    // "Completa"/"Incompleta" — NO usar para colores
    estadoCodigo,              // "A","T","F","J","-","X" ← ESTE para colores
    estadoIngreso, estadoSalida,
    esJustificado, puedeJustificar
)
```

**CRÍTICO**: usar `estadoCodigo` para colores, NO `estado`.

Stats de badges: `conteoEstados.ingresos.asistio/tardanza/falta/justificado`.

**UI**: leyenda + badges resumen + selector mes/año + calendario semanal (Semana 1-5, columnas Lun-Dom).
