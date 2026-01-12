package com.mashome.domain.identity

interface GuestAccessRepository {
    suspend fun create(guestAccess: GuestAccess)
    suspend fun verify(tokenHash: GuestTokenHash): GuestAccess?
}