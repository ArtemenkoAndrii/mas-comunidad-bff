package com.mashome.domain.security

import com.mashome.domain.identity.IdToken
import com.mashome.domain.identity.ServiceAccessToken
import com.mashome.domain.identity.ServiceIdentityResult
import com.mashome.domain.identity.ServiceIdentityService
import com.mashome.domain.identity.UserIdentityResult
import com.mashome.domain.identity.UserIdentityService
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
class TokenAuth : HttpAuthenticationMechanism {

    override fun getCredentialTypes(): MutableSet<Class<out AuthenticationRequest>> =
        mutableSetOf(UserToken::class.java)

    override fun authenticate(
        context: RoutingContext,
        identityProviderManager: IdentityProviderManager
    ): Uni<SecurityIdentity> {
        val request = context.request()

        if (request.method().name().equals("OPTIONS", ignoreCase = true)) {
            return Uni.createFrom().nullItem()
        }

        val token = request.getAuthorizationToken()
            ?: return Uni.createFrom().nullItem()

        return identityProviderManager.authenticate(
            HttpSecurityUtils.setRoutingContextAttribute(
                token,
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
    private val userIdentityService: UserIdentityService,
    private val serviceIdentityService: ServiceIdentityService
) : IdentityProvider<UserToken> {

    override fun getRequestType(): Class<UserToken> {
        return UserToken::class.java
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun authenticate(
        request: UserToken,
        context: AuthenticationRequestContext
    ): Uni<SecurityIdentity> =
        // TODO: replace with CompletableFuture-to-Uni
        runBlocking {
            val rawToken = request.token
            buildUserSecurityIdentity(rawToken)?.let { Uni.createFrom().item { it } }
                ?: buildServiceSecurityIdentity(rawToken)?.let { Uni.createFrom().item { it } }
                ?: Uni.createFrom().nullItem()
        }

    private suspend fun buildUserSecurityIdentity(rawToken: String): QuarkusSecurityIdentity? {
        val token = IdToken(rawToken)
        val result = userIdentityService.verify(token)

        return if (result is UserIdentityResult.Success) {
            val securityIdentity = QuarkusSecurityIdentity.builder()
                .setPrincipal(IdentityPrincipal(result.value))
                .addRole(mapRole(result.value.role))
                .addAttribute(SecurityAttributes.COMMUNITY_ID, result.value.communityId)
                .addCredential(token)
                .build()

            return securityIdentity
        } else {
            null
        }
    }

    private suspend fun buildServiceSecurityIdentity(rawToken: String): QuarkusSecurityIdentity? {
        val token = ServiceAccessToken(rawToken)
        val result = serviceIdentityService.verify(token)

        return if (result is ServiceIdentityResult.Success) {
            val securityIdentity = QuarkusSecurityIdentity.builder()
                .setPrincipal(IdentityPrincipal(result.value))
                .addRole(SecurityRoles.SERVICE)
                .addCredential(token)
                .build()

            securityIdentity
        } else {
            null
        }
    }
}
