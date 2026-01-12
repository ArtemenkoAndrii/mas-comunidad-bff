package com.mashome.domain.post

import com.mashome.common.URL
import com.mashome.common.buildBadRequest
import com.mashome.common.buildNotFound
import com.mashome.common.buildOk
import com.mashome.common.enumFromStringOrNull
import com.mashome.common.toPatchField
import com.mashome.domain.asset.Asset.Type
import com.mashome.domain.asset.CreateAssetCommand
import com.mashome.domain.community.CommunityId
import com.mashome.domain.identity.Identity
import com.mashome.domain.security.SecurityRoles
import com.mashome.domain.user.UserId
import io.quarkus.security.Authenticated
import io.quarkus.security.identity.SecurityIdentity
import jakarta.annotation.security.RolesAllowed
import jakarta.inject.Inject
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.DELETE
import jakarta.ws.rs.GET
import jakarta.ws.rs.PATCH
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import org.openapitools.jackson.nullable.JsonNullable

@Path("/posts")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class PostResource @Inject constructor(
    private val service: PostService,
    private val commentService: CommentService,
    private val securityIdentity: SecurityIdentity
) {
    @GET
    @Authenticated
    suspend fun list(@QueryParam("communityId") @NotBlank communityIdRaw: String,
                          @QueryParam("type") typeRaw: String): Response {
        val communityId = CommunityId.fromStringOrNull(communityIdRaw)
            ?: return buildBadRequest("communityId is a mandatory field of type UUID")

        val type = enumFromStringOrNull<Post.Type>(typeRaw)
            ?: return buildBadRequest("type should be one of ${Post.Type.entries.joinToString()}")

        val result = service.list(communityId, type) as PostResult.Success

        return buildOk(result.value)
    }

    @GET
    @Path("/{id}")
    @Authenticated
    suspend fun get(@PathParam("id") id: String): Response {
        val postId = PostId.fromStringOrNull(id)
            ?: return buildNotFound("A post with id '$id' was not found")

        val result = service.getById(postId)

        return when(result) {
            is PostResult.Success<Post> ->
                buildOk(result.value)
            else ->
                buildNotFound("A post with id '$id' was not found")
        }
    }

    @POST
    @RolesAllowed(SecurityRoles.USER, SecurityRoles.ADMIN)
    suspend fun createPost(@Valid req: CreatePostRequest): Response {
        val validCommunityId = CommunityId.fromStringOrNull(req.communityId)
            ?: return buildBadRequest("communityId is a mandatory field of type UUID")

        val validType = enumFromStringOrNull<Post.Type>(req.type)
            ?: return buildBadRequest("type should be one of ${Post.Type.entries.joinToString()}")

        val attachmentsCommand = CreateAttachmentsCommand(
            postId = null,
            assets = req.attachments?.map {
                CreateAssetCommand(
                    type = Type.valueOf(it.type),
                    name = it.name,
                    url = URL(it.url)
                )
            }
            ?: emptyList()
        )

        val command = CreatePostCommand(
            communityId = validCommunityId,
            title = req.title,
            text = req.text,
            attachments = attachmentsCommand,
            tags = req.tags ?: emptyList(),
            type = validType,
            assigneeId = req.assigneeId?.let { UserId(it) },
            authorId = (securityIdentity.principal as Identity).userId
        )

        val result = service.create(command)

        return when(result) {
            is PostResult.Success -> buildOk(result.value)
            is PostResult.Error.IllegalAttribute -> buildBadRequest("Field ${result.name} has wrong value")
            else -> throw PostException("A post can't be created")
        }
    }

    @PATCH
    @Path("/{id}")
    @RolesAllowed(SecurityRoles.USER, SecurityRoles.ADMIN)
    suspend fun updatePost(@PathParam("id") id: String, @Valid req: UpdatePostRequest): Response {
        val postId = PostId.fromStringOrNull(id)
            ?: return buildBadRequest("Post id is expected to be a UUID value")

        val command = UpdatePostCommand(
            postId = postId,
            title = req.title.toPatchField(),
            text = req.text.toPatchField(),
            status = req.status.toPatchField { enumFromStringOrNull<Post.Status>(it)!! },
            tags = req.tags.toPatchField { it ?: emptyList() },
            assigneeId = req.assigneeId.toPatchField { UserId(it) }
        )

        val result = service.update(command)

        return when (result) {
            is PostResult.Success<Post> ->
                buildOk(result.value)
            else ->
                throw PostException("Post with id '${postId.value}' can't be updated")
        }
    }

    @DELETE
    @Path("/{id}")
    @RolesAllowed(SecurityRoles.USER, SecurityRoles.ADMIN)
    suspend fun deletePost(@PathParam("id") id: String): Response {
        val postId = PostId.fromStringOrNull(id)
            ?: return buildBadRequest("Post id is expected to be a UUID value")

        val result = service.delete(postId)

        return when(result) {
            is PostResult.Success<Unit> ->
                buildOk(result.value)
            else ->
                throw PostException("Post with id '${postId.value}' can't be updated")
        }
    }

    @POST
    @Path("/{postId}/attachments")
    @RolesAllowed(SecurityRoles.USER, SecurityRoles.ADMIN)
    suspend fun addAttachment(
        @PathParam("postId") postIdRaw: String,
        @Valid req: CreatePostAttachmentRequest
    ): Response {
        val assetCommand = CreateAssetCommand(
            type = Type.valueOf(req.type),
            name = req.name,
            url = URL(req.url)
        )

        val command = CreateAttachmentsCommand(
            postId = PostId(postIdRaw),
            assets = listOf(assetCommand)
        )

        val result = service.addAttachments(command)

        return buildOk((result as PostResult.Success).value.attachments)
    }

    @DELETE
    @Path("/{postId}/attachments/{id}")
    @RolesAllowed(SecurityRoles.USER, SecurityRoles.ADMIN)
    suspend fun removeAttachment(
        @PathParam("id") attachmentIdRaw: String,
        @PathParam("postId") postIdRaw: String,
    ): Response {
        val command = RemoveAttachmentsCommand(
            postId = PostId(postIdRaw),
            attachments = listOf(AttachmentId(attachmentIdRaw))
        )

        val result = service.removeAttachments(command)

        return Response
            .status(
                if (result is PostResult.Success) {
                    Response.Status.NO_CONTENT
                } else {
                    Response.Status.NOT_FOUND
                }
            )
            .build()
    }

    @GET
    @Path("/{postId}/comments")
    @Authenticated
    suspend fun listByPost(@PathParam("postId") postIdRaw: String): Response {
        val postId = PostId.fromStringOrNull(postIdRaw)
            ?: return buildBadRequest("postId is expected to be a UUID value")

        val result = commentService.getByPostId(postId) as CommentResult.Success<List<Comment>>

        return buildOk(result.value)
    }

    @POST
    @Path("/{postId}/comments")
    @RolesAllowed(SecurityRoles.USER, SecurityRoles.ADMIN)
    suspend fun createForPost(
        @PathParam("postId") postIdRaw: String,
        @Valid req: CreateCommentRequest
    ): Response {
        val postId = PostId.fromStringOrNull(postIdRaw)
            ?: return buildBadRequest("postId is a mandatory field of type UUID")

        val parentId = req.parentId?.let {
            CommentId.fromStringOrNull(it) ?: return buildBadRequest("parentId should be a UUID if provided")
        }

        val result = commentService.create(
            postId = postId,
            text = req.text,
            attachments = req.attachments ?: emptyList(),
            parentId = parentId
        )

        return when (result) {
            is CommentResult.Success<Comment> -> buildOk(result.value)
            is CommentResult.Error.IllegalAttribute ->
                buildBadRequest("Field ${result.name} has wrong value")
            else -> throw CommentException("A comment can't be created for post '${postId.value}'")
        }
    }
}

data class CreatePostRequest(
    @field:NotBlank val communityId: String,
    @field:NotBlank val title: String,
    @field:NotBlank val text: String = "",
    @field:Pattern(regexp = "ISSUE|QUESTION")
    val type: String = "",

    val attachments: List<CreatePostAttachmentRequest>? = null,
    val tags: List<String>? = null,
    val assigneeId: String? = null
)

data class UpdatePostRequest(
    @field:NotBlank
    val title: JsonNullable<String> = JsonNullable.undefined(),
    @field:NotBlank
    val text: JsonNullable<String> = JsonNullable.undefined(),
    @field:Pattern(regexp = "NEW|IN_PROGRESS|CLOSED")
    val status: JsonNullable<String> = JsonNullable.undefined(),

    val tags: JsonNullable<List<String>?> = JsonNullable.undefined(),
    val assigneeId: JsonNullable<String> = JsonNullable.undefined(),
)

data class CreatePostAttachmentRequest(
    @field:NotBlank @field:Pattern(regexp = "IMAGE|PDF|YOUTUBE") val type: String,
    @field:NotBlank val name: String,
    @field:NotBlank val url: String
)
