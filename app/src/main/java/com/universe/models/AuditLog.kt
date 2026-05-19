package com.universe.models

import java.io.Serializable

data class AuditLog(
    val logId: String = "",
    val adminId: String = "",
    val action: String = "",
    val targetId: String = "",
    val timestamp: Long = 0L
) : Serializable
