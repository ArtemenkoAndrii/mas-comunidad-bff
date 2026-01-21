package com.mashome.integration.iam

import com.mashome.domain.identity.IdentityId
import com.mashome.domain.identity.ServiceAccessToken
import com.mashome.domain.identity.ServiceIdentity
import com.mashome.domain.identity.ServiceIdentityRepository
import com.mashome.integration.iam.GoogleJwtVerifier.Companion.ALLOWED_SERVICES
import com.mashome.integration.iam.GoogleJwtVerifier.Companion.EXPECTED_AUD
import com.mashome.integration.iam.GoogleJwtVerifier.Companion.GOOGLE_ISSUER
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject

@ApplicationScoped
class IAMServiceIdentityRepository @Inject constructor(
    private val verifier: GoogleJwtVerifier
) : ServiceIdentityRepository {

    override suspend fun verify(token: ServiceAccessToken): ServiceIdentity? {
        val jwt = verifier.verify(token.value)
            ?: return null

        if (jwt.issuer != GOOGLE_ISSUER) return null
        if (!jwt.audience.contains(EXPECTED_AUD)) return null
        if (jwt.email != ALLOWED_SERVICES) return null

        return ServiceIdentity(IdentityId(jwt.email))
    }
}
