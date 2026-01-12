package com.mashome.domain.community

import com.mashome.common.buildNotFound
import jakarta.inject.Inject
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.GET
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response

@Path("/communities")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class CommunityResource @Inject constructor(
    private val service: CommunityService
) {
    @GET
    suspend fun list(
    ): List<Community> =
        service.list()

    @GET
    @Path("/{id}")
    suspend fun get(@PathParam("id") id: String): Response {
        val id = CommunityId.fromStringOrNull(id)
            ?: return buildNotFound("Resource '$id' not found")

        return when (val result = service.getById(id)) {
            is CommunityResult.Success ->
                Response.status(Response.Status.OK).entity(result).build()
            else ->
                buildNotFound("Resource '$id' not found")
        }
    }
}
