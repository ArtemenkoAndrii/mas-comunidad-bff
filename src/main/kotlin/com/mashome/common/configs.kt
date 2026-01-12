package com.mashome.common

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.KotlinFeature
import com.fasterxml.jackson.module.kotlin.KotlinModule
import io.quarkus.jackson.ObjectMapperCustomizer
import io.quarkus.runtime.annotations.RegisterForReflection
import jakarta.annotation.Priority
import jakarta.inject.Singleton
import jakarta.ws.rs.Priorities
import jakarta.ws.rs.container.ContainerRequestContext
import jakarta.ws.rs.container.ContainerRequestFilter
import jakarta.ws.rs.container.PreMatching
import jakarta.ws.rs.core.UriBuilder
import jakarta.ws.rs.ext.Provider
import org.openapitools.jackson.nullable.JsonNullableModule
import kotlin.metadata.internal.extensions.MetadataExtensions
import kotlin.reflect.jvm.internal.impl.km.jvm.internal.JvmMetadataExtensions

@Singleton
class RegisterJsonNullableModule : ObjectMapperCustomizer {
    override fun customize(mapper: ObjectMapper) {
        mapper.registerModule(JsonNullableModule())
    }
}

@Singleton
class JacksonCustomizer : ObjectMapperCustomizer {
    override fun customize(mapper: ObjectMapper) {
        mapper.registerModule(
            KotlinModule.Builder()
                .configure(KotlinFeature.KotlinPropertyNameAsImplicitName, true)
                .build()
        )
    }
}

@RegisterForReflection(
    targets = [
        JvmMetadataExtensions::class,
        MetadataExtensions::class
    ]
)
class ReflectionConfig

/*
Forwarding /api -> /
*/
@Provider
@PreMatching
@Priority(Priorities.AUTHENTICATION)
class ApiPrefixStripper : ContainerRequestFilter {

    override fun filter(ctx: ContainerRequestContext) {
        val reqUri = ctx.uriInfo.requestUri
        val path = reqUri.path ?: ""

        if (path == "/api") {
            val newUri = UriBuilder.fromUri(ctx.uriInfo.baseUri).path("/").build()
            ctx.setRequestUri(newUri)
            return
        }

        if (path.startsWith("/api/")) {
            val newPath = path.removePrefix("/api")
            val newUri = UriBuilder
                .fromUri(ctx.uriInfo.baseUri)
                .path(newPath)
                .replaceQuery(reqUri.query)
                .build()
            ctx.setRequestUri(newUri)
        }
    }
}
