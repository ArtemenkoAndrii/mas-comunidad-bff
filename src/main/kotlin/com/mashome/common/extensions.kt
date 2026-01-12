package com.mashome.common

import com.google.api.core.ApiFuture
import com.google.api.core.ApiFutureCallback
import com.google.api.core.ApiFutures
import com.google.common.util.concurrent.MoreExecutors
import com.mashome.domain.user.User
import kotlinx.coroutines.suspendCancellableCoroutine
import org.openapitools.jackson.nullable.JsonNullable
import java.lang.IllegalArgumentException
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

suspend fun <T> ApiFuture<T>.await(): T =
    suspendCancellableCoroutine { cont ->
        ApiFutures.addCallback(this, object : ApiFutureCallback<T> {
            override fun onSuccess(result: T) {
                if (cont.isActive) cont.resume(result)
            }
            override fun onFailure(t: Throwable) {
                if (cont.isActive) cont.resumeWithException(t)
            }
        }, MoreExecutors.directExecutor())

        cont.invokeOnCancellation { cancel(true) }
    }

fun String?.isUUID(): Boolean =
    try {
        UUID.fromString(this)
        true
    } catch (e: IllegalArgumentException) {
        false
    } catch (e: NullPointerException) {
        false
    }


inline fun <reified E : Enum<E>> enumFromStringOrNull(value: String?): E? =
    try {
        value?.let { enumValueOf<E>(it.trim().uppercase()) }
    } catch (_: IllegalArgumentException) {
        null
    }

fun <T> JsonNullable<T>.toPatchField(): PatchField<T> =
    when {
        !isPresent -> PatchField.Unset
        get() == null -> PatchField.Clear
        else -> PatchField.Set(get())
    }

fun <T, K> JsonNullable<T>.toPatchField(
    transform: (T) -> K
): PatchField<K> =
    when {
        !isPresent -> PatchField.Unset
        get() == null -> PatchField.Clear
        else -> PatchField.Set(transform(get()))
    }
