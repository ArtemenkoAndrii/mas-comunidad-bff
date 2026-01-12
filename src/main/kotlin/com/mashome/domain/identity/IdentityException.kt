package com.mashome.domain.identity

sealed class IdentityException(
    open val code: String,
    override val message: String
) : RuntimeException(message) {

    data class EmailAlreadyExists(val email: String) : IdentityException(
        code = "USER_EMAIL_CONFLICT",
        message = "Identity with email '$email' already exists"
    )

    object TokenHasExpired : IdentityException(
        code = "EXPIRED_ID_TOKEN",
        message = "Identity id token has been expired"
    )

    object InvalidToken : IdentityException(
        code = "INVALID_ID_TOKEN",
        message = "Identity id token is invalid"
    )

    object InvalidCookie : IdentityException(
        code = "INVALID_COOKIE",
        message = "Cookie '__session' is missing or invalid"
    )
}