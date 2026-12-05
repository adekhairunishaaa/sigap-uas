package com.sigap.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class ExpiryStatus { NONE, EXPIRED, SOON, OK }

object DateUtil {
    private val fmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale("id", "ID"))

    /** Tanggal dari MaterialDatePicker disimpan sebagai UTC midnight. */
    private fun utcDate(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()

    fun format(ms: Long): String = utcDate(ms).format(fmt)

    fun formatLocal(ms: Long): String =
        Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).toLocalDate().format(fmt)

    /** Sisa hari sampai kedaluwarsa (negatif = sudah lewat). */
    fun daysLeft(expiryMs: Long): Int =
        ChronoUnit.DAYS.between(LocalDate.now(), utcDate(expiryMs)).toInt()

    fun status(expiryMs: Long): ExpiryStatus = when {
        expiryMs == 0L -> ExpiryStatus.NONE
        daysLeft(expiryMs) < 0 -> ExpiryStatus.EXPIRED
        daysLeft(expiryMs) <= 30 -> ExpiryStatus.SOON
        else -> ExpiryStatus.OK
    }

    fun daysSince(ms: Long): Int =
        ChronoUnit.DAYS.between(
            Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).toLocalDate(),
            LocalDate.now()
        ).toInt()
}
