package com.mashome.domain.identity

import io.quarkus.runtime.annotations.RegisterForReflection
import io.quarkus.security.credential.Credential

@RegisterForReflection
data class ServiceIdentity(
    override val id: IdentityId
) : Identity

sealed class ServiceIdentityResult() {
    data class Success(val value: ServiceIdentity) : ServiceIdentityResult()
    object NotFound : ServiceIdentityResult()
}

@JvmInline
value class ServiceAccessToken(val value: String): Credential