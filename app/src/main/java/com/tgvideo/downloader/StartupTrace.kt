package com.tgvideo.downloader

import android.content.Context

object StartupTrace {
    private const val PREFS = "startup_diagnostics"
    private const val KEY = "last_stage"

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
                .edit().remove(KEY).commit()
        }
    }
}