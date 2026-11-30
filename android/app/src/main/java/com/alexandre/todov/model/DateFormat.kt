package com.alexandre.todov.model

import java.text.SimpleDateFormat
import java.util.Locale

private val ISO = SimpleDateFormat("yyyy-MM-dd", Locale.US)
private val BR_DASH = SimpleDateFormat("dd-MM-yyyy", Locale.US)
private val BR_SLASH = SimpleDateFormat("dd/MM/yyyy", Locale.US)
private val BR_DAY_MONTH = SimpleDateFormat("dd/MM", Locale.US)

/** "yyyy-MM-dd" -> "dd-MM-yyyy", ou null se a data for inválida. */
fun isoToBrDash(iso: String): String? = runCatching { ISO.parse(iso)?.let { BR_DASH.format(it) } }.getOrNull()

/** "yyyy-MM-dd" -> "dd/MM/yyyy", ou null se a data for inválida. */
fun isoToBrSlash(iso: String): String? = runCatching { ISO.parse(iso)?.let { BR_SLASH.format(it) } }.getOrNull()

/** "yyyy-MM-dd" -> "dd/MM", ou null se a data for inválida. */
fun isoToDayMonth(iso: String): String? = runCatching { ISO.parse(iso)?.let { BR_DAY_MONTH.format(it) } }.getOrNull()
