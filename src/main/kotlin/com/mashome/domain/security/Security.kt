package com.mashome.domain.security

import com.mashome.domain.identity.Identity
import com.mashome.domain.user.User
import io.quarkus.security.identity.request.BaseAuthenticationRequest
import io.vertx.core.http.HttpServerRequest
import java.security.Principal

object SecurityAttributes {
    const val COMMUNITY_ID = "communityId"
}

object SecurityRoles {
    const val GUEST = "GUEST"
    const val USER = "USER"
    const val ADMIN = "ADMIN"
    const val SERVICE = "SERVICE"
}

data class UserToken(val token: String) : BaseAuthenticationRequest()
data class SessionCookie(val session: String) : BaseAuthenticationRequest()

class BasicPrincipal(
    private val name: String
) : Principal {
    override fun getName(): String = name
}

const val SESSION_COOKIE_NAME = "__session"
const val GUEST_PARAM_NAME = "guest"
private const val COOKIE_LENGTH_SEGREGATOR = 40

class IdentityPrincipal(
    val identity: Identity
) : Principal by BasicPrincipal(identity.id.value)

fun mapRole(role: User.Role?): String =
    when(role) {
        User.Role.TENANT -> SecurityRoles.USER
        User.Role.OWNER -> SecurityRoles.USER
        User.Role.PRESIDENT -> SecurityRoles.USER
        User.Role.ADMIN -> SecurityRoles.ADMIN
        else -> SecurityRoles.GUEST
    }

fun isUserSession(value: String) =
    value.length > COOKIE_LENGTH_SEGREGATOR

fun HttpServerRequest.getAuthorizationToken(): UserToken? {
    val token = getHeader("Authorization")
        ?.takeIf { it.startsWith("Bearer ", ignoreCase = true) }
        ?.substringAfter("Bearer ")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: return null

    return UserToken(token)
}

fun HttpServerRequest.getSessionCookie(): SessionCookie? {
    val cookieHeader = getHeader("Cookie") ?: return null

    val value = cookieHeader
        .split(';')
        .asSequence()
        .map { it.trim() }
        .mapNotNull {
            val index = it.indexOf('=')
            if (index <= 0) null
            else it.substring(0, index) to it.substring(index + 1)
        }
        .firstOrNull { (name, _) -> name == SESSION_COOKIE_NAME }
        ?.second
        ?.takeIf { it.isNotBlank() }
        ?: return null

    return SessionCookie(value)
}
