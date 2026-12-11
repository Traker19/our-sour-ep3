package com.example.myapplication.data.remote

import retrofit2.HttpException
import java.io.IOException
import kotlinx.coroutines.CancellationException

fun apiError(error: Throwable): String {
    if (error is CancellationException) throw error
    return when (error) {
        is HttpException -> when (error.code()) {
            400 -> "Solicitud rechazada: revisa los datos o el pago simulado (HTTP 400)."
            401 -> "Sesión vencida o credenciales incorrectas. Inicia sesión (HTTP 401)."
            403 -> "Tu cuenta no tiene permisos para esta acción (HTTP 403)."
            404 -> "El recurso ya no está disponible (HTTP 404)."
            409 -> "Conflicto: revisa el stock o los datos duplicados (HTTP 409)."
            else -> "El servidor no pudo completar la operación (HTTP ${error.code()})."
        }
        is IOException -> "Sin conexión con el servidor. Revisa la red. Si estabas pagando, consulta Mis pedidos antes de intentar otra compra."
        is IllegalArgumentException -> error.message ?: "Datos inválidos."
        else -> "No se pudo completar la operación. Vuelve a intentarlo."
    }
}
