package com.example.util

import com.example.localization.AppLanguage
import com.example.model.CurrencyCode
import java.text.DateFormat
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

object BizFormatters {

    fun roundCurrency(value: Double): Double = round(value * 100.0) / 100.0

    fun formatMoney(amount: Double, currencyCode: String, language: AppLanguage): String {
        val code = CurrencyCode.fromWire(currencyCode)
        val symbols = DecimalFormatSymbols(language.toLocale()).apply {
            groupingSeparator = ' '
            decimalSeparator = '.'
        }
        val isWhole = abs(amount - round(amount)) < 0.005 || code == CurrencyCode.UZS
        val pattern = if (isWhole) "#,##0" else "#,##0.00"
        val formatted = DecimalFormat(pattern, symbols).format(if (code == CurrencyCode.UZS) round(amount) else amount)
        return when (code) {
            CurrencyCode.UZS -> "$formatted ${code.symbol}"
            CurrencyCode.USD -> "${code.symbol}$formatted"
            CurrencyCode.RUB -> "$formatted ${code.symbol}"
            CurrencyCode.EUR -> "${code.symbol}$formatted"
        }
    }

    fun formatDate(millis: Long, language: AppLanguage): String {
        if (millis <= 0L) return "—"
        val formatter = DateFormat.getDateInstance(DateFormat.MEDIUM, language.toLocale())
        return formatter.format(Date(millis))
    }

    fun formatDateTime(millis: Long, language: AppLanguage): String {
        if (millis <= 0L) return "—"
        val formatter = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, language.toLocale())
        return formatter.format(Date(millis))
    }

    fun isSameDay(millisA: Long, millisB: Long): Boolean {
        if (millisA <= 0L || millisB <= 0L) return false
        val calA = Calendar.getInstance().apply { timeInMillis = millisA }
        val calB = Calendar.getInstance().apply { timeInMillis = millisB }
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
    }

    fun isSameMonth(millisA: Long, millisB: Long): Boolean {
        if (millisA <= 0L || millisB <= 0L) return false
        val calA = Calendar.getInstance().apply { timeInMillis = millisA }
        val calB = Calendar.getInstance().apply { timeInMillis = millisB }
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.MONTH) == calB.get(Calendar.MONTH)
    }

    fun startOfTodayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun defaultDueDateMillis(): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 18)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
