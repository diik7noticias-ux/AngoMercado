package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.AppI18n
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trFormat
import java.time.DateTimeException
import java.time.LocalDate
import java.time.Period
import java.time.YearMonth

data class KonexaoMonthOption(
    val code: String,
    val shortLabel: String,
    val fullLabel: String,
)

val KONEXAO_BIRTH_MONTH_OPTIONS = listOf(
    KonexaoMonthOption("01", "Jan", "Janeiro (01)"),
    KonexaoMonthOption("02", "Fev", "Fevereiro (02)"),
    KonexaoMonthOption("03", "Mar", "Março (03)"),
    KonexaoMonthOption("04", "Abr", "Abril (04)"),
    KonexaoMonthOption("05", "Mai", "Maio (05)"),
    KonexaoMonthOption("06", "Jun", "Junho (06)"),
    KonexaoMonthOption("07", "Jul", "Julho (07)"),
    KonexaoMonthOption("08", "Ago", "Agosto (08)"),
    KonexaoMonthOption("09", "Set", "Setembro (09)"),
    KonexaoMonthOption("10", "Out", "Outubro (10)"),
    KonexaoMonthOption("11", "Nov", "Novembro (11)"),
    KonexaoMonthOption("12", "Dez", "Dezembro (12)"),
)

fun maxDaysForMonthYear(monthCode: String, yearStr: String): Int {
    val month = monthCode.toIntOrNull() ?: return 31
    if (month !in 1..12) return 31
    val year = yearStr.toIntOrNull() ?: 2000 // default leap-safe preview until year chosen
    return runCatching { YearMonth.of(year, month).lengthOfMonth() }.getOrDefault(31)
}

fun isRealBirthDate(dayStr: String, monthCode: String, yearStr: String): Boolean {
    val d = dayStr.toIntOrNull() ?: return false
    val m = monthCode.toIntOrNull() ?: return false
    val y = yearStr.toIntOrNull() ?: return false
    val maxYear = LocalDate.now().year
    if (yearStr.length != 4 || y !in 1920..maxYear) return false
    return try {
        val date = LocalDate.of(y, m, d)
        !date.isAfter(LocalDate.now())
    } catch (_: DateTimeException) {
        false
    }
}

fun computeBirthAgeYears(dayStr: String, monthCode: String, yearStr: String): Int? {
    if (!isRealBirthDate(dayStr, monthCode, yearStr)) return null
    val d = dayStr.toIntOrNull() ?: return null
    val m = monthCode.toIntOrNull() ?: return null
    val y = yearStr.toIntOrNull() ?: return null
    return runCatching {
        Period.between(LocalDate.of(y, m, d), LocalDate.now()).years
    }.getOrNull()
}

fun parseFormattedBirthDate(raw: String): Triple<String, String, String> {
    val parts = raw.trim().split("/")
    if (parts.size == 3) {
        val d = parts[0].filter { it.isDigit() }.padStart(2, '0').take(2)
        val m = parts[1].filter { it.isDigit() }.padStart(2, '0').take(2)
        val y = parts[2].filter { it.isDigit() }.take(4)
        return Triple(if (d == "00") "" else d, if (m == "00") "" else m, y)
    }
    val iso = raw.trim().split("-")
    if (iso.size == 3 && iso[0].length == 4) {
        val y = iso[0].filter { it.isDigit() }.take(4)
        val m = iso[1].filter { it.isDigit() }.padStart(2, '0').take(2)
        val d = iso[2].filter { it.isDigit() }.padStart(2, '0').take(2)
        return Triple(if (d == "00") "" else d, if (m == "00") "" else m, y)
    }
    return Triple("", "", "")
}

fun formatBirthDateTriple(dayStr: String, monthCode: String, yearStr: String): String {
    if (dayStr.isBlank() || monthCode.isBlank() || yearStr.length != 4) return ""
    val d = dayStr.filter { it.isDigit() }.padStart(2, '0')
    val m = monthCode.filter { it.isDigit() }.padStart(2, '0')
    val y = yearStr.filter { it.isDigit() }.take(4)
    return "$d/$m/$y"
}

/**
 * Seletor unificado de Data de Nascimento com 3 menus dedicados (Dia, Mês e Ano)
 * e validação real de anos bissextos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthDateSelectorRow(
    day: String,
    monthCode: String,
    year: String,
    onDateChanged: (day: String, monthCode: String, year: String) -> Unit,
    enabled: Boolean = true,
    showAgeBadge: Boolean = true,
    testTagPrefix: String = "birth",
    modifier: Modifier = Modifier,
) {
    val currentLanguage = LocalAppLanguage.current
    var dayExpanded by remember { mutableStateOf(false) }
    var monthExpanded by remember { mutableStateOf(false) }
    var yearExpanded by remember { mutableStateOf(false) }

    val maxYear = remember { (LocalDate.now().year - 10).coerceAtLeast(2015) }
    val yearOptions = remember(maxYear) { (maxYear downTo 1925).map { it.toString() } }
    val maxDay = remember(monthCode, year) { maxDaysForMonthYear(monthCode, year) }
    val dayOptions = remember(maxDay) { (1..maxDay).map { it.toString().padStart(2, '0') } }
    val selectedMonthShortLabel = remember(monthCode, currentLanguage) {
        if (monthCode.isBlank()) "" else AppI18n.monthShortDisplay(monthCode, currentLanguage)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Dia
            ExposedDropdownMenuBox(
                expanded = dayExpanded && enabled,
                onExpandedChange = { if (enabled) dayExpanded = it },
                modifier = Modifier.weight(0.9f),
            ) {
                OutlinedTextField(
                    value = day,
                    onValueChange = {},
                    readOnly = true,
                    enabled = enabled,
                    label = { Text(tr("Dia")) },
                    placeholder = { Text(tr("DD")) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = dayExpanded && enabled)
                    },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_day_input"),
                )
                ExposedDropdownMenu(
                    expanded = dayExpanded && enabled,
                    onDismissRequest = { dayExpanded = false },
                ) {
                    dayOptions.forEach { d ->
                        DropdownMenuItem(
                            text = { Text(d) },
                            onClick = {
                                onDateChanged(d, monthCode, year)
                                dayExpanded = false
                            },
                            modifier = Modifier.testTag("${testTagPrefix}_day_$d"),
                        )
                    }
                }
            }

            // Mês
            ExposedDropdownMenuBox(
                expanded = monthExpanded && enabled,
                onExpandedChange = { if (enabled) monthExpanded = it },
                modifier = Modifier.weight(1.25f),
            ) {
                OutlinedTextField(
                    value = selectedMonthShortLabel,
                    onValueChange = {},
                    readOnly = true,
                    enabled = enabled,
                    label = { Text(tr("Mês")) },
                    placeholder = { Text(tr("Mês")) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded && enabled)
                    },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_month_input"),
                )
                ExposedDropdownMenu(
                    expanded = monthExpanded && enabled,
                    onDismissRequest = { monthExpanded = false },
                ) {
                    KONEXAO_BIRTH_MONTH_OPTIONS.forEach { opt ->
                        DropdownMenuItem(
                            text = { Text(AppI18n.monthFullDisplay(opt.code, currentLanguage)) },
                            onClick = {
                                val nextMaxDay = maxDaysForMonthYear(opt.code, year)
                                val clampedDay = day.toIntOrNull()?.let { d ->
                                    if (d > nextMaxDay) nextMaxDay.toString().padStart(2, '0') else day
                                } ?: day
                                onDateChanged(clampedDay, opt.code, year)
                                monthExpanded = false
                            },
                            modifier = Modifier.testTag("${testTagPrefix}_month_${opt.code}"),
                        )
                    }
                }
            }

            // Ano
            ExposedDropdownMenuBox(
                expanded = yearExpanded && enabled,
                onExpandedChange = { if (enabled) yearExpanded = it },
                modifier = Modifier.weight(1.1f),
            ) {
                OutlinedTextField(
                    value = year,
                    onValueChange = {},
                    readOnly = true,
                    enabled = enabled,
                    label = { Text(tr("Ano")) },
                    placeholder = { Text(tr("AAAA")) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = yearExpanded && enabled)
                    },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_year_input"),
                )
                ExposedDropdownMenu(
                    expanded = yearExpanded && enabled,
                    onDismissRequest = { yearExpanded = false },
                ) {
                    yearOptions.forEach { y ->
                        DropdownMenuItem(
                            text = { Text(y) },
                            onClick = {
                                val nextMaxDay = maxDaysForMonthYear(monthCode, y)
                                val clampedDay = day.toIntOrNull()?.let { d ->
                                    if (d > nextMaxDay) nextMaxDay.toString().padStart(2, '0') else day
                                } ?: day
                                onDateChanged(clampedDay, monthCode, y)
                                yearExpanded = false
                            },
                            modifier = Modifier.testTag("${testTagPrefix}_year_$y"),
                        )
                    }
                }
            }
        }

        if (showAgeBadge) {
            val age = remember(day, monthCode, year) { computeBirthAgeYears(day, monthCode, year) }
            if (age != null) {
                val isAdult = age >= 18
                val statusColor = if (isAdult) Color(0xFF047857) else Color(0xFFB45309)
                val badgeBg = if (isAdult) {
                    Color(0xFF10B981).copy(alpha = 0.12f)
                } else {
                    Color(0xFFF59E0B).copy(alpha = 0.14f)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = badgeBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, statusColor.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = tr("Status de\nIdade:"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = statusColor,
                        )
                        Text(
                            text = if (isAdult) {
                                trFormat("Maior de idade (Adulto) (%d anos)", age)
                            } else {
                                trFormat("Menor de idade (%d anos)", age)
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = statusColor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
