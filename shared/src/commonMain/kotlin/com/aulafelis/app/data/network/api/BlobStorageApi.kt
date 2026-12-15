package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.contenido.UploadFileResponseDto

interface BlobStorageApi {

    /**
     * El archivo se pasa por ruta, no por contenido: los adjuntos de curso pueden ser grandes y la
     * implementación los envía en streaming desde disco. Pasarlos como `ByteArray` obligaría a
     * cargarlos enteros en memoria, que es justo lo que el llamador evita copiando a un temporal.
     *
     * Antes esta firma recibía `MultipartBody.Part` y `RequestBody` de OkHttp. Los tipos concretos
     * del motor HTTP no pertenecen a la interfaz — la interfaz es el seam que sobrevive al port.
     */
    suspend fun uploadFile(
        rutaArchivo: String,
        nombreArchivo: String,
        mimeType: String,
        containerName: String,
        appendTimestamp: Boolean,
    ): RespuestaApi<ApiResponse<UploadFileResponseDto>>
}
