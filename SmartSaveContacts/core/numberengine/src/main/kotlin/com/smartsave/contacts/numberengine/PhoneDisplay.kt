package com.smartsave.contacts.numberengine

import com.google.i18n.phonenumbers.PhoneNumberUtil

/**
 * Turns a stored E.164 number (+6281234567890) into the easier-to-read
 * international form (+62 812-3456-7890) for display only. Falls back to the
 * input unchanged when it can't be parsed, so it never hides a number.
 */
object PhoneDisplay {
    private val util: PhoneNumberUtil by lazy { PhoneNumberUtil.getInstance() }

    fun pretty(e164: String): String =
        runCatching {
            util.format(util.parse(e164, null), PhoneNumberUtil.PhoneNumberFormat.INTERNATIONAL)
        }.getOrDefault(e164)
}
