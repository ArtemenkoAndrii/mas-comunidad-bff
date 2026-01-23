package com.mashome.domain.post

import com.mashome.domain.community.DomainEvent
import io.quarkus.runtime.annotations.RegisterForReflection
import java.time.Instant
import java.util.UUID

@RegisterForReflection
data class PostCreated(
    val postId: String,
    val communityId: String,
    val title: String,
    val preview: String,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: Instant = Instant.now()
) : DomainEvent
