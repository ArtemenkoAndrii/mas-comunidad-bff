package com.mashome.domain.post

import com.mashome.domain.identity.Identity
import com.mashome.domain.user.UserException
import com.mashome.domain.user.UserId
import com.mashome.domain.user.UserResult
import com.mashome.domain.user.UserService
import io.quarkus.security.identity.SecurityIdentity
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import java.time.Instant
import java.util.*
import java.util.concurrent.ConcurrentHashMap

@ApplicationScoped
class CommentService @Inject constructor(
    val repository: CommentRepository,
    val postService: PostService,
    val userService: UserService,
    val securityIdentity: SecurityIdentity
) {
    private val userCache = ConcurrentHashMap<UserId, String>()

    suspend fun getById(id: CommentId): CommentResult<Comment> {
        val result = repository.getById(id)

        return if (result == null) {
            CommentResult.Error.NotFound
        } else {
            CommentResult.Success(enrich(result))
        }
    }

    suspend fun getByPostId(postId: PostId): CommentResult<List<Comment>> {
        val result = repository.list(postId)
        val enrichedResult = result.map { enrich(it) }.toList()
        return CommentResult.Success(enrichedResult)
    }

    suspend fun create(
                            parentId: CommentId?,
                            postId: PostId,
                            text: String,
                            attachments: List<Attachment>): CommentResult<Comment> {
        val post = (postService.getById(postId) as? PostResult.Success)
            ?: return CommentResult.Error.IllegalAttribute("postId")

        if (parentId != null) {
            repository.getById(parentId)
                ?: return CommentResult.Error.IllegalAttribute("parentId")
        }

        val now = Instant.now()

        val comment = Comment(
            id = generateId(),
            parentId = parentId,
            postId = post.value.id,
            authorId = currentIdentity().userId,
            authorName = "",
            text = text,
            attachments = attachments,
            createdAt = now,
            updatedAt = now
        )

        repository.save(comment)

        return CommentResult.Success(comment)
    }

    suspend fun update(comment: Comment): CommentResult<Comment> {
        val originalComment = repository.getById(comment.id)
            ?: return CommentResult.Error.NotFound

        if (originalComment.authorId != currentIdentity().userId) {
            return CommentResult.Error.Forbidden
        }

        val patchedComment = originalComment.copy(
            text = comment.text,
            attachments = comment.attachments,
            updatedAt = Instant.now()
        )

        repository.save(patchedComment)

        return CommentResult.Success(comment)
    }

    suspend fun delete(commentId: CommentId): CommentResult<Unit> {
        repository.delete(commentId)
        return CommentResult.Success(Unit)
    }

    private fun generateId(): CommentId = CommentId( UUID.randomUUID().toString())

    private fun currentIdentity(): Identity {
        val identity = securityIdentity.principal as? Identity
            ?: throw UserException("Missing userId in security context")

        return identity
    }

    private suspend fun enrich(comment: Comment): Comment {
        if (userCache[comment.authorId] == null) {
            val name = (userService.getById(comment.authorId) as? UserResult.Success)?.value?.displayName
            userCache[comment.authorId] = name ?: UNKNOWN
        }

        return comment.copy(
            authorName = userCache[comment.authorId] ?: UNKNOWN
        )
    }

    companion object {
        const val UNKNOWN = "unknown"
    }
}