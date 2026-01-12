package com.mashome.domain.community

import jakarta.enterprise.context.ApplicationScoped

@ApplicationScoped
class CommunityService {
    suspend fun getById(id: CommunityId): CommunityResult =
        when (id) {
            HDM_COMMUNITY.id -> CommunityResult.Success(HDM_COMMUNITY)
            TEST_COMMUNITY.id -> CommunityResult.Success(TEST_COMMUNITY)
            else -> CommunityResult.NotFound
        }

    suspend fun list(): List<Community> = listOf(HDM_COMMUNITY, TEST_COMMUNITY)

    companion object {
        val HDM_COMMUNITY = Community(
            id = CommunityId("cc19e7ed-580f-42ae-b254-59eb4679f574"),
            name = "Hacienda del Mar",
        )
        val TEST_COMMUNITY = Community(
            id = CommunityId("41caabc5-5264-42ef-86ac-3a68c7662c8e"),
            name = "Test community",
        )
    }
}
