package com.mashome.domain.post

import com.mashome.domain.community.CommunityId

interface PostRepository {
    suspend fun getById(id: PostId): Post?
    suspend fun list(
        communityId: CommunityId,
        type: Post.Type? = null
    ): List<Post>
    suspend fun save(post: Post)
    suspend fun delete(id: PostId)
}