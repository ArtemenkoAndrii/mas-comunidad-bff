package com.mashome.domain.identity

import com.mashome.common.Email
import com.mashome.domain.community.CommunityId
import com.mashome.domain.user.User
import com.mashome.domain.user.UserId
import io.quarkus.runtime.annotations.RegisterForReflection
import io.quarkus.security.credential.Credential

@RegisterForReflection
data class UserIdentity(
    override val id: IdentityId,
    override val communityId: CommunityId,
    val userId: UserId,
    val email: Email,
    val displayName: String,
    val role: User.Role
) : HumanIdentity

@JvmInline
value class Password(val value: String)

@JvmInline
value class IdToken(val value: String): Credential

sealed class UserIdentityResult() {
    data class EmailAlreadyExists(val email: Email) : UserIdentityResult()
    data class EmailNotFound(val email: Email) : UserIdentityResult()
    object AuthFailed : UserIdentityResult()

    data class Success(val value: UserIdentity) : UserIdentityResult()
}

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
