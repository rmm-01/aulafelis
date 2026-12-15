package com.aulafelis.app.domain.model

data class UserSession(
    val token: String,
    val rol: String,
    val nombreCompleto: String,
    val entityId: Int,
    val sedeId: Int
)
