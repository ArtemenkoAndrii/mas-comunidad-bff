package com.mashome.integration.pubsub

import com.fasterxml.jackson.databind.ObjectMapper
import com.google.protobuf.ByteString
import com.google.pubsub.v1.PubsubMessage
import com.mashome.domain.post.PostCreated
import io.quarkiverse.googlecloudservices.pubsub.QuarkusPubSub
import io.quarkus.logging.Log
import io.quarkus.vertx.ConsumeEvent
import jakarta.enterprise.context.ApplicationScoped

@ApplicationScoped
class PostCreatedEventHandler(
    pubSub: QuarkusPubSub,
    private val objectMapper: ObjectMapper
) {
    private val publisher = pubSub.publisher("post-created")

    @ConsumeEvent(
        value = "com.mashome.domain.post.PostCreated",
        blocking = false
    )
    fun handle(event: PostCreated) {
        val json = objectMapper.writeValueAsString(event)

        val message = PubsubMessage.newBuilder()
            .setData(ByteString.copyFromUtf8(json))
            .putAttributes("eventType", "PostCreated")
            .putAttributes("contentType", "application/json")
            .build()

        try {
            Log.debug("Sending pub/sub message: $message")
            publisher.publish(message)
        } catch (e: Exception) {
            throw RuntimeException("Failed to publish PostCreatedEvent", e)
        }
    }
}
