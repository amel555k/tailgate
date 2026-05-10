package com.amko.tailgate.routes

import com.amko.tailgate.models.ApiResponse
import com.amko.tailgate.models.SystemStats
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.io.File

fun Route.systemRoutes() {
    get("/system/stats") {
        val cpuUsage = getCpuUsage()
        val memInfo = getMemInfo()
        val diskInfo = getDiskInfo()

        call.respond(
            SystemStats(
                cpuUsage = cpuUsage,
                ramUsed = memInfo.first,
                ramTotal = memInfo.second,
                diskUsed = diskInfo.first,
                diskTotal = diskInfo.second
            )
        )
    }

    post("/system/suspend") {
        Runtime.getRuntime().exec(arrayOf("systemctl", "suspend"))
        call.respond(ApiResponse(success = true, message = "Suspending..."))
    }

    post("/system/shutdown") {
        Runtime.getRuntime().exec(arrayOf("systemctl", "poweroff"))
        call.respond(ApiResponse(success = true, message = "Shutting down..."))
    }

    post("/system/reboot") {
        Runtime.getRuntime().exec(arrayOf("systemctl", "reboot"))
        call.respond(ApiResponse(success = true, message = "Rebooting..."))
    }
}

private fun getCpuUsage(): Double {
    return try {
        val result = Runtime.getRuntime().exec(arrayOf("bash", "-c", "top -bn1 | grep 'Cpu(s)' | awk '{print $2}'"))
        result.inputStream.bufferedReader().readLine()?.trim()?.toDoubleOrNull() ?: 0.0
    } catch (e: Exception) {
        0.0
    }
}

private fun getMemInfo(): Pair<Long, Long> {
    return try {
        val lines = File("/proc/meminfo").readLines()
        val total = lines.find { it.startsWith("MemTotal") }
            ?.split("\\s+".toRegex())?.get(1)?.toLong() ?: 0L
        val available = lines.find { it.startsWith("MemAvailable") }
            ?.split("\\s+".toRegex())?.get(1)?.toLong() ?: 0L
        Pair(total - available, total)
    } catch (e: Exception) {
        Pair(0L, 0L)
    }
}

private fun getDiskInfo(): Pair<Long, Long> {
    return try {
        val file = File("/")
        Pair(
            (file.totalSpace - file.freeSpace) / 1024,
            file.totalSpace / 1024
        )
    } catch (e: Exception) {
        Pair(0L, 0L)
    }
}