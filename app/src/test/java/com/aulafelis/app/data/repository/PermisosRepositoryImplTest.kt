/**
 * Tests para PermisosRepositoryImpl.
 *
 * El punto crítico es INV-PERM02: la verificación es exacta y case-insensitive.
 *
 * Antes existía un fail-open (`if (caps.isEmpty()) return true`) que convertía cualquier
 * fallo de carga en "permiso total": el menú se dibujaba completo y cada pantalla que el
 * usuario abría respondía 403. Una lista vacía significa "sin permisos", no "todos".
 */
package com.aulafelis.app.data.repository

import com.aulafelis.app.core.session.PermisosStorage
import com.aulafelis.app.data.network.api.AuthApi
import com.aulafelis.app.data.network.dto.auth.CapabilityAuthDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi

@OptIn(ExperimentalCoroutinesApi::class)
class PermisosRepositoryImplTest {

    private lateinit var authApi: AuthApi
    private lateinit var permisosStorage: PermisosStorage
    private lateinit var accesosRapidos: com.aulafelis.app.core.accesos.AccesosRapidos
    private lateinit var repository: PermisosRepositoryImpl

    @Before
    fun setUp() {
        authApi = mockk()
        permisosStorage = mockk(relaxed = true)
        accesosRapidos = mockk(relaxed = true)
        repository = PermisosRepositoryImpl(authApi, permisosStorage, accesosRapidos)
    }

    // --- tieneCapability: sin fail-open ---

    @Test
    fun `capabilities vacias no dan acceso a nada`() {
        every { permisosStorage.getCapabilities() } returns emptyList()

        assertFalse(repository.tieneCapability("CURSOS_VIEW"))
    }

    @Test
    fun `capability presente da acceso`() {
        every { permisosStorage.getCapabilities() } returns listOf("CURSOS_VIEW", "SALONES_VIEW")

        assertTrue(repository.tieneCapability("CURSOS_VIEW"))
    }

    @Test
    fun `comparacion es case-insensitive`() {
        every { permisosStorage.getCapabilities() } returns listOf("cursos_view")

        assertTrue(repository.tieneCapability("CURSOS_VIEW"))
    }

    @Test
    fun `prefijo no da acceso (INV-PERM02)`() {
        every { permisosStorage.getCapabilities() } returns listOf("CURSOS")

        assertFalse(repository.tieneCapability("CURSOS_VIEW"))
    }

    // --- hayCapabilitiesCargadas: distingue "vacío" de "sin cargar" ---

    @Test
    fun `hayCapabilitiesCargadas delega en el cache del storage`() {
        every { permisosStorage.hayCache() } returns true
        assertTrue(repository.hayCapabilitiesCargadas())

        every { permisosStorage.hayCache() } returns false
        assertFalse(repository.hayCapabilitiesCargadas())
    }

    // --- cargarYCachear ---

    @Test
    fun `cargarYCachear mapea el codigo y guarda en storage`() = runTest {
        coEvery { authApi.getCapabilities() } returns RespuestaApi.exito(
            ApiResponse(
                success = true,
                data = listOf(
                    CapabilityAuthDto("CURSOS_VIEW", "intranet/admin/cursos"),
                    CapabilityAuthDto("SALONES_VIEW", null)
                )
            )
        )

        val result = repository.cargarYCachear()

        assertTrue(result.isSuccess)
        assertEquals(listOf("CURSOS_VIEW", "SALONES_VIEW"), result.getOrNull())
        verify { permisosStorage.saveCapabilities(listOf("CURSOS_VIEW", "SALONES_VIEW")) }
    }

    @Test
    fun `cargarYCachear con error HTTP no guarda nada`() = runTest {
        coEvery { authApi.getCapabilities() } returns
            RespuestaApi.error(500)

        val result = repository.cargarYCachear()

        assertTrue(result.isFailure)
        verify(exactly = 0) { permisosStorage.saveCapabilities(any()) }
    }

    @Test
    fun `respuesta exitosa con lista vacia se cachea igual`() = runTest {
        // Un rol sin capabilities asignadas es una respuesta válida: hay que cachearla
        // para no confundirla con un fallo de red en la siguiente lectura.
        coEvery { authApi.getCapabilities() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = emptyList<CapabilityAuthDto>())
        )

        val result = repository.cargarYCachear()

        assertTrue(result.isSuccess)
        verify { permisosStorage.saveCapabilities(emptyList()) }
    }

    @Test
    fun `limpiar borra tambien los accesos rapidos del launcher`() {
        repository.limpiar()
        io.mockk.verify { permisosStorage.clear() }
        io.mockk.verify { accesosRapidos.limpiar() }
    }
}
