package com.cs407.fridgelens.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** How the app should look: like the phone, or always light or dark. */
enum class Appearance {
    System, Light, Dark;

    /** Whether this choice means the dark look, given what the phone itself is set to. */
    fun isDark(systemIsDark: Boolean): Boolean = when (this) {
        System -> systemIsDark
        Light -> false
        Dark -> true
    }

    companion object {
        /** The saved name back to a choice; anything unknown or missing follows the phone. */
        fun fromName(name: String?): Appearance = entries.firstOrNull { it.name == name } ?: System
    }
}

/** The saved appearance choice. */
interface AppearanceRepository {
    val appearance: StateFlow<Appearance>

    fun setAppearance(appearance: Appearance)
}

/**
 * Keeps the choice in SharedPreferences, one for the whole phone rather than per account, so
 * the Welcome screen uses it too. SharedPreferences can be read straight away at launch, which
 * lets the first frame already be drawn in the right look.
 */
class AppearanceStore private constructor(context: Context) : AppearanceRepository {

    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private val _appearance = MutableStateFlow(Appearance.fromName(prefs.getString(KEY, null)))
    override val appearance: StateFlow<Appearance> = _appearance.asStateFlow()

    override fun setAppearance(appearance: Appearance) {
        prefs.edit().putString(KEY, appearance.name).apply()
        _appearance.value = appearance
    }

    companion object {
        private const val FILE = "appearance"
        private const val KEY = "appearance"

        @Volatile
        private var instance: AppearanceStore? = null

        fun get(context: Context): AppearanceStore =
            instance ?: synchronized(this) {
                instance ?: AppearanceStore(context).also { instance = it }
            }
    }
}
