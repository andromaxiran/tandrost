package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object PersianFormatters {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatInt(value: Int): String = toPersianDigits("%,d".format(Locale.US, value).replace(",", "،"))

    fun formatLong(value: Long): String = toPersianDigits("%,d".format(Locale.US, value).replace(",", "،"))

    fun formatDecimal(value: Double, decimals: Int = 1): String {
        val pattern = "%.${decimals}f"
        val raw = pattern.format(Locale.US, value).trimEnd('0').trimEnd('.')
        return toPersianDigits(raw.replace('.', '/'))
    }

    fun formatPercent(current: Double, target: Double): Int {
        if (target <= 0.0) return 0
        return ((current / target) * 100.0).roundToInt().coerceIn(0, 999)
    }

    fun todayDateKey(): String = isoDateFormat.format(Date())

    fun dateKeyOffsetDays(offsetDays: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return isoDateFormat.format(cal.time)
    }

    fun friendlyDateLabel(dateKey: String): String {
        val today = todayDateKey()
        val yesterday = dateKeyOffsetDays(-1)
        return when (dateKey) {
            today -> "امروز"
            yesterday -> "دیروز"
            else -> toPersianDigits(dateKey.replace("-", "/"))
        }
    }
}
