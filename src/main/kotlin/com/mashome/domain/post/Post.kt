package com.mashome.domain.post

import com.mashome.common.URL
import com.mashome.common.isUUID
import com.mashome.domain.asset.Asset.Type
import com.mashome.domain.asset.AssetId
import com.mashome.domain.community.CommunityId
import com.mashome.domain.user.UserId
import io.quarkus.runtime.annotations.RegisterForReflection
import java.time.Instant

sealed interface PostResult<out T> {
    data class Success<T>(val value: T) : PostResult<T>
    sealed interface Error : PostResult<Nothing> {
        data class IllegalAttribute(val name: String) : Error
        data object Forbidden : Error
        data object NotFound : Error
    }
}

@RegisterForReflection
data class Post(
    val id: PostId,
    val communityId: CommunityId,
    val authorId: UserId,
    val type: Type,
    val title: String,
    val text: String,
    val attachments: List<Attachment>,
    val status: Status,
    val createdAt: Instant,
    val updatedAt: Instant,
    val tags: List<String>,
    val assigneeId: UserId?
) {
    lateinit var authorName: String

    enum class Type { ISSUE, QUESTION }
    enum class Status { NEW, IN_PROGRESS, CLOSED }
}

@RegisterForReflection
data class Attachment(
    val id: AttachmentId,
    val assetId: AssetId
) {
    lateinit var type: Type
    lateinit var name: String
    var url: URL = URL("")
}

@RegisterForReflection
@JvmInline
value class PostId(val value: String) {
    init {
        require(value.isUUID()) { "PostId should be UUID value" }
    }

    companion object {
        fun fromStringOrNull(value: String): PostId? =
            try {
                PostId(value)
            } catch (_: Exception) {
                null
            }
    }
}

@RegisterForReflection
@JvmInline
value class AttachmentId(val value: String) {
    init {
        require(value.isUUID()) { "PostId should be UUID value" }
    }

    companion object {
        fun fromStringOrNull(value: String): AttachmentId? =
            try {
                AttachmentId(value)
            } catch (_: Exception) {
                null
            }
    }
}
