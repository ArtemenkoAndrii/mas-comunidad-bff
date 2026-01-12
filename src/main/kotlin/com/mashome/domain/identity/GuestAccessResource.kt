package com.mashome.domain.identity

import com.mashome.common.buildBadRequest
import com.mashome.common.buildOk
import com.mashome.domain.community.CommunityId
import jakarta.annotation.security.RolesAllowed
import jakarta.inject.Inject
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.GET
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response

@Path("/guest")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class GuestAccessResource @Inject constructor(
    private val security: GuestAccessService
) {
    @GET
    @RolesAllowed("ROOT", "ADMIN")
    open suspend fun getGuestToken(@QueryParam("communityId") id: String): Response {
        val communityId = CommunityId.fromStringOrNull(id)
            ?: return buildBadRequest("community id is expected to be a UUID value")

        val result = security.create(communityId)

        return buildOk(result.value)
    }
}
