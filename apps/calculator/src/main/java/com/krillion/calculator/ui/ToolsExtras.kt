package com.krillion.calculator.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.krillion.calculator.R
import com.krillion.core.designsystem.components.JournalChoices
import com.krillion.core.designsystem.locale.appString
import kotlin.math.*

internal fun installment(amount: Double, rate: Double, months: Int) =
    if (rate == 0.0) amount / months else amount * rate / -expm1(-months * ln1p(rate))

internal fun summary(numbers: List<Double>): List<Double> {
    require(numbers.isNotEmpty())
    val n = numbers.sorted()
    val avg = n.average()
    return listOf(n.sum(), avg, (n[(n.size - 1)/2] + n[n.size/2]) / 2, sqrt(n.map { (it - avg).pow(2) }.average()))
}

@Composable
internal fun ToolsExtras(modifier: Modifier, send: (String) -> Unit) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var input by rememberSaveable { mutableStateOf("") }
    var values by rememberSaveable { mutableStateOf("") }
    var rate by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var months by rememberSaveable { mutableStateOf("12") }
    var from by rememberSaveable { mutableStateOf("USD") }
    var to by rememberSaveable { mutableStateOf("BRL") }
    fun String.number() = trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
    @Composable fun field(label: Int, value: String, set: (String) -> Unit) {
        OutlinedTextField(value, set, Modifier.fillMaxWidth(), label = { Text(appString(label)) })
    }
    @Composable fun output(label: Int, number: Double, suffix: String = "") {
        if (number.isFinite()) {
            val formatted = java.math.BigDecimal.valueOf(number).setScale(8, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
            TextButton({ send(formatted) }) { Text(appString(label) + " · " + formatted + suffix) }
        }
    }
    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp).padding(bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        JournalChoices(appString(R.string.extra_choices).split("/"), mode) { mode = it }
        if (mode == 3) {
            field(R.string.extra_data, values) { values = it.take(12000) }
            val nums = values.trim().split(Regex("[;\\s]+")).map { it.number() }
            if (nums.none { it == null }) {
                val labels = listOf(R.string.extra_sum, R.string.extra_average, R.string.extra_median, R.string.extra_sd)
                summary(nums.filterNotNull()).forEachIndexed { i,v -> output(labels[i],v) }
            }
        } else {
            field(R.string.extra_value, input) { input = it }
            val amount = input.number()
            if (mode == 0) {
                field(R.string.extra_base, from) { from = it.uppercase().take(3); price = "" }
                field(R.string.extra_to, to) { to = it.uppercase().take(3); price = "" }
                field(R.string.extra_price, price) { price = it }
                val p = price.number()
                if (p != null && p > 0 && amount != null) output(R.string.extra_real, amount * p, " $to")
            } else {
                field(R.string.extra_rate, rate) { rate = it }
                field(R.string.extra_months, months) { months = it }
                Text(appString(R.string.extra_rounding), style = MaterialTheme.typography.bodySmall)
                val r = rate.number()?.div(100)
                val n = months.toIntOrNull()
                if (r != null && r > -1 && n != null && n in 1..1200 && amount != null && amount >= 0) {
                    if (mode == 1) output(R.string.extra_real, amount * (1+r).pow(n))
                    else {
                        val pmt = installment(amount,r,n)
                        output(R.string.extra_pmt, pmt)
                        output(R.string.extra_total, pmt*n)
                    }
                }
            }
        }
    }
}
