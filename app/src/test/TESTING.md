# Guía de Testing — AulaFelis

## Stack

```
JUnit4 + MockK 1.14.2 + kotlinx-coroutines-test
```

Dependencias en `gradle/libs.versions.toml` bajo alias `mockk`, `turbine`, `kotlinx-coroutines-test`.

---

## Patrón base para ViewModel

```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class MiViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: MiApi
    private lateinit var viewModel: MiViewModel

    @Before fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun `descripcion en español del caso`() = runTest {
        // Arrange
        coEvery { api.llamada() } returns Response.success(ApiResponse(success = true, data = ...))
        // Act
        viewModel = MiViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()
        // Assert
        assertEquals(esperado, viewModel.uiState.value.campo)
    }
}
```

---

## Reglas

### 1. Siempre usar `StandardTestDispatcher`

Las coroutines **no corren automáticamente** — requieren `advanceUntilIdle()`.
Esto permite capturar estados intermedios (ej. `isLoading = true` antes de resolver).

```kotlin
viewModel = MiViewModel(api)
// En este punto isLoading = true (coroutine del init{} aún no corrió)
assertTrue(viewModel.uiState.value.isLoading)

testDispatcher.scheduler.advanceUntilIdle()
// Ahora isLoading = false
assertFalse(viewModel.uiState.value.isLoading)
```

### 2. `coEvery` para suspend, `every` para non-suspend

```kotlin
coEvery { api.getSuspendFun() } returns Response.success(...)  // suspend
every  { tokenStorage.getRol() } returns "Profesor"            // non-suspend
```

### 3. `coVerify` para suspend, `verify` para non-suspend

```kotlin
coVerify { api.crearSalida(any()) }    // suspend
verify   { tokenStorage.clear() }      // non-suspend — OJO: clear() es suspend en este proyecto, usar coVerify
```

### 4. `mockk(relaxed = true)` para dependencias irrelevantes

Evita tener que mockear cada método. Usar para APIs secundarias que no son el foco del test.

```kotlin
salonesApi = mockk(relaxed = true)   // no interesa en este test
cursosApi  = mockk(relaxed = true)
```

### 5. NUNCA testear con `throws Exception` dentro de `async{}`

`async {}` sin `supervisorScope` propaga la exception al scope padre, bypasseando el `try/catch`.
En producción `viewModelScope` (SupervisorJob) la swallows. En `runTest` la rethrow → falla el test.

```kotlin
// ❌ MAL — falla runTest aunque el ViewModel tenga try/catch
coEvery { api.getHorarios() } throws Exception("timeout")

// ✅ BIEN — testea el mismo código path con HTTP error
coEvery { api.getHorarios() } returns Response.error(500, okhttp3.ResponseBody.create(null, ""))
```

### 6. Nombres de tests en español, descriptivos

```kotlin
// ✅
fun `profesor sin salon asignado setea error`()
fun `diaSemana 7 (Sunday BD) se convierte a 0`()

// ❌
fun testProfesorSinSalon()
fun test_fixDayOfWeek()
```

---

### 7. El grafo de Koin se valida con `verify()`, nunca con `checkModules()`

Hilt fallaba al compilar; Koin resuelve en runtime. `ModulosKoinTest` recupera esa detección
temprana, pero solo si se usa la API correcta:

```kotlin
moduloAulaFelis.verify(extraTypes = tiposDeEntorno)   // ✅ inspecciona constructores por reflexión
checkModules { modules(moduloAulaFelis) }             // ❌ EJECUTA cada lambda → abre Room, arma el HttpClient
```

Dos trampas más:

- **Verificar la raíz compuesta, no los módulos sueltos.** `moduloRed` no declara `TokenStorage`;
  aislado falla con `MissingKoinDefinitionException`. `verifyAll` sobre una `List<Module>` también
  los mira por separado — hay que verificar `moduloAulaFelis`, que los compone con `includes()`.
- **`extraTypes` es lo que entra al grafo desde fuera**: `Context` (lo pone `androidContext()`),
  `HttpClientEngine`, `SavedStateHandle`, `DataStore` y `AlmacenClaveValor`. Los dos últimos son los almacenes de disco: los fabrica la propia lambda del
  `single`, y no pueden declararse en el grafo porque cada grupo es un mismo tipo apuntando a
  archivos distintos (`view_as`, `onboarding`, `settings` / token, permisos) y colisionarían.

Al agregar un ViewModel basta con declararlo con `viewModelOf(::X)`; el test lo cubre solo.
**Lo que el test NO cubre**: que un `get()` lleve el qualifier correcto, y los ViewModel con
`SavedStateHandle` (`ProfesorCursoVM`, `MensajeriaVM`, `ProfesorSalonVM`) — ese parámetro viene de
los `CreationExtras` del dueño, no del contenedor. Esos tres se abren a mano en el dispositivo.

---

## Qué NO testear

| Cosa | Por qué |
|---|---|
| Composables / UI | Requieren Android instrumented tests (emulador) — costosos |
| `Context`, `FileProvider`, `Uri` | Android framework — mockear Context es frágil |
| `TokenStorage` real | Su almacén es `SharedPreferences` — requiere contexto Android. Lo que sí es testeable es la lógica de encima con un `AlmacenClaveValor` en memoria |
| Lógica ya cubierta por el backend | El backend tiene sus propios tests (xUnit) |
| Métodos `private` | Testear a través de la interfaz pública del VM |

---

## Respuestas HTTP de error en tests

```kotlin
// Error genérico
RespuestaApi.error(500)

// Con body JSON (si el VM parsea el error)
RespuestaApi.error(400, """{"mensaje":"Error de validación"}""")

// Éxito
RespuestaApi.exito(ApiResponse(data = ...))
```

---

## Cobertura actual

| Suite | Archivo | Tests |
|---|---|---|
| `AsistenciaOfflineRepository` | `data/repository/AsistenciaOfflineRepositoryTest.kt` | 9 |
| `AsistenciaViewModel` | `ui/asistencia/AsistenciaViewModelTest.kt` | 8 |
| `AuthRepositoryImpl` | `data/repository/AuthRepositoryImplTest.kt` | 19 |
| `CalificacionesViewModel` | `ui/calificaciones/CalificacionesViewModelTest.kt` | 20 |
| `FormatoNotas` (escala literal, parcial INV-C12) | `ui/calificaciones/FormatoNotasTest.kt` | 6 |
| `CalificacionOfflineRepository` | `data/repository/CalificacionOfflineRepositoryTest.kt` | 5 |
| `CambiarContrasenaViewModel` | `ui/auth/CambiarContrasenaViewModelTest.kt` | 9 |
| `CierreAsistenciaViewModel` | `ui/cierre/CierreAsistenciaViewModelTest.kt` | 13 |
| `ContenidoCursoViewModel` | `ui/contenido/ContenidoCursoViewModelTest.kt` | 37 |
| `CursosViewModel` | `ui/cursos/CursosViewModelTest.kt` | 23 |
| `DeepLink` | `core/navigation/DeepLinkTest.kt` | 18 |
| `DirectorAsistenciaViewModel` | `ui/asistencia/DirectorAsistenciaViewModelTest.kt` | 38 |
| `AsistenciaCursoViewModel` | `ui/asistencia/AsistenciaCursoViewModelTest.kt` | 25 |
| `VideoconferenciasViewModel` | `ui/videoconferencias/VideoconferenciasViewModelTest.kt` | 16 |
| `AsistenciaCursoEstudianteViewModel` | `ui/asistencia/AsistenciaCursoEstudianteViewModelTest.kt` | 12 |
| `JustificacionAsistenciaBandejaViewModel` | `ui/asistencia/JustificacionAsistenciaBandejaViewModelTest.kt` | 8 |
| `ForoViewModel` | `ui/foro/ForoViewModelTest.kt` | 12 |
| `GapAsistenciaViewModel` | `ui/gap/GapAsistenciaViewModelTest.kt` | 10 |
| `HomeViewModel` | `ui/home/HomeViewModelTest.kt` | 17 |
| `HorarioOfflineRepository` | `data/repository/HorarioOfflineRepositoryTest.kt` | 7 |
| `HorarioViewModel` | `ui/horario/HorarioViewModelTest.kt` | 15 |
| `ContratoKtor` (262 endpoints) | `data/network/ktor/ContratoKtorTest.kt` | 2 |
| `AulaFelisHttpClient` | `data/network/ktor/AulaFelisHttpClientTest.kt` | 13 |
| `LoginViewModel` | `ui/auth/LoginViewModelTest.kt` | 17 |
| `MensajeriaViewModel` | `ui/mensajeria/MensajeriaViewModelTest.kt` | 13 |
| `ProfesorAsistenciaSalonesViewModel` | `ui/asistencia/ProfesorAsistenciaSalonesViewModelTest.kt` | 6 |
| `MiAsistenciaProfesorViewModel` | `ui/asistencia/MiAsistenciaProfesorViewModelTest.kt` | 5 |
| `MisEstudiantesViewModel` | `ui/profesor/MisEstudiantesViewModelTest.kt` | 6 |
| `NotificacionesViewModel` | `ui/notificaciones/NotificacionesViewModelTest.kt` | 8 |
| `NotificacionOfflineRepository` | `data/repository/NotificacionOfflineRepositoryTest.kt` | 7 |
| `PermisosSaludViewModel` | `ui/permisos/PermisosSaludViewModelTest.kt` | 11 |
| `RecuperarContrasenaViewModel` | `ui/auth/RecuperarContrasenaViewModelTest.kt` | 16 |
| `ReportesUsuarioViewModel` | `ui/reportes/ReportesUsuarioViewModelTest.kt` | 6 |
| `Rol` | `domain/model/RolTest.kt` | 5 |
| `RolRepositoryImpl` | `data/repository/RolRepositoryImplTest.kt` | 8 |
| `SalonesViewModel` | `ui/salones/SalonesViewModelTest.kt` | 24 |
| `SesionesViewModel` | `ui/settings/SesionesViewModelTest.kt` | 12 |
| `UsuariosViewModel` | `ui/usuarios/UsuariosViewModelTest.kt` | 24 |
| `AprobacionViewModel` | `ui/aprobacion/AprobacionViewModelTest.kt` | 13 |
| `PeriodoAcademicoViewModel` | `ui/periodo/PeriodoAcademicoViewModelTest.kt` | 14 |
| `EventosCalendarioViewModel` | `ui/eventos/EventosCalendarioViewModelTest.kt` | 17 |
| `NotificacionesAdminViewModel` | `ui/notificaciones/NotificacionesAdminViewModelTest.kt` | 17 |
| `ProfesorSalonViewModel` | `ui/salones/ProfesorSalonViewModelTest.kt` | 11 |
| `ProfesorCursoViewModel` | `ui/cursos/ProfesorCursoViewModelTest.kt` | 13 |
| `ConfiguracionCalificacionViewModel` | `ui/configuracion/ConfiguracionCalificacionViewModelTest.kt` | 14 |
| `EstudiantesAdminViewModel` | `ui/administracion/EstudiantesAdminViewModelTest.kt` | 20 |
| `ApoderadosAdminViewModel` | `ui/administracion/ApoderadosAdminViewModelTest.kt` | 19 |
| `ProfesoresAdminViewModel` | `ui/administracion/ProfesoresAdminViewModelTest.kt` | 17 |
| `DirectoresAdminViewModel` | `ui/administracion/DirectoresAdminViewModelTest.kt` | 17 |
| `CalendarioViewModel` | `ui/calendario/CalendarioViewModelTest.kt` | 7 |
| `PermisosGestionViewModel` | `ui/permisosgestion/PermisosGestionViewModelTest.kt` | 13 |
| `AsistenciaAdminViewModel` | `ui/asistenciaadmin/AsistenciaAdminViewModelTest.kt` | 21 |
| `ViewAsPickerViewModel` | `ui/vercomo/ViewAsPickerViewModelTest.kt` | 5 |
| `VistasViewModel` | `ui/permisosgestion/VistasViewModelTest.kt` | 13 |
| `SessionManager` | `core/session/SessionManagerTest.kt` | 12 |
| `SesionExpirada` (plugin 401) | `data/network/ktor/SesionExpiradaTest.kt` | 15 |
| `PermisosRepositoryImpl` | `data/repository/PermisosRepositoryImplTest.kt` | 9 |
| `elegirAccesosRapidos` (accesos del launcher) | `core/accesos/AccesosRapidosTest.kt` | 4 |
| `pestanasPara` / `pestanaActiva` (barra inferior) | `ui/navegacion/PestanasInferioresTest.kt` | 4 |
| `cargarEstadoMiDia` (widget "Hoy en AulaFelis") | `widget/MiDiaWidgetTest.kt` | 5 |
| `NoLeidosMensajes` (insignia de Mensajes) | `ui/navegacion/NoLeidosMensajesTest.kt` | 4 |
| `CacheRespuestas` + `haceCuanto` (sin conexión) | `data/repository/CacheRespuestasTest.kt` | 6 |
| `DatosLocales` (borrado entre usuarios) | `data/repository/DatosLocalesTest.kt` | 2 |
| `ModulosKoin` (grafo DI) | `core/di/koin/ModulosKoinTest.kt` | 1 |
| `JwtUtils` | `core/session/JwtUtilsTest.kt` | 8 |
| `compararVersiones` | `core/VersionesTest.kt` | 7 |
| `ProtocoloSignalR` (formato de cable) | `core/mensajeria/ProtocoloSignalRTest.kt` | 20 |
| **Total** | | **918** |

### Pendientes

*(ninguno — cobertura completa de ViewModels activos + interceptors + domain model)*

---

## Los 764 tests viven en `:app`, aunque prueben clases de `:shared`

Desde la fase 3 hay 29 ViewModels en `shared/src/commonMain`, pero sus tests **no** se movieron a
`commonTest`. Motivos, por orden de peso:

1. **MockK no es multiplataforma.** Todo el suite se apoya en `mockk()` / `coEvery`, y en
   `commonTest` no está disponible. Moverlos obligaría a reescribir 764 tests con fakes a mano.
2. **`commonTest` no se ejecuta sin `withHostTest {}`** en el `androidLibrary` del módulo KMP. Un
   `commonTest` declarado y no habilitado compila y no corre nada — silenciosamente.

`:app` depende de `:shared`, así que los tests ven esas clases igual que antes y no hubo que tocar
ni un import. Cuando en la fase 4 entren los targets de iOS habrá que decidir qué subconjunto
merece bajar a `commonTest` con fakes.

---

## Correr todos los tests

Android Studio → click derecho en `app/src/test/` → **Run 'All Tests'**

O desde terminal (requiere JDK 17+):
```
./gradlew testDebugUnitTest
```
