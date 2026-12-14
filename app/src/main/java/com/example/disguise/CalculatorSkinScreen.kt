package com.example.disguise

import android.content.Context
import android.os.Vibrator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import com.example.ui.theme.VaultTheme

data class CalcHistoryItem(
    val expression: String,
    val result: String,
    val timestamp: String = "Just now"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorSkinScreen(
    onSecretUnlockTriggered: () -> Unit,
    onTestPinCheck: ((String) -> Boolean)? = null,
    previewMode: Boolean = false,
    onExitPreview: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var expression by rememberSaveable { mutableStateOf("") }
    var resultText by rememberSaveable { mutableStateOf("0") }
    var isResultState by rememberSaveable { mutableStateOf(false) }
    var isScientificOpen by rememberSaveable { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<CalcHistoryItem>() }
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    fun vibrateShort() {
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            @Suppress("DEPRECATION")
            vibrator?.vibrate(25)
        } catch (_: Exception) {}
    }

    fun vibrateUnlock() {
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            @Suppress("DEPRECATION")
            vibrator?.vibrate(80)
        } catch (_: Exception) {}
    }

    fun appendDigit(digit: String) {
        vibrateShort()
        if (isResultState) {
            expression = digit
            resultText = "0"
            isResultState = false
        } else {
            expression += digit
        }
    }

    fun appendDot() {
        vibrateShort()
        if (isResultState) {
            expression = "0."
            resultText = "0"
            isResultState = false
            return
        }
        if (expression.isEmpty()) {
            expression = "0."
            return
        }
        val lastChar = expression.last()
        if (!lastChar.isDigit()) {
            expression += "0."
            return
        }
        val lastOp = expression.lastIndexOfAny(charArrayOf('+', '-', '×', '÷', '^', '%', '('))
        val currentOperand = if (lastOp >= 0) expression.substring(lastOp + 1) else expression
        if (!currentOperand.contains('.')) {
            expression += "."
        }
    }

    fun appendOperator(op: String) {
        vibrateShort()
        isResultState = false
        if (expression.isEmpty()) {
            if (op == "-") {
                expression = "-"
            }
            return
        }
        val lastChar = expression.last()
        if (lastChar == '+' || lastChar == '-' || lastChar == '×' || lastChar == '÷' || lastChar == '^' || lastChar == '%') {
            expression = expression.dropLast(1) + op
        } else {
            expression += op
        }
    }

    fun appendFunction(fn: String) {
        vibrateShort()
        if (isResultState) {
            expression = "$fn("
            resultText = "0"
            isResultState = false
        } else {
            expression += "$fn("
        }
    }

    fun appendConstant(value: String) {
        vibrateShort()
        if (isResultState) {
            expression = value
            resultText = "0"
            isResultState = false
        } else {
            expression += value
        }
    }

    fun appendParen(paren: String) {
        vibrateShort()
        if (paren == "(" && isResultState) {
            expression = "("
            resultText = "0"
            isResultState = false
        } else {
            isResultState = false
            expression += paren
        }
    }

    fun onClearAll() {
        vibrateShort()
        expression = ""
        resultText = "0"
        isResultState = false
    }

    fun onBackspace() {
        vibrateShort()
        if (isResultState) {
            expression = ""
            resultText = "0"
            isResultState = false
            return
        }
        if (expression.isNotEmpty()) {
            val funcs = listOf("sqrt(", "sin(", "cos(", "tan(", "ln(", "log(")
            val matchedFunc = funcs.find { expression.endsWith(it) }
            if (matchedFunc != null) {
                expression = expression.dropLast(matchedFunc.length)
            } else {
                expression = expression.dropLast(1)
            }
        }
    }

    fun onToggleSign() {
        vibrateShort()
        if (expression.isEmpty()) return
        if (expression.startsWith("-")) {
            expression = expression.drop(1)
        } else {
            expression = "-$expression"
        }
    }

    fun evaluate(expr: String): String {
        return try {
            var clean = expr.replace("×", "*").replace("÷", "/")
            val openCount = clean.count { it == '(' }
            val closeCount = clean.count { it == ')' }
            if (openCount > closeCount) {
                clean += ")".repeat(openCount - closeCount)
            }
            val value = evaluateMathExpression(clean)
            if (value.isNaN() || value.isInfinite()) {
                "Error"
            } else {
                val format = DecimalFormat("#,##0.######")
                format.format(value)
            }
        } catch (_: Exception) {
            "Error"
        }
    }

    fun onEqualsClick() {
        vibrateShort()
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return
        val evaluated = evaluate(trimmed)
        if (evaluated != "Error") {
            history.add(0, CalcHistoryItem(expression, evaluated))
            expression = evaluated
            resultText = evaluated
            isResultState = true
        } else {
            resultText = "Error"
        }
    }

    val colors = VaultTheme.colors
    val calcBg = if (colors.isDark) Color(0xFF17171C) else Color(0xFFF8FAFC)
    val calcTitleColor = if (colors.isDark) Color.White else Color(0xFF0F172A)
    val calcSecondaryColor = if (colors.isDark) Color(0xFF9CA3AF) else Color(0xFF64748B)
    val calcNumBg = if (colors.isDark) Color(0xFF262A34) else Color(0xFFFFFFFF)
    val calcNumBorder = if (colors.isDark) Color.Transparent else Color(0xFFE2E8F0)
    val calcNumText = if (colors.isDark) Color.White else Color(0xFF0F172A)
    val calcFnBg = if (colors.isDark) Color(0xFF2E3A48) else Color(0xFFE2E8F0)
    val calcFnText = if (colors.isDark) Color(0xFFA5F3FC) else Color(0xFF0369A1)
    val calcSciBg = if (colors.isDark) Color(0xFF2E3A48) else Color(0xFFE2E8F0)
    val calcSciPressedBg = if (colors.isDark) Color(0xFF3B4858) else Color(0xFFCBD5E1)
    val calcSciText = if (colors.isDark) Color(0xFFCBD5E1) else Color(0xFF1E293B)
    val calcOpBg = Color(0xFFF97316)
    val calcEqualsBg = Color(0xFFEA580C)
    val calcSheetBg = if (colors.isDark) Color(0xFF1E222B) else Color(0xFFFFFFFF)
    val calcHistoryTileBg = if (colors.isDark) Color(0xFF262C38) else Color(0xFFF1F5F9)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(calcBg)
    ) {
        val isLandscape = maxWidth > maxHeight && maxHeight < 560.dp
        val availHeight = maxHeight
        val horizPad = if (isLandscape) 16.dp else 16.dp
        val vertPad = if (isLandscape) 6.dp else 12.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizPad, vertical = vertPad)
        ) {
            // Preview Mode banner
            if (previewMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(calcOpBg.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = if (isLandscape) 4.dp else 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PREVIEW MODE (Functional)",
                        color = if (colors.isDark) Color(0xFFF97316) else Color(0xFFEA580C),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    if (onExitPreview != null) {
                        Text(
                            text = "EXIT",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(calcOpBg)
                                .clickable { onExitPreview() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(if (isLandscape) 4.dp else 6.dp))
            }

            // Top App Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .padding(vertical = if (isLandscape) 2.dp else 4.dp, horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Calculate,
                        contentDescription = "Calculator",
                        tint = calcOpBg,
                        modifier = Modifier.size(if (isLandscape) 20.dp else 24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Calculator",
                        color = calcTitleColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isLandscape) 16.sp else 18.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isLandscape) {
                        IconButton(onClick = { isScientificOpen = !isScientificOpen }) {
                            Icon(
                                imageVector = Icons.Default.Science,
                                contentDescription = "Toggle Scientific",
                                tint = if (isScientificOpen) calcOpBg else calcSecondaryColor
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { isScientificOpen = !isScientificOpen },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Science,
                                contentDescription = "Toggle Scientific",
                                tint = if (!isScientificOpen) calcOpBg else calcSecondaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { showHistorySheet = true },
                        modifier = if (isLandscape) Modifier.size(36.dp) else Modifier
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "History",
                            tint = calcSecondaryColor,
                            modifier = if (isLandscape) Modifier.size(20.dp) else Modifier.size(24.dp)
                        )
                    }
                }
            }

            if (isLandscape) {
                // =============================================================
                // LANDSCAPE SCIENTIFIC CALCULATOR LAYOUT (Side-by-Side Perfect Ratio)
                // =============================================================
                val showSideSci = !isScientificOpen // Shown by default in landscape; icon toggles compact/full
                val keySpacing = 6.dp
                val keyCorner = 12.dp
                val keyFontSize = if (availHeight < 340.dp) 16.sp else 19.sp
                val sciFontSize = if (availHeight < 340.dp) 12.sp else 14.sp

                // Compact Expression + Result Display
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = if (expression.isEmpty()) "0" else expression,
                        color = calcSecondaryColor,
                        fontSize = if (availHeight < 340.dp) 15.sp else 18.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = resultText,
                        color = calcTitleColor,
                        fontSize = if (availHeight < 340.dp) 26.sp else 32.sp,
                        fontWeight = FontWeight.Light,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Side-by-side Scientific (2x5) + Standard Keypad (4x5) filling exact remaining height
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showSideSci) {
                        Column(
                            modifier = Modifier
                                .weight(0.36f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(keySpacing)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(keySpacing)) {
                                SciButton(text = "sin", bgColor = calcSciBg, textColor = calcSciText, fontSize = sciFontSize, fillHeight = true, onClick = { appendFunction("sin") }, modifier = Modifier.weight(1f).fillMaxHeight())
                                SciButton(text = "cos", bgColor = calcSciBg, textColor = calcSciText, fontSize = sciFontSize, fillHeight = true, onClick = { appendFunction("cos") }, modifier = Modifier.weight(1f).fillMaxHeight())
                            }
                            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(keySpacing)) {
                                SciTanButton(
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    bgColor = calcSciBg,
                                    pressedBgColor = calcSciPressedBg,
                                    textColor = calcSciText,
                                    fontSize = sciFontSize,
                                    fillHeight = true,
                                    onTap = { appendFunction("tan") },
                                    onHoldThreeSeconds = {
                                        vibrateUnlock()
                                        onSecretUnlockTriggered()
                                    }
                                )
                                SciButton(text = "√", bgColor = calcSciBg, textColor = calcSciText, fontSize = sciFontSize, fillHeight = true, onClick = { appendFunction("sqrt") }, modifier = Modifier.weight(1f).fillMaxHeight())
                            }
                            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(keySpacing)) {
                                SciButton(text = "^", bgColor = calcSciBg, textColor = calcSciText, fontSize = sciFontSize, fillHeight = true, onClick = { appendOperator("^") }, modifier = Modifier.weight(1f).fillMaxHeight())
                                SciButton(text = "ln", bgColor = calcSciBg, textColor = calcSciText, fontSize = sciFontSize, fillHeight = true, onClick = { appendFunction("ln") }, modifier = Modifier.weight(1f).fillMaxHeight())
                            }
                            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(keySpacing)) {
                                SciButton(text = "log", bgColor = calcSciBg, textColor = calcSciText, fontSize = sciFontSize, fillHeight = true, onClick = { appendFunction("log") }, modifier = Modifier.weight(1f).fillMaxHeight())
                                SciButton(text = "π", bgColor = calcSciBg, textColor = calcSciText, fontSize = sciFontSize, fillHeight = true, onClick = { appendConstant("3.14159") }, modifier = Modifier.weight(1f).fillMaxHeight())
                            }
                            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(keySpacing)) {
                                SciButton(text = "(", bgColor = calcSciBg, textColor = calcSciText, fontSize = sciFontSize, fillHeight = true, onClick = { appendParen("(") }, modifier = Modifier.weight(1f).fillMaxHeight())
                                SciButton(text = ")", bgColor = calcSciBg, textColor = calcSciText, fontSize = sciFontSize, fillHeight = true, onClick = { appendParen(")") }, modifier = Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                    }

                    // Standard 4x5 Keypad scaled to exact container height
                    Column(
                        modifier = Modifier
                            .weight(if (showSideSci) 0.64f else 1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(keySpacing)
                    ) {
                        val landBtnMod = Modifier.weight(1f).fillMaxHeight()
                        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(keySpacing)) {
                            CalcButton(text = "AC", textColor = calcFnText, bgColor = calcFnBg, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { onClearAll() })
                            CalcIconButton(bgColor = calcFnBg, iconColor = calcFnText, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { onBackspace() })
                            CalcButton(text = "%", textColor = calcFnText, bgColor = calcFnBg, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendOperator("%") })
                            CalcButton(text = "÷", textColor = Color.White, bgColor = calcOpBg, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendOperator("÷") })
                        }
                        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(keySpacing)) {
                            CalcButton(text = "7", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendDigit("7") })
                            CalcButton(text = "8", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendDigit("8") })
                            CalcButton(text = "9", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendDigit("9") })
                            CalcButton(text = "×", textColor = Color.White, bgColor = calcOpBg, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendOperator("×") })
                        }
                        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(keySpacing)) {
                            CalcButton(text = "4", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendDigit("4") })
                            CalcButton(text = "5", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendDigit("5") })
                            CalcButton(text = "6", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendDigit("6") })
                            CalcButton(text = "-", textColor = Color.White, bgColor = calcOpBg, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendOperator("-") })
                        }
                        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(keySpacing)) {
                            CalcButton(text = "1", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendDigit("1") })
                            CalcButton(text = "2", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendDigit("2") })
                            CalcButton(text = "3", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendDigit("3") })
                            CalcButton(text = "+", textColor = Color.White, bgColor = calcOpBg, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendOperator("+") })
                        }
                        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(keySpacing)) {
                            CalcButton(text = "+/-", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { onToggleSign() })
                            CalcButton(text = "0", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendDigit("0") })
                            CalcButton(text = ".", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { appendDot() })
                            CalcButton(text = "=", textColor = Color.White, bgColor = calcEqualsBg, fontSize = keyFontSize, cornerRadius = keyCorner, modifier = landBtnMod, onClick = { onEqualsClick() })
                        }
                    }
                }
            } else {
                // =============================================================
                // PORTRAIT CALCULATOR LAYOUT (Proportionally Scaled to Height)
                // =============================================================
                val keypadBtnHeight = if (isScientificOpen) {
                    ((availHeight - 310.dp) / 5f).coerceIn(48.dp, 64.dp)
                } else {
                    ((availHeight - 220.dp) / 5f).coerceIn(52.dp, 68.dp)
                }
                val btnModifier = Modifier
                    .weight(1f)
                    .height(keypadBtnHeight)

                Spacer(modifier = Modifier.weight(1f))

                // Display Area (Expression & Result)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = if (expression.isEmpty()) "0" else expression,
                        color = calcSecondaryColor,
                        fontSize = 24.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = resultText,
                        color = calcTitleColor,
                        fontSize = if (availHeight < 640.dp) 36.sp else 44.sp,
                        fontWeight = FontWeight.Light,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scientific Panel (Expandable)
                AnimatedVisibility(visible = isScientificOpen) {
                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SciButton(text = "sin", bgColor = calcSciBg, textColor = calcSciText, onClick = { appendFunction("sin") }, modifier = Modifier.weight(1f))
                            SciButton(text = "cos", bgColor = calcSciBg, textColor = calcSciText, onClick = { appendFunction("cos") }, modifier = Modifier.weight(1f))
                            SciTanButton(
                                modifier = Modifier.weight(1f),
                                bgColor = calcSciBg,
                                pressedBgColor = calcSciPressedBg,
                                textColor = calcSciText,
                                onTap = { appendFunction("tan") },
                                onHoldThreeSeconds = {
                                    vibrateUnlock()
                                    onSecretUnlockTriggered()
                                }
                            )
                            SciButton(text = "√", bgColor = calcSciBg, textColor = calcSciText, onClick = { appendFunction("sqrt") }, modifier = Modifier.weight(1f))
                            SciButton(text = "^", bgColor = calcSciBg, textColor = calcSciText, onClick = { appendOperator("^") }, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SciButton(text = "ln", bgColor = calcSciBg, textColor = calcSciText, onClick = { appendFunction("ln") }, modifier = Modifier.weight(1f))
                            SciButton(text = "log", bgColor = calcSciBg, textColor = calcSciText, onClick = { appendFunction("log") }, modifier = Modifier.weight(1f))
                            SciButton(text = "π", bgColor = calcSciBg, textColor = calcSciText, onClick = { appendConstant("3.14159") }, modifier = Modifier.weight(1f))
                            SciButton(text = "(", bgColor = calcSciBg, textColor = calcSciText, onClick = { appendParen("(") }, modifier = Modifier.weight(1f))
                            SciButton(text = ")", bgColor = calcSciBg, textColor = calcSciText, onClick = { appendParen(")") }, modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Row 1: AC, Backspace, %, ÷
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CalcButton(text = "AC", textColor = calcFnText, bgColor = calcFnBg, modifier = btnModifier, onClick = { onClearAll() })
                    CalcIconButton(bgColor = calcFnBg, iconColor = calcFnText, modifier = btnModifier, onClick = { onBackspace() })
                    CalcButton(text = "%", textColor = calcFnText, bgColor = calcFnBg, modifier = btnModifier, onClick = { appendOperator("%") })
                    CalcButton(text = "÷", textColor = Color.White, bgColor = calcOpBg, modifier = btnModifier, onClick = { appendOperator("÷") })
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Row 2: 7, 8, 9, ×
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CalcButton(text = "7", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, modifier = btnModifier, onClick = { appendDigit("7") })
                    CalcButton(text = "8", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, modifier = btnModifier, onClick = { appendDigit("8") })
                    CalcButton(text = "9", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, modifier = btnModifier, onClick = { appendDigit("9") })
                    CalcButton(text = "×", textColor = Color.White, bgColor = calcOpBg, modifier = btnModifier, onClick = { appendOperator("×") })
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Row 3: 4, 5, 6, -
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CalcButton(text = "4", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, modifier = btnModifier, onClick = { appendDigit("4") })
                    CalcButton(text = "5", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, modifier = btnModifier, onClick = { appendDigit("5") })
                    CalcButton(text = "6", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, modifier = btnModifier, onClick = { appendDigit("6") })
                    CalcButton(text = "-", textColor = Color.White, bgColor = calcOpBg, modifier = btnModifier, onClick = { appendOperator("-") })
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Row 4: 1, 2, 3, +
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CalcButton(text = "1", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, modifier = btnModifier, onClick = { appendDigit("1") })
                    CalcButton(text = "2", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, modifier = btnModifier, onClick = { appendDigit("2") })
                    CalcButton(text = "3", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, modifier = btnModifier, onClick = { appendDigit("3") })
                    CalcButton(text = "+", textColor = Color.White, bgColor = calcOpBg, modifier = btnModifier, onClick = { appendOperator("+") })
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Row 5: +/-, 0, ., =
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CalcButton(text = "+/-", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, modifier = btnModifier, onClick = { onToggleSign() })
                    CalcButton(text = "0", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, modifier = btnModifier, onClick = { appendDigit("0") })
                    CalcButton(text = ".", textColor = calcNumText, bgColor = calcNumBg, borderColor = calcNumBorder, modifier = btnModifier, onClick = { appendDot() })
                    CalcButton(text = "=", textColor = Color.White, bgColor = calcEqualsBg, modifier = btnModifier, onClick = { onEqualsClick() })
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // Calculation History Sheet
        if (showHistorySheet) {
            ModalBottomSheet(
                onDismissRequest = { showHistorySheet = false },
                sheetState = sheetState,
                containerColor = calcSheetBg
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Calculation History",
                            color = calcTitleColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (history.isNotEmpty()) {
                            IconButton(onClick = { history.clear() }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Clear History",
                                    tint = colors.rose
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    if (history.isEmpty()) {
                        Text(
                            text = "No calculations yet.",
                            color = calcSecondaryColor,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = (availHeight * 0.5f).coerceIn(160.dp, 320.dp)),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(history) { item ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = calcHistoryTileBg,
                                    border = if (!colors.isDark) androidx.compose.foundation.BorderStroke(1.dp, colors.outline) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expression = item.result
                                            resultText = item.result
                                            isResultState = true
                                            scope.launch { sheetState.hide() }.invokeOnCompletion { showHistorySheet = false }
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(text = item.expression, color = calcSecondaryColor, fontSize = 14.sp)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "= ${item.result}",
                                            color = calcTitleColor,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcButton(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    bgColor: Color = Color(0xFF262A34),
    borderColor: Color = Color.Transparent,
    fontSize: androidx.compose.ui.unit.TextUnit = 24.sp,
    cornerRadius: androidx.compose.ui.unit.Dp = 18.dp,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(cornerRadius),
        color = bgColor,
        border = if (borderColor != Color.Transparent) androidx.compose.foundation.BorderStroke(1.dp, borderColor) else null
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                color = textColor,
                fontSize = fontSize,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CalcIconButton(
    modifier: Modifier = Modifier,
    iconColor: Color = Color.White,
    bgColor: Color = Color(0xFF262A34),
    cornerRadius: androidx.compose.ui.unit.Dp = 18.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Backspace,
            contentDescription = "Backspace",
            tint = iconColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SciButton(
    text: String,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit = 14.sp,
    fillHeight: Boolean = false,
    onClick: () -> Unit
) {
    val sizeMod = if (fillHeight) modifier else modifier.height(38.dp)
    Box(
        modifier = sizeMod
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun SciTanButton(
    modifier: Modifier = Modifier,
    bgColor: Color,
    pressedBgColor: Color,
    textColor: Color,
    fontSize: androidx.compose.ui.unit.TextUnit = 14.sp,
    fillHeight: Boolean = false,
    onTap: () -> Unit,
    onHoldThreeSeconds: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val sizeMod = if (fillHeight) modifier else modifier.height(38.dp)

    Box(
        modifier = sizeMod
            .clip(RoundedCornerShape(10.dp))
            .background(if (isPressed) pressedBgColor else bgColor)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    var triggered = false
                    val holdJob = scope.launch {
                        delay(3000L)
                        triggered = true
                        onHoldThreeSeconds()
                    }
                    try {
                        val up = waitForUpOrCancellation()
                        holdJob.cancel()
                        isPressed = false
                        if (up != null && !triggered) {
                            onTap()
                        }
                    } catch (_: Exception) {
                        holdJob.cancel()
                        isPressed = false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "tan",
            color = textColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

internal class MathExpressionParser(private val str: String) {
    private var pos = -1
    private var ch = 0

    private fun nextChar() {
        ch = if (++pos < str.length) str[pos].code else -1
    }

    private fun eat(charToEat: Int): Boolean {
        while (ch == ' '.code) nextChar()
        if (ch == charToEat) {
            nextChar()
            return true
        }
        return false
    }

    fun parse(): Double {
        nextChar()
        val x = parseExpression()
        if (pos < str.length) throw RuntimeException("Unexpected: " + ch.toChar())
        return x
    }

    private fun parseExpression(): Double {
        var x = parseTerm()
        while (true) {
            when {
                eat('+'.code) -> x += parseTerm()
                eat('-'.code) -> x -= parseTerm()
                else -> return x
            }
        }
    }

    private fun parseTerm(): Double {
        var x = parseFactor()
        while (true) {
            when {
                eat('*'.code) -> x *= parseFactor()
                eat('/'.code) -> {
                    val divisor = parseFactor()
                    if (divisor == 0.0) throw ArithmeticException("Division by zero")
                    x /= divisor
                }
                eat('%'.code) -> {
                    val divisor = parseFactor()
                    if (divisor == 0.0) throw ArithmeticException("Division by zero")
                    x %= divisor
                }
                else -> return x
            }
        }
    }

    private fun parseFactor(): Double {
        if (eat('+'.code)) return parseFactor()
        if (eat('-'.code)) return -parseFactor()
        var x: Double
        val startPos = pos
        if (eat('('.code)) {
            x = parseExpression()
            eat(')'.code)
        } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
            while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
            x = str.substring(startPos, pos).toDouble()
        } else if (ch in 'a'.code..'z'.code) {
            while (ch in 'a'.code..'z'.code) nextChar()
            val func = str.substring(startPos, pos)
            x = parseFactor()
            x = when (func) {
                "sqrt" -> sqrt(x)
                "sin" -> sin(Math.toRadians(x))
                "cos" -> cos(Math.toRadians(x))
                "tan" -> tan(Math.toRadians(x))
                "ln" -> ln(x)
                "log" -> log10(x)
                else -> throw RuntimeException("Unknown function: $func")
            }
        } else {
            throw RuntimeException("Unexpected: " + ch.toChar())
        }
        if (eat('^'.code)) x = x.pow(parseFactor())
        return x
    }
}

internal fun evaluateMathExpression(str: String): Double {
    return MathExpressionParser(str).parse()
}
