package com.mashome.domain.identity

import com.mashome.domain.community.CommunityId
import io.quarkus.runtime.annotations.RegisterForReflection
import io.quarkus.security.credential.Credential
import java.time.Instant

@RegisterForReflection
data class GuestIdentity(
    override val id: IdentityId,
    override val communityId: CommunityId
) : HumanIdentity

data class GuestAccess(
    val id: GuestAccessId,
    val hash: GuestSessionTokenHash,
    val communityId: CommunityId,
    val expiresAt: Instant,
    val revoked: Boolean
)

@JvmInline
value class GuestAccessId(val value: String)

@JvmInline
value class GuestSessionToken(val value: String): Credential

@JvmInline
value class GuestSessionTokenHash(val value: String): Credential

sealed class GuestIdentityResult() {
    data class Success(val value: GuestIdentity) : GuestIdentityResult()
    object Revoked : GuestIdentityResult()
    object Expired : GuestIdentityResult()
    object NotFound : GuestIdentityResult()
}
