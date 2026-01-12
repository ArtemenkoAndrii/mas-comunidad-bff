package com.mashome.integration.firestore

import com.google.api.core.ApiFuture
import com.google.cloud.firestore.Firestore
import com.mashome.domain.asset.AssetId
import com.mashome.domain.community.CommunityId
import com.mashome.domain.post.Attachment
import com.mashome.domain.post.AttachmentId
import com.mashome.domain.post.Post
import com.mashome.domain.post.PostId
import com.mashome.domain.post.PostRepository
import com.mashome.domain.user.UserId
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.time.Instant
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@ApplicationScoped
class FirestorePostRepository @Inject constructor(
    firestore: Firestore
) : PostRepository {

    private val collection = firestore.collection(COLLECTION_POSTS)

    override suspend fun getById(id: PostId): Post? = withContext(Dispatchers.IO) {
        val snapshot = collection.document(id.value).get().await()
        if (!snapshot.exists()) return@withContext null
        mapToPost(snapshot.data!!)
    }

    override suspend fun list(communityId: CommunityId, type: Post.Type?): List<Post> =
        withContext(Dispatchers.IO) {
            var query = collection.whereEqualTo(FIELD_COMMUNITY_ID, communityId.value)
            if (type != null) {
                query = query.whereEqualTo(FIELD_TYPE, type.name)
            }
            val snapshots = query.get().await()
            snapshots.documents.mapNotNull { doc ->
                doc.data?.let { mapToPost(it) }
            }
        }

    override suspend fun save(post: Post) = withContext(Dispatchers.IO) {
        val data = postToMap(post)
        collection.document(post.id.value).set(data).await()
        Unit
    }

    override suspend fun delete(id: PostId) {
        collection.document(id.value)
            .delete()
            .await()
        Unit
    }

    private fun postToMap(post: Post): Map<String, Any?> =
        mapOf(
            FIELD_ID to post.id.value,
            FIELD_COMMUNITY_ID to post.communityId.value,
            FIELD_AUTHOR_ID to post.authorId.value,
            FIELD_TYPE to post.type.name,
            FIELD_TITLE to post.title,
            FIELD_TEXT to post.text,
            FIELD_ATTACHMENTS to post.attachments.map {
                mapOf(
                    FIELD_ATTACHMENT_ID to it.id.value,
                    FIELD_ASSET_ID to it.assetId.value
                )
            },
            FIELD_STATUS to post.status.name,
            FIELD_CREATED_AT to post.createdAt.toEpochMilli(),
            FIELD_UPDATED_AT to post.updatedAt.toEpochMilli(),
            FIELD_TAGS to post.tags,
            FIELD_ASSIGNEE_ID to post.assigneeId

        )

    private fun mapToPost(data: Map<String, Any?>): Post {
        val type = Post.Type.valueOf(data[FIELD_TYPE] as String)
        val attachments = (data[FIELD_ATTACHMENTS] as? List<Map<String, Any?>>)?.map {
            Attachment(
                id = AttachmentId(it[FIELD_ATTACHMENT_ID].toString()),
                assetId = AssetId(it[FIELD_ASSET_ID].toString())
            )
        } ?: emptyList()

        val createdAt = Instant.ofEpochMilli((data[FIELD_CREATED_AT] as Number).toLong())
        val updatedAt = Instant.ofEpochMilli((data[FIELD_UPDATED_AT] as Number).toLong())

        return Post(
            id = PostId.fromStringOrNull(data[FIELD_ID] as String)!!,
            communityId = CommunityId.fromStringOrNull(data[FIELD_COMMUNITY_ID] as String)!!,
            authorId = UserId.fromStringOrNull(data[FIELD_AUTHOR_ID] as String)!!,
            type = type,
            title = data[FIELD_TITLE] as String,
            text = data[FIELD_TEXT] as String,
            attachments = attachments,
            status = Post.Status.valueOf(data[FIELD_STATUS] as String),
            createdAt = createdAt,
            updatedAt = updatedAt,
            tags = (data[FIELD_TAGS] as? List<String>) ?: emptyList(),
            assigneeId = (data[FIELD_ASSIGNEE_ID] as? String)?.let { UserId(it) }
        )
    }

    companion object {
        private const val COLLECTION_POSTS = "posts"

        private const val FIELD_ID = "id"
        private const val FIELD_COMMUNITY_ID = "communityId"
        private const val FIELD_AUTHOR_ID = "authorId"
        private const val FIELD_TYPE = "type"
        private const val FIELD_TITLE = "title"
        private const val FIELD_TEXT = "text"
        private const val FIELD_ATTACHMENTS = "attachments"
        private const val FIELD_ATTACHMENT_ID = "attachmentId"
        private const val FIELD_ASSET_ID = "assetId"
        private const val FIELD_STATUS = "status"
        private const val FIELD_CREATED_AT = "createdAt"
        private const val FIELD_UPDATED_AT = "updatedAt"
        private const val FIELD_TAGS = "tags"
        private const val FIELD_ASSIGNEE_ID = "assigneeId"
        private const val FIELD_CLASS = "_class"

        private const val CLASS_ISSUE = "Issue"
        private const val CLASS_QUESTION = "Question"
    }
}


suspend fun <T> ApiFuture<T>.await(): T =
    suspendCancellableCoroutine { cont ->
        this.addListener({
            try {
                cont.resume(this.get())
            } catch (e: Exception) {
                cont.resumeWithException(e)
            }
        }, { runnable -> Thread(runnable).start() })
    }