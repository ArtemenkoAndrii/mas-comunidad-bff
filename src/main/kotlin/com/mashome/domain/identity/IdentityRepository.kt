package com.mashome.domain.identity

import com.mashome.common.Email
import kotlin.time.Duration

interface IdentityRepository {
    suspend fun create(identity: Identity, pwd: Password)
    suspend fun update(identity: Identity)
    suspend fun delete(identityId: IdentityId)

    suspend fun lookup(email: Email): Identity?

    suspend fun verify(token: IdToken): Identity?
    suspend fun verify(cookie: SessionCookie): Identity?
    suspend fun createCookie(token: IdToken, expiresIn: Duration): SessionCookie?
}

sealed class IdentityRepositoryException : RuntimeException {
    constructor(message: String, cause: Throwable) : super(message, cause)

    data class DuplicateKeyException(
        val key: Key,
        override val cause: Throwable
    ) : IdentityRepositoryException("Duplicate key: $key", cause)

    enum class Key { EMAIL, ID }
}
