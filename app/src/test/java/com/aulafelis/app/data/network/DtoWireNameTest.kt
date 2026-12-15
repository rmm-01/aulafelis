package com.aulafelis.app.data.network

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.serializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.reflect.KClass

/**
 * Congela los **nombres de campo en el JSON** de los 260 DTOs.
 *
 * Hasta que se retiró Gson, este test comparaba `@SerializedName` contra `@SerialName`: mientras
 * las dos librerías convivían, un DTO con nombres distintos en cada una se rompía solo al
 * convertirse su endpoint, un fallo tardío y difícil de atribuir. Ya no hay dos fuentes que
 * comparar, pero el riesgo de fondo sigue: el nombre que viaja por la red no es el nombre de la
 * propiedad, y renombrar un `val` cambia el contrato **en silencio**.
 *
 * Aquí se compara contra `contrato-dtos.txt`. En 244 de los 260 DTOs el nombre coincide con el de
 * la propiedad; en los demás difiere (`dNI`/`dni`, `codID`/`codId`, `salonNombre`/`salon`…) y
 * depende de un `@SerialName` que es fácil borrar sin querer al editar la línea.
 *
 * Si el cambio es intencional, regenerar el snapshot: borrar el recurso, correr el test —que lo
 * deja en `build/contrato-dtos-generado.txt`— y copiarlo a `src/test/resources/`. Y revisar el
 * diff, que es justo el punto.
 */
@OptIn(ExperimentalSerializationApi::class)
class DtoWireNameTest {

    /** Nombres de campo que kotlinx usa, leídos del descriptor del serializer. */
    private fun nombresKotlinx(kClass: KClass<*>): List<String> {
        val descriptor = serializer(kClass.java).descriptor
        return (0 until descriptor.elementsCount).map { descriptor.getElementName(it) }
    }

    private fun contratoActual(): String =
        DTOS_SERIALIZABLES
            .map { "${it.qualifiedName}\t${nombresKotlinx(it).joinToString(",")}" }
            .sorted()
            .joinToString("\n")

    @Test
    fun `los nombres de campo en el JSON no cambiaron`() {
        // .readLines() en vez de .readText(): normaliza \r\n/\n igual que ContratoDorado.leer().
        // Sin esto, un checkout con core.autocrlf=true (Windows) convierte el recurso a CRLF y la
        // comparación falla línea por línea sin que haya cambiado un solo nombre de campo.
        val esperado = javaClass.classLoader
            ?.getResourceAsStream("contrato-dtos.txt")
            ?.bufferedReader()?.readLines()?.joinToString("\n")?.trim()

        if (esperado == null) {
            val destino = File("build/contrato-dtos-generado.txt")
            destino.parentFile?.mkdirs()
            destino.writeText(contratoActual())
            throw AssertionError(
                "Falta src/test/resources/contrato-dtos.txt. Se generó en ${destino.absolutePath}; " +
                    "revisarlo y copiarlo a src/test/resources/."
            )
        }

        assertEquals(
            "Cambiaron los nombres de campo del JSON. Si es intencional, regenerar el snapshot " +
                "(ver el KDoc de esta clase); si no, falta un @SerialName.",
            esperado,
            contratoActual()
        )
    }

    @Test
    fun `todos los DTOs registrados tienen serializer`() {
        // Falla en compilación si un DTO del registro no está anotado con @Serializable,
        // pero comprobarlo aquí da un mensaje útil en vez de una excepción opaca.
        val sinSerializer = DTOS_SERIALIZABLES.filter {
            runCatching { serializer(it.java) }.isFailure
        }
        assertTrue("DTOs sin @Serializable: $sinSerializer", sinSerializer.isEmpty())
    }

    @Test
    fun `el registro cubre los 275 DTOs no genericos`() {
        assertTrue(
            "El registro tiene ${DTOS_SERIALIZABLES.size} DTOs; regenerar con scripts/registro-dtos.sh",
            DTOS_SERIALIZABLES.size == 275
        )
    }
}
