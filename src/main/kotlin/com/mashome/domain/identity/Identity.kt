package com.mashome.domain.identity

import com.mashome.domain.community.CommunityId
import io.quarkus.runtime.annotations.RegisterForReflection
import io.quarkus.security.credential.Credential

sealed interface Identity {
    val id: IdentityId
}

sealed interface HumanIdentity : Identity {
    val communityId: CommunityId
}

@RegisterForReflection
@JvmInline
value class IdentityId(val value: String)

@JvmInline
value class UserSessionToken(val value: String): Credential

sealed class UserSessionTokenResult() {
    object AuthFailed : UserSessionTokenResult()
    data class Success(val value: UserSessionToken) : UserSessionTokenResult()
}
