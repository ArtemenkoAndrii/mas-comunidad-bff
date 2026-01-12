package com.mashome.domain.security

import com.mashome.domain.identity.IdToken
import com.mashome.domain.identity.IdentityResult
import com.mashome.domain.identity.IdentityService
import io.quarkus.logging.Log
import io.quarkus.security.identity.AuthenticationRequestContext
import io.quarkus.security.identity.IdentityProvider
import io.quarkus.security.identity.IdentityProviderManager
import io.quarkus.security.identity.SecurityIdentity
import io.quarkus.security.identity.request.AuthenticationRequest
import io.quarkus.security.runtime.QuarkusSecurityIdentity
import io.quarkus.vertx.http.runtime.security.ChallengeData
import io.quarkus.vertx.http.runtime.security.HttpAuthenticationMechanism
import io.quarkus.vertx.http.runtime.security.HttpCredentialTransport
import io.quarkus.vertx.http.runtime.security.HttpSecurityUtils
import io.smallrye.mutiny.Uni
import io.vertx.ext.web.RoutingContext
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking

@ApplicationScoped
class IdTokenAuth : HttpAuthenticationMechanism {

    override fun getCredentialTypes(): MutableSet<Class<out AuthenticationRequest>> =
        mutableSetOf(TokenAuthRequest::class.java)

    override fun authenticate(
        context: RoutingContext,
        identityProviderManager: IdentityProviderManager
    ): Uni<SecurityIdentity> {
        val request = context.request()

        if (request.method().name().equals("OPTIONS", ignoreCase = true)) {
            return Uni.createFrom().nullItem()
        }

        val token = request.getHeader("Authorization")
            ?.substringAfter("Bearer ", missingDelimiterValue = "")
            ?.takeIf { it.isNotBlank() }
            ?: return Uni.createFrom().nullItem()

        return identityProviderManager.authenticate(
            HttpSecurityUtils.setRoutingContextAttribute(
                TokenAuthRequest(token),
                context
            )
        )
    }

    override fun getCredentialTransport(context: RoutingContext?): Uni<HttpCredentialTransport?>? =
        Uni.createFrom().item(
        HttpCredentialTransport(
            HttpCredentialTransport.Type.AUTHORIZATION,
            "bearer",
            "token"
        ))

    override fun getChallenge(context: RoutingContext?): Uni<ChallengeData?>? =
        Uni.createFrom().item(
            ChallengeData(401, "WWW-Authenticate", "Bearer")
        )
}

@ApplicationScoped
class IdTokenIdentityProvider @Inject constructor(
    private val identityService: IdentityService
) : IdentityProvider<TokenAuthRequest> {

    override fun getRequestType(): Class<TokenAuthRequest> {
        return TokenAuthRequest::class.java
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun authenticate(
        request: TokenAuthRequest,
        context: AuthenticationRequestContext
    ): Uni<SecurityIdentity> =
        try {
            val token = IdToken(request.token)
            // TODO: replace with CompletableFuture-to-Uni
            runBlocking {
                val result = identityService.verify(token)

                if (result is IdentityResult.Success) {
                    val securityIdentity = QuarkusSecurityIdentity.builder()
                        .setPrincipal(result.value)
                        .addRole(mapRole(result.value.role))
                        .addAttribute(SecurityAttributes.COMMUNITY_ID, result.value.communityId)
                        .addCredential(token)
                        .build()

                    Uni.createFrom().item { securityIdentity }
                } else {
                    Uni.createFrom().nullItem()
                }
            }
        } catch (e: Exception) {
            Log.error("""
                Authentication with ID token failed.
                User was not allowed to log in.
            """.trimIndent(), e)

            Uni.createFrom().nullItem()
        }
}

