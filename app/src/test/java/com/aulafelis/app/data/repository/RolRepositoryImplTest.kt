package com.aulafelis.app.data.repository

import com.aulafelis.app.data.network.api.RolesApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.roles.RolDto
import com.aulafelis.app.domain.model.Rol
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi

@OptIn(ExperimentalCoroutinesApi::class)
class RolRepositoryImplTest {

    private lateinit var api: RolesApi
    private lateinit var repo: RolRepositoryImpl

    private val rolesBackend = listOf(
        RolDto(id = 1, codigo = "E", nombre = "Estudiante", esStaff = false, esPasivo = false, requiereSalon = true, orden = 1),
        RolDto(id = 2, codigo = "P", nombre = "Profesor", esStaff = false, esPasivo = false, requiereSalon = false, orden = 2),
        RolDto(id = 3, codigo = "A", nombre = "Asistente Administrativo", esStaff = true, esPasivo = false, requiereSalon = false, orden = 3),
        RolDto(id = 4, codigo = "C", nombre = "Coordinador Académico", esStaff = true, esPasivo = false, requiereSalon = false, orden = 4),
        RolDto(id = 5, codigo = "M", nombre = "Promotor", esStaff = true, esPasivo = false, requiereSalon = false, orden = 5),
        RolDto(id = 6, codigo = "D", nombre = "Director", esStaff = true, esPasivo = true, requiereSalon = false, orden = 6),
        RolDto(id = 7, codigo = "O", nombre = "Apoderado", esStaff = false, esPasivo = false, requiereSalon = false, orden = 7)
    )

    @Before
    fun setUp() {
        api = mockk()
        repo = RolRepositoryImpl(api)
    }

    @Test
    fun `cargarRoles exitoso cachea y ordena por orden`() = runTest {
        val desordenados = rolesBackend.reversed()
        coEvery { api.getRoles() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = desordenados))

        val result = repo.cargarRoles()

        assertEquals(7, result.size)
        assertEquals("E", result[0].codigo)
        assertEquals("O", result[6].codigo)
    }

    @Test
    fun `cargarRoles usa cache en segunda llamada`() = runTest {
        coEvery { api.getRoles() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = rolesBackend))

        repo.cargarRoles()
        repo.cargarRoles()

        coVerify(exactly = 1) { api.getRoles() }
    }

    @Test
    fun `cargarRoles error HTTP usa fallback`() = runTest {
        coEvery { api.getRoles() } returns
            RespuestaApi.error(500)

        val result = repo.cargarRoles()

        assertEquals(Rol.TODOS.size, result.size)
        assertEquals("E", result[0].codigo)
    }

    @Test
    fun `cargarRoles excepcion de red usa fallback`() = runTest {
        coEvery { api.getRoles() } throws java.io.IOException("timeout")

        val result = repo.cargarRoles()

        assertEquals(Rol.TODOS.size, result.size)
    }

    @Test
    fun `getRolesCached sin cargar retorna fallback`() {
        val result = repo.getRolesCached()

        assertEquals(Rol.TODOS.size, result.size)
        assertTrue(result.first { it.codigo == "D" }.esStaff)
        assertTrue(result.first { it.codigo == "D" }.esPasivo)
        assertTrue(result.first { it.codigo == "E" }.requiereSalon)
    }

    @Test
    fun `limpiar borra cache y siguiente llamada va al API`() = runTest {
        coEvery { api.getRoles() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = rolesBackend))

        repo.cargarRoles()
        repo.limpiar()
        repo.cargarRoles()

        coVerify(exactly = 2) { api.getRoles() }
    }

    @Test
    fun `fallback mapea ADMINISTRATIVOS correctamente a esStaff`() {
        val result = repo.getRolesCached()

        val staffRoles = result.filter { it.esStaff }.map { it.codigo }.toSet()
        assertEquals(setOf("A", "C", "M", "D", "N"), staffRoles)
    }

    @Test
    fun `cargarRoles con data null usa fallback`() = runTest {
        coEvery { api.getRoles() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = null))

        val result = repo.cargarRoles()

        assertEquals(Rol.TODOS.size, result.size)
    }
}
