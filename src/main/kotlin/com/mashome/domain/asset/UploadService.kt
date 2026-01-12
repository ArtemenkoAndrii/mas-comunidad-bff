package com.mashome.domain.asset

import com.google.cloud.storage.BlobInfo
import com.google.cloud.storage.Storage
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import org.eclipse.microprofile.config.inject.ConfigProperty
import java.util.*

@ApplicationScoped
class UploadService @Inject constructor(
    val storage: Storage
) {
    @ConfigProperty(name = "gcs.bucket.images")
    lateinit var bucket: String

    @ConfigProperty(name = "gcs.bucket.docs")
    lateinit var docs: String

    fun uploadImage(
        bytes: ByteArray,
        contentType: String,
        extension: String
    ): String {
        val objectName = "images/${UUID.randomUUID()}.$extension"

        val blobInfo = BlobInfo.newBuilder(bucket, objectName)
            .setContentType(contentType)
            .build()

        storage.create(blobInfo, bytes)

        return "https://storage.googleapis.com/$bucket/$objectName"
    }

    fun uploadDocument(
        bytes: ByteArray,
        contentType: String,
        extension: String
    ): String {
        val objectName = "docs/${UUID.randomUUID()}.$extension"

        val blobInfo = BlobInfo.newBuilder(docs, objectName)
            .setContentType(contentType)
            .build()

        storage.create(blobInfo, bytes)

        return "https://storage.googleapis.com/$docs/$objectName"
    }
}
