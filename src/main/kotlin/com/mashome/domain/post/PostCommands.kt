package com.mashome.domain.post

import com.mashome.common.PatchField
import com.mashome.domain.asset.AssetId
import com.mashome.domain.asset.CreateAssetCommand
import com.mashome.domain.community.CommunityId
import com.mashome.domain.user.UserId

data class CreatePostCommand(
    val communityId: CommunityId,
    val authorId: UserId,
    val title: String,
    val text: String,
    val type: Post.Type,
    val attachments: CreateAttachmentsCommand,
    val tags: List<String>,
    val assigneeId: UserId?
)

data class UpdatePostCommand(
    val postId: PostId,
    val title: PatchField<String>,
    val text: PatchField<String>,
    val status: PatchField<Post.Status>,
    val tags: PatchField<List<String>>,
    val assigneeId: PatchField<UserId>
)

data class CreateAttachmentsCommand(
    val postId: PostId?,
    val assets: List<CreateAssetCommand>
)

data class RemoveAttachmentsCommand(
    val postId: PostId,
    val attachments: List<AttachmentId>
)
