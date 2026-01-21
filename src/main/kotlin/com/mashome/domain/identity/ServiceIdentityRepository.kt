package com.mashome.domain.identity

interface ServiceIdentityRepository {
    suspend fun verify(token: ServiceAccessToken): ServiceIdentity?
}