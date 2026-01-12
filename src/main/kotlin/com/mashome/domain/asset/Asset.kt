package com.mashome.domain.asset

import com.mashome.common.isUUID
import com.mashome.common.URL

data class Asset(
    val id: AssetId,
    val type: Type,
    val name: String,
    val url: URL
) {
    enum class Type { IMAGE, PDF, YOUTUBE }
}

data class CreateAssetCommand(
    val type: Asset.Type,
    val name: String,
    val url: URL
)

sealed interface AssetResult<out T> {
    data class Success<T>(val value: T) : AssetResult<T>
    sealed interface Error : AssetResult<Nothing> {
        data object NotFound : Error
    }
}

@JvmInline
value class AssetId(val value: String) {
    init {
        require(value.isUUID()) { "AssetId should be UUID value" }
    }

    companion object {
        fun fromStringOrNull(value: String): AssetId? =
            try {
                AssetId(value)
            } catch (_: Exception) {
                null
            }
    }
}

