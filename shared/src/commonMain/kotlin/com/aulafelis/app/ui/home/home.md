# Home — Menú dinámico por rol

`MenuItem.kt` tiene candidatos separados por rol. `HomeViewModel.cargarMenu()` selecciona candidatos según rol del token, luego filtra por capabilities del backend.

```kotlin
fun menuItemsParaRol(rol: String): List<MenuItem>
// Los tres comunes (Notificaciones, Calendario, Ayuda) + la lista del rol:
// Director/Promotor/CoordinadorAcademico → ITEMS_ADMIN
// AsistenteAdministrativo                → ITEMS_ASISTENTE_ADMIN (= ITEMS_ADMIN)
// Profesor                               → ITEMS_PROFESOR
// Estudiante                             → ITEMS_ESTUDIANTE
// Apoderado                              → ITEMS_APODERADO
```

**ITEM_INICIO eliminado**: redundante — usuario ya está en Home.

**Navegación (2026-11-12)**: barra inferior en `App()` con Inicio, las pestañas del rol y **Más**
(ver `ui/navegacion/PestanasInferiores.kt`):

| Rol | Pestañas |
|---|---|
| Profesor | Inicio · Horario · Asistencia (de curso) · Mensajes · Más |
| Estudiante | Inicio · Horario · Notas · Mensajes · Más |
| Apoderado | Inicio · Asistencia · Notas · Más |
| Director y afines | Inicio · Asistencias · Horarios · Avisos · Más |

Una pestaña solo aparece si su ítem está en el menú filtrado por capabilities. Cada una guarda su
pila (`saveState`/`restoreState`, recortando hasta `HOME` y no hasta el `startDestination`, que
puede ser Login); tocar la activa vuelve a su raíz. La activa se calcula sobre la pila entera, así
que un curso abierto desde Horario sigue marcando "Horario".

La pestaña **Mensajes** lleva una insignia con los no leídos (`NoLeidosMensajes`). Como fuera de
Mensajería no hay evento de "mensaje nuevo", se consulta al navegar, como mucho una vez por minuto, y
siempre al salir de Mensajería, que es cuando el número baja. Al cerrar sesión vuelve a cero.

**Inicio** ya no muestra el menú: solo los widgets del día (y el aviso de permisos si falló la carga).
**Más** (`MasScreen`) muestra el menú completo agrupado por sección, como lo mostraba Inicio antes.
Inicio, Más y la barra leen `menuVisible()`; la barra lo recibe por `MenuDelUsuario`, que Inicio
refresca al terminar de bajar las capabilities.

**Layout de Más**: Grid vertical 3 columnas (`MenuGrid`), no scroll horizontal. Los items de admin
llevan `seccion` (Académico / Personas / Asistencia / Comunicación) para agruparlos; los demás
roles tienen pocas entradas y van sin secciones.

**El icono no es un `ImageVector`** sino el enum `IconoMenu`, y `:app` lo resuelve en
`IconosMenu.kt`. Sin eso, `MenuItem` —que es una decisión de negocio— arrastraba `compose-ui` y
con él a `HomeViewModel` fuera de `commonMain`. Al añadir una constante el `when` exhaustivo
obliga a darle su vector. En iOS el mismo enum mapeará a SF Symbols.

## Capability codes por rol

El backend retorna capability codes (no rutas) via `GET /api/auth/capabilities`.
Cada `MenuItem.capability` se compara con exact match contra esa lista.

```
Comunes:    INTRANET (Notificaciones y Ayuda), CALENDARIO_PAGE_USE,
            VIDEOCONFERENCIAS_PAGE_USE (todos menos Apoderado)

Admin:      CURSOS_VIEW, SALONES_VIEW, HORARIOS_VIEW, USUARIOS_API_MANAGE,
            ASISTENCIA_CONSULT_ADMIN, PERMISOS_SALUD, ASISTENCIA_API_CLOSE,
            PERIODOS_VIEW, EVENTOS_CALENDARIO_API_MANAGE, NOTIFICACIONES_API_SEND,
            CALIFICACIONES_CONFIG, USUARIOS_ESTUDIANTE_API_MANAGE, PERMISOS_ROL_API_MANAGE,
            USUARIOS_API_IMPERSONATE, ASISTENCIA_ADMIN, REPORTES_RENDIMIENTO,
            JUSTIFICACION_ASISTENCIA_API_APPROVE, EXPLICACIONES_API_MANAGE

Profesor:   CURSOS_PROFESOR_PAGE_VIEW, SALONES_PROFESOR_PAGE_VIEW, HORARIOS_PROFESOR_PAGE_VIEW,
            CALIFICACIONES_PROFESOR_PAGE_VIEW, ASISTENCIA_PROFESOR_PAGE_VIEW, ASISTENCIA_CURSO,
            ASISTENCIA_CONSULT_PROFESOR (Asist. Salones: biométrico de sus salones),
            PROFESOR_ESTUDIANTES, APROBACION_VIEW, JUSTIFICACION_ASISTENCIA_API_APPROVE,
            FORO_PROFESOR_PAGE_USE, MENSAJERIA_PROFESOR_PAGE_USE,
            REPORTES_RENDIMIENTO (sin ítem de menú propio — solo habilita el botón
            "Rendimiento" dentro de un curso ya abierto)

Estudiante: SALONES_ESTUDIANTE_PAGE_VIEW, HORARIOS_ESTUDIANTE_PAGE_VIEW,
            CALIFICACIONES_ESTUDIANTE_PAGE_VIEW, REPORTES_RENDIMIENTO,
            ASISTENCIA_ESTUDIANTE_PAGE_VIEW, ASISTENCIA_CONSULT_ESTUDIANTE,
            FORO_ESTUDIANTE_PAGE_USE, MENSAJERIA_ESTUDIANTE_PAGE_USE

Apoderado:  ASISTENCIA_CONSULT_APODERADO, CALIFICACIONES_ESTUDIANTE_PAGE_VIEW
```

> **Renombre del 2026-09-10** (`AulaFelis.API` commit `16d5f935`,
> `Migrations/Manual/20260910_F10cutover_Consolidated.sql`): el backend hizo `UPDATE CAP_Codigo`
> sobre casi todo el catálogo (`PROFESOR_CURSOS` → `CURSOS_PROFESOR_PAGE_VIEW`, `CALENDARIO` →
> `CALENDARIO_PAGE_USE`, …). Como no hay fail-open, los ítems con código viejo **desaparecieron
> sin error** hasta que se actualizó este archivo. `ADMINISTRACION` no se renombró: se partió en
> `USUARIOS_{ESTUDIANTE,APODERADO,PROFESOR,DIRECTOR}_API_MANAGE`, que se asignaron a los mismos
> roles; el ítem "Estudiantes" usa la primera. `CapabilityConfiguration.cs` (seed EF) sigue con
> los códigos viejos — al verificar, mirar los `.sql`.

`PERMISOS_ROL_API_MANAGE` habilita dos entradas (Permisos y Capabilities): una capability puede
cubrir varios items, pero cada item tiene exactamente una.

Verificación exacta (INV-PERM02) — `tieneCapability()` usa exact match, case-insensitive.

## Widgets de Inicio por rol

| Rol | Widgets |
|---|---|
| Director y afines | Asistencia de hoy (estudiantes y profesores) |
| Profesor | Estadísticas, **Por calificar**, Mi horario hoy |
| Estudiante | **Mis pendientes**, Mi horario hoy, Mi asistencia |
| Apoderado | Asistencia del primer hijo |
| Todos | Próximos eventos |

**Por calificar** (Profesor) une `GET api/Calificacion/por-congelarse` (evaluaciones cuya edición
cierra pronto, marcadas urgentes y primero) con `GET api/Calificacion/pendientes` (cuántos
estudiantes siguen sin nota). Al tocar uno abre Calificaciones.

**Mis pendientes** (Estudiante) une `mis-tareas-pendientes` con `mis-tareas-por-vencer`; la
segunda es un subconjunto con plazo cercano, así que se usa para marcar urgentes sin duplicar.
Al tocar una tarea "Nueva" se llama `POST api/estudiantecurso/tarea/{id}/vista` y se navega a
`contenido_curso/{horarioId}`. Esa ruta lleva argumento, por eso el `when` de `NavGraph` la
deja pasar en el `else`.

`mi-horario-hoy` resuelve Profesor **y** Estudiante desde el token, así que el mismo widget sirve
a los dos.

