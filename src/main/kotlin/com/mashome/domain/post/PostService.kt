package com.mashome.domain.post

import com.mashome.common.nextId
import com.mashome.domain.asset.AssetResult
import com.mashome.domain.asset.AssetService
import com.mashome.domain.community.Community
import com.mashome.domain.community.CommunityId
import com.mashome.domain.community.CommunityResult
import com.mashome.domain.community.CommunityService
import com.mashome.domain.identity.Identity
import com.mashome.domain.user.UserException
import com.mashome.domain.user.UserId
import com.mashome.domain.user.UserResult
import com.mashome.domain.user.UserService
import io.quarkus.security.identity.SecurityIdentity
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

@ApplicationScoped
class PostService @Inject constructor(
    val repository: PostRepository,
    val communityService: CommunityService,
    val userService: UserService,
    val assetService: AssetService,
    val securityIdentity: SecurityIdentity
) {
    private val userCache = ConcurrentHashMap<UserId, String>()

    suspend fun getById(id: PostId): PostResult<Post> {
        val result = repository.getById(id)

        return if (result == null) {
            PostResult.Error.NotFound
        } else {
            PostResult.Success(enrich(result))
        }
    }

    suspend fun list(
        communityId: CommunityId,
        type: Post.Type? = null
    ): PostResult<List<Post>> {
        val result = repository.list(communityId, type)
        val enrichedResult = result.map { enrich(it) }.toList()
        return PostResult.Success(enrichedResult)
    }

    suspend fun create(command: CreatePostCommand): PostResult<Post> {
        val validCommunity = validCommunityOrNull(command.communityId)
            ?: return PostResult.Error.IllegalAttribute("communityId")

        val now = Instant.now()
        val newPost = Post(
            id = PostId(nextId()),
            communityId = validCommunity.id,
            authorId = command.authorId,
            type = command.type,
            title = command.title,
            text = command.text,
            status = Post.Status.NEW,
            createdAt = now,
            updatedAt = now,
            tags = command.tags,
            assigneeId = null,
            attachments = createAttachments(command.attachments),
        )

        repository.save(newPost)

        enrich(newPost)

        return PostResult.Success(newPost)
    }

    suspend fun update(command: UpdatePostCommand): PostResult<Post> {
        val originalPost = repository.getById(command.postId)
            ?: return PostResult.Error.NotFound

        if (originalPost.authorId != currentUserId()) {
            return PostResult.Error.Forbidden
        }

        val patchedPost = originalPost.copy(
            title = command.title.getValueOr(originalPost.title)!!,
            text = command.text.getValueOr(originalPost.text)!!,
            status = command.status.getValueOr(originalPost.status)!!,
            tags = command.tags.getValueOr(originalPost.tags) ?: emptyList(),
            assigneeId = command.assigneeId.getValueOr(originalPost.assigneeId)
        )

        repository.save(patchedPost)

        enrich(patchedPost)

        return PostResult.Success(patchedPost)
    }

    suspend fun delete(id: PostId): PostResult<Unit> {
        repository.delete(id)
        return PostResult.Success(Unit)
    }

    suspend fun addAttachments(command: CreateAttachmentsCommand): PostResult<Post> {
        val originalPost = repository.getById(command.postId!!)
            ?: return PostResult.Error.NotFound

//        if (originalPost.authorId != currentUserId()) {
//            return PostResult.Error.Forbidden
//        }

        val newAttachments = createAttachments(command)

        val patchedPost = originalPost.copy(
            attachments = originalPost.attachments + newAttachments
        )

        repository.save(patchedPost)

        enrich(patchedPost)

        return PostResult.Success(patchedPost)
    }

    suspend fun removeAttachments(command: RemoveAttachmentsCommand): PostResult<Post> {
        val originalPost = repository.getById(command.postId)
            ?: return PostResult.Error.NotFound

        if (originalPost.authorId != currentUserId()) {
            return PostResult.Error.Forbidden
        }

        val originalAttachments = originalPost.attachments
        val remainAttachments = originalAttachments.toMutableList()

        command.attachments.map { att ->
            originalAttachments
                .filter { it.id == att }
                .forEach {
                    assetService.delete(it.assetId)
                    remainAttachments.remove(it)
                }
        }

        val patchedPost = originalPost.copy(
            attachments = remainAttachments
        )

        repository.save(patchedPost)

        enrich(patchedPost)

        return PostResult.Success(patchedPost)
    }

    private suspend fun createAttachments(command: CreateAttachmentsCommand): List<Attachment> =
        command.assets.map {
            Attachment(
                id = AttachmentId(nextId()),
                assetId = (assetService.create(it) as AssetResult.Success).value.id
            )
        }.toList()

    private suspend fun validCommunityOrNull(id: CommunityId): Community? =
        (communityService.getById(id) as? CommunityResult.Success)?.value

    private fun currentUserId(): UserId {
        val identity = securityIdentity.principal as? Identity
            ?: throw UserException("Missing userId in security context")

        return identity.userId
    }

    private suspend fun enrich(post: Post): Post {
        if (userCache[post.authorId] == null) {
            val name = (userService.getById(post.authorId) as? UserResult.Success)?.value?.displayName
            userCache[post.authorId] = name ?: UNKNOWN
        }

        post.authorName = userCache[post.authorId] ?: UNKNOWN

        post.attachments.forEach {
            val asset = assetService.getById(it.assetId)
            if (asset is AssetResult.Success) {
                it.name = asset.value.name
                it.type = asset.value.type
                it.url = asset.value.url
            }
        }

        return post
    }

    companion object {
        const val UNKNOWN = "unknown"
    }
}
