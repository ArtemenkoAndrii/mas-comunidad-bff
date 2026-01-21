package com.mashome.domain.identity

import com.mashome.common.UnexpectedException
import com.mashome.common.buildOk
import com.mashome.domain.community.Community
import com.mashome.domain.community.CommunityId
import com.mashome.domain.community.CommunityResult
import com.mashome.domain.community.CommunityService
import com.mashome.domain.security.IdentityPrincipal
import com.mashome.domain.security.SecurityAttributes
import com.mashome.domain.user.User
import com.mashome.domain.user.UserId
import com.mashome.domain.user.UserResult
import com.mashome.domain.user.UserService
import io.quarkus.security.Authenticated
import io.quarkus.security.identity.SecurityIdentity
import jakarta.inject.Inject
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.GET
import jakarta.ws.rs.NotAuthorizedException
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.NewCookie
import jakarta.ws.rs.core.NewCookie.Builder
import jakarta.ws.rs.core.Response
import kotlin.time.Duration.Companion.days

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class UserIdentityResource @Inject constructor(
    private val userIdentityService: UserIdentityService,
    private val securityIdentity: SecurityIdentity,
    private val communityService: CommunityService,
    private val userService: UserService
) {
    @POST
    @Path("/login")
    @Authenticated
    suspend fun login(): Response =
        if (!hasCookie()) {
            val cookie = buildCookie()
            Response.ok().cookie(cookie).build()
        } else {
            Response.noContent().build()
        }

    @GET
    @Path("/me")
    @Authenticated
    open suspend fun me(): Response {
        val identity = (securityIdentity.principal as? IdentityPrincipal)?.identity
            ?: throw UnexpectedException("Security identity is empty")

        val principal = getUser((identity as? UserIdentity)?.userId)
        val community = getCommunity(securityIdentity.attributes[SecurityAttributes.COMMUNITY_ID] as? CommunityId)

        val response = AuthMeResponse(
            authenticated = true,
            principalId = principal?.id?.value,
            principalName = principal?.displayName,
            communityId = community?.id?.value,
            communityName = community?.name,
            roles = securityIdentity.roles,
            permissions = emptySet()
        )

        return buildOk(response)
    }

    private fun hasCookie() = securityIdentity.credentials.any { it is UserSessionToken }

    private suspend fun buildCookie(): NewCookie {
        val token: IdToken = securityIdentity.credentials.firstNotNullOfOrNull { it as? IdToken }
            ?: throw NotAuthorizedException("Session expired or token revoked")
        val expiresIn = 7.days
        val cookie = userIdentityService.createCookie(token, expiresIn)

        return when(cookie) {
            is UserSessionTokenResult.Success ->
                Builder(COOKIE_NAME)
                    .value(cookie.value.value)
                    .httpOnly(true)
                    //.secure(true)
                    .sameSite(NewCookie.SameSite.LAX)
                    .path("/")
                    .maxAge(expiresIn.inWholeSeconds.toInt())
                    .build()

            is UserSessionTokenResult.AuthFailed ->
                throw NotAuthorizedException("Session expired or token revoked")
        }
    }

    private suspend fun getUser(id: UserId?): User? {
        if (id == null) {
            return null
        }

        return when (val result = userService.getById(id)) {
            is UserResult.Success -> result.value
            else -> null
        }
    }

    private suspend fun getCommunity(id: CommunityId?): Community? {
        if (id == null) {
            return null
        }

        return when (val result = communityService.getById(id)) {
            is CommunityResult.Success -> result.value
            else -> null
        }
    }

    companion object {
        const val COOKIE_NAME = "__session"
    }
}
