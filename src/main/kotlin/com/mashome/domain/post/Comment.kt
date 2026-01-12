package com.mashome.domain.post

import com.mashome.common.isUUID
import com.mashome.domain.user.UserId
import io.quarkus.runtime.annotations.RegisterForReflection
import java.time.Instant


sealed interface CommentResult<out T> {
    data class Success<T>(val value: T) : CommentResult<T>
    sealed interface Error : CommentResult<Nothing> {
        data class IllegalAttribute(val name: String) : Error
        data object Forbidden : Error
        data object NotFound : Error
    }
}

@RegisterForReflection
data class Comment(
    val id: CommentId,
    val parentId: CommentId?,
    val postId: PostId,
    val authorId: UserId,
    val authorName: String,
    val text: String,
    val attachments: List<Attachment>,
    val createdAt: Instant,
    val updatedAt: Instant
)

@RegisterForReflection
@JvmInline
value class CommentId(val value: String) {
    init {
        require(value.isUUID()) { "CommentId should be UUID value" }
    }

    companion object {
        fun fromStringOrNull(value: String): CommentId? =
            try {
                CommentId(value)
            } catch (_: Exception) {
                null
            }
    }
}
