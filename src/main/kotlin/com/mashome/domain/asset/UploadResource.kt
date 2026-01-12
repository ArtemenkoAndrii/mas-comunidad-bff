package com.mashome.domain.asset

import com.mashome.common.buildBadRequest
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import org.jboss.resteasy.reactive.RestForm
import org.jboss.resteasy.reactive.multipart.FileUpload
import java.nio.file.Files

@Path("/uploads")
@Consumes(MediaType.MULTIPART_FORM_DATA)
@Produces(MediaType.APPLICATION_JSON)
class UploadResource(
    private val service: UploadService
) {

    @POST
    @Path("/images")
    fun uploadImage(form: UploadForm): Response {
        val file = form.file

        val contentType = file.contentType()
        if (!contentType.startsWith("image/")) {
            return buildBadRequest("Only image uploads are allowed")
        }

        val path = file.uploadedFile()
        val size = Files.size(path)
        if (size > 5 * 1024 * 1024) {
            return buildBadRequest("Image size must be <= 5MB")
        }

        val bytes = Files.readAllBytes(path)
        val extension = when (contentType) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            else -> return buildBadRequest("Unsupported image type")
        }

        val url = service.uploadImage(
            bytes = bytes,
            contentType = contentType,
            extension = extension
        )

        return Response.ok(
            mapOf(
                "url" to url,
                "size" to size,
                "contentType" to contentType
            )
        ).build()
    }

    @POST
    @Path("/documents")
    fun uploadDocument(form: UploadForm): Response {
        val file = form.file

        val contentType = file.contentType()
        if (contentType != "application/pdf") {
            return buildBadRequest("Only PDF uploads are allowed")
        }

        val path = file.uploadedFile()
        val size = Files.size(path)
        if (size > 10 * 1024 * 1024) {
            return buildBadRequest("PDF size must be <= 10MB")
        }

        val bytes = Files.readAllBytes(path)

        val url = service.uploadDocument(
            bytes = bytes,
            contentType = contentType,
            "pdf"
        )

        return Response.ok(
            mapOf(
                "url" to url,
                "size" to size,
                "contentType" to contentType
            )
        ).build()
    }
}

class UploadForm {
    @RestForm("file")
    lateinit var file: FileUpload
}
