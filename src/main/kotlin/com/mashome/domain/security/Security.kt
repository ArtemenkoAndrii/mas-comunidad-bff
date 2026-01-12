package com.mashome.domain.security

import com.mashome.domain.user.User
import io.quarkus.security.identity.request.BaseAuthenticationRequest
import io.vertx.core.http.Cookie

fun mapRole(role: User.Role?): String =
    when(role) {
        User.Role.TENANT -> SecurityRoles.USER
        User.Role.OWNER -> SecurityRoles.USER
        User.Role.PRESIDENT -> SecurityRoles.USER
        User.Role.ADMIN -> SecurityRoles.ADMIN
        else -> SecurityRoles.GUEST
    }

object SecurityAttributes {
    const val COMMUNITY_ID = "communityId"
}

object SecurityRoles {
    const val GUEST = "GUEST"
    const val USER = "USER"
    const val ADMIN = "ADMIN"
}

data class TokenAuthRequest(val token: String) : BaseAuthenticationRequest()
data class CookiesAuthRequest(val cookie: Cookie) : BaseAuthenticationRequest()
data class GuestAuthRequest(val token: String) : BaseAuthenticationRequest()

fun getGuestSessionCookie(value: String?): String? =
    value?.takeIf { it.length < COOKIE_LENGTH_SEGREGATOR }

fun getUserSessionCookie(value: String?): String? =
    value?.takeIf { it.length > COOKIE_LENGTH_SEGREGATOR }

const val SESSION_COOKIE_NAME = "__session"
const val GUEST_PARAM_NAME = "guest"
private const val COOKIE_LENGTH_SEGREGATOR = 40