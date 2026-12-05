package com.erencakir.bugundedoyduk.domain

import java.util.Locale

object TurkishText {
    val LOCALE: Locale = Locale.forLanguageTag("tr-TR")

    fun normalize(text: String): String = text.trim().lowercase(LOCALE)
}
