package com.erencakir.bugundedoyduk.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object TurkishText {
    val LOCALE: Locale = Locale.forLanguageTag("tr-TR")

    private val currencySymbols = DecimalFormatSymbols(LOCALE).apply {
        decimalSeparator = ','
        groupingSeparator = '.'
    }

    fun normalize(text: String): String = text.trim().lowercase(LOCALE)

    fun foldForSearch(text: String): String = normalize(text)
        .replace('ğ', 'g')
        .replace('ş', 's')
        .replace('ı', 'i')
        .replace('ö', 'o')
        .replace('ü', 'u')
        .replace('ç', 'c')

    /**
     * Turkish currency formatting: comma decimal, dot thousands, trailing ₺ (e.g. "48,20 ₺", "1.335,00 ₺").
     */
    fun formatTl(amount: Double, approx: Boolean = false, decimals: Int = 2): String {
        val pattern = if (decimals <= 0) "#,##0" else "#,##0." + "0".repeat(decimals)
        val formatted = DecimalFormat(pattern, currencySymbols).format(amount)
        return if (approx) "~$formatted ₺" else "$formatted ₺"
    }
}
