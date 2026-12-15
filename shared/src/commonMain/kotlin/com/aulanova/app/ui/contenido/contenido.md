# Contenido de Curso — Contexto del módulo

## Endpoints

### Profesor (`ContenidoCursoApi`)

```
GET    /api/CursoContenido/horario/{horarioId}              → detalle completo (semanas, tareas, archivos)
POST   /api/CursoContenido                                  → crear contenido para un horario
PUT    /api/CursoContenido/semana/{semanaId}                → editar título/descripción/mensajeDocente de semana
POST   /api/CursoContenido/semana/{semanaId}/archivo        → registrar archivo de semana (URL ya en Azure)
DELETE /api/CursoContenido/archivo/{archivoId}              → eliminar archivo de semana
POST   /api/CursoContenido/semana/{semanaId}/tarea          → crear tarea
PUT    /api/CursoContenido/tarea/{tareaId}                  → editar tarea
DELETE /api/CursoContenido/tarea/{tareaId}                  → eliminar tarea
POST   /api/CursoContenido/tarea/{tareaId}/archivo          → registrar archivo de tarea
DELETE /api/CursoContenido/tarea-archivo/{archivoId}        → eliminar archivo de tarea
GET    /api/CursoContenido/{contenidoId}/archivos-estudiantes → ver entregas de todos los alumnos
```

### Estudiante (`EstudianteContenidoApi`)

```
GET    /api/EstudianteCurso/horario/{horarioId}/contenido       → detalle (read-only)
POST   /api/EstudianteCurso/semana/{semanaId}/archivo           → subir entrega de semana
DELETE /api/EstudianteCurso/archivo/{archivoId}                 → eliminar entrega de semana
POST   /api/EstudianteCurso/tarea/{tareaId}/archivo             → subir entrega de tarea
DELETE /api/EstudianteCurso/tarea-archivo/{archivoId}           → eliminar entrega de tarea
```

### Blob Storage (`BlobStorageApi`)

```
POST /api/blobstorage/upload   → subir archivo a Azure, retorna { url }
     containerName: "curso-contenido"
     appendTimestamp: "true"
```

## Flujo de upload de archivos

```
1. Usuario elige archivo (file picker)
2. ViewModel.subirArchivo*() → uploadBlob(context, uri)
   a. Crea tmpFile en cacheDir
   b. Copia stream al tmpFile
   c. POST multipart a /api/blobstorage/upload
   d. finally: tmpFile.delete()  ← siempre se borra
   e. Retorna URL de Azure
3. POST /api/CursoContenido/.../archivo con { nombre, url, tipo, bytes }
4. recargar() para reflejar cambios
```

## Vista Profesor

- El módulo recibe `horarioId` como parámetro de navegación
- Si no existe contenido (`null`), muestra botón "Crear" con selector de semanas
- Semanas expandibles: editar título/descripción, subir archivos, crear/editar tareas
- Ver entregas: muestra archivos subidos por todos los alumnos agrupados por semana

## Vista Estudiante

- Mismo `horarioId`, pero llama `EstudianteContenidoApi`
- Solo lectura del contenido del profesor
- Puede subir/eliminar sus propias entregas (semana y tarea)

## Roles

```
Profesor   → puede crear, editar semanas, crear/editar tareas, ver entregas
Estudiante → solo lectura + subir/eliminar sus entregas
```

El campo `esProfesor` del UiState se deriva de `tokenStorage.getRol()` al llamar `cargar()`.

## Navegación

```
NavRoutes.CONTENIDO_CURSO → ContenidoCursoScreen
Argumento: horarioId (Int)
```
