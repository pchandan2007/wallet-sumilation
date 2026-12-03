package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

object Formatters {

    private val indiaLocale = Locale("en", "IN")

    fun roundCurrency(amount: Double): Double {
        return round(amount * 100.0) / 100.0
    }

    fun formatCurrency(amount: Double): String {
        val format = NumberFormat.getCurrencyInstance(indiaLocale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return format.format(roundCurrency(amount))
    }

    fun formatCompactCurrency(amount: Double): String {
        val absVal = abs(amount)
        return when {
            absVal >= 100_000 -> "₹%.1fL".format(absVal / 100_000.0)
            absVal >= 1_000 -> "₹%.1fK".format(absVal / 1_000.0)
            else -> "₹%.0f".format(absVal)
        }
    }

    fun formatTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatDayLabel(millis: Long): String {
        val sdf = SimpleDateFormat("EEE", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun maskPhone(phone: String): String {
        return if (phone.length >= 4) {
            "•••• " + phone.takeLast(4)
        } else {
            phone
        }
    }
}
