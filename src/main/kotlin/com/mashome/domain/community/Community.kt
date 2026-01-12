package com.mashome.domain.community

import com.mashome.common.isUUID
import io.quarkus.runtime.annotations.RegisterForReflection

sealed class CommunityResult {
    data class Success(val value: Community) : CommunityResult()
    object NotFound : CommunityResult()
}

data class Community (
    val id: CommunityId,
    val name: String
)

@RegisterForReflection
@JvmInline
value class CommunityId(val value: String) {
    init {
        require(value.isUUID()) { "CommunityId should be UUID value" }
    }

    companion object {
        fun fromStringOrNull(value: String): CommunityId? =
            try {
                CommunityId(value)
            } catch (_: Exception) {
                null
            }
    }
}