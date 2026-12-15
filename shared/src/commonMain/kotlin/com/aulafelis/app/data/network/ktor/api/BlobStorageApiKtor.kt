package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.BlobStorageApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.contenido.UploadFileResponseDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.InputProvider
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/**
 * Implementación Ktor de [BlobStorageApi]. Ruta verificada por `ContratoKtorTest`.
 *
 * Era la única de las 38 que vivía en `androidMain`, y solo por dos líneas: `java.io.File` para
 * medir el archivo y `inputStream()` para leerlo. Ambas salen de `kotlinx-io`, que Ktor 3 ya
 * arrastra como dependencia — no hubo que añadir nada.
 */
class BlobStorageApiKtor(
    private val cliente: HttpClient,
) : BlobStorageApi {

    override suspend fun uploadFile(
        rutaArchivo: String,
        nombreArchivo: String,
        mimeType: String,
        containerName: String,
        appendTimestamp: Boolean,
    ): RespuestaApi<ApiResponse<UploadFileResponseDto>> {
        val ruta = Path(rutaArchivo)
        val tamano = SystemFileSystem.metadataOrNull(ruta)?.size ?: 0L
        return cliente.post("api/blobstorage/upload") {
            setBody(
                MultiPartFormDataContent(
                    formData {
                        // `InputProvider` abre el archivo al enviarlo, sin materializarlo en memoria.
                        append(
                            "file",
                            InputProvider(tamano) { SystemFileSystem.source(ruta).buffered() },
                            Headers.build {
                                append(HttpHeaders.ContentType, mimeType)
                                append(HttpHeaders.ContentDisposition, "filename=\"$nombreArchivo\"")
                            },
                        )
                        append("containerName", containerName)
                        append("appendTimestamp", appendTimestamp.toString())
                    },
                ),
            )
        }.aRespuesta()
    }
}
