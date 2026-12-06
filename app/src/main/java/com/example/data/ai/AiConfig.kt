package com.example.data.ai

object AiConfig {
    const val PRIMARY_MODEL = "gemini-3.8-flash"
    const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    const val REQUEST_TIMEOUT_MS = 30_000L
    const val FALLBACK_TIMEOUT_MS = 30_000L
    const val RATE_LIMIT_MIN_INTERVAL_MS = 1_500L
    const val MAX_RETRY_ATTEMPTS = 3
}

