package com.mashome.domain.identity

import com.mashome.domain.community.CommunityId
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import java.security.MessageDigest
import java.time.Instant
import java.util.*

@ApplicationScoped
class GuestAccessService @Inject constructor(
    private val repository: GuestAccessRepository
) {

    suspend fun create(communityId: CommunityId): GuestToken {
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

    suspend fun verify(guestToken: GuestToken): GuestAccessResult {
        val result = repository.verify(guestToken.getHash())

        return when {
            result == null -> GuestAccessResult.NotFound
            result.revoked -> GuestAccessResult.Revoked
            result.expiresAt < Instant.now() -> GuestAccessResult.Expired
            else -> GuestAccessResult.Success(result)
        }
    }

    private fun generateId(): GuestAccessId = GuestAccessId( UUID.randomUUID().toString())

    private fun generateGuestToken() =
        GuestToken(UUID.randomUUID().toString().replace("-", ""))

    fun GuestToken.getHash(): GuestTokenHash {
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(this.value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

        return GuestTokenHash(hash)
    }
}
