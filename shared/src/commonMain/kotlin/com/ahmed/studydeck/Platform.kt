package com.ahmed.studydeck

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform