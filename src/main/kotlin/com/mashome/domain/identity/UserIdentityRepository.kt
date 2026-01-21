package com.mashome.domain.identity

import com.mashome.common.Email
import kotlin.time.Duration

interface UserIdentityRepository {
    suspend fun create(identity: UserIdentity, pwd: Password)
    suspend fun update(identity: UserIdentity)
    suspend fun delete(identityId: IdentityId)

    suspend fun lookup(email: Email): UserIdentity?

    suspend fun verify(token: IdToken): UserIdentity?
    suspend fun verify(cookie: UserSessionToken): UserIdentity?
    suspend fun createCookie(token: IdToken, expiresIn: Duration): UserSessionToken?
}

sealed class IdentityRepositoryException : RuntimeException {
    constructor(message: String, cause: Throwable) : super(message, cause)

    data class DuplicateKeyException(
        val key: Key,
        override val cause: Throwable
    ) : IdentityRepositoryException("Duplicate key: $key", cause)

    enum class Key { EMAIL, ID }
}
