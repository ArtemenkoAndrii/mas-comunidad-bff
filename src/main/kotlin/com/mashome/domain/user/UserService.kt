package com.mashome.domain.user

import com.mashome.common.Email
import com.mashome.domain.community.CommunityId
import com.mashome.domain.community.CommunityResult
import com.mashome.domain.community.CommunityService
import com.mashome.domain.identity.Identity
import com.mashome.domain.identity.IdentityResult
import com.mashome.domain.identity.IdentityService
import io.quarkus.security.identity.SecurityIdentity
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import java.time.Instant
import java.util.*

@ApplicationScoped
class UserService @Inject constructor(
    val repository: UserRepository,
    val identityService: IdentityService,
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
            createdBy = currentUserId(),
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

    private suspend fun createUserIdentity(user: User) {
        val result = identityService.create(
            userId = user.id,
            communityId = user.communityId,
            email = user.email,
            displayName = user.displayName,
            role = user.role
        )

        when(result) {
            is IdentityResult.Success -> return
            is IdentityResult.EmailAlreadyExists -> throw UserException("This email is already associated with an identity account")
            else -> throw UserException("Identity creation failed")
        }
    }

    private suspend fun updateIdentity(email: Email, user: User) {
        val existingIdentity = (identityService.lookup(email) as? IdentityResult.Success)?.value
            ?: throw UserException("There is no associated identity for this user")

        val updatedIdentity = existingIdentity.copy(
            communityId = user.communityId,
            email = user.email,
            displayName = user.displayName,
            role = user.role
        )

        val result = identityService.update(updatedIdentity)

        if (result !is IdentityResult.Success) {
            throw UserException("Identity update failed")
        }
    }

    private suspend fun valid(communityId: CommunityId): Boolean =
        communityService.getById(communityId) is CommunityResult.Success

    private fun generateId(): UserId = UserId( UUID.randomUUID().toString())

    private fun currentUserId(): UserId {
        val identity = securityIdentity.principal as? Identity
            //?: throw UserException("Missing userId in security context")
                ?: return UserId("8a951326-08f9-425c-8335-2e83479d9727")

        return identity.userId
    }
}
