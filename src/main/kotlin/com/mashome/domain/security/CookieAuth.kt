package com.mashome.domain.security

import com.mashome.domain.identity.IdentityResult
import com.mashome.domain.identity.IdentityService
import com.mashome.domain.identity.SessionCookie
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
class CookieAuth : HttpAuthenticationMechanism {

    override fun getCredentialTypes(): MutableSet<Class<out AuthenticationRequest>> =
        mutableSetOf(CookiesAuthRequest::class.java)

    override fun authenticate(
        context: RoutingContext,
        identityProviderManager: IdentityProviderManager
    ): Uni<SecurityIdentity> {
        val request = context.request()

        if (request.method().name().equals("OPTIONS", ignoreCase = true)) {
            return Uni.createFrom().nullItem()
        }

        val sessionCookie = request.cookies().find { it.name == SESSION_COOKIE_NAME }

        if (getUserSessionCookie(sessionCookie?.value) == null) {
            return Uni.createFrom().nullItem()
        }

        return identityProviderManager.authenticate(
            HttpSecurityUtils.setRoutingContextAttribute(
                CookiesAuthRequest(sessionCookie!!),
                context
            )
        )
    }

    override fun getCredentialTransport(context: RoutingContext?): Uni<HttpCredentialTransport?>? =
        Uni.createFrom().item(
            HttpCredentialTransport(
                HttpCredentialTransport.Type.COOKIE,
                SESSION_COOKIE_NAME,
                SESSION_COOKIE_NAME
        ))

    override fun getChallenge(context: RoutingContext?): Uni<ChallengeData?>? =
        Uni.createFrom().item(ChallengeData(401, null, null))
}

@ApplicationScoped
class CookieIdentityProvider @Inject constructor(
    private val identityService: IdentityService
) : IdentityProvider<CookiesAuthRequest> {

    override fun getRequestType(): Class<CookiesAuthRequest> {
        return CookiesAuthRequest::class.java
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun authenticate(
        request: CookiesAuthRequest,
        context: AuthenticationRequestContext
    ): Uni<SecurityIdentity> =
        try {
            // TODO: replace with CompletableFuture-to-Uni
            runBlocking {
                val cookie = SessionCookie(request.cookie.value)
                val result = identityService
                    .verify(cookie)

                if (result is IdentityResult.Success) {
                    val securityIdentity = QuarkusSecurityIdentity.builder()
                        .setPrincipal(result.value)
                        .addRole(mapRole(result.value.role))
                        .addAttribute(SecurityAttributes.COMMUNITY_ID, result.value.communityId)
                        .addCredential(cookie)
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
