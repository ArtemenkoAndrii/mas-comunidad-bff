package com.mashome.domain.user

import com.mashome.common.Email
import com.mashome.common.isUUID
import com.mashome.domain.community.CommunityId
import io.quarkus.runtime.annotations.RegisterForReflection
import java.time.Instant


sealed class UserResult {
    data class Success(val value: User) : UserResult()
    data class IllegalAttribute(val name: String) : UserResult()
    object UserNotFound : UserResult()
    object EmailAlreadyExists : UserResult()
}

@RegisterForReflection
data class User(
    val id: UserId,
    val displayName: String,
    val email: Email,
    val apartment: String,
    val avatarUrl: String?,
    val communityId: CommunityId,
    val role: Role,
    val isActive: Boolean,
    val createdBy: UserId,
    val createdAt: Instant
) {
    enum class Role { TENANT, OWNER, PRESIDENT, ADMIN }
}

@RegisterForReflection
@JvmInline
value class UserId(val value: String) {
    init {
        require(value.isUUID()) { "UserId should be UUID value" }
    }

    companion object {
        fun fromStringOrNull(value: String): UserId? =
            try {
                UserId(value)
            } catch (_: Exception) {
                null
            }
    }
}
