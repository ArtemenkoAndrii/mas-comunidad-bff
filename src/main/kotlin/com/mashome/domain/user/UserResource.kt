package com.mashome.domain.user

import com.mashome.common.buildBadRequest
import com.mashome.domain.community.CommunityId
import com.mashome.domain.identity.Identity
import com.mashome.domain.security.SecurityRoles
import io.quarkus.logging.Log
import io.quarkus.security.Authenticated
import io.quarkus.security.identity.SecurityIdentity
import jakarta.annotation.security.RolesAllowed
import jakarta.inject.Inject
import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.GET
import jakarta.ws.rs.PATCH
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import org.openapitools.jackson.nullable.JsonNullable

@Path("/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class UserResource @Inject constructor(
    private val service: UserService,
    private val securityIdentity: SecurityIdentity,
) {
    @GET
    @RolesAllowed(SecurityRoles.USER, SecurityRoles.ADMIN, SecurityRoles.GUEST)
    open suspend fun list(
        @QueryParam("communityId") communityId: String
    ): Response {
        val validCommunityId = CommunityId.fromStringOrNull (communityId)
            ?: return buildBadRequest(COMMUNITY_ID_INVALID)

        val response = service.list(validCommunityId)

        return Response
            .status(Response.Status.OK)
            .entity(response)
            .build()
    }

    @GET
    @Path("/{id}")
    @RolesAllowed("ROOT", "ADMIN")
    open suspend fun get(@PathParam("id") id: String): Response {
        val id = UserId.fromStringOrNull(id)
            ?: return buildBadRequest(USER_ID_INVALID)

        return when(val res = service.getById(id)) {
            is UserResult.Success -> {
                Log.debug("Success response is ${res.value}")
                Response.status(Response.Status.OK).entity(res.value).build()
            }
            else -> {
                Log.debug("Failed response is")
                Response.status(Response.Status.NOT_FOUND).build()
            }
        }
    }

    @POST
    @RolesAllowed("ROOT", "ADMIN")
    open suspend fun create(@Valid req: UserCreatePayload): Response {
        val validCommunityId = CommunityId.fromStringOrNull (req.communityId)
            ?: return buildBadRequest(COMMUNITY_ID_INVALID)

        val result = service.create(
            displayName = req.displayName,
            email = com.mashome.common.Email(req.email),
            apartment = req.apartment,
            avatarUrl = req.avatarUrl,
            communityId = validCommunityId,
            role = User.Role.valueOf(req.role))

        return when(result) {
            is UserResult.Success ->
                Response.status(Response.Status.CREATED).entity(result).build()
            is UserResult.IllegalAttribute ->
                Response.status(Response.Status.BAD_REQUEST).entity("'${result.name}' is invalid").build()
            else ->
                Response.status(Response.Status.CONFLICT).build()
        }
    }

    @PATCH
    @Path("/{id}")
    @RolesAllowed("ROOT", "ADMIN")
    open suspend fun patch(@PathParam("id") id: String, @Valid req: UserUpdatePayload): Response {
        val id = UserId.fromStringOrNull(id)
            ?: return buildBadRequest(USER_ID_INVALID)

        val user = (service.getById(id) as? UserResult.Success)?.value
            ?: return Response.status(Response.Status.NOT_FOUND).build()

        val patchedUser = user.copy(
            communityId = req.communityId.toType { CommunityId(it) }
                .orElse(user.communityId),
            displayName = req.displayName
                .orElse(user.displayName),
            email = req.email.toType { com.mashome.common.Email(it) }
                .orElse(user.email),
            apartment = req.apartment
                .orElse(user.apartment),
            role = req.role.toType { User.Role.valueOf(it) }
                .orElse(user.role),
            isActive = req.active
                .orElse(user.isActive),
            avatarUrl = req.avatarUrl
                .orElse(user.avatarUrl)
        )

        val result = service.update(patchedUser)

        return when(result) {
            is UserResult.Success ->
                Response.status(Response.Status.OK).entity(result).build()
            is UserResult.IllegalAttribute ->
                Response.status(Response.Status.BAD_REQUEST).entity("'${result.name}' is invalid").build()
            else ->
                Response.status(Response.Status.CONFLICT).build()
        }
    }

    @GET
    @Path("/me")
    @Authenticated
    open suspend fun me(): Response {
        val id = (securityIdentity.principal as? Identity)?.userId
            ?: throw UserException("Missing userId in security context")

        return get(id.value)
    }

    companion object {
        const val COMMUNITY_ID_INVALID = "'communityId' has to be UUID value"
        const val USER_ID_INVALID = "'userId' has to be UUID value"
    }
}

data class UserCreatePayload(
    @field:NotBlank
    val communityId: String = "",
    @field:NotBlank
    val displayName: String = "",
    @field:Email
    val email: String = "",
    @field:NotBlank
    val apartment: String = "",
    @field:Pattern(regexp = "TENANT|OWNER|PRESIDENT|ADMIN")
    val role: String = "",
    @field:NotNull
    val active: Boolean,
    val avatarUrl: String? = null
)

data class UserUpdatePayload(
    @field:NotBlank
    val communityId: JsonNullable<String> = JsonNullable.undefined(),
    @field:NotBlank
    val displayName: JsonNullable<@NotBlank String> = JsonNullable.undefined(),
    @field:NotBlank
    @field:Email
    val email: JsonNullable<String> = JsonNullable.undefined(),
    @field:NotBlank
    val apartment: JsonNullable<String> = JsonNullable.undefined(),
    @field:NotBlank
    @field:Pattern(regexp = "TENANT|OWNER|PRESIDENT|ADMIN|ROOT")
    val role: JsonNullable<String> = JsonNullable.undefined(),
    @field:NotNull
    val active: JsonNullable<Boolean> = JsonNullable.undefined(),
    val avatarUrl: JsonNullable<String> = JsonNullable.undefined()
)

fun <T> JsonNullable<String>.toType(transformer: (String) -> T): JsonNullable<T> =
    when {
        !isPresent -> JsonNullable.undefined()
        else -> {
            val v = orElse(null)
            if (v == null) JsonNullable.of(null)
            else JsonNullable.of(transformer(v))
        }
    }
