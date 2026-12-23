package com.liftnotch.app

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
