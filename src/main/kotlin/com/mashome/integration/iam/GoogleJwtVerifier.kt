package com.mashome.integration.iam

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.jwk.source.JWKSource
import com.nimbusds.jose.jwk.source.JWKSourceBuilder
import com.nimbusds.jose.proc.JWSVerificationKeySelector
import com.nimbusds.jose.proc.SecurityContext
import com.nimbusds.jwt.proc.ConfigurableJWTProcessor
import com.nimbusds.jwt.proc.DefaultJWTProcessor
import jakarta.enterprise.context.ApplicationScoped
import org.jboss.logging.Logger
import java.net.URI
import java.time.Instant

@ApplicationScoped
class GoogleJwtVerifier {

    companion object {
        const val ALLOWED_SERVICES = "mas-home-backend@mas-home.iam.gserviceaccount.com"
        const val EXPECTED_AUD = "https://bff-2vjdegggsq-ew.a.run.app"
        const val GOOGLE_ISSUER = "https://accounts.google.com"
        private const val GOOGLE_JWKS_URL =
            "https://www.googleapis.com/oauth2/v3/certs"
        private val logger = Logger.getLogger(GoogleJwtVerifier::class.java)
    }

    private val jwkSource: JWKSource<SecurityContext> =
        JWKSourceBuilder.create<SecurityContext>(URI(GOOGLE_JWKS_URL).toURL())
            .build()

    private val jwtProcessor: ConfigurableJWTProcessor<SecurityContext> =
        DefaultJWTProcessor<SecurityContext>().apply {
            jwsKeySelector = JWSVerificationKeySelector(
                JWSAlgorithm.RS256,
                jwkSource
            )
        }

    fun verify(rawToken: String): VerifiedGoogleJwt? {
        return try {
            val claims = jwtProcessor.process(rawToken, null)

            val issuer = claims.issuer ?: run {
                logger.debug("JWT missing issuer claim")
                return null
            }
            val audience = claims.audience ?: run {
                logger.debug("JWT missing audience claim")
                return null
            }
            val email = claims.getStringClaim("email") ?: run {
                logger.debug("JWT missing email claim")
                return null
            }
            val exp = claims.expirationTime?.toInstant() ?: run {
                logger.debug("JWT missing expiration time")
                return null
            }

            if (exp.isBefore(Instant.now())) {
                logger.debug("JWT has expired")
                return null
            }

            VerifiedGoogleJwt(
                issuer = issuer,
                audience = audience,
                email = email,
                expiresAt = exp
            )
        } catch (e: Exception) {
            logger.warn("Failed to verify JWT", e)
            null
        }
    }
}

data class VerifiedGoogleJwt(
    val issuer: String,
    val audience: List<String>,
    val email: String,
    val expiresAt: Instant
)
