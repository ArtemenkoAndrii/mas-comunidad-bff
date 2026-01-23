package com.mashome.domain.community

import io.quarkus.logging.Log
import io.vertx.core.eventbus.EventBus
import jakarta.enterprise.context.ApplicationScoped
import java.time.Instant
import java.util.*

@ApplicationScoped
class DomainEventBus(
    private val eventBus: EventBus
) {
    fun publish(event: DomainEvent) {
        Log.debug("Domain event raised: $event")
        eventBus.publish(event::class.qualifiedName, event)
    }
}

interface DomainEvent {
    val eventId: UUID
    val occurredAt: Instant
}
