package com.example.ratocalculator.feature.calculator


import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ratocalculator.core.database.HistoryDao
import com.example.ratocalculator.core.database.HistoryEntity
import com.example.ratocalculator.data.repository.CalculatorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import net.objecthunter.exp4j.ExpressionBuilder
import javax.inject.Inject

@HiltViewModel
class CalculatorViewModel @Inject constructor(
    private val historyDao: HistoryDao,
    private val calculatorRepository: CalculatorRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _inputState = MutableStateFlow(
        InputResultState(input = savedStateHandle["lastInput"] ?: "")
    )

    private data class InputResultState(
        val input: String = "",
        val result: String = ""
    )

    private var isDegrees: Boolean = true
    private val operators = listOf("+", "-", "×", "÷")
    val uiState: StateFlow<CalculatorState> = combine(
        _inputState,
        calculatorRepository.isDegrees,
        calculatorRepository.decimalPlaces,
        calculatorRepository.removeTrailingZero
    ) { inputState, isDegrees, decimalPlaces, removeTrailingZero ->
        CalculatorState(
            input = inputState.input,
            result = inputState.result,
            isDegrees = isDegrees,
            decimalPlaces = decimalPlaces,
            removeTrailingZero = removeTrailingZero
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalculatorState()
    )

    val historyList: StateFlow<List<HistoryEntity>> = historyDao.getAllHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    fun onButtonClick(
        label: String,
        decimalPlaces: Int,
        removeTrailingZero: Boolean
    ) {
        when (label) {
            "C" -> {
                _inputState.update { it.copy(input = "", result = "") }
            }

            "DEL" -> {
                val currentInput = _inputState.value.input
                if (currentInput.isNotEmpty()) {
                    val newInput = currentInput.dropLast(1)
                    _inputState.update { it.copy(input = newInput) }
                    calculateResult()
                }
            }

            in operators -> {
                handleOperator(label, decimalPlaces, removeTrailingZero)
            }

            "=" -> {
                val currentInput = _inputState.value.input
                val currentResult = _inputState.value.result
                if (currentResult.isNotEmpty()) {

                    viewModelScope.launch {
                        historyDao.insert(
                            HistoryEntity(expression = currentInput, result = currentResult)
                        )
                    }


                    _inputState.update { it.copy(input = currentResult, result = "") }

                    //Room (History)
                }
            }

            "( )" -> {
                handleParentheses()
            }

            "." -> enterDecimal()

            "+/-" -> toggleSign()

            "DEG", "RAD" -> {
                toggleAngleMode()
                calculateResult()
            }

            "sin", "cos", "tan" -> {
                appendFunctionWithParen(label, decimalPlaces, removeTrailingZero)
            }

            "√" -> {
                appendFunctionWithParen("sqrt", decimalPlaces, removeTrailingZero)
            }

            "x²" -> {
                appendPostfix("^2", decimalPlaces, removeTrailingZero)
            }

            "x³" -> {
                appendPostfix("^3", decimalPlaces, removeTrailingZero)
            }

            "xʸ" -> {
                appendPostfix("^", decimalPlaces, removeTrailingZero)
            }

            "x⁻¹" -> {
                appendPostfix("^(-1)", decimalPlaces, removeTrailingZero)
            }

        else -> {
            val currentInput = _inputState.value.input
            val newInput = currentInput + label
            _inputState.update { it.copy(input = newInput) }

            calculateResult()
            }
        }
    }

    fun clearHistory(){
        viewModelScope.launch {
            historyDao.clearAll()
        }
    }

    fun onHistoryItemClick(item: HistoryEntity) {
        _inputState.update { currentState ->
            currentState.copy(
                // pull result from input
                input = item.result,
                // clear result Preview
                result = ""
            )
        }
    }

    fun formatResult(
        result: Double,
        decimalPlaces: Int,
        removeTrailingZero: Boolean
    ): String {
        return if (removeTrailingZero && result % 1.0 == 0.0) {
            result.toInt().toString()
        } else {
            "%.${decimalPlaces}f".format(result)
        }
    }

    @Suppress("UNUSED_PARAMETER")
    private fun handleOperator(
        label: String,
        decimalPlaces: Int,
        removeTrailingZero: Boolean
    ){
        val currentInput = _inputState.value.input
        if (currentInput.isEmpty()) {
            if (label == "-") _inputState.update { it.copy(input = "-") }
            return
        }
        val lastChar = currentInput.last().toString()
        val allOps = listOf("+", "-", "×", "÷", "*", "/")

        if (lastChar in allOps) {
            _inputState.update { it.copy(input = currentInput.dropLast(1) + label) }
        } else {
            _inputState.update { it.copy(input = currentInput + label) }
        }

        calculateResult()
    }

    private fun calculateResult(state: CalculatorState = uiState.value) {
        val currentInput = state.input
        val lastChar = currentInput.lastOrNull()
        if (currentInput.isEmpty() || lastChar in listOf('+', '-', '×', '÷', '.', '(')) {
            _inputState.update { it.copy(result = "") }
            return
        }

        try {
            val expressionStr = prepareExpression(currentInput)
            val expression = buildExpression(expressionStr, state.isDegrees)
            val result = expression.evaluate()
            val formatted = formatResult(result, state.decimalPlaces, state.removeTrailingZero)

            _inputState.update { it.copy(result = formatted) }
        } catch (_: Exception) {
            _inputState.update { it.copy(result = "") }
        }
    }


    private fun handleParentheses(){
        val currentInput = _inputState.value.input

        val openBrackets = currentInput.count { it == '(' }
        val closeBrackets = currentInput.count { it == ')' }

        val lastChar = currentInput.lastOrNull()
        val operators = listOf('+', '-', '*', '/', '×', '÷')

        val charToAdd = when {
            currentInput.isEmpty() || lastChar in operators || lastChar == '(' -> "("

            openBrackets > closeBrackets && (lastChar?.isDigit() == true || lastChar == ')') -> ")"

            lastChar?.isDigit() == true -> "("

            else -> "("
        }
        _inputState.update { it.copy(input = currentInput + charToAdd) }
    }

    private fun prepareExpression(rawInput: String): String{
        var prepared = rawInput
            .replace("×", "*")
            .replace("÷", "/")
            .replace(",", "")
            .replace(Regex("(\\d)\\("), "$1*(") // 5( เป็น 5*(
            .replace(Regex("\\)(\\d)"), ")*$1") // )5 เป็น )*5
            .replace(Regex("\\)\\("), ")*(")

        // pi
        prepared = prepared
            .replace(Regex("(\\d)π"), "$1*π")
            .replace(Regex("π(\\d)"), "π*$1")
            .replace(Regex("π\\("), "π*(")
            .replace(Regex("\\)π"), ")*π")
            .replace("π", Math.PI.toString())

        // e
        prepared = prepared
            .replace(Regex("(\\d)e"), "$1*e")
            .replace(Regex("e(\\d)"), "e*$1")
            .replace(Regex("e\\("), "e*(")
            .replace(Regex("\\)e"), ")*e")
            .replace("e", Math.E.toString())

        prepared = prepared
            .replace(Regex("(\\d)e(?![0-9+-])"), "$1*(${Math.E})")
            .replace(Regex("(?<![0-9.a-zA-Z])e(?![0-9.a-zA-Z])"), "(${Math.E})")

        val openCount = prepared.count{it == '('}
        val closeCount = prepared.count{it == ')'}
        if (openCount > closeCount){
            val lastChar = prepared.lastOrNull()
            val operators = listOf('+', '-', '*', '/')
            if (lastChar != null && lastChar !in  operators && lastChar != '(') {
                repeat(openCount - closeCount){
                    prepared += ")"
                }
            }
        }
        return prepared
    }

    private fun enterDecimal() {
        val input = _inputState.value.input
        if (input.isEmpty() || input.last() in listOf('+', '-', '×', '÷', '(')) {
            _inputState.update { it.copy(input = input + "0.") }
            return
        }

        val lastOperatorIndex = input.lastIndexOfAny(charArrayOf('+', '-', '*', '/', '×', '÷', '(', ')'))
        val lastNumberSegment = if (lastOperatorIndex == -1) input else input.substring(lastOperatorIndex +1)

        if (!lastNumberSegment.contains('.')){
            _inputState.update { it.copy(input = "$input.")}
        }
    }

    private fun toggleSign() {
        val input = _inputState.value.input
        if (input.isEmpty()) return

        val lastOpIndex = input.lastIndexOfAny(charArrayOf('+', '×', '÷', '(', ')'))
        val actualOpIndex = if (lastOpIndex == -1 && input.startsWith("-")) -1 else lastOpIndex
        val prefix = if (actualOpIndex == -1) "" else input.substring(0, actualOpIndex + 1)
        val lastPart = if (actualOpIndex == -1) input else input.substring(actualOpIndex + 1)

        if (lastPart.isEmpty()) return

        // Toggle
        val updatedLastPart = if (lastPart.startsWith("-")) {
            lastPart.removePrefix("-")
        } else {
            "-$lastPart"
        }

        _inputState.update { it.copy(input = prefix + updatedLastPart) }

        calculateResult()
    }

    init {
        _inputState.value = _inputState.value.copy(
            input = savedStateHandle["lastInput"] ?: ""
        )
        viewModelScope.launch {
            calculatorRepository.isDegrees.collect { value ->
                isDegrees = value
            }
        }
    }

    fun toggleAngleMode() {
        val nextIsDegrees = !uiState.value.isDegrees
        viewModelScope.launch {
            calculatorRepository.saveisDegrees(value = nextIsDegrees)
        }
    }

    // sin / cos / tan
    fun toCalcAngle(angle: Double, isDegrees: Boolean): Double {
        return if (isDegrees) Math.toRadians(angle) else angle
    }

    // asin, acos, atan
    fun fromCalcAngle(radians: Double, isDegrees: Boolean): Double {
        return if (isDegrees) Math.toDegrees(radians) else radians
    }

    private fun appendFunctionWithParen(
        fnName: String,
        decimalPlaces: Int,
        removeTrailingZero: Boolean
    ) {
        val currentInput = _inputState.value.input
        val lastChar = currentInput.lastOrNull()
        // ')' fill '*' 2sin(30)
        val prefix = if (lastChar != null && (lastChar.isDigit() || lastChar == ')')) "*" else ""
        val newInput = "$currentInput$prefix$fnName("
        _inputState.update { it.copy(input = newInput) }
        calculateResult()
    }

    private fun appendPostfix(
        postfix: String,
        decimalPlaces: Int,
        removeTrailingZero: Boolean
    ) {
        val currentInput = _inputState.value.input
        if (currentInput.isEmpty()) return
        val newInput = currentInput + postfix
        _inputState.update { it.copy(input = newInput) }
        calculateResult()
    }

    private fun buildExpression(expressionStr: String, isDegrees: Boolean) =
        ExpressionBuilder(expressionStr)
            .function(object : net.objecthunter.exp4j.function.Function("sin", 1) {
                override fun apply(vararg args: Double): Double =
                    kotlin.math.sin(toCalcAngle(args[0], isDegrees))
            })
            .function(object : net.objecthunter.exp4j.function.Function("cos", 1) {
                override fun apply(vararg args: Double): Double =
                    kotlin.math.cos(toCalcAngle(args[0], isDegrees))
            })
            .function(object : net.objecthunter.exp4j.function.Function("tan", 1) {
                override fun apply(vararg args: Double): Double =
                    kotlin.math.tan(toCalcAngle(args[0], isDegrees))
            })
            .build()

}