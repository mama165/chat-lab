package com.example.chatlab

import android.content.Context

/**
 * How the models run: on the processor. The only engine of the app.
 */
enum class AnalysisMode {
    CPU;

    companion object {
        val DEFAULT = CPU

        /** The mode of a stored name; anything unknown gives the default. */
        fun of(name: String?): AnalysisMode = entries.firstOrNull { it.name == name } ?: DEFAULT

        private const val KEY_MODE = "analysisMode"

        fun read(context: Context): AnalysisMode = try {
            of(context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getString(KEY_MODE, null))
        } catch (e: Exception) {
            DEFAULT
        }

        fun write(context: Context, mode: AnalysisMode) {
            try {
                context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().putString(KEY_MODE, mode.name).apply()
            } catch (e: Exception) {
                // The choice is not kept: the default applies next time.
            }
        }
    }
}
