package com.mashome.domain.identity

import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject

@ApplicationScoped
class ServiceIdentityService @Inject constructor(
    private val serviceIdentityRepository: ServiceIdentityRepository
) {
    suspend fun verify(token: ServiceAccessToken): ServiceIdentityResult {
        val result = serviceIdentityRepository.verify(token)

        return if (result != null) {
            ServiceIdentityResult.Success(result)
        } else {
            ServiceIdentityResult.NotFound
        }
    }
}
