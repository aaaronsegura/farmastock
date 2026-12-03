package cl.inacap.farmastock.ui.components

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")
private val clpFormat = NumberFormat.getIntegerInstance(Locale("es", "CL"))

fun LocalDate.formatDate(): String = format(dateFormatter)
fun Long.formatClp(): String = clpFormat.format(this)
