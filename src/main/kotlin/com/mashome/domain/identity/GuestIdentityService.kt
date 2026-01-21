package com.mashome.domain.identity

import com.mashome.common.nextId
import com.mashome.domain.community.CommunityId
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import java.security.MessageDigest
import java.time.Instant
import java.util.*

@ApplicationScoped
class GuestIdentityService @Inject constructor(
    private val repository: GuestAccessRepository
) {
    suspend fun create(communityId: CommunityId): GuestSessionToken {
        val token = generateGuestToken()
        val guestAccess = GuestAccess(
            id = generateId(),
            hash = token.getHash(),
            communityId = communityId,
            expiresAt = Instant.now().plusSeconds(60 * 60 * 24 * 30),
            revoked = false
        )

        repository.create(guestAccess)

        return token
    }

    suspend fun verify(guestSessionToken: GuestSessionToken): GuestIdentityResult {
        val result = repository.verify(guestSessionToken.getHash())

        return when {
            result == null -> GuestIdentityResult.NotFound
            result.revoked -> GuestIdentityResult.Revoked
            result.expiresAt < Instant.now() -> GuestIdentityResult.Expired
            else -> GuestIdentityResult.Success(
                GuestIdentity(
                    id = IdentityId(nextId()),
                    communityId = result.communityId
                )
            )
        }
    }

    private fun generateId(): GuestAccessId = GuestAccessId( UUID.randomUUID().toString())

    private fun generateGuestToken() =
        GuestSessionToken(UUID.randomUUID().toString().replace("-", ""))

    fun GuestSessionToken.getHash(): GuestSessionTokenHash {
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(this.value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

        return GuestSessionTokenHash(hash)
    }
}
