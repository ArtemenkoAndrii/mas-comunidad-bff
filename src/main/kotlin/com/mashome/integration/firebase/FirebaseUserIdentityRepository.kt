package com.mashome.integration.firebase

import com.google.firebase.auth.AuthErrorCode
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseToken
import com.google.firebase.auth.SessionCookieOptions
import com.google.firebase.auth.UserRecord
import com.mashome.common.Email
import com.mashome.common.await
import com.mashome.domain.community.CommunityId
import com.mashome.domain.identity.IdToken
import com.mashome.domain.identity.IdentityId
import com.mashome.domain.identity.IdentityRepositoryException
import com.mashome.domain.identity.Password
import com.mashome.domain.identity.UserIdentity
import com.mashome.domain.identity.UserIdentityRepository
import com.mashome.domain.identity.UserSessionToken
import com.mashome.domain.user.User
import com.mashome.domain.user.UserId
import io.quarkus.logging.Log
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import kotlin.time.Duration


@ApplicationScoped
class FirebaseUserIdentityRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) : UserIdentityRepository {
    override suspend fun create(identity: UserIdentity, pwd: Password) =
        try {
            doCreate(identity, pwd)
        } catch (e: FirebaseAuthException) {
            when(e.authErrorCode) {
                AuthErrorCode.EMAIL_ALREADY_EXISTS ->
                    throw IdentityRepositoryException.DuplicateKeyException(IdentityRepositoryException.Key.EMAIL, e)
                AuthErrorCode.UID_ALREADY_EXISTS ->
                    throw IdentityRepositoryException.DuplicateKeyException(IdentityRepositoryException.Key.ID, e)
                else -> throw e
            }
        }

    override suspend fun update(identity: UserIdentity) =
        try {
            doUpdate(identity)
        } catch (e: FirebaseAuthException) {
            when(e.authErrorCode) {
                AuthErrorCode.EMAIL_ALREADY_EXISTS ->
                    throw IdentityRepositoryException.DuplicateKeyException(IdentityRepositoryException.Key.EMAIL, e)
                AuthErrorCode.UID_ALREADY_EXISTS ->
                    throw IdentityRepositoryException.DuplicateKeyException(IdentityRepositoryException.Key.ID, e)
                else -> throw e
            }
        }

    override suspend fun delete(identityId: IdentityId) {
        firebaseAuth.deleteUserAsync(identityId.value).await()
    }

    override suspend fun lookup(email: Email): UserIdentity? =
        try {
            firebaseAuth.getUserByEmailAsync(email.value)
                .await()
                .toUserIdentity()
        } catch (e: FirebaseAuthException) {
            if (e.authErrorCode == AuthErrorCode.USER_NOT_FOUND) null else throw e
        } catch (_: IllegalArgumentException) {
            null
        }

    override suspend fun verify(token: IdToken): UserIdentity? =
        try {
            firebaseAuth.verifyIdTokenAsync(token.value, false)
                .await()
                .toUserIdentity()
        } catch (e: FirebaseAuthException) {
            when (e.authErrorCode) {
                AuthErrorCode.EXPIRED_ID_TOKEN -> null
                AuthErrorCode.REVOKED_ID_TOKEN -> null
                else -> null
            }
        }

    override suspend fun verify(cookie: UserSessionToken): UserIdentity? =
        try {
            firebaseAuth.verifySessionCookieAsync(cookie.value, false)
                .await()
                .toUserIdentity()
        } catch (e: FirebaseAuthException) {
            when (e.authErrorCode) {
                AuthErrorCode.EXPIRED_SESSION_COOKIE -> null
                else -> throw e
            }
        }

    override suspend fun createCookie(token: IdToken, expiresIn: Duration): UserSessionToken? {
        val options = SessionCookieOptions
            .builder()
            .setExpiresIn(expiresIn.inWholeMilliseconds)
            .build()

        return try {
            firebaseAuth.createSessionCookieAsync(token.value, options)
                .await()
                .let { UserSessionToken(it) }
        } catch (e: Exception) {
            when (e) {
                is FirebaseAuthException if e.authErrorCode == AuthErrorCode.USER_NOT_FOUND -> null
                is IllegalArgumentException -> null
                else -> throw e
            }
        }
    }

    private suspend fun doCreate(identity: UserIdentity, pwd: Password) {
        val uid = identity.id.value

        val request = UserRecord.CreateRequest()
            .setUid(uid)
            .setEmail(identity.email.value)
            .setDisplayName(identity.displayName)
            .setDisabled(false)
            .setPassword(pwd.value)

        firebaseAuth.createUserAsync(request).await()

        val claims = mutableMapOf<String, Any>()
        claims[ROLE] = identity.role.name
        claims[USER_ID] = identity.userId.value
        claims[COMMUNITY_ID] = identity.communityId.value
        try {
            firebaseAuth.setCustomUserClaimsAsync(uid, claims).await()
        } catch (e: Exception) {
            firebaseAuth.deleteUserAsync(uid).await()
            throw e
        }
    }

    private suspend fun doUpdate(identity: UserIdentity) {
        val uid = identity.id.value

        val request = UserRecord.UpdateRequest(uid)
            .setEmail(identity.email.value)
            .setDisplayName(identity.displayName)

        firebaseAuth.updateUserAsync(request).await()

        val claims = mutableMapOf<String, Any>()
        claims[ROLE] = identity.role.name
        claims[USER_ID] = identity.userId.value
        claims[COMMUNITY_ID] = identity.communityId.value
        try {
            firebaseAuth.setCustomUserClaimsAsync(uid, claims).await()
        } catch (e: Exception) {
            Log.errorf(e, """
                Identity %s update failed!
                The claims are lost, so ROLE, USER_ID or COMMUNITY_ID may be invalid
            """.trimIndent(),
                identity.id)
            throw e
        }
    }

    private fun Any?.toRole(): User.Role =
        try {
            User.Role.valueOf(this.toString())
        } catch (_: Exception) {
            User.Role.OWNER
        }

    private fun FirebaseToken.toUserIdentity(): UserIdentity {
        val email = requireNotNull(email) { "Token email is null" }
        val displayName = requireNotNull(name) { "Token displayName is null" }
        return UserIdentity(
            id = IdentityId(uid),
            email = Email(email),
            displayName = displayName,
            role = claims[ROLE].toRole(),
            userId = UserId(claims[USER_ID].toString()),
            communityId = CommunityId(claims[COMMUNITY_ID].toString())
        )
    }

    private fun UserRecord.toUserIdentity(): UserIdentity {
        val email = requireNotNull(email) { "Token email is null" }
        val displayName = requireNotNull(displayName) { "Token displayName is null" }

        return UserIdentity(
            id = IdentityId(uid),
            email = Email(email),
            displayName = displayName,
            role = customClaims[ROLE].toRole(),
            userId = UserId(customClaims[USER_ID].toString()),
            communityId = CommunityId(customClaims[COMMUNITY_ID].toString())
        )
    }

    companion object {
        const val ROLE = "role"
        const val USER_ID = "userId"
        const val COMMUNITY_ID = "communityId"
    }
}
