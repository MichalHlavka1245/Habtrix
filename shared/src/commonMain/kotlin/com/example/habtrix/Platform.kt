package com.example.habtrix

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform