package com.example.core.security

import android.util.Log

/**
 * Privacy-safe logger.
 * Never log personal identifiers, microchip numbers, or veterinarian contact details.
 */
object AppLogger {
    private const val TAG = "PawLife"

    fun d(area: String, message: String) {
        Log.d("$TAG:$area", message)
    }

    fun w(area: String, message: String) {
        Log.w("$TAG:$area", message)
    }

    fun e(area: String, message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            Log.e("$TAG:$area", "$message (${throwable::class.simpleName})")
        } else {
            Log.e("$TAG:$area", message)
        }
    }
}
