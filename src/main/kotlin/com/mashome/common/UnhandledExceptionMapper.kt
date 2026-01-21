package com.mashome.common

import io.quarkus.logging.Log
import jakarta.inject.Singleton
import jakarta.ws.rs.WebApplicationException
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import jakarta.ws.rs.ext.ExceptionMapper
import jakarta.ws.rs.ext.Provider

@Provider
@Singleton
class UnhandledExceptionMapper : ExceptionMapper<Throwable> {
    override fun toResponse(e: Throwable): Response {
        if (e is WebApplicationException) {
            return e.response
        }

        Log.error("Internal server error".trimIndent(), e)

        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
            .type(MediaType.APPLICATION_JSON)
            .entity(mapOf("error" to mapOf("code" to "INTERNAL_ERROR", "message" to "Unexpected server error")))
            .build()
    }
}

fun buildBadRequest(message: String): Response {
    val body = mapOf(
        "error" to mapOf(
            "code" to "Invalid request",
            "message" to message
        )
    )

    return Response
        .status(Response.Status.BAD_REQUEST)
        .entity(body)
        .build()
}

fun buildNotFound(message: String): Response {
    val body = mapOf(
        "error" to mapOf(
            "code" to "Resource not found",
            "message" to message
        )
    )

    return Response
        .status(Response.Status.NOT_FOUND)
        .entity(body)
        .build()
}

fun buildOk(body: Any): Response =
    Response
        .status(Response.Status.OK)
        .entity(body)
        .build()
