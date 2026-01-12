package com.mashome.domain.asset

import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import java.util.*

@ApplicationScoped
class AssetService @Inject constructor(
    val repository: AssetRepository
) {
    suspend fun getById(id: AssetId): AssetResult<Asset> {
        return when (val result = repository.getById(id)) {
            is Asset -> AssetResult.Success(result)
            else -> AssetResult.Error.NotFound
        }
    }

    suspend fun create(command: CreateAssetCommand): AssetResult<Asset> {
        val asset = Asset(
            id = generateId(),
            type = command.type,
            name = command.name,
            url = command.url
        )

        repository.save(asset)

        return AssetResult.Success(asset)
    }

    suspend fun delete(id: AssetId): AssetResult<Unit> {
        repository.delete(id)

        return AssetResult.Success(Unit)
    }

    private fun generateId(): AssetId = AssetId( UUID.randomUUID().toString())
}
