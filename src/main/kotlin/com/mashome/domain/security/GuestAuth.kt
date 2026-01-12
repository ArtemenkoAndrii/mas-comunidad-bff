package com.mashome.domain.security

import com.mashome.domain.identity.Guest
import com.mashome.domain.identity.GuestAccessResult
import com.mashome.domain.identity.GuestAccessService
import com.mashome.domain.identity.GuestToken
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
class GuestAuth : HttpAuthenticationMechanism {

    override fun getCredentialTypes(): MutableSet<Class<out AuthenticationRequest>> =
        mutableSetOf(TokenAuthRequest::class.java)

    override fun authenticate(
        context: RoutingContext,
        identityProviderManager: IdentityProviderManager
    ): Uni<SecurityIdentity> {
        val request = context.request()

        val sessionCookie = request.cookies().find { it.name == SESSION_COOKIE_NAME }?.value

        if (request.method().name().equals("OPTIONS", ignoreCase = true)
            || request.getHeader("Authorization") != null
            || getUserSessionCookie(sessionCookie) != null ) {
            return Uni.createFrom().nullItem()
        }

        val token = request.getParam(GUEST_PARAM_NAME)
            ?: getGuestSessionCookie(sessionCookie)
            ?: return Uni.createFrom().nullItem()

        return identityProviderManager.authenticate(
            HttpSecurityUtils.setRoutingContextAttribute(
                GuestAuthRequest(token),
                context
            )
        )
    }

    override fun getCredentialTransport(context: RoutingContext?): Uni<HttpCredentialTransport?>? =
        Uni.createFrom().item(
            HttpCredentialTransport(
                HttpCredentialTransport.Type.OTHER_HEADER,
                GUEST_PARAM_NAME,
                GUEST_PARAM_NAME
            ))

    override fun getChallenge(context: RoutingContext?): Uni<ChallengeData?>? =
        Uni.createFrom().item(
            ChallengeData(401, null, null)
        )
}

@ApplicationScoped
class GuestProvider @Inject constructor(
    private val guestAccessService: GuestAccessService
) : IdentityProvider<GuestAuthRequest> {

    override fun getRequestType(): Class<GuestAuthRequest> {
        return GuestAuthRequest::class.java
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun authenticate(
        request: GuestAuthRequest,
        context: AuthenticationRequestContext
    ): Uni<SecurityIdentity> =
        try {
            runBlocking {
                val guestToken = GuestToken(request.token)
                val result = guestAccessService.verify(guestToken)

                if (result is GuestAccessResult.Success) {
                    val securityIdentity = QuarkusSecurityIdentity.builder()
                        .setPrincipal(Guest())
                        .addRole(SecurityRoles.GUEST)
                        .addAttribute(SecurityAttributes.COMMUNITY_ID, result.value.communityId)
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
