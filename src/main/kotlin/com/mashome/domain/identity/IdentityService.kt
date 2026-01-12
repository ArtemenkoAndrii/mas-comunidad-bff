package com.mashome.domain.identity

import com.mashome.common.Email
import com.mashome.domain.community.CommunityId
import com.mashome.domain.user.User
import com.mashome.domain.user.UserId
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import java.util.*
import kotlin.time.Duration

@ApplicationScoped
class IdentityService @Inject constructor(
    private val repository: IdentityRepository
) {
    suspend fun create(userId: UserId,
               communityId: CommunityId,
               email: Email,
               displayName: String,
               role: User.Role
    ): IdentityResult {
        val newIdentity = Identity(
            id = generateId(),
            userId = userId,
            communityId = communityId,
            email = email,
            displayName = displayName,
            role = role
        )

        val password = Password(UUID.randomUUID().toString().take(6))

        return try {
            repository.create(newIdentity, password)
            IdentityResult.Success(newIdentity)
        } catch (_: IdentityRepositoryException.DuplicateKeyException) {
            IdentityResult.EmailAlreadyExists(newIdentity.email)
        }
    }

    suspend fun update(identity: Identity): IdentityResult =
        try {
            repository.update(identity)
            IdentityResult.Success(identity)
        } catch (_: IdentityRepositoryException.DuplicateKeyException) {
            IdentityResult.EmailAlreadyExists(identity.email)
        }

    suspend fun verify(token: IdToken): IdentityResult {
        val response = repository.verify(token)
        return if (response == null) {
            IdentityResult.AuthFailed
        } else {
            IdentityResult.Success(response)
        }
    }

    suspend fun verify(cookie: SessionCookie): IdentityResult {
        val response = repository.verify(cookie)
        return if (response == null) {
            IdentityResult.AuthFailed
        } else {
            IdentityResult.Success(response)
        }
    }

    suspend fun createCookie(token: IdToken, expiresIn: Duration): SessionCookieResult {
        val response = repository.createCookie(token, expiresIn)
        return if (response == null) {
            SessionCookieResult.AuthFailed
        } else {
            SessionCookieResult.Success(response)
        }
    }

    suspend fun lookup(email: Email): IdentityResult {
        val response = repository.lookup(email)
        return if (response == null) {
            IdentityResult.EmailNotFound(email)
        } else {
            IdentityResult.Success(response)
        }
    }

     private fun generateId(): IdentityId = IdentityId( UUID.randomUUID().toString())
}
