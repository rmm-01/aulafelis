package com.aulafelis.app.data.network.extensions

object UiErrorCodes {

    private val httpMessages = mapOf(
        0 to "No se pudo conectar con el servidor. Verifique su conexión a internet.",
        400 to "La solicitud contiene datos inválidos.",
        401 to "Su sesión ha expirado. Inicie sesión nuevamente.",
        403 to "No tiene permisos para realizar esta acción.",
        404 to "El recurso solicitado no fue encontrado.",
        408 to "La solicitud ha tardado demasiado. Intente nuevamente.",
        409 to "Los datos fueron modificados por otro usuario. Recargue e intente nuevamente.",
        422 to "Los datos enviados no pudieron ser procesados.",
        429 to "Demasiadas solicitudes. Espere un momento e intente nuevamente.",
        500 to "Error interno del servidor. Intente más tarde.",
        502 to "El servidor no está disponible temporalmente.",
        503 to "Servicio no disponible. Intente más tarde.",
        504 to "El servidor no responde. Intente más tarde.",
    )

    private val errorCodes = mapOf(
        // Concurrencia
        "CONCURRENCY_CONFLICT" to "El registro fue modificado por otro usuario. Recargue los datos e intente nuevamente.",

        // Auth
        "AUTH_INVALID_CREDENTIALS" to "Credenciales inválidas.",
        "AUTH_TOKEN_EXPIRED" to "Su sesión ha expirado. Inicie sesión nuevamente.",
        "AUTH_TOKEN_INVALID" to "Token inválido.",
        "AUTH_REFRESH_NOT_FOUND" to "Sesión no encontrada. Inicie sesión nuevamente.",
        "AUTH_REFRESH_INVALID" to "Sesión inválida. Inicie sesión nuevamente.",
        "AUTH_SESSION_NOT_FOUND" to "Sesión no encontrada o expirada.",
        "AUTH_SESSION_DEVICE_MISMATCH" to "La sesión no pertenece a este dispositivo.",
        "AUTH_SESSION_NETWORK_CHANGED" to "La sesión fue invalidada por cambio de red. Inicie sesión nuevamente.",
        "AUTH_ROL_INVALIDO" to "Rol inválido.",
        "AUTH_INVALID_ROLE" to "Rol inválido para este flujo de autenticación.",
        "AUTH_PASSWORD_INVALID" to "Contraseña incorrecta.",
        "AUTH_SESSION_USER_INACTIVE" to "El usuario asociado a esta sesión está inactivo.",
        "AUTH_USER_NOT_IDENTIFIED" to "No se pudo identificar al usuario.",
        "AUTH_PROFESOR_NOT_IDENTIFIED" to "No se pudo identificar al profesor.",
        "AUTH_ESTUDIANTE_NOT_IDENTIFIED" to "No se pudo identificar al estudiante.",

        // Usuarios
        "DNI_DUPLICADO" to "Ya existe un usuario con ese DNI.",
        "EMAIL_DUPLICADO" to "Ya existe un usuario con ese correo electrónico.",
        "ROL_INVALIDO" to "Rol no válido.",
        "USUARIO_NOT_FOUND" to "No se encontró el usuario solicitado.",
        "USUARIO_ID_INVALIDO" to "ID de usuario inválido.",
        "ESTUDIANTE_NOT_FOUND" to "No se encontró el estudiante solicitado.",
        "PROFESOR_NOT_FOUND" to "No se encontró el profesor solicitado.",
        "DIRECTOR_NOT_FOUND" to "No se encontró el director solicitado.",
        "APODERADO_NOT_FOUND" to "No se encontró el apoderado solicitado.",
        "APODERADO_YA_ASIGNADO" to "El apoderado ya está asignado a este estudiante.",
        "SEDE_REQUIRED" to "Debe seleccionar una sede.",
        "PROFESOR_TUTOR_SIN_REEMPLAZO" to "No se puede quitar al profesor como tutor sin asignar un reemplazo.",
        "DUPLICATE_NAME_MATCH" to "Ya existe un usuario con nombre y apellido similares en esta sede.",
        "GRADO_INVALIDO" to "Grado inválido.",
        "ESTUDIANTE_SALON_NOT_FOUND" to "No se encontró la asignación de salón para este estudiante.",
        "MOTIVO_RETIRO_INVALIDO" to "Motivo de retiro inválido.",
        "INV-U01" to "El estudiante ya tiene un salón activo asignado para este año.",
        "PROFESOR_CURSO_NOT_FOUND" to "No se encontró la asignación de profesor a este curso.",
        "PROFESOR_CURSO_YA_INACTIVO" to "La asignación del profesor a este curso ya está inactiva.",
        "INV_AS06_TUTOR_PLENO_ASIGNACION" to "La asignación en un salón de tutor pleno debe quedar marcada como tutor.",
        "PERIODOACADEMICO_TRANSICION_INVALIDA" to "Transición de estado del periodo académico inválida.",

        // Horarios
        "HORARIO_NOT_FOUND" to "No se encontró el horario solicitado.",
        "HORARIO_DIA_INVALIDO" to "Día de la semana inválido (debe ser 1-7).",
        "HORARIO_ID_MISMATCH" to "El ID de la URL no coincide con el ID del DTO.",
        "HORARIO_USUARIO_REG_REQUERIDO" to "El parámetro usuarioReg es requerido.",
        "HORARIO_USUARIO_MOD_REQUERIDO" to "El parámetro usuarioMod es requerido.",
        "HORARIO_ACCESS_DENIED" to "No tiene acceso a este horario.",
        "HORARIO_RANGO_INVALIDO" to "El rango horario es inválido.",
        "HORARIO_DURACION_INVALIDA" to "La duración del horario es inválida.",
        "HORARIO_SIN_ESTUDIANTES" to "El horario no tiene estudiantes asignados.",
        "HORARIO_CRUCE_SALON" to "El horario se cruza con otro horario existente en el mismo salón.",
        "HORARIO_CRUCE_PROFESOR" to "El profesor ya tiene un horario asignado en ese mismo rango.",
        "HORARIO_CRUCE_ESTUDIANTE" to "Un estudiante ya tiene un horario asignado en ese mismo rango.",
        "HORARIO_PROFESOR_NOT_ASSIGNED" to "El profesor no está asignado a este horario.",
        "ESTUDIANTE_NO_ASIGNADO" to "El estudiante no está asignado a este horario.",
        "INV_AS01_TUTOR_PLENO" to "En este salón (tutor pleno), el profesor del horario debe ser el tutor asignado.",
        "INV_AS02_PROFESOR_CURSO" to "El profesor no tiene asignación activa a este curso. Asigne primero el curso al profesor en Usuarios.",
        "SALON_TUTOR_PLENO_CON_HORARIOS" to "No se puede eliminar el salón porque tiene horarios activos en modo tutor pleno.",

        // Cursos
        "CURSO_NOT_FOUND" to "No se encontró el curso solicitado.",
        "CURSO_DUPLICADO" to "Ya existe un curso con ese nombre.",
        "CURSO_CON_HORARIOS_ACTIVOS" to "No se puede eliminar el curso porque tiene horarios activos.",

        // Salones
        "SALON_NOT_FOUND" to "No se encontró el salón solicitado.",
        "PROFESOR_SALON_YA_ASIGNADO" to "El profesor ya tiene un salón asignado. Debe actualizar la asignación existente.",
        "PROFESOR_SALON_NOT_FOUND" to "No se encontró una asignación de salón para este profesor.",
        "SALON_DUPLICADO" to "Ya existe un salón con ese nombre.",
        "SALON_YA_TIENE_TUTOR" to "El salón ya tiene un tutor asignado.",
        "SALON_SIN_ESTUDIANTES" to "El salón no tiene estudiantes asignados.",
        "SALON_CON_HORARIOS_DATOS_INCOMPLETOS" to "El salón tiene horarios con datos incompletos.",
        "SALON_DESTINO_IGUAL_ORIGEN" to "El salón de destino no puede ser igual al de origen.",

        // Contenido
        "CONTENIDO_NOT_FOUND" to "No se encontró el contenido solicitado.",
        "CONTENIDO_DUPLICADO" to "Ya existe contenido para este horario.",
        "CONTENIDO_ACCESS_DENIED" to "No tiene acceso a este contenido.",
        "SEMANA_NOT_FOUND" to "No se encontró la semana solicitada.",
        "SEMANA_ACCESS_DENIED" to "No tiene acceso a esta semana.",
        "ARCHIVO_NOT_FOUND" to "No se encontró el archivo solicitado.",
        "ARCHIVO_ACCESS_DENIED" to "No tiene acceso a este archivo.",
        "TAREA_NOT_FOUND" to "No se encontró la tarea solicitada.",
        "TAREA_ACCESS_DENIED" to "No tiene acceso a esta tarea.",
        "TAREA_PERIODO_CERRADO" to "No se puede modificar la tarea porque el periodo está cerrado.",

        // Calificaciones
        "EVALUACION_NOT_FOUND" to "No se encontró la evaluación solicitada.",
        "EVALUACION_TIPO_SIN_CAMBIO" to "La evaluación ya es del tipo solicitado.",
        "EVALUACION_TIPO_INVALIDO" to "Tipo de evaluación inválido.",
        "EVALUACION_PESO_INVALIDO" to "El peso está fuera del rango válido.",
        "EVALUACION_NOTA_INVALIDA" to "La nota está fuera del rango válido.",
        "EVALUACION_ACCESS_DENIED" to "No tiene acceso a esta evaluación.",
        "EVALUACION_EDIT_WINDOW_EXCEEDED" to "Se venció la ventana de edición para esta evaluación.",
        "EVALUACION_PERIODO_CERRADO" to "No se puede modificar la evaluación porque el periodo está cerrado.",
        "EVALUACION_PESO_EXCEDIDO" to "El peso total de las evaluaciones excede el máximo permitido.",
        "NOTA_NOT_FOUND" to "No se encontró la nota solicitada.",
        "PERIODO_NOT_FOUND" to "No se encontró el periodo solicitado.",
        "PERIODO_ACCESS_DENIED" to "No tiene acceso a este periodo.",
        "PERIODO_SEMANA_RANGO_INVALIDO" to "La semana de fin debe ser mayor o igual a la semana de inicio.",
        "PERIODO_NO_CERRADO" to "El periodo aún no está cerrado.",
        "CALIFICACION_TRANSICION_INVALIDA" to "Transición de estado de calificación inválida.",

        // Grupos
        "GRUPO_NOT_FOUND" to "No se encontró el grupo solicitado.",
        "GRUPO_ESTUDIANTE_NOT_FOUND" to "Estudiante no encontrado en este grupo.",
        "GRUPO_MAX_MINIMO" to "El máximo de estudiantes por grupo debe ser al menos 1.",
        "GRUPO_EVALUACION_NO_GRUPAL" to "Esta evaluación no es grupal.",
        "GRUPO_LIMITE_ALCANZADO" to "Se alcanzó el límite de miembros del grupo.",
        "GRUPO_NOMBRE_DUPLICADO" to "El estudiante ya pertenece a un grupo.",

        // Permisos
        "VISTA_NOT_FOUND" to "No se encontró la vista solicitada.",
        "VISTA_RUTA_DUPLICADA" to "Ya existe una vista con esta ruta.",
        "PERMISO_USUARIO_NOT_FOUND" to "No se encontró el permiso de usuario.",
        "PERMISO_USUARIO_DUPLICADO" to "Este usuario ya tiene un permiso configurado para ese rol.",
        "PERMISO_ROL_NOT_FOUND" to "No se encontró el permiso de rol.",
        "PERMISO_ROL_DUPLICADO" to "Este rol ya tiene un permiso configurado.",
        "ROL_NOT_FOUND" to "No se encontró el rol solicitado.",
        "CAPABILITY_CODIGO_EXISTS" to "Ya existe una capability con ese código.",
        "CAPABILITY_NOT_FOUND" to "No se encontró la capability solicitada.",
        "CAPABILITY_IN_USE" to "La capability está en uso y no puede eliminarse.",

        // Asistencia
        "ASISTENCIA_HORARIO_NOT_FOUND" to "No se encontró el horario de asistencia.",
        "ASISTENCIA_HORARIO_ACCESS_DENIED" to "No tiene acceso a este horario.",
        "ASISTENCIA_PAYLOAD_INVALIDO" to "Estructura de datos inválida.",
        "ASISTENCIA_FIRMA_INVALIDA" to "Firma inválida.",
        "ASISTENCIA_SEDE_NOT_FOUND" to "SedeId no encontrado en el token.",
        "ASISTENCIA_JUSTIFICACION_ERROR" to "Error al guardar la justificación.",
        "SEDE_NO_ENCONTRADA" to "La sede no existe o está inactiva.",
        "ASISTENCIA_DNI_NOT_FOUND" to "DNI no encontrado en el token.",
        "DNI_COLISION_CROSS_TABLE" to "El DNI corresponde simultáneamente a un profesor y un estudiante.",
        "PROFESOR_INACTIVO" to "El profesor está inactivo.",
        "ESTUDIANTE_INACTIVO" to "El estudiante está inactivo.",
        "ASISTENTE_ADMIN_NO_ENCONTRADO" to "No se encontró el asistente administrativo.",
        "ASISTENTE_ADMIN_INACTIVO" to "El asistente administrativo está inactivo.",
        "TIPO_PERSONA_INVALIDO" to "Tipo de persona inválido.",
        "ASISTENCIA_RANGO_INVALIDO" to "El rango de fechas es inválido.",
        "ASISTENCIA_FECHA_FUTURA" to "La fecha no puede ser posterior a hoy.",
        "ASISTENCIA_FECHA_ANTERIOR_PERIODO" to "La fecha es anterior al inicio del periodo.",
        "ASISTENCIA_FECHA_DIA_INCORRECTO" to "La fecha no corresponde al día de la semana del horario.",
        "ASISTENCIA_MOTIVO_RECUPERACION_INSUFICIENTE" to "El motivo de la clase de recuperación debe tener al menos 10 caracteres.",
        "REPORTE_TENDENCIA_RANGO_INVALIDO" to "El rango de tendencia debe ser 'semana' o 'mes'.",
        "ASISTENCIA_ESTUDIANTE_DUPLICADO" to "Hay un estudiante repetido en la lista de asistencia a guardar.",
        "ASISTENCIA_ESTUDIANTE_NO_MATRICULADO" to "El estudiante no está matriculado en este curso.",
        "ASISTENCIA_SIN_ENTRADA" to "No se registró la entrada del estudiante.",
        "ASISTENCIA_YA_COMPLETA" to "La asistencia ya está completa.",
        "ASISTENCIA_NO_ENCONTRADA" to "No se encontró la asistencia solicitada.",
        "ASISTENCIA_DUPLICADA" to "Ya existe una asistencia registrada.",
        "ASISTENCIA_CONCURRENCIA" to "La asistencia fue modificada por otro usuario. Recargue e intente nuevamente.",
        "HORA_SALIDA_INVALIDA" to "La hora de salida es inválida.",
        "ASISTENCIA_MES_CERRADO" to "No se puede modificar la asistencia porque el mes está cerrado.",
        "INV-AC03" to "Todos los periodos del nivel y año están cerrados para asistencia por curso.",
        "ASISTENCIA_ACCION_NO_MANEJADA" to "Acción de asistencia no reconocida.",
        "CIERRE_FECHA_FUTURA" to "La fecha de cierre no puede ser posterior a hoy.",
        "CIERRE_OBSERVACION_INSUFICIENTE" to "La observación del cierre es insuficiente.",
        "CIERRE_NO_ENCONTRADO" to "No se encontró el cierre solicitado.",
        "CIERRE_CONCURRENCIA" to "El cierre fue modificado por otro usuario. Recargue e intente nuevamente.",
        "INV-AD06_JUSTIFICACION_PROFESOR_REQUIERE_ADMIN" to "Solo un administrador puede justificar la asistencia de un profesor.",
        "JUSTIFICACION_FECHAS_FUERA_DE_ANIO" to "Las fechas de la justificación están fuera del año escolar.",
        "JUSTIFICACION_ASISTENCIA_COMPLETA" to "No se puede justificar una asistencia ya completa.",
        "JUSTIFICACION_DOCUMENTO_VACIO" to "Debe adjuntar un documento de justificación.",
        "JUSTIFICACION_DOCUMENTO_EXCEDE_TAMANO" to "El documento excede el tamaño máximo permitido.",
        "JUSTIFICACION_FORMATO_NO_PERMITIDO" to "Formato de documento no permitido.",
        // Justificación de inasistencia (autoservicio Secundaria)
        "JUSTIFICACION_ASISTENCIA_NOT_FOUND" to "No se encontró la solicitud de justificación.",
        "JUSTIFICACION_ASISTENCIA_CURSO_NOT_FOUND" to "No se encontró el registro de asistencia.",
        "JUSTIFICACION_ASISTENCIA_NO_PROPIA" to "Solo puedes justificar tus propias faltas.",
        "JUSTIFICACION_ASISTENCIA_SOLO_FALTAS" to "Solo se pueden justificar registros marcados como \"Faltó\".",
        "JUSTIFICACION_ASISTENCIA_SOLO_SECUNDARIA" to "La justificación de inasistencia autoservicio solo aplica a Secundaria.",
        "JUSTIFICACION_ASISTENCIA_ACTIVA_EXISTENTE" to "Ya existe una solicitud pendiente o aprobada para esta falta.",
        "JUSTIFICACION_ASISTENCIA_YA_RESUELTA" to "La solicitud ya fue resuelta por otro usuario.",
        "JUSTIFICACION_ASISTENCIA_ACCESS_DENIED" to "No tienes acceso a esta solicitud.",

        "PERMISO_SALUD_SIN_REGISTRO_HOY" to "No hay registro de asistencia hoy para este permiso de salud.",
        "PERMISO_SALUD_SIN_ENTRADA_REGISTRADA" to "No se registró la entrada antes de solicitar el permiso.",
        "PERMISO_SALUD_SALIDA_YA_REGISTRADA" to "Ya se registró la salida por permiso de salud.",
        "PERMISO_SALUD_ACTIVO_EXISTENTE" to "Ya existe un permiso de salud activo.",
        "PERMISO_SALUD_SINTOMAS_INVALIDOS" to "Los síntomas indicados no son válidos.",
        "PERMISO_SALUD_DETALLE_REQUERIDO" to "Debe indicar un detalle para el permiso de salud.",
        "REPORTE_TIPO_PERSONA_INVALIDO" to "Tipo de persona inválido para el reporte.",
        "REPORTE_FILTRO_INVALIDO" to "Filtro de reporte inválido.",
        "REPORTE_RANGO_INVALIDO" to "El rango de fechas del reporte es inválido.",
        "REPORTE_SALON_REQUERIDO" to "Debe seleccionar un salón para el reporte.",
        "REPORTE_FORMATO_SALON_INVALIDO" to "Formato de salón inválido en el reporte.",

        // Conversaciones
        "CONVERSACION_NOT_FOUND" to "No se encontró la conversación.",
        "CONVERSACION_ACCESS_DENIED" to "No es participante de esta conversación.",

        // Blob Storage
        "BLOB_ARCHIVO_REQUERIDO" to "No se ha proporcionado un archivo.",
        "BLOB_CONTAINER_REQUERIDO" to "Debe especificar el nombre del container.",
        "BLOB_TIPO_NO_PERMITIDO" to "Tipo de archivo no permitido.",
        "BLOB_TAMANO_EXCEDIDO" to "El archivo excede el tamaño máximo permitido.",
        "BLOB_NO_SNAPSHOT" to "No se encontró la versión del archivo solicitada.",

        // Videoconferencia
        "VIDEOCONF_ROOM_NAME_REQUIRED" to "Debe indicar el nombre de la sala de videoconferencia.",
        "VIDEOCONF_ROOM_NAME_INVALID" to "El nombre de sala no tiene un formato válido.",
        "VIDEOCONF_HORARIO_NOT_FOUND" to "No se encontró el horario de esta sala.",
        "VIDEOCONF_ACCESS_DENIED" to "No tienes acceso a esta sala.",
        "VIDEOCONF_FUERA_DE_HORARIO" to "La sala no está disponible fuera del horario de clase.",
        "VIDEOCONF_SALA_NO_HABILITADA" to "El profesor aún no habilitó la sala.",
        "VIDEOCONF_MOTIVO_REQUIRED" to "El motivo es requerido para habilitar la sala fuera de horario.",

        // Eventos y Notificaciones
        "EVENTO_NOT_FOUND" to "No se encontró el evento solicitado.",
        "TIPO_INVALIDO" to "Tipo inválido.",
        "RANGO_FECHAS_INVALIDO" to "El rango de fechas es inválido.",
        "NOTIFICACION_NOT_FOUND" to "No se encontró la notificación solicitada.",
        "PRIORIDAD_INVALIDA" to "Prioridad inválida.",
        "REPORTE_NOT_FOUND" to "No se encontró el reporte solicitado.",
        "REPORTE_TIPO_INVALIDO" to "Tipo de reporte inválido.",
        "REPORTE_ESTADO_INVALIDO" to "Estado de reporte inválido.",
        "REQUEST_VACIO" to "La solicitud no puede estar vacía.",

        // Sistema — error tracking y telemetría
        "ERROR_GROUP_NOT_FOUND" to "No se encontró el grupo de errores solicitado.",
        "INV-ET07_ESTADO_INVALIDO" to "Transición de estado del reporte inválida.",
        "INV-ET07_ROW_VERSION_STALE" to "El reporte fue modificado por otro usuario. Recargue e intente nuevamente.",
        "BACKFILL_RUNNING" to "Hay una operación de mantenimiento en curso. Intente más tarde.",
        "TELEMETRY_BUNDLE_TOO_LARGE" to "El paquete de telemetría excede el tamaño máximo permitido.",
        "IDEMPOTENCIA_EN_CURSO" to "La operación sigue en proceso en el servidor. Verifique antes de volver a intentarla.",
        "IDEMPOTENCIA_CLAVE_INVALIDA" to "La solicitud no pudo identificarse. Intente nuevamente.",
        "RATE_LIMIT_EXCEEDED" to "Demasiadas solicitudes. Espere un momento e intente nuevamente.",
        "SERVICE_SATURATED" to "El servidor está saturado. Intente nuevamente en unos minutos.",
        "DATABASE_UNAVAILABLE" to "La base de datos no responde. Intente nuevamente en unos minutos.",
        "BLOB_STORAGE_UNAVAILABLE" to "No se pueden cargar archivos en este momento: el almacenamiento no responde. Intente nuevamente en unos minutos.",

        // Contraseñas (PasswordPolicy)
        "PASSWORD_TOO_SHORT" to "La contraseña debe tener al menos 6 caracteres.",
        "PASSWORD_TOO_LONG" to "La contraseña no puede superar los 100 caracteres.",

        // Ver como
        "ADMIN_VER_COMO_MUTACION_NO_AUTORIZADA" to "Estás viendo como otro usuario en modo solo lectura: no puedes modificar datos desde esta vista.",
        "ADMIN_VER_COMO_ID_INVALIDO" to "El usuario seleccionado para \"Ver como\" no es válido.",
        "ADMIN_VER_COMO_ROL_INVALIDO" to "Solo se puede ver como un profesor o un estudiante.",

        // Tareas enlazadas a evaluaciones
        "TAREA_MODALIDAD_ENLAZADA" to "La modalidad de una tarea con evaluación enlazada la define la evaluación. Cámbiala en Calificaciones.",
        "TAREA_EVALUACION_NO_APLICA" to "Esta tarea no admite una evaluación enlazada.",
        "EVALUACION_TAREA_INVALIDA" to "La tarea indicada no es válida para esta evaluación.",
        "EVALUACION_TAREA_YA_ENLAZADA" to "La tarea ya está enlazada a otra evaluación.",

        // Otros
        "VIDEOCONF_APERTURA_NO_VIGENTE" to "La sala no está abierta en este momento.",
        "VIDEOCONF_INTERVALO_INVALIDO" to "El intervalo de apertura requiere inicio y fin, con el fin posterior al inicio.",
        "DNI_RESERVADO_NO_DISPONIBLE" to "Ese DNI está reservado y no puede usarse.",
        "PROFESOR_CURSO_HORARIOS_VIVOS" to "El profesor aún tiene horarios activos de este curso.",
        "CROSSCHEX_SYNC_EN_CURSO" to "Ya hay una sincronización con el biométrico en curso. Espere a que termine.",
        "PERIODOACADEMICO_NOT_FOUND" to "No se encontró el período académico.",
        "TIPO_PERSONA_INVALID" to "Tipo de persona inválido.",

        // Genéricos
        "ACCESS_DENIED" to "No tiene acceso a este recurso.",
        "VALIDATION_ERROR" to "Los datos enviados no son válidos.",
        "RESOURCE_NOT_FOUND" to "El recurso solicitado no fue encontrado.",
        "DUPLICATE_RESOURCE" to "Ya existe un registro con esos datos.",
    )

    fun resolveByCode(errorCode: String?): String? =
        errorCode?.let { code -> errorCodes[code] ?: errorCodes[code.uppercase()] }

    fun resolveByHttpStatus(statusCode: Int): String? =
        httpMessages[statusCode]
}
