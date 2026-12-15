package com.smartsave.contacts.util

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Manual per-app language override — NOT AppCompatDelegate, NOT the system
 * LocaleManager. Verified on real hardware that both of those fail silently
 * here:
 *  - AppCompatDelegate.setApplicationLocales() requires an AppCompatActivity
 *    to actually apply the override to resource resolution (it hooks
 *    attachBaseContext() internally) — this app's Activities are plain
 *    ComponentActivity (pure Compose), so the preference got stored but never
 *    took effect. Confirmed on a real Android 10 (API 29) device: language
 *    stayed unchanged after "switching".
 *  - The system LocaleManager (API 33+) works, but only on API 33+ — no
 *    equivalent exists below that.
 * This works on every API level from minSdk up because attachBaseContext()
 * is called for every Activity regardless of its base class.
 */
object AppLocale {
    private const val PREFS_NAME = "smartsave_locale"
    private const val KEY_LANGUAGE_TAG = "language_tag"

    fun getLanguageTag(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_LANGUAGE_TAG, null)

    fun setLanguageTag(
        context: Context,
        tag: String,
    ) {
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE_TAG, tag)
            .apply()
    }

    /**
     * Call from Activity.attachBaseContext(). Writing the preference alone
     * does nothing — this is what actually makes it take effect for that
     * Activity's resources. No stored preference (first launch) returns
     * [base] unchanged, so resource resolution just follows the system
     * language as normal.
     */
    fun wrap(base: Context): Context {
        val tag = getLanguageTag(base) ?: return base
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
