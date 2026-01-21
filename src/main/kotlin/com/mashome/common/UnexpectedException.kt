package com.mashome.common

class UnexpectedException(
    message: String = "Unexpected server error",
    cause: Throwable? = null
) : RuntimeException(message, cause)