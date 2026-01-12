package com.mashome.common

import io.quarkus.runtime.annotations.RegisterForReflection

@RegisterForReflection
@JvmInline
value class Email(val value: String)

@RegisterForReflection
@JvmInline
value class URL(val value: String)

sealed class PatchField<out T> {
    object Unset : PatchField<Nothing>()
    data class Set<T>(val value: T) : PatchField<T>()
    object Clear : PatchField<Nothing>()

    fun getValueOr(default: @UnsafeVariance T?): T? =
        when (this) {
            is Set -> value
            Unset -> default
            Clear -> null
        }
}
