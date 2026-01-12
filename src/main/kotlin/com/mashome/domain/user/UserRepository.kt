package com.mashome.domain.user

import com.mashome.common.Email
import com.mashome.domain.community.CommunityId

interface UserRepository {
    suspend fun getById(id: UserId): User?
    suspend fun lookup(email: Email): User?
    suspend fun getAll(communityId: CommunityId): List<User>
    suspend fun save(user: User)
    suspend fun delete(id: UserId)
}
