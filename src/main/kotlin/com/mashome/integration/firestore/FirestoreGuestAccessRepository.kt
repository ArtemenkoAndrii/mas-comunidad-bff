package com.mashome.integration.firestore

import com.google.cloud.firestore.Firestore
import com.mashome.domain.community.CommunityId
import com.mashome.domain.identity.GuestAccess
import com.mashome.domain.identity.GuestAccessId
import com.mashome.domain.identity.GuestAccessRepository
import com.mashome.domain.identity.GuestToken
import com.mashome.domain.identity.GuestTokenHash
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

@ApplicationScoped
class FirestoreGuestAccessRepository @Inject constructor(
    firestore: Firestore
) : GuestAccessRepository {

    private val collection = firestore.collection(COLLECTION_GUEST_ACCESS)

    override suspend fun create(guestAccess: GuestAccess) = withContext(Dispatchers.IO) {
        collection
            .document(guestAccess.id.value)
            .set(guestAccessToMap(guestAccess))
            .await()
        Unit
    }

    override suspend fun verify(tokenHash: GuestTokenHash): GuestAccess? =
        withContext(Dispatchers.IO) {
            val snapshots = collection
                .whereEqualTo(FIELD_HASH, tokenHash.value)
                .limit(1)
                .get()
                .await()

            val doc = snapshots.documents.firstOrNull()
                ?: return@withContext null

            mapToGuestAccess(doc.data)
        }

    private fun guestAccessToMap(g: GuestAccess): Map<String, Any?> =
        mapOf(
            FIELD_ID to g.id.value,
            FIELD_HASH to g.hash.value,
            FIELD_COMMUNITY_ID to g.communityId.value,
            FIELD_EXPIRES_AT to g.expiresAt.toEpochMilli(),
            FIELD_REVOKED to g.revoked
        )

    private fun mapToGuestAccess(data: Map<String, Any?>): GuestAccess =
        GuestAccess(
            id = GuestAccessId(data[FIELD_ID] as String),
            hash = GuestTokenHash(data[FIELD_HASH] as String),
            communityId = CommunityId(data[FIELD_COMMUNITY_ID] as String),
            expiresAt = Instant.ofEpochMilli((data[FIELD_EXPIRES_AT] as Number).toLong()),
            revoked = data[FIELD_REVOKED] as Boolean
        )

    companion object {
        private const val COLLECTION_GUEST_ACCESS = "guest_access"

        private const val FIELD_ID = "id"
        private const val FIELD_HASH = "hash"
        private const val FIELD_COMMUNITY_ID = "communityId"
        private const val FIELD_EXPIRES_AT = "expiresAt"
        private const val FIELD_REVOKED = "revoked"
    }
}
