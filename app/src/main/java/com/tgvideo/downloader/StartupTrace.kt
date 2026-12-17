package com.tgvideo.downloader

import android.content.Context

object StartupTrace {
    private const val PREFS = "startup_diagnostics"
    private const val KEY = "last_stage"
    private const val PREVIOUS = "previous_process_stage"

    fun begin(context: Context) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(PREVIOUS, prefs.getString(KEY, "first launch"))
                .putString(KEY, "MainActivity onCreate")
                .commit()
        }
    }

    fun previous(context: Context): String =
        runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(PREVIOUS, "first launch").orEmpty()
        }.getOrDefault("diagnostics unavailable")

    fun mark(context: Context, stage: String) {
        runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY, stage).commit()
        }
    }

    fun read(context: Context): String =
        runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY, "not recorded").orEmpty()
        }.getOrDefault("diagnostics unavailable")

    fun clear(context: Context) {
        runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().remove(KEY).remove(PREVIOUS).commit()
        }
    }

    fun isInterrupted(stage: String): Boolean =
        stage == "creating TelegramController" ||
        stage == "before loading TDLib native library" ||
        stage == "TDLib native library loaded" ||
        stage == "TDLib client object created" ||
        stage == "before TDLib client.init" ||
        stage == "TDLib client.init returned" ||
        stage.startsWith("received TDLib update:")
}