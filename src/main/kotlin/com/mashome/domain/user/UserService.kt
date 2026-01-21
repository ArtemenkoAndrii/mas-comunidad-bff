package com.mashome.domain.user

import com.mashome.common.Email
import com.mashome.common.UnexpectedException
import com.mashome.domain.community.CommunityId
import com.mashome.domain.community.CommunityResult
import com.mashome.domain.community.CommunityService
import com.mashome.domain.identity.Identity
import com.mashome.domain.identity.UserIdentity
import com.mashome.domain.identity.UserIdentityResult
import com.mashome.domain.identity.UserIdentityService
import com.mashome.domain.security.IdentityPrincipal
import io.quarkus.security.identity.SecurityIdentity
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import java.time.Instant
import java.util.*

@ApplicationScoped
class UserService @Inject constructor(
    val repository: UserRepository,
    val userIdentityService: UserIdentityService,
    val communityService: CommunityService,
    val securityIdentity: SecurityIdentity
) {
    suspend fun create(
        displayName: String,
        email: Email,
        apartment: String,
        avatarUrl: String?,
        communityId: CommunityId,
        role: User.Role
    ): UserResult {
        if (!valid(communityId)) return UserResult.IllegalAttribute("communityId")
        if (repository.lookup(email) != null) return UserResult.EmailAlreadyExists

        val newUser = User(
            id = generateId(),
            displayName = displayName,
            email = email,
            apartment = apartment,
            avatarUrl = avatarUrl,
            communityId = communityId,
            role = role,
            isActive = true,
            createdBy = getCurrentUserId(),
            createdAt = Instant.now()
        )

        repository.save(newUser)

        try {
            createUserIdentity(newUser)
        } catch (e: Exception) {
            delete(newUser.id)
            throw e
        }

        return UserResult.Success(newUser)
    }

    suspend fun update(user: User): UserResult {
        val originalUser = repository.getById(user.id)
            ?: return UserResult.UserNotFound

        val userByEmail = repository.lookup(user.email)
        if (userByEmail != null && userByEmail.id != originalUser.id) {
            return UserResult.EmailAlreadyExists
        }

        repository.save(user)

        return try {
            updateIdentity(originalUser.email, user)
            UserResult.Success(user)
        } catch (_: Exception) {
            repository.save(originalUser)
            UserResult.UserNotFound
        }
    }

    suspend fun delete(id: UserId) = repository.delete(id)

    suspend fun getById(id: UserId): UserResult =
        repository.getById(id)?.let { UserResult.Success(it) }
            ?: UserResult.UserNotFound

    suspend fun list(communityId: CommunityId): List<User> = repository.getAll(communityId)

    fun getCurrentUserId(): UserId {
        val identity = (securityIdentity.principal as? IdentityPrincipal)?.identity
            ?: throw UnexpectedException("Security identity is empty")

        val userIdentity = (identity as? UserIdentity)
            ?: throw UnexpectedException("Unexpected user identity ${identity.javaClass}")

        return userIdentity.userId
    }

    private suspend fun createUserIdentity(user: User) {
        val result = userIdentityService.create(
            userId = user.id,
            communityId = user.communityId,
            email = user.email,
            displayName = user.displayName,
            role = user.role
        )

        when(result) {
            is UserIdentityResult.Success -> return
            is UserIdentityResult.EmailAlreadyExists -> throw UserException("This email is already associated with an identity account")
            else -> throw UserException("Identity creation failed")
        }
    }

    private suspend fun updateIdentity(email: Email, user: User) {
        val existingIdentity = (userIdentityService.lookup(email) as? UserIdentityResult.Success)?.value
            ?: throw UserException("There is no associated identity for this user")

        val updatedIdentity = existingIdentity.copy(
            communityId = user.communityId,
            email = user.email,
            displayName = user.displayName,
            role = user.role
        )

        val result = userIdentityService.update(updatedIdentity)

        if (result !is UserIdentityResult.Success) {
            throw UserException("Identity update failed")
        }
    }

    private suspend fun valid(communityId: CommunityId): Boolean =
        communityService.getById(communityId) is CommunityResult.Success

    private fun generateId(): UserId = UserId( UUID.randomUUID().toString())
}
