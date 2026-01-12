package com.mashome.domain.identity

import com.mashome.common.Email
import com.mashome.common.isUUID
import com.mashome.domain.community.CommunityId
import com.mashome.domain.user.User
import com.mashome.domain.user.UserId
import io.quarkus.runtime.annotations.RegisterForReflection
import io.quarkus.security.credential.Credential
import java.security.Principal


@RegisterForReflection
data class AuthMeResponse(
    val authenticated: Boolean,
    val principalId: String?,
    val principalName: String?,
    val communityId: String?,
    val communityName: String?,
    val roles: Set<String>,
    val permissions: Set<String>
)

@RegisterForReflection
data class Identity(
    val id: IdentityId,
    val userId: UserId,
    val communityId: CommunityId,
    val email: Email,
    val displayName: String,
    val role: User.Role
) : Principal {
    override fun getName(): String = displayName
}

@RegisterForReflection
@JvmInline
value class IdentityId(val value: String) {
    init {
        require(value.isUUID()) { "IdentityId should be UUID value" }
    }

    companion object {
        fun fromStringOrNull(value: String): IdentityId? =
            try {
                IdentityId(value)
            } catch (_: Exception) {
                null
            }
    }
}

@JvmInline
value class Password(val value: String)

@JvmInline
value class IdToken(val value: String): Credential

@JvmInline
value class SessionCookie(val value: String): Credential

sealed class IdentityResult() {
    data class EmailAlreadyExists(val email: Email) : IdentityResult()
    data class EmailNotFound(val email: Email) : IdentityResult()
    object AuthFailed : IdentityResult()

    data class Success(val value: Identity) : IdentityResult()
}

sealed class SessionCookieResult() {
    object AuthFailed : SessionCookieResult()
    data class Success(val value: SessionCookie) : SessionCookieResult()
}