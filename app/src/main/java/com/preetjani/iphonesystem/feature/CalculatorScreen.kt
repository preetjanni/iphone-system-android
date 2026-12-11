package com.preetjani.iphonesystem.feature

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.preetjani.iphonesystem.RustBridge
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.ui.IOS

private val CalcDarkGray = Color(0xFF333333)
private val CalcLightGray = Color(0xFFA5A5A5)

/** Trailing number of the expression, e.g. "12+34.5" -> "34.5". */
private fun currentEntry(expr: String): String {
    var i = expr.length
    while (i > 0 && (expr[i - 1].isDigit() || expr[i - 1] == '.')) i--
    return expr.substring(i)
}

@Composable
fun CalculatorScreen(onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    var expression by remember { mutableStateOf("") }
    var justEvaluated by remember { mutableStateOf(false) }
    val isError = expression == "Error"
    val display = if (expression.isEmpty()) "0" else expression
    val lastChar = expression.lastOrNull()
    val activeOperator = if (!justEvaluated && lastChar != null && lastChar in "+-×÷") {
        lastChar
    } else null

    fun pressDigit(digit: String) {
        when {
            isError || justEvaluated -> {
                expression = digit
                justEvaluated = false
            }
            currentEntry(expression) == "0" -> {
                expression = expression.dropLast(1) + digit
            }
            // "50%" then "5" means 50% × 5, not an invalid expression.
            lastChar == '%' || lastChar == ')' -> expression += "×$digit"
            expression.length < 40 -> expression += digit
        }
    }

    fun pressDot() {
        when {
            isError || justEvaluated -> {
                expression = "0."
                justEvaluated = false
            }
            currentEntry(expression).contains('.') -> Unit // one dot per number
            currentEntry(expression).isEmpty() -> expression += "0."
            expression.length < 40 -> expression += "."
        }
    }

    fun pressOperator(op: Char) {
        if (isError) return
        justEvaluated = false
        when {
            expression.isEmpty() -> if (op == '-') expression = "-"
            lastChar != null && lastChar in "+-×÷" -> {
                // Replace the pending operator, like iPhone.
                if (expression.length == 1 && lastChar == '-') {
                    if (op != '-') expression = ""
                } else {
                    expression = expression.dropLast(1) + op
                }
            }
            lastChar == '.' -> expression = expression.dropLast(1) + op
            expression.length < 40 -> expression += op
        }
    }

    fun pressPercent() {
        if (isError || expression.isEmpty()) return
        val last = expression.last()
        if (last.isDigit() || last == '%') {
            expression += "%"
            justEvaluated = false
        }
    }

    fun pressNegate() {
        if (isError || expression.isEmpty()) return
        val entry = currentEntry(expression)
        if (entry.isEmpty()) return
        val start = expression.length - entry.length
        // Undo a previous "(-5)" wrap first.
        if (expression.endsWith("(-$entry)")) {
            expression = expression.dropLast(entry.length + 3) + entry
            justEvaluated = false
            return
        }
        expression = when {
            // Already negative: "-5" or "12+-5" -> remove the unary minus.
            start > 0 && expression[start - 1] == '-' &&
                (start - 1 == 0 || expression[start - 2] in "+-×÷") ->
                expression.removeRange(start - 1, start)
            // "12-5" is a subtraction, not a negative: wrap as "12+-5" is wrong,
            // so negate by turning it into "12+5" only when it is binary minus
            // is also wrong; safest real behaviour: insert unary minus after
            // an operator or at the start, otherwise append "+-" style is
            // avoided by evaluating first.
            start == 0 -> "-$expression"
            expression[start - 1] in "+×÷" ->
                expression.substring(0, start) + "-" + entry
            else -> {
                // Binary minus before the entry, e.g. "12-5": negating 5 gives
                // "12-(-5)"; the evaluator supports parentheses.
                expression.substring(0, start) + "(-" + entry + ")"
            }
        }
        justEvaluated = false
    }

    fun pressEquals() {
        if (isError || expression.isEmpty()) return
        var expr = expression
        while (expr.isNotEmpty() && expr.last() in "+-×÷.") expr = expr.dropLast(1)
        if (expr.isEmpty() || expr == "-") return
        // Rust core evaluates; Kotlin fallback is identical if .so is absent.
        expression = RustBridge.eval(expr)
        justEvaluated = true
    }

    fun pressClear() {
        expression = ""
        justEvaluated = false
    }

    fun pressDelete() {
        if (isError) {
            pressClear()
            return
        }
        if (expression.isNotEmpty()) expression = expression.dropLast(1)
        justEvaluated = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { pressDelete() }) {
                Icon(
                    Icons.Filled.Backspace,
                    contentDescription = "Delete last digit",
                    tint = if (expression.isEmpty()) CalcDarkGray else Color.White,
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Text(
            text = display,
            color = if (isError) IOS.Red else Color.White,
            fontSize = when {
                display.length <= 9 -> 76.sp
                display.length <= 14 -> 54.sp
                display.length <= 20 -> 40.sp
                else -> 30.sp
            },
            fontWeight = FontWeight.Light,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(16.dp))

        // Row: AC  +/-  %  ÷
        CalcRow {
            CalcButton("AC", CalcLightGray, Color.Black, Modifier.weight(1f)) { pressClear() }
            CalcButton("+/-", CalcLightGray, Color.Black, Modifier.weight(1f)) { pressNegate() }
            CalcButton("%", CalcLightGray, Color.Black, Modifier.weight(1f)) { pressPercent() }
            CalcOperatorButton("÷", activeOperator == '÷', Modifier.weight(1f)) {
                pressOperator('÷')
            }
        }
        CalcRow {
            CalcButton("7", CalcDarkGray, Color.White, Modifier.weight(1f)) { pressDigit("7") }
            CalcButton("8", CalcDarkGray, Color.White, Modifier.weight(1f)) { pressDigit("8") }
            CalcButton("9", CalcDarkGray, Color.White, Modifier.weight(1f)) { pressDigit("9") }
            CalcOperatorButton("×", activeOperator == '×', Modifier.weight(1f)) {
                pressOperator('×')
            }
        }
        CalcRow {
            CalcButton("4", CalcDarkGray, Color.White, Modifier.weight(1f)) { pressDigit("4") }
            CalcButton("5", CalcDarkGray, Color.White, Modifier.weight(1f)) { pressDigit("5") }
            CalcButton("6", CalcDarkGray, Color.White, Modifier.weight(1f)) { pressDigit("6") }
            CalcOperatorButton("−", activeOperator == '-', Modifier.weight(1f)) {
                pressOperator('-')
            }
        }
        CalcRow {
            CalcButton("1", CalcDarkGray, Color.White, Modifier.weight(1f)) { pressDigit("1") }
            CalcButton("2", CalcDarkGray, Color.White, Modifier.weight(1f)) { pressDigit("2") }
            CalcButton("3", CalcDarkGray, Color.White, Modifier.weight(1f)) { pressDigit("3") }
            CalcOperatorButton("+", activeOperator == '+', Modifier.weight(1f)) {
                pressOperator('+')
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Wide 0 pill, left-aligned label like iPhone.
            Box(
                modifier = Modifier
                    .weight(2f)
                    .aspectRatio(2.12f)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(CalcDarkGray)
                    .clickable { pressDigit("0") },
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    "0",
                    color = Color.White,
                    fontSize = 32.sp,
                    modifier = Modifier.padding(start = 30.dp),
                )
            }
            CalcButton(".", CalcDarkGray, Color.White, Modifier.weight(1f)) { pressDot() }
            CalcButton("=", IOS.Orange, Color.White, Modifier.weight(1f)) { pressEquals() }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun CalcRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun CalcButton(
    label: String,
    background: Color,
    foreground: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(background)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = foreground,
            fontSize = if (label.length > 1) 26.sp else 32.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun CalcOperatorButton(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    // iPhone highlights the pending operator (white bg, orange glyph).
    CalcButton(
        label = label,
        background = if (active) Color.White else IOS.Orange,
        foreground = if (active) IOS.Orange else Color.White,
        modifier = modifier,
        onClick = onClick,
    )
}
