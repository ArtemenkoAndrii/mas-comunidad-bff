package com.mashome.domain.security

import com.mashome.domain.identity.GuestIdentityResult
import com.mashome.domain.identity.GuestIdentityService
import com.mashome.domain.identity.GuestSessionToken
import com.mashome.domain.identity.UserIdentityResult
import com.mashome.domain.identity.UserIdentityService
import com.mashome.domain.identity.UserSessionToken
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
        mutableSetOf(SessionCookie::class.java)

    override fun authenticate(
        context: RoutingContext,
        identityProviderManager: IdentityProviderManager
    ): Uni<SecurityIdentity> {
        val request = context.request()

        if (request.method().name().equals("OPTIONS", ignoreCase = true)) {
            return Uni.createFrom().nullItem()
        }

        val bearer = request.getAuthorizationToken()
        val sessionCookie = request.getSessionCookie()

        if (bearer != null || sessionCookie == null) {
            return Uni.createFrom().nullItem()
        }

        return identityProviderManager.authenticate(
            HttpSecurityUtils.setRoutingContextAttribute(
                sessionCookie,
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
    private val userIdentityService: UserIdentityService,
    private val guestIdentityService: GuestIdentityService,
) : IdentityProvider<SessionCookie> {

    override fun getRequestType(): Class<SessionCookie> {
        return SessionCookie::class.java
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun authenticate(
        request: SessionCookie,
        context: AuthenticationRequestContext
    ): Uni<SecurityIdentity> =
        // TODO: replace with CompletableFuture-to-Uni
        runBlocking {
            val rawSession = request.session
            if (isUserSession(rawSession)) {
                buildUserSecurityIdentity(rawSession)
            } else {
                buildGuestSecurityIdentity(rawSession)
            }
        }

    private suspend fun buildUserSecurityIdentity(rawSession: String): Uni<SecurityIdentity> {
        val token = UserSessionToken(rawSession)
        val result = userIdentityService.verify(token)

        return if (result is UserIdentityResult.Success) {
            val securityIdentity = QuarkusSecurityIdentity.builder()
                .setPrincipal(IdentityPrincipal(result.value))
                .addRole(mapRole(result.value.role))
                .addAttribute(SecurityAttributes.COMMUNITY_ID, result.value.communityId)
                .addCredential(token)
                .build()

            Uni.createFrom().item { securityIdentity }
        } else {
            Uni.createFrom().nullItem()
        }
    }

    private suspend fun buildGuestSecurityIdentity(rawSession: String): Uni<SecurityIdentity> {
        val token = GuestSessionToken(rawSession)
        val result = guestIdentityService.verify(token)

        return if (result is GuestIdentityResult.Success) {
            val securityIdentity = QuarkusSecurityIdentity.builder()
                .setPrincipal(IdentityPrincipal(result.value))
                .addRole(SecurityRoles.GUEST)
                .addAttribute(SecurityAttributes.COMMUNITY_ID, result.value.communityId)
                .addCredential(token)
                .build()

            Uni.createFrom().item { securityIdentity }
        } else {
            Uni.createFrom().nullItem()
        }
    }
}
