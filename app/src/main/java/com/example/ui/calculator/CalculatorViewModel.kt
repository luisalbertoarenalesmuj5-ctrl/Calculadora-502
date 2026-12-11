package com.example.ui.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CalcHistoryEntity
import com.example.data.preferences.PreferencesRepository
import com.example.data.repository.CalculatorRepository
import com.example.domain.CalcEvalResult
import com.example.domain.ScientificCalculatorEngine
import com.example.security.SecurityPrefsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CalculatorUiState(
    val expression: String = "",
    val previewResult: String = "",
    val errorMessage: String? = null,
    val isResultCommitted: Boolean = false,
    val isScientificVisible: Boolean = false,
    val isSecondFunction: Boolean = false,
    val isHistoryVisible: Boolean = false
)

class CalculatorViewModel(
    private val calculatorRepo: CalculatorRepository,
    private val prefsRepo: PreferencesRepository,
    private val securityPrefs: SecurityPrefsManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    val history: StateFlow<List<CalcHistoryEntity>> = calculatorRepo.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleScientific() {
        _uiState.update { it.copy(isScientificVisible = !it.isScientificVisible) }
    }

    fun toggleSecondFunction() {
        _uiState.update { it.copy(isSecondFunction = !it.isSecondFunction) }
    }

    fun setHistoryVisible(visible: Boolean) {
        _uiState.update { it.copy(isHistoryVisible = visible) }
    }

    fun toggleDegreeMode(currentIsDegree: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDegreeMode(!currentIsDegree)
            recomputePreview(!currentIsDegree)
        }
    }

    fun onDigit(digit: String, isDegree: Boolean) {
        _uiState.update { state ->
            val nextExpr = if (state.isResultCommitted) digit else state.expression + digit
            val preview = computeLivePreview(nextExpr, isDegree)
            state.copy(
                expression = nextExpr,
                previewResult = preview,
                errorMessage = null,
                isResultCommitted = false
            )
        }
    }

    fun onDecimal(isDegree: Boolean) {
        _uiState.update { state ->
            val base = if (state.isResultCommitted) "0" else state.expression
            val lastToken = base.takeLastWhile { it.isDigit() || it == '.' }
            if (lastToken.contains('.')) return@update state
            val addition = if (lastToken.isEmpty()) "0." else "."
            val nextExpr = base + addition
            state.copy(
                expression = nextExpr,
                previewResult = computeLivePreview(nextExpr, isDegree),
                errorMessage = null,
                isResultCommitted = false
            )
        }
    }

    fun onOperator(op: String, isDegree: Boolean) {
        _uiState.update { state ->
            val current = state.expression
            if (current.isEmpty()) {
                return@update if (op == "-") {
                    state.copy(expression = "-", errorMessage = null, isResultCommitted = false)
                } else state
            }
            val operators = setOf('+', '-', '−', '×', '÷', '^')
            val lastChar = current.last()
            val nextExpr = if (lastChar in operators) {
                current.dropLast(1) + op
            } else {
                current + op
            }
            state.copy(
                expression = nextExpr,
                previewResult = computeLivePreview(nextExpr, isDegree),
                errorMessage = null,
                isResultCommitted = false
            )
        }
    }

    fun onPercent(isDegree: Boolean) {
        _uiState.update { state ->
            if (state.expression.isEmpty()) return@update state
            val last = state.expression.last()
            if (last.isDigit() || last == ')') {
                val nextExpr = state.expression + "%"
                state.copy(
                    expression = nextExpr,
                    previewResult = computeLivePreview(nextExpr, isDegree),
                    errorMessage = null,
                    isResultCommitted = false
                )
            } else state
        }
    }

    fun onToggleSign(isDegree: Boolean) {
        _uiState.update { state ->
            val expr = state.expression
            if (expr.isEmpty()) {
                return@update state.copy(expression = "(-", isResultCommitted = false)
            }
            val nextExpr = if (expr.startsWith("-") && expr.drop(1).all { it.isDigit() || it == '.' }) {
                expr.drop(1)
            } else if (expr.all { it.isDigit() || it == '.' }) {
                "-$expr"
            } else {
                "(-($expr))"
            }
            state.copy(
                expression = nextExpr,
                previewResult = computeLivePreview(nextExpr, isDegree),
                errorMessage = null,
                isResultCommitted = false
            )
        }
    }

    fun onScientificToken(token: String, isDegree: Boolean) {
        _uiState.update { state ->
            val base = if (state.isResultCommitted && token !in listOf("²", "³", "!", "^")) "" else state.expression
            val nextExpr = base + token
            state.copy(
                expression = nextExpr,
                previewResult = computeLivePreview(nextExpr, isDegree),
                errorMessage = null,
                isResultCommitted = false
            )
        }
    }

    fun onReciprocal(isDegree: Boolean) {
        _uiState.update { state ->
            if (state.expression.isEmpty()) return@update state
            val nextExpr = "1÷(${state.expression})"
            state.copy(
                expression = nextExpr,
                previewResult = computeLivePreview(nextExpr, isDegree),
                errorMessage = null,
                isResultCommitted = false
            )
        }
    }

    fun onBackspace(isDegree: Boolean) {
        _uiState.update { state ->
            if (state.expression.isEmpty()) return@update state
            val functions = listOf("asin(", "acos(", "atan(", "sqrt(", "cbrt(", "exp(", "abs(", "sin(", "cos(", "tan(", "log(", "ln(", "√(", "∛(")
            val matchedFn = functions.firstOrNull { state.expression.endsWith(it) }
            val nextExpr = if (matchedFn != null) {
                state.expression.dropLast(matchedFn.length)
            } else {
                state.expression.dropLast(1)
            }
            state.copy(
                expression = nextExpr,
                previewResult = computeLivePreview(nextExpr, isDegree),
                errorMessage = null,
                isResultCommitted = false
            )
        }
    }

    fun onClear() {
        _uiState.value = CalculatorUiState(
            isScientificVisible = _uiState.value.isScientificVisible,
            isHistoryVisible = _uiState.value.isHistoryVisible
        )
    }

    fun onEquals(isDegree: Boolean, onVaultUnlocked: () -> Unit) {
        val currentExpr = _uiState.value.expression.trim()
        if (currentExpr.isEmpty()) return

        // Secret PIN check: typing the user's PIN and tapping '=' unlocks the Private Vault
        if (securityPrefs.verifyPinSilentlyFromCalculator(currentExpr)) {
            _uiState.update {
                it.copy(
                    expression = "",
                    previewResult = "",
                    errorMessage = null,
                    isResultCommitted = false
                )
            }
            onVaultUnlocked()
            return
        }

        when (val result = ScientificCalculatorEngine.evaluate(currentExpr, isDegree)) {
            is CalcEvalResult.Success -> {
                val formatted = result.formatted
                if (formatted != currentExpr) {
                    viewModelScope.launch {
                        calculatorRepo.saveCalculation(currentExpr, formatted)
                    }
                }
                _uiState.update {
                    it.copy(
                        expression = formatted,
                        previewResult = "",
                        errorMessage = null,
                        isResultCommitted = true
                    )
                }
            }
            is CalcEvalResult.Error -> {
                _uiState.update {
                    it.copy(
                        errorMessage = result.message,
                        previewResult = ""
                    )
                }
            }
        }
    }

    fun useHistoryEntry(entry: CalcHistoryEntity, isDegree: Boolean) {
        _uiState.update {
            it.copy(
                expression = entry.result,
                previewResult = "",
                errorMessage = null,
                isResultCommitted = true,
                isHistoryVisible = false
            )
        }
        recomputePreview(isDegree)
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch { calculatorRepo.deleteEntry(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { calculatorRepo.clearHistory() }
    }

    private fun recomputePreview(isDegree: Boolean) {
        _uiState.update { state ->
            if (state.isResultCommitted || state.expression.isEmpty()) state
            else state.copy(previewResult = computeLivePreview(state.expression, isDegree))
        }
    }

    private fun computeLivePreview(expr: String, isDegree: Boolean): String {
        if (expr.isBlank()) return ""
        val hasOperator = expr.any { it in setOf('+', '-', '−', '×', '÷', '^', '%', '√', '∛', '!', '²', '³') } ||
            expr.contains("sin(") || expr.contains("cos(") || expr.contains("tan(") ||
            expr.contains("asin(") || expr.contains("acos(") || expr.contains("atan(") ||
            expr.contains("ln(") || expr.contains("log(") || expr.contains("exp(") ||
            expr.contains("abs(") || expr.contains("π") || expr.contains("e")
        if (!hasOperator) return ""
        return when (val res = ScientificCalculatorEngine.evaluate(expr, isDegree)) {
            is CalcEvalResult.Success -> if (res.formatted == expr) "" else res.formatted
            is CalcEvalResult.Error -> ""
        }
    }
}
