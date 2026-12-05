package com.sigap.app.util

import android.util.Patterns

object Validators {
    fun isEmail(s: String) = Patterns.EMAIL_ADDRESS.matcher(s).matches()

    /** Nomor telepon: boleh diawali +, 8-15 digit (spasi dan tanda minus diabaikan). */
    fun normalizePhone(s: String) = s.replace(Regex("[\\s-]"), "")
    fun isPhone(s: String) = Regex("^\\+?[0-9]{8,15}$").matches(normalizePhone(s))
}
