# Calificaciones — Contexto del módulo

## Endpoints

```
GET  /api/EstudianteCurso/mis-notas                      → notas del estudiante
GET  /api/Calificacion/salon/{salonId}/curso/{cursoId}   → notas del salón (Profesor)
GET  /api/Calificacion/contenido/{contenidoId}           → evaluaciones de un contenido
GET  /api/Calificacion/periodos/{contenidoId}            → períodos
POST /api/Calificacion/{id}/calificar                    → registrar notas en lote
     body: { notas: [{ estudianteId, nota }] }
PUT  /api/Calificacion/nota/{notaId}                     → actualizar nota individual
GET  /api/boletanotas/estudiante/{id}?salonId=           → boletín PDF (binario)
```

## Vista Estudiante

- Lista cursos con promedio general y por período
- Cards expandibles con evaluaciones y nota individual
- Colores escala vigesimal: ≥17 verde | ≥11 azul | ≥8 naranja | <8 rojo

## Vista Profesor

- Carga `GET /api/horario` → deduplica por `(salonId, cursoId)`
- Lista cursos que dicta → tap → carga notas del salón
- Lista evaluaciones con progreso (calificados/total)
- Tap evaluación → `DialogCalificar`: campos por alumno, pre-poblado con nota existente
- Guardar: `POST .../calificar` (notas nuevas) o `PUT .../nota/{notaId}` (actualizar)
- Back en TopAppBar vuelve a lista de cursos sin salir de la pantalla

**NOTA**: Evaluaciones NO se crean desde Calificaciones — se crean desde Contenido de Curso.

## Vista Apoderado

- Carga hijos via `asistenciaApi.getHijosApoderado()`
- Selector de hijo → muestra mensaje placeholder (endpoint de notas reales pendiente en backend)
- UiState: `hijos: List<HijoApoderadoDto>`, `hijoSeleccionado: HijoApoderadoDto?`

## Boletín PDF

- Profesor y roles administrativos — botón "PDF" por estudiante en `VistaSalonNotas`
- Profesor también tiene boletín masivo por salón (`descargarBoletinSalon`)
- El ViewModel recibe los bytes y delega en `visorArchivos.abrirDescarga(bytes, nombre, mime)`:
  no conoce ni el sistema de archivos ni `Intent`, así que iOS solo tiene que implementar
  `VisorArchivos`
- En Android eso guarda en `context.cacheDir` y abre con `FileProvider` + `Intent.ACTION_VIEW`
- FileProvider en `AndroidManifest.xml` + `res/xml/file_paths.xml` (ambos siguen en `:app`)
