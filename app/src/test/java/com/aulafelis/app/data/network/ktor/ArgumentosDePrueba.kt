package com.aulafelis.app.data.network.ktor

import com.aulafelis.app.data.network.serialization.AulaFelisJson
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.serializer
import kotlin.reflect.KClass
import kotlin.reflect.KType
import kotlin.reflect.full.withNullability

/**
 * Fabrica un valor cualquiera para cada tipo de parámetro de las interfaces `Api`.
 *
 * Existe para que `ContratoKtorTest` pueda invocar los 262 endpoints sin escribir 262 llamadas a
 * mano. Los valores no significan nada: lo único que se mira es la request que sale, no el dato.
 *
 * Los DTO no se construyen por constructor sino deserializando un JSON sintetizado a partir de su
 * `SerialDescriptor`. Es más indirecto, pero no depende de la forma del constructor (parámetros
 * opcionales, `@Transient`, clases anidadas) y solo funciona si el DTO es realmente serializable —
 * o sea que de paso comprueba que ningún DTO se quedó sin `@Serializable` al migrar de Gson.
 */
object ArgumentosDePrueba {

    /** Valor de los `String`, para poder reconocerlos dentro de una ruta ya construida. */
    const val CENTINELA = "CENTINELA"

    /**
     * Los parámetros nullable se rellenan igual que los demás: un query nulo no viaja, y el dorado
     * lo espera presente. Mandar `null` escondería el parámetro y el test pasaría en falso.
     */
    fun para(tipo: KType): Any {
        return when (val clase = tipo.classifier as? KClass<*>) {
            String::class -> CENTINELA
            Int::class -> 1
            Long::class -> 1L
            Double::class -> 1.0
            Float::class -> 1.0f
            Boolean::class -> true
            ByteArray::class -> ByteArray(1)
            List::class -> listOf(para(tipo.arguments.first().type!!))
            null -> error("Tipo sin clasificador: $tipo")
            else -> AulaFelisJson.decodeFromJsonElement(
                serializer(tipo.withNullability(false)),
                jsonDe(serializer(tipo).descriptor),
            ) ?: error("No se pudo construir $clase")
        }
    }

    /** Un JSON mínimo pero completo: todos los campos obligatorios, con valores de relleno. */
    private fun jsonDe(d: SerialDescriptor): JsonElement = when (d.kind) {
        PrimitiveKind.STRING -> JsonPrimitive(CENTINELA)
        PrimitiveKind.BOOLEAN -> JsonPrimitive(true)
        PrimitiveKind.BYTE, PrimitiveKind.SHORT, PrimitiveKind.INT, PrimitiveKind.LONG ->
            JsonPrimitive(1)
        PrimitiveKind.FLOAT, PrimitiveKind.DOUBLE -> JsonPrimitive(1.0)
        PrimitiveKind.CHAR -> JsonPrimitive("x")
        StructureKind.LIST -> JsonArray(emptyList())
        StructureKind.MAP -> JsonObject(emptyMap())
        SerialKind.ENUM -> JsonPrimitive(d.getElementName(0))
        SerialKind.CONTEXTUAL, is PolymorphicKind -> JsonNull
        StructureKind.OBJECT -> JsonObject(emptyMap())
        StructureKind.CLASS -> JsonObject(
            (0 until d.elementsCount)
                // Los opcionales se omiten: menos ruido y así se ejercita el valor por defecto.
                .filterNot { d.isElementOptional(it) }
                .associate { i ->
                    val hijo = d.getElementDescriptor(i)
                    d.getElementName(i) to if (hijo.isNullable) JsonNull else jsonDe(hijo)
                },
        )
        else -> JsonNull
    }
}
