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
class UserIdentityService @Inject constructor(
    private val repository: UserIdentityRepository
) {
    suspend fun create(userId: UserId,
               communityId: CommunityId,
               email: Email,
               displayName: String,
               role: User.Role
    ): UserIdentityResult {
        val newIdentity = UserIdentity(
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
            UserIdentityResult.Success(newIdentity)
        } catch (_: IdentityRepositoryException.DuplicateKeyException) {
            UserIdentityResult.EmailAlreadyExists(newIdentity.email)
        }
    }

    suspend fun update(identity: UserIdentity): UserIdentityResult =
        try {
            repository.update(identity)
            UserIdentityResult.Success(identity)
        } catch (_: IdentityRepositoryException.DuplicateKeyException) {
            UserIdentityResult.EmailAlreadyExists(identity.email)
        }

    suspend fun verify(token: IdToken): UserIdentityResult {
        val response = repository.verify(token)
        return if (response == null) {
            UserIdentityResult.AuthFailed
        } else {
            UserIdentityResult.Success(response)
        }
    }

    suspend fun verify(cookie: UserSessionToken): UserIdentityResult {
        val response = repository.verify(cookie)
        return if (response == null) {
            UserIdentityResult.AuthFailed
        } else {
            UserIdentityResult.Success(response)
        }
    }

    suspend fun createCookie(token: IdToken, expiresIn: Duration): UserSessionTokenResult {
        val response = repository.createCookie(token, expiresIn)
        return if (response == null) {
            UserSessionTokenResult.AuthFailed
        } else {
            UserSessionTokenResult.Success(response)
        }
    }

    suspend fun lookup(email: Email): UserIdentityResult {
        val response = repository.lookup(email)
        return if (response == null) {
            UserIdentityResult.EmailNotFound(email)
        } else {
            UserIdentityResult.Success(response)
        }
    }

     private fun generateId(): IdentityId = IdentityId( UUID.randomUUID().toString())
}
