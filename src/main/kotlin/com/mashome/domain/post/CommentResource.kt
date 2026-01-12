package com.mashome.domain.post

import com.mashome.common.URL
import com.mashome.common.buildBadRequest
import com.mashome.common.buildNotFound
import com.mashome.common.buildOk
import com.mashome.domain.asset.Asset.Type
import com.mashome.domain.asset.AssetId
import io.quarkus.security.Authenticated
import jakarta.inject.Inject
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.DELETE
import jakarta.ws.rs.GET
import jakarta.ws.rs.PATCH
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import org.openapitools.jackson.nullable.JsonNullable

@Path("/comments")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class CommentResource @Inject constructor(
    private val commentService: CommentService
) {
    @GET
    @Path("/{id}")
    @Authenticated
    suspend fun get(@PathParam("id") id: String): Response {
        val commentId = CommentId.fromStringOrNull(id)
            ?: return buildNotFound("A comment with id '$id' was not found")

        val result = commentService.getById(commentId)

        return when (result) {
            is CommentResult.Success<Comment> -> buildOk(result.value)
            else -> buildNotFound("A comment with id '$id' was not found")
        }
    }

    @PATCH
    @Path("/{id}")
    @Authenticated
    suspend fun update(
        @PathParam("id") id: String,
        @Valid req: UpdateCommentRequest
    ): Response {
        val commentId = CommentId.fromStringOrNull(id)
            ?: return buildBadRequest("comment id is expected to be a UUID value")

        val original = (commentService.getById(commentId) as? CommentResult.Success<Comment>)?.value
            ?: return buildNotFound("Comment with id '$id' was not found")

        val patched = original.copy(
            text = req.text.orElse(original.text),
            attachments = req.attachments.orElse(original.attachments) ?: emptyList()
        )

        val result = commentService.update(patched)

        return when (result) {
            is CommentResult.Success<Comment> -> buildOk(result.value)
            else -> throw CommentException("Comment '${commentId.value}' can't be updated")
        }
    }

    @DELETE
    @Path("/{id}")
    @Authenticated
    suspend fun delete(@PathParam("id") id: String): Response {
        val commentId = CommentId.fromStringOrNull(id)
            ?: return buildBadRequest("comment id is expected to be a UUID value")

        val result = commentService.delete(commentId)
        return when (result) {
            is CommentResult.Success<Unit> -> buildOk(result.value)
            else -> throw CommentException("Comment '${commentId.value}' can't be deleted")
        }
    }
}

data class CreateCommentRequest(
    @field:NotBlank val text: String,
    val attachments: List<Attachment>? = null,
    val parentId: String? = null
)

data class UpdateCommentRequest(
    val text: JsonNullable<String> = JsonNullable.undefined(),
    val attachments: JsonNullable<List<Attachment>?> = JsonNullable.undefined()
)
