package com.mashome.domain

import com.mashome.ComponentTestBase
import io.quarkus.test.junit.QuarkusTest
import io.restassured.RestAssured.given
import org.hamcrest.Matchers.empty
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.nullValue
import org.junit.jupiter.api.Test

@QuarkusTest
class UserIdentityResourceTest : ComponentTestBase() {

    /********************************************************************************
        Endpoint /auth/login
    ********************************************************************************/
    @Test
    fun `login success - returns cookie when authenticated with valid token`() {
        given()
            .header("Authorization", "Bearer $TEST_USER_IDENTITY_ID_TOKEN")
            .contentType("application/json")
            .body("{}")
        .`when`()
            .post("/auth/login")
        .then()
            .statusCode(200)
            .cookie("__session", TEST_USER_IDENTITY_SESSION)
    }

    @Test
    fun `login failed - returns 401 and no cookies when Bearer token is invalid`() {
        given()
            .header("Authorization", "Bearer invalid_token")
            .contentType("application/json")
            .body("{}")
        .`when`()
            .post("/auth/login")
        .then()
            .statusCode(401)
            .cookies(emptyMap<String, String>())
    }

    @Test
    fun `login failed - returns 401 and no cookies when no Authorization header`() {
        given()
            .contentType("application/json")
            .body("{}")
        .`when`()
            .post("/auth/login")
        .then()
            .statusCode(401)
            .cookies(emptyMap<String, String>())
    }

    /********************************************************************************
        Endpoint /auth/me
     ********************************************************************************/
    @Test
    fun `provides session for user identity`() {
        given()
            .cookie("__session", TEST_USER_IDENTITY_SESSION)
            .contentType("application/json")
        .`when`()
            .get("/auth/me")
        .then()
            .statusCode(200)
            .body("authenticated", equalTo(true))
            .body("principalId", equalTo(TEST_USER_ID))
            .body("principalName", equalTo(TEST_USER_DISPLAY_NAME))
            .body("communityId", equalTo(TEST_COMMUNITY_ID))
            .body("communityName", equalTo(TEST_COMMUNITY_NAME))
            .body("roles", hasItem("USER"))
            .body("permissions", empty<Any>())
    }

    @Test
    fun `provides session for guest identity`() {
        given()
            .cookie("__session", TEST_GUEST_IDENTITY_SESSION)
            .contentType("application/json")
        .`when`()
            .get("/auth/me")
        .then()
            .statusCode(200)
            .body("authenticated", equalTo(true))
            .body("principalId", nullValue())
            .body("principalName", nullValue())
            .body("communityId", equalTo(TEST_COMMUNITY_ID))
            .body("communityName", equalTo(TEST_COMMUNITY_NAME))
            .body("roles", hasItem("GUEST"))
            .body("permissions", empty<Any>())
    }

    @Test
    fun `provides no session for no invalid session`() {
        given()
            .cookie("__session", "random-session")
            .contentType("application/json")
        .`when`()
            .get("/auth/me")
        .then()
            .statusCode(401)
    }
}
