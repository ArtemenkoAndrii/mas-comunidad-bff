package com.mashome.domain.post

interface CommentRepository {
    suspend fun getById(id: CommentId): Comment?
    suspend fun list(postId: PostId): List<Comment>
    suspend fun save(comment: Comment)
    suspend fun delete(id: CommentId)
}
