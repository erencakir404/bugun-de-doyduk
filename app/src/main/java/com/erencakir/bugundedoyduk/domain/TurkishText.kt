package com.erencakir.bugundedoyduk.domain

import java.util.Locale

object TurkishText {
    val LOCALE: Locale = Locale.forLanguageTag("tr-TR")

    fun normalize(text: String): String = text.trim().lowercase(LOCALE)

    fun foldForSearch(text: String): String = normalize(text)
        .replace('ğ', 'g')
        .replace('ş', 's')
        .replace('ı', 'i')
        .replace('ö', 'o')
        .replace('ü', 'u')
        .replace('ç', 'c')
}
