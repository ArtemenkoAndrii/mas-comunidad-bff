package com.mashome

import com.mashome.common.Email
import com.mashome.domain.community.CommunityId
import com.mashome.domain.identity.GuestAccess
import com.mashome.domain.identity.GuestAccessId
import com.mashome.domain.identity.GuestAccessRepository
import com.mashome.domain.identity.GuestSessionTokenHash
import com.mashome.domain.identity.IdToken
import com.mashome.domain.identity.IdentityId
import com.mashome.domain.identity.UserIdentity
import com.mashome.domain.identity.UserIdentityRepository
import com.mashome.domain.identity.UserSessionToken
import com.mashome.domain.user.User
import com.mashome.domain.user.User.Role
import com.mashome.domain.user.UserId
import com.mashome.domain.user.UserRepository
import io.mockk.coEvery
import io.quarkiverse.test.junit.mockk.InjectMock
import io.quarkus.test.junit.QuarkusTest
import org.junit.jupiter.api.BeforeEach
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.time.Duration

@QuarkusTest
abstract class ComponentTestBase {
    @InjectMock
    lateinit var userIdentityRepository: UserIdentityRepository

    @InjectMock
    lateinit var userRepository: UserRepository

    @InjectMock
    lateinit var guestAccessRepository: GuestAccessRepository

    @BeforeEach
    fun setupMocks() {
        setupUserIdentities()
        setupGuestIdentities()
        setupUsers()
    }

    private fun setupUserIdentities() {
        coEvery {
            userIdentityRepository.verify(any<IdToken>())
        } returns null

        coEvery {
            userIdentityRepository.verify(
                IdToken(TEST_USER_IDENTITY_ID_TOKEN)
            )
        } returns UserIdentity(
            id = IdentityId(TEST_IDENTITY_ID),
            userId = UserId(TEST_USER_ID),
            communityId = CommunityId(TEST_COMMUNITY_ID),
            email = Email(TEST_USER_EMAIL),
            displayName = TEST_USER_DISPLAY_NAME,
            role = Role.OWNER
        )

        coEvery {
            userIdentityRepository.verify(
                any<UserSessionToken>()
            )
        } returns null

        coEvery {
            userIdentityRepository.verify(
                UserSessionToken(TEST_USER_IDENTITY_SESSION)
            )
        } returns UserIdentity(
            id = IdentityId(TEST_IDENTITY_ID),
            userId = UserId(TEST_USER_ID),
            communityId = CommunityId(TEST_COMMUNITY_ID),
            email = Email(TEST_USER_EMAIL),
            displayName = TEST_USER_DISPLAY_NAME,
            role = User.Role.OWNER
        )

        coEvery {
            userIdentityRepository.createCookie(
                any<IdToken>(),
                any<Duration>()
            )
        } returns UserSessionToken(TEST_USER_IDENTITY_SESSION)

        coEvery {
            userIdentityRepository.createCookie(any<IdToken>(), any<Duration>())
        } returns UserSessionToken(TEST_USER_IDENTITY_SESSION)
    }

    private fun setupGuestIdentities() {
        coEvery {
            guestAccessRepository.verify(
                any<GuestSessionTokenHash>()
            )
        } returns null

        coEvery {
            guestAccessRepository.verify(
                GuestSessionTokenHash(TEST_GUEST_TOKEN_HASH)
            )
        } returns GuestAccess(
            id = GuestAccessId(TEST_GUEST_ACCESS_ID),
            hash = GuestSessionTokenHash(TEST_GUEST_TOKEN_HASH),
            communityId = CommunityId(TEST_COMMUNITY_ID),
            expiresAt = Instant.now().plusSeconds(60 * 60 * 60),
            revoked = false
        )
    }

    private fun setupUsers() {
//        coEvery {
//            userRepository.getById(any<UserId>())
//        } returns null

        coEvery {
            userRepository.getById(UserId(TEST_USER_ID))
        } returns User (
            id = UserId(TEST_USER_ID),
            displayName = TEST_USER_DISPLAY_NAME,
            email = Email(TEST_USER_EMAIL),
            apartment = "3A",
            avatarUrl = null,
            communityId = CommunityId(TEST_COMMUNITY_ID),
            role = Role.OWNER,
            isActive = true,
            createdBy = UserId(TEST_USER_ID),
            createdAt = LocalDateTime.of(2025, 1, 1, 9, 0, 0).toInstant(ZoneOffset.UTC)
        )
    }

    companion object {
        const val TEST_USER_ID = "0fb80c16-b1d1-4f98-ab57-31dadc1cb4eb"
        const val TEST_USER_EMAIL = "test@mail.com"
        const val TEST_USER_DISPLAY_NAME = "Test User"

        const val TEST_COMMUNITY_ID = "41caabc5-5264-42ef-86ac-3a68c7662c8e"
        const val TEST_COMMUNITY_NAME = "Test community"

        const val TEST_IDENTITY_ID = "d46347ce-3332-42e6-964a-f2a5e19a6636"

        const val TEST_USER_IDENTITY_ID_TOKEN = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwibmFtZSI6IkpvaG4gRG9lIiwiaWF0IjoxNTE2MjM5MDIyfQ.Sf1KxwRJSMekKF2QT4fwpMeJf36POk6yJV_adQssw5c"
        const val TEST_USER_IDENTITY_SESSION = "user-session-should-be-longer-then-40-characters"
        const val TEST_GUEST_IDENTITY_SESSION = "guest-session-less-then-40"

        const val TEST_GUEST_ACCESS_ID = "3dcafe88-0362-4a03-83dd-2da4b03204c7"
        const val TEST_GUEST_TOKEN_HASH = "dc42b93c465b02d85153fb172639d6260a6e669608b752dbbbe97ca678658bc0"
    }
}
