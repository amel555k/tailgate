package com.amko.tailgate.routes

import com.amko.tailgate.config.ServerConfig
import com.amko.tailgate.models.FileItem
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.io.File

fun Route.fileRoutes(config: ServerConfig) {
    get("/files") {
        val relativePath = call.request.queryParameters["path"] ?: "/"
        val targetFile = File(relativePath)

        if (!targetFile.exists()) {
            call.respond(HttpStatusCode.NotFound, "Path not found")
            return@get
        }

        if (!targetFile.isDirectory) {
            call.respond(HttpStatusCode.BadRequest, "Path is not a directory")
            return@get
        }

        val items = targetFile.listFiles()
            ?.filter { it.canRead() }
            ?.map { file ->
                FileItem(
                    name = file.name,
                    path = file.absolutePath,
                    isDirectory = file.isDirectory,
                    size = if (file.isFile) file.length() else 0L,
                    lastModified = file.lastModified()
                )
            }
            ?.sortedWith(compareByDescending<FileItem> { it.isDirectory }.thenBy { it.name })
            ?: emptyList()

        call.respond(items)
    }

    get("/files/download") {
        val path = call.request.queryParameters["path"]
            ?: return@get call.respond(HttpStatusCode.BadRequest, "Missing path")

        val file = File(path)

        if (!file.exists() || !file.isFile || !file.canRead()) {
            call.respond(HttpStatusCode.NotFound, "File not found or not readable")
            return@get
        }

        call.response.header(
            HttpHeaders.ContentDisposition,
            ContentDisposition.Attachment.withParameter(
                ContentDisposition.Parameters.FileName, file.name
            ).toString()
        )
        call.respondFile(file)
    }
}