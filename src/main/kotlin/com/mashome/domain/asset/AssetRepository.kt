package com.mashome.domain.asset

interface AssetRepository {
    suspend fun getById(id: AssetId): Asset?
    suspend fun save(post: Asset)
    suspend fun delete(id: AssetId)
}