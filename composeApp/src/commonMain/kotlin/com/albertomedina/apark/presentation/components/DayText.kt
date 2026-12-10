package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import apark.composeapp.generated.resources.*
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** «3 mar 2027», «Mar 3, 2027» o «3 mars 2027»: un día, en el orden de cada idioma (spec 025). */
@Composable
fun dayText(date: LocalDate): String =
    stringResource(Res.string.date_format, date.day, stringResource(monthName(date.month)), date.year)

/**
 * Cuánto falta para un vencimiento, o cuánto hace que venció (spec 025): «Vence hoy», «Vence en 12
 * días», «Venció hace 3 días». [daysLeft] es negativo si ya venció.
 */
@Composable
fun dueText(daysLeft: Int): String = when {
    daysLeft == 0 -> stringResource(Res.string.due_today)
    daysLeft == 1 -> stringResource(Res.string.due_tomorrow)
    daysLeft == -1 -> stringResource(Res.string.due_yesterday)
    daysLeft > 1 -> pluralStringResource(Res.plurals.due_in_days, daysLeft, daysLeft)
    else -> pluralStringResource(Res.plurals.overdue_days, -daysLeft, -daysLeft)
}

/** «120.000», «120,000» o «120 000»: un número con el separador de miles de cada idioma. */
@Composable
fun groupedNumber(value: Int): String {
    val separator = stringResource(Res.string.thousands_separator)
    return value.toString().reversed().chunked(3).joinToString(separator).reversed()
}

/**
 * Un importe en céntimos, en euros y como se escribe en cada idioma (spec 027): «1.234,56 €»,
 * «€1,234.56», «1 234,56 €». Siempre con los dos decimales.
 */
@Composable
fun euroText(cents: Int): String {
    val amount = groupedNumber(cents / 100) + stringResource(Res.string.decimal_separator) +
        (cents % 100).toString().padStart(2, '0')
    return stringResource(Res.string.euro_format, amount)
}

/** Un importe en céntimos tal como se escribe en el campo del coste: «120» o «120,50». */
@Composable
fun euroInput(cents: Int): String =
    if (cents % 100 == 0) (cents / 100).toString()
    else "${cents / 100}${stringResource(Res.string.decimal_separator)}${(cents % 100).toString().padStart(2, '0')}"

private fun monthName(month: Month): StringResource = when (month) {
    Month.JANUARY -> Res.string.month_jan
    Month.FEBRUARY -> Res.string.month_feb
    Month.MARCH -> Res.string.month_mar
    Month.APRIL -> Res.string.month_apr
    Month.MAY -> Res.string.month_may
    Month.JUNE -> Res.string.month_jun
    Month.JULY -> Res.string.month_jul
    Month.AUGUST -> Res.string.month_aug
    Month.SEPTEMBER -> Res.string.month_sep
    Month.OCTOBER -> Res.string.month_oct
    Month.NOVEMBER -> Res.string.month_nov
    Month.DECEMBER -> Res.string.month_dec
}
