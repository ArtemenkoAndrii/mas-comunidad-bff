package com.mashome.domain.identity

import com.mashome.domain.community.CommunityId
import io.quarkus.security.credential.Credential
import java.security.Principal
import java.time.Instant


class Guest : Principal {
    override fun getName() = "Guest"
}

data class GuestAccess(
    val id: GuestAccessId,
    val hash: GuestTokenHash,
    val communityId: CommunityId,
    val expiresAt: Instant,
    val revoked: Boolean
)

@JvmInline
value class GuestAccessId(val value: String)

@JvmInline
value class GuestToken(val value: String): Credential

@JvmInline
value class GuestTokenHash(val value: String): Credential

sealed class GuestAccessResult() {
    data class Success(val value: GuestAccess) : GuestAccessResult()
    object Revoked : GuestAccessResult()
    object Expired : GuestAccessResult()
    object NotFound : GuestAccessResult()
}