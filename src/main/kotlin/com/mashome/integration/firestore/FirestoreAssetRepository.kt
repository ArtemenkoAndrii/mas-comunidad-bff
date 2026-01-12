package com.mashome.integration.firestore

import com.google.cloud.firestore.Firestore
import com.mashome.common.URL
import com.mashome.domain.asset.Asset
import com.mashome.domain.asset.AssetId
import com.mashome.domain.asset.AssetRepository
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@ApplicationScoped
class FirestoreAssetRepository @Inject constructor(
    firestore: Firestore
) : AssetRepository {

    private val collection = firestore.collection(COLLECTION_ASSETS)

    override suspend fun getById(id: AssetId): Asset? = withContext(Dispatchers.IO) {
        val snapshot = collection.document(id.value).get().await()
        if (!snapshot.exists()) return@withContext null
        mapToAsset(snapshot.data!!)
    }

    override suspend fun save(asset: Asset) = withContext(Dispatchers.IO) {
        val data = assetToMap(asset)
        collection.document(asset.id.value).set(data).await()
        Unit
    }

    override suspend fun delete(id: AssetId) = withContext(Dispatchers.IO) {
        collection.document(id.value).delete().await()
        Unit
    }

    // ---------------- mapping ----------------

    private fun assetToMap(a: Asset): Map<String, Any?> =
        mapOf(
            FIELD_ID to a.id.value,
            FIELD_TYPE to a.type.name,
            FIELD_NAME to a.name,
            FIELD_URL to a.url.value
        )

    private fun mapToAsset(data: Map<String, Any?>): Asset =
        Asset(
            id = AssetId.fromStringOrNull(data[FIELD_ID] as String)!!,
            type = Asset.Type.valueOf(data[FIELD_TYPE] as String),
            name = data[FIELD_NAME] as String,
            url = URL(data[FIELD_URL] as String)
        )

    companion object {
        private const val COLLECTION_ASSETS = "assets"

        private const val FIELD_ID = "id"
        private const val FIELD_TYPE = "type"
        private const val FIELD_NAME = "name"
        private const val FIELD_URL = "url"
    }
}
