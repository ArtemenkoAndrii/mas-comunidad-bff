package com.mashome.common

import com.mashome.ComponentTestBase
import io.quarkus.test.junit.QuarkusTest
import io.restassured.RestAssured.given
import org.junit.jupiter.api.Test

@QuarkusTest
class UnhandledExceptionMapperTest : ComponentTestBase()  {
    @Test
    fun `should fail with wrong method`() {
        given()
            .cookie("__session", TEST_GUEST_IDENTITY_SESSION)
            .contentType("application/json")
            .body("{}")
            .`when`()
            .post("/auth/me")
            .then()
            .statusCode(405)
    }
}