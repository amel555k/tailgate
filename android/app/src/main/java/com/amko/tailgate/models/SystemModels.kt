package com.amko.tailgate.models

data class SystemStats(
    val cpuUsage: Double,
    val ramUsed: Long,
    val ramTotal: Long,
    val diskUsed: Long,
    val diskTotal: Long
)