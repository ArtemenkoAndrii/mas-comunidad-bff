package com.mashome.integration.firestore

import com.google.cloud.firestore.Firestore
import com.mashome.domain.asset.AssetId
import com.mashome.domain.post.Attachment
import com.mashome.domain.post.AttachmentId
import com.mashome.domain.post.Comment
import com.mashome.domain.post.CommentId
import com.mashome.domain.post.CommentRepository
import com.mashome.domain.post.PostId
import com.mashome.domain.user.UserId
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant


@ApplicationScoped
class FirestoreCommentRepository @Inject constructor(
    firestore: Firestore
) : CommentRepository {

    private val collection = firestore.collection(COLLECTION_COMMENTS)

    override suspend fun getById(id: CommentId): Comment? = withContext(Dispatchers.IO) {
        val snapshot = collection.document(id.value).get().await()
        if (!snapshot.exists()) return@withContext null
        mapToComment(snapshot.data!!)
    }

    override suspend fun list(postId: PostId): List<Comment> = withContext(Dispatchers.IO) {
        val snapshots = collection
            .whereEqualTo(FIELD_POST_ID, postId.value)
            .get()
            .await()

        snapshots.documents.mapNotNull { doc ->
            doc.data?.let { mapToComment(it) }
        }
    }

    override suspend fun save(comment: Comment) = withContext(Dispatchers.IO) {
        val data = commentToMap(comment)
        collection.document(comment.id.value).set(data).await()
        Unit
    }

    override suspend fun delete(id: CommentId) = withContext(Dispatchers.IO) {
        collection.document(id.value).delete().await()
        Unit
    }

    private fun commentToMap(c: Comment): Map<String, Any?> =
        mapOf(
            FIELD_ID to c.id.value,
            FIELD_PARENT_ID to c.parentId?.value,
            FIELD_POST_ID to c.postId.value,
            FIELD_AUTHOR_ID to c.authorId.value,
            FIELD_TEXT to c.text,
            FIELD_ATTACHMENTS to c.attachments.map {
                mapOf(
                    FIELD_ATTACHMENT_ID to it.id.value,
                    FIELD_ASSET_ID to it.assetId.value
                )
            },
            FIELD_CREATED_AT to c.createdAt.toEpochMilli(),
            FIELD_UPDATED_AT to c.updatedAt.toEpochMilli()
        )

    private fun mapToComment(data: Map<String, Any?>): Comment {
        val attachments = (data[FIELD_ATTACHMENTS] as? List<Map<String, Any?>>)?.map {
            Attachment(
                id = AttachmentId(it[FIELD_ATTACHMENT_ID].toString()),
                assetId = AssetId(it[FIELD_ASSET_ID].toString())
            )
        } ?: emptyList()

        return Comment(
            id = CommentId.fromStringOrNull(data[FIELD_ID] as String)!!,
            parentId = (data[FIELD_PARENT_ID] as? String)?.let { CommentId.fromStringOrNull(it) },
            postId = PostId.fromStringOrNull(data[FIELD_POST_ID] as String)!!,
            authorId = UserId.fromStringOrNull(data[FIELD_AUTHOR_ID] as String)!!,
            authorName = "",
            text = data[FIELD_TEXT] as String,
            attachments = attachments,
            createdAt = Instant.ofEpochMilli((data[FIELD_CREATED_AT] as Number).toLong()),
            updatedAt = Instant.ofEpochMilli((data[FIELD_UPDATED_AT] as Number).toLong())
        )
    }

    companion object {
        private const val COLLECTION_COMMENTS = "comments"

        private const val FIELD_ID = "id"
        private const val FIELD_PARENT_ID = "parentId"
        private const val FIELD_POST_ID = "postId"
        private const val FIELD_AUTHOR_ID = "authorId"
        private const val FIELD_TEXT = "text"
        private const val FIELD_ATTACHMENTS = "attachments"
        private const val FIELD_CREATED_AT = "createdAt"
        private const val FIELD_UPDATED_AT = "updatedAt"
        private const val FIELD_ATTACHMENT_ID = "attachmentId"
        private const val FIELD_ASSET_ID = "assetId"
    }
}
