package com.riya.procalculator

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import kotlin.math.sqrt

class MainActivity : AppCompatActivity() {

    private lateinit var display: TextView
    private var expression = ""
    private var justCalculated = false

    private val prefs by lazy {
        getSharedPreferences("CalculatorHistory", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        display = findViewById(R.id.tvDisplay)

        // Number buttons
        val numberIds = listOf(
            R.id.btn0, R.id.btn1, R.id.btn2,
            R.id.btn3, R.id.btn4, R.id.btn5,
            R.id.btn6, R.id.btn7, R.id.btn8,
            R.id.btn9
        )

        val numbers = listOf(
            "0", "1", "2", "3", "4",
            "5", "6", "7", "8", "9"
        )

        numberIds.forEachIndexed { index, id ->
            findViewById<Button>(id).setOnClickListener {
                addNumber(numbers[index])
            }
        }

        // Operators
        findViewById<Button>(R.id.btnAdd).setOnClickListener {
            addOperator("+")
        }

        findViewById<Button>(R.id.btnSubtract).setOnClickListener {
            addOperator("-")
        }

        findViewById<Button>(R.id.btnMultiply).setOnClickListener {
            addOperator("\u00D7")
        }

        findViewById<Button>(R.id.btnDivide).setOnClickListener {
            addOperator("\u00F7")
        }

        // Basic buttons
        findViewById<Button>(R.id.btnDecimal).setOnClickListener {
            addDecimal()
        }

        findViewById<Button>(R.id.btnClear).setOnClickListener {
            clearAll()
        }

        findViewById<Button>(R.id.btnDelete).setOnClickListener {
            deleteLast()
        }

        findViewById<Button>(R.id.btnEquals).setOnClickListener {
            calculateResult()
        }

        findViewById<Button>(R.id.btnPercent).setOnClickListener {
            applyPercent()
        }

        findViewById<Button>(R.id.btnSign).setOnClickListener {
            toggleSign()
        }

        // Scientific buttons
        findViewById<Button>(R.id.btnSqrt).setOnClickListener {
            applyScientificOperation("sqrt")
        }

        findViewById<Button>(R.id.btnSquare).setOnClickListener {
            applyScientificOperation("square")
        }

        findViewById<Button>(R.id.btnOpenBracket).setOnClickListener {
            addOpenBracket()
        }

        findViewById<Button>(R.id.btnCloseBracket).setOnClickListener {
            addCloseBracket()
        }

        // History
        findViewById<Button>(R.id.btnHistory).setOnClickListener {
            showHistory()
        }

        updateDisplay()
    }

    private fun addNumber(number: String) {

        if (justCalculated) {
            expression = ""
            justCalculated = false
        }

        if (expression.endsWith(")")) {
            expression += "\u00D7"
        }

        if (expression == "0") {
            expression = number
        } else {
            expression += number
        }

        updateDisplay()
    }

    private fun addDecimal() {

        if (justCalculated) {
            expression = ""
            justCalculated = false
        }

        if (expression.endsWith(")")) {
            expression += "\u00D70."
            updateDisplay()
            return
        }

        val lastNumber = expression.takeLastWhile {
            it.isDigit() || it == '.'
        }

        if (lastNumber.contains(".")) return

        if (expression.isEmpty() ||
            expression.last() in "+-\u00F7\u00D7("
        ) {
            expression += "0."
        } else {
            expression += "."
        }

        updateDisplay()
    }

    private fun addOperator(operator: String) {

        if (expression.isEmpty()) {
            if (operator == "-") {
                expression = "-"
            } else {
                return
            }
        } else {
            val last = expression.last()

            if (last in "+-\u00F7\u00D7") {
                expression = expression.dropLast(1) + operator
            } else if (last == '(') {
                if (operator == "-") {
                    expression += "-"
                } else {
                    return
                }
            } else {
                expression += operator
            }
        }

        justCalculated = false
        updateDisplay()
    }

    private fun addOpenBracket() {

        if (justCalculated) {
            expression = ""
            justCalculated = false
        }

        if (expression.isNotEmpty()) {
            val last = expression.last()

            if (last.isDigit() || last == ')' || last == '.') {
                expression += "\u00D7"
            }
        }

        expression += "("
        updateDisplay()
    }

    private fun addCloseBracket() {

        val openCount = expression.count { it == '(' }
        val closeCount = expression.count { it == ')' }

        if (openCount <= closeCount || expression.isEmpty()) return

        val last = expression.last()

        if (last.isDigit() || last == ')') {
            expression += ")"
            updateDisplay()
        }
    }

    private fun deleteLast() {

        if (justCalculated) {
            clearAll()
            return
        }

        if (expression.isNotEmpty()) {
            expression = expression.dropLast(1)
        }

        updateDisplay()
    }

    private fun clearAll() {
        expression = ""
        justCalculated = false
        updateDisplay()
    }

    private fun toggleSign() {

        if (expression.isEmpty()) {
            expression = "-"
            updateDisplay()
            return
        }

        if (justCalculated) {
            expression = "-($expression)"
            justCalculated = false
            updateDisplay()
            return
        }

        val start = maxOf(
            expression.lastIndexOf("+"),
            expression.lastIndexOf("-"),
            expression.lastIndexOf("\u00D7"),
            expression.lastIndexOf("\u00F7"),
            expression.lastIndexOf("(")
        ) + 1

        if (start >= expression.length) return

        if (expression[start] == '-') {
            expression = expression.removeRange(start, start + 1)
        } else {
            expression = expression.substring(0, start) +
                    "-" + expression.substring(start)
        }

        updateDisplay()
    }

    private fun applyPercent() {

        if (expression.isEmpty()) return

        try {
            val result = ExpressionParser(expression).parse() / 100.0

            expression = formatResult(result)
            justCalculated = true
            updateDisplay()

        } catch (e: Exception) {
            showError()
        }
    }

    private fun applyScientificOperation(operation: String) {

        if (expression.isEmpty()) return

        try {
            val oldExpression = expression
            val value = ExpressionParser(expression).parse()

            val result = when (operation) {
                "sqrt" -> {
                    if (value < 0) throw ArithmeticException()
                    sqrt(value)
                }

                "square" -> value * value

                else -> return
            }

            expression = formatResult(result)
            justCalculated = true
            updateDisplay()

            saveHistory(oldExpression, expression)

        } catch (e: Exception) {
            showError()
        }
    }

    private fun calculateResult() {

        if (expression.isEmpty()) return

        try {
            val oldExpression = expression
            val result = ExpressionParser(expression).parse()

            expression = formatResult(result)
            justCalculated = true
            updateDisplay()

            saveHistory(oldExpression, expression)

        } catch (e: Exception) {
            showError()
        }
    }

    private fun formatResult(value: Double): String {

        if (!value.isFinite()) {
            throw ArithmeticException()
        }

        return BigDecimal.valueOf(value)
            .stripTrailingZeros()
            .toPlainString()
    }

    private fun updateDisplay() {
        display.text = if (expression.isEmpty()) "0" else expression
    }

    private fun showError() {
        Toast.makeText(
            this,
            "Invalid calculation",
            Toast.LENGTH_SHORT
        ).show()
    }

    // Save history
    private fun saveHistory(
        oldExpression: String,
        result: String
    ) {

        val oldHistory = loadHistory()
        val newHistory = JSONArray()

        newHistory.put(
            JSONObject().apply {
                put("expression", oldExpression)
                put("result", result)
            }
        )

        for (i in 0 until minOf(oldHistory.length(), 49)) {
            newHistory.put(oldHistory.getJSONObject(i))
        }

        prefs.edit()
            .putString("history", newHistory.toString())
            .apply()
    }

    // Load history
    private fun loadHistory(): JSONArray {

        return try {
            JSONArray(prefs.getString("history", "[]"))
        } catch (e: Exception) {
            JSONArray()
        }
    }

    // Show history
    private fun showHistory() {

        val history = loadHistory()

        if (history.length() == 0) {
            Toast.makeText(
                this,
                "No calculation history",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val items = ArrayList<String>()

        for (i in 0 until history.length()) {
            val item = history.getJSONObject(i)

            items.add(
                "${item.getString("expression")} = ${item.getString("result")}"
            )
        }

        AlertDialog.Builder(this)
            .setTitle("Calculation History")
            .setItems(items.toTypedArray()) { _, which ->

                val selected = history.getJSONObject(which)

                expression = selected.getString("result")
                justCalculated = true
                updateDisplay()
            }
            .setNeutralButton("Clear History") { _, _ ->

                prefs.edit().remove("history").apply()

                Toast.makeText(
                    this,
                    "History cleared",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    // Mathematical expression parser
    private class ExpressionParser(
        private val input: String
    ) {

        private var position = 0

        fun parse(): Double {

            val result = parseExpression()
            skipSpaces()

            if (position != input.length || !result.isFinite()) {
                throw IllegalArgumentException()
            }

            return result
        }

        private fun parseExpression(): Double {

            var value = parseTerm()

            while (true) {
                skipSpaces()

                when {
                    match('+') -> value += parseTerm()
                    match('-') -> value -= parseTerm()
                    else -> return value
                }
            }
        }

        private fun parseTerm(): Double {

            var value = parseFactor()

            while (true) {
                skipSpaces()

                when {
                    match('\u00D7') -> value *= parseFactor()

                    match('\u00F7') -> {
                        val divisor = parseFactor()

                        if (divisor == 0.0) {
                            throw ArithmeticException()
                        }

                        value /= divisor
                    }

                    else -> return value
                }
            }
        }

        private fun parseFactor(): Double {

            skipSpaces()

            if (match('+')) return parseFactor()
            if (match('-')) return -parseFactor()

            if (match('(')) {
                val value = parseExpression()
                skipSpaces()

                if (!match(')')) {
                    throw IllegalArgumentException()
                }

                return value
            }

            return parseNumber()
        }

        private fun parseNumber(): Double {

            skipSpaces()

            val start = position
            var hasDigit = false

            while (
                position < input.length &&
                input[position].isDigit()
            ) {
                position++
                hasDigit = true
            }

            if (
                position < input.length &&
                input[position] == '.'
            ) {
                position++

                while (
                    position < input.length &&
                    input[position].isDigit()
                ) {
                    position++
                    hasDigit = true
                }
            }

            if (!hasDigit) {
                throw IllegalArgumentException()
            }

            return input.substring(start, position).toDouble()
        }

        private fun match(char: Char): Boolean {

            if (
                position < input.length &&
                input[position] == char
            ) {
                position++
                return true
            }

            return false
        }

        private fun skipSpaces() {

            while (
                position < input.length &&
                input[position].isWhitespace()
            ) {
                position++
            }
        }
    }
}