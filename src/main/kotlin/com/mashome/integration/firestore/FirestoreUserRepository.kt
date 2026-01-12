package com.mashome.integration.firestore

import com.google.cloud.firestore.Firestore
import com.mashome.common.Email
import com.mashome.common.await
import com.mashome.domain.community.CommunityId
import com.mashome.domain.user.User
import com.mashome.domain.user.UserId
import com.mashome.domain.user.UserRepository
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

@ApplicationScoped
class FirestoreUserRepository @Inject constructor(
    firestore: Firestore
) : UserRepository {

    private val collection = firestore.collection("users")

    override suspend fun getById(id: UserId): User? = withContext(Dispatchers.IO) {
        val doc = collection.document(id.value).get().await()
        if (!doc.exists()) return@withContext null
        val data = doc.data ?: return@withContext null
        mapToUser(data)
    }

    override suspend fun lookup(email: Email): User? = withContext(Dispatchers.IO) {
        val query = collection
            .whereEqualTo(EMAIL, email.value)
            .limit(1)
            .get()
            .await()

        val doc = query.documents.firstOrNull() ?: return@withContext null
        mapToUser(doc.data)
    }

    override suspend fun getAll(communityId: CommunityId): List<User> = withContext(Dispatchers.IO) {
        val snapshots = collection
            .whereEqualTo(COMMUNITY_ID, communityId.value)
            .get()
            .await()

        snapshots.documents.mapNotNull { doc ->
            mapToUser(doc.data)
        }
    }

    override suspend fun save(user: User) = withContext(Dispatchers.IO) {
        val userId = user.id.value
        val data = userToMap(user)
        collection.document(userId)
            .set(data)
            .await()
        Unit
    }

    override suspend fun delete(id: UserId) {
        val userId = id.value
        collection.document(userId)
            .delete()
            .await()
        Unit
    }

    private fun userToMap(user: User): Map<String, Any?> = mapOf(
        ID           to user.id.value,
        COMMUNITY_ID to user.communityId.value,
        DISPLAY_NAME to user.displayName,
        EMAIL        to user.email.value,
        APARTMENT    to user.apartment,
        AVATAR_URL   to user.avatarUrl,
        ROLE         to user.role.name,
        IS_ACTIVE    to user.isActive,
        CREATED_BY   to user.createdBy.value,
        CREATED_AT   to user.createdAt.toEpochMilli()
    )

    @Suppress("UNCHECKED_CAST")
    private fun mapToUser(data: Map<String, Any?>): User {
        return User(
            id          = UserId(data[ID] as String),
            displayName = data[DISPLAY_NAME] as String,
            email       = Email(data[EMAIL] as String),
            apartment   = data[APARTMENT] as String,
            avatarUrl   = data[AVATAR_URL] as String?,
            communityId = CommunityId(data[COMMUNITY_ID] as String),
            role        = User.Role.valueOf((data[ROLE] as String).uppercase()),
            isActive    = (data[IS_ACTIVE] as? Boolean) ?: false,
            createdBy   = UserId(data[CREATED_BY] as String),
            createdAt   = Instant.ofEpochMilli((data[CREATED_AT] as Number).toLong())
        )
    }

    companion object {
        private const val ID = "id"
        private const val COMMUNITY_ID = "communityId"
        private const val DISPLAY_NAME = "displayName"
        private const val EMAIL = "email"
        private const val APARTMENT = "apartment"
        private const val AVATAR_URL = "avatarUrl"
        private const val ROLE = "role"
        private const val IS_ACTIVE = "isActive"
        private const val CREATED_BY = "createdBy"
        private const val CREATED_AT = "createdAt"
    }
}
