package com.example.security

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class SecurityConfigData(
    val isConfigured: Boolean = false,
    val pinSalt: String = "",
    val pinHash: String = "",
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val recoveryQuestion: String = "",
    val recoveryAnswerSalt: String = "",
    val recoveryAnswerHash: String = "",
    val recoveryCodeSalt: String = "",
    val recoveryCodeHash: String = "",
    val failedAttempts: Int = 0,
    val lockoutUntilMs: Long = 0L
)

data class SecurityUiSummary(
    val isConfigured: Boolean = false,
    val hasPassword: Boolean = false,
    val recoveryQuestion: String = "",
    val failedAttempts: Int = 0,
    val lockoutUntilMs: Long = 0L
)

class SecurityPrefsManager(
    context: Context,
    private val cryptoManager: VaultCryptoManager
) {
    private val configFile = File(context.filesDir, "vault_security_cfg.enc")
    private val json = Json { ignoreUnknownKeys = true }

    private var cachedConfig: SecurityConfigData = loadConfig()

    private val _summary = MutableStateFlow(toSummary(cachedConfig))
    val summary: StateFlow<SecurityUiSummary> = _summary.asStateFlow()

    private fun loadConfig(): SecurityConfigData {
        if (!configFile.exists()) return SecurityConfigData()
        return runCatching {
            val encryptedText = configFile.readText(Charsets.UTF_8)
            val plainJson = cryptoManager.decryptText(encryptedText)
            json.decodeFromString<SecurityConfigData>(plainJson)
        }.getOrElse {
            SecurityConfigData()
        }
    }

    private fun saveConfig(config: SecurityConfigData) {
        cachedConfig = config
        val plainJson = json.encodeToString(config)
        val encrypted = cryptoManager.encryptText(plainJson)
        configFile.writeText(encrypted, Charsets.UTF_8)
        _summary.value = toSummary(config)
    }

    private fun toSummary(cfg: SecurityConfigData) = SecurityUiSummary(
        isConfigured = cfg.isConfigured,
        hasPassword = cfg.passwordHash.isNotEmpty(),
        recoveryQuestion = cfg.recoveryQuestion,
        failedAttempts = cfg.failedAttempts,
        lockoutUntilMs = cfg.lockoutUntilMs
    )

    fun isConfigured(): Boolean = cachedConfig.isConfigured

    fun isLockedOut(nowMs: Long = System.currentTimeMillis()): Boolean {
        return cachedConfig.lockoutUntilMs > nowMs
    }

    fun remainingLockoutSeconds(nowMs: Long = System.currentTimeMillis()): Long {
        val diff = cachedConfig.lockoutUntilMs - nowMs
        return if (diff > 0) (diff + 999) / 1000 else 0L
    }

    fun setupVaultCredentials(
        pin: String,
        password: String,
        recoveryQuestion: String,
        recoveryAnswer: String
    ): String {
        val pinSalt = cryptoManager.generateSaltBase64()
        val pinHash = cryptoManager.hashSecret(pin, pinSalt)

        val pwdSalt = if (password.isNotBlank()) cryptoManager.generateSaltBase64() else ""
        val pwdHash = if (password.isNotBlank()) cryptoManager.hashSecret(password, pwdSalt) else ""

        val normalizedAnswer = recoveryAnswer.trim().lowercase()
        val ansSalt = cryptoManager.generateSaltBase64()
        val ansHash = cryptoManager.hashSecret(normalizedAnswer, ansSalt)

        val recoveryCode = cryptoManager.generateRecoveryCode()
        val codeSalt = cryptoManager.generateSaltBase64()
        val codeHash = cryptoManager.hashSecret(recoveryCode.replace("-", ""), codeSalt)

        saveConfig(
            SecurityConfigData(
                isConfigured = true,
                pinSalt = pinSalt,
                pinHash = pinHash,
                passwordSalt = pwdSalt,
                passwordHash = pwdHash,
                recoveryQuestion = recoveryQuestion.trim(),
                recoveryAnswerSalt = ansSalt,
                recoveryAnswerHash = ansHash,
                recoveryCodeSalt = codeSalt,
                recoveryCodeHash = codeHash,
                failedAttempts = 0,
                lockoutUntilMs = 0L
            )
        )
        return recoveryCode
    }

    fun verifyPin(candidatePin: String): Boolean {
        if (!cachedConfig.isConfigured || isLockedOut()) return false
        if (candidatePin.isEmpty()) return false
        val expected = cachedConfig.pinHash
        val actual = cryptoManager.hashSecret(candidatePin, cachedConfig.pinSalt)
        val matched = cryptoManager.constantTimeEquals(expected, actual)
        recordAttemptResult(matched)
        return matched
    }

    fun verifyPinSilentlyFromCalculator(expression: String): Boolean {
        if (!cachedConfig.isConfigured || isLockedOut()) return false
        if (expression.length !in 4..8 || !expression.all { it.isDigit() }) return false
        val expected = cachedConfig.pinHash
        val actual = cryptoManager.hashSecret(expression, cachedConfig.pinSalt)
        val matched = cryptoManager.constantTimeEquals(expected, actual)
        if (matched) {
            recordAttemptResult(true)
        }
        return matched
    }

    fun verifyPassword(candidatePassword: String): Boolean {
        if (!cachedConfig.isConfigured || cachedConfig.passwordHash.isEmpty() || isLockedOut()) {
            return false
        }
        val actual = cryptoManager.hashSecret(candidatePassword, cachedConfig.passwordSalt)
        val matched = cryptoManager.constantTimeEquals(cachedConfig.passwordHash, actual)
        recordAttemptResult(matched)
        return matched
    }

    fun verifyRecoveryAnswer(answer: String): Boolean {
        if (!cachedConfig.isConfigured) return false
        val normalized = answer.trim().lowercase()
        val actual = cryptoManager.hashSecret(normalized, cachedConfig.recoveryAnswerSalt)
        return cryptoManager.constantTimeEquals(cachedConfig.recoveryAnswerHash, actual)
    }

    fun verifyRecoveryCode(code: String): Boolean {
        if (!cachedConfig.isConfigured) return false
        val normalized = code.trim().uppercase().replace("-", "")
        val actual = cryptoManager.hashSecret(normalized, cachedConfig.recoveryCodeSalt)
        return cryptoManager.constantTimeEquals(cachedConfig.recoveryCodeHash, actual)
    }

    fun updatePin(newPin: String) {
        val pinSalt = cryptoManager.generateSaltBase64()
        val pinHash = cryptoManager.hashSecret(newPin, pinSalt)
        saveConfig(
            cachedConfig.copy(
                pinSalt = pinSalt,
                pinHash = pinHash,
                failedAttempts = 0,
                lockoutUntilMs = 0L
            )
        )
    }

    fun updatePassword(newPassword: String) {
        val pwdSalt = if (newPassword.isNotBlank()) cryptoManager.generateSaltBase64() else ""
        val pwdHash = if (newPassword.isNotBlank()) cryptoManager.hashSecret(newPassword, pwdSalt) else ""
        saveConfig(
            cachedConfig.copy(
                passwordSalt = pwdSalt,
                passwordHash = pwdHash
            )
        )
    }

    /**
     * Creates or updates the personal password using salted PBKDF2-HMAC-SHA256 inside AES-256-GCM config.
     * Never stores any password in plaintext. Returns a newly generated recovery code if recovery wasn't yet configured.
     */
    fun setupOrUpdatePersonalPassword(
        newPassword: String,
        recoveryQuestion: String? = null,
        recoveryAnswer: String? = null
    ): String? {
        val pwdSalt = cryptoManager.generateSaltBase64()
        val pwdHash = cryptoManager.hashSecret(newPassword, pwdSalt)

        val shouldInitRecovery = !cachedConfig.isConfigured || cachedConfig.recoveryCodeHash.isEmpty()
        var generatedCode: String? = null

        val ansSalt: String
        val ansHash: String
        val finalQuestion: String
        if (!recoveryQuestion.isNullOrBlank() && !recoveryAnswer.isNullOrBlank()) {
            ansSalt = cryptoManager.generateSaltBase64()
            ansHash = cryptoManager.hashSecret(recoveryAnswer.trim().lowercase(), ansSalt)
            finalQuestion = recoveryQuestion.trim()
        } else {
            ansSalt = cachedConfig.recoveryAnswerSalt
            ansHash = cachedConfig.recoveryAnswerHash
            finalQuestion = cachedConfig.recoveryQuestion
        }

        val codeSalt: String
        val codeHash: String
        if (shouldInitRecovery) {
            val code = cryptoManager.generateRecoveryCode()
            generatedCode = code
            codeSalt = cryptoManager.generateSaltBase64()
            codeHash = cryptoManager.hashSecret(code.replace("-", ""), codeSalt)
        } else {
            codeSalt = cachedConfig.recoveryCodeSalt
            codeHash = cachedConfig.recoveryCodeHash
        }

        saveConfig(
            cachedConfig.copy(
                isConfigured = true,
                passwordSalt = pwdSalt,
                passwordHash = pwdHash,
                recoveryQuestion = finalQuestion,
                recoveryAnswerSalt = ansSalt,
                recoveryAnswerHash = ansHash,
                recoveryCodeSalt = codeSalt,
                recoveryCodeHash = codeHash,
                failedAttempts = 0,
                lockoutUntilMs = 0L
            )
        )
        return generatedCode
    }

    fun updateRecoveryQuestion(question: String, answer: String) {
        val ansSalt = cryptoManager.generateSaltBase64()
        val ansHash = cryptoManager.hashSecret(answer.trim().lowercase(), ansSalt)
        saveConfig(
            cachedConfig.copy(
                recoveryQuestion = question.trim(),
                recoveryAnswerSalt = ansSalt,
                recoveryAnswerHash = ansHash
            )
        )
    }

    fun regenerateRecoveryCode(): String {
        val recoveryCode = cryptoManager.generateRecoveryCode()
        val codeSalt = cryptoManager.generateSaltBase64()
        val codeHash = cryptoManager.hashSecret(recoveryCode.replace("-", ""), codeSalt)
        saveConfig(
            cachedConfig.copy(
                recoveryCodeSalt = codeSalt,
                recoveryCodeHash = codeHash
            )
        )
        return recoveryCode
    }

    private fun recordAttemptResult(success: Boolean) {
        if (success) {
            if (cachedConfig.failedAttempts != 0 || cachedConfig.lockoutUntilMs != 0L) {
                saveConfig(cachedConfig.copy(failedAttempts = 0, lockoutUntilMs = 0L))
            }
        } else {
            val nextAttempts = cachedConfig.failedAttempts + 1
            val lockUntil = if (nextAttempts >= 5) {
                System.currentTimeMillis() + 30_000L
            } else {
                0L
            }
            saveConfig(
                cachedConfig.copy(
                    failedAttempts = if (nextAttempts >= 5) 0 else nextAttempts,
                    lockoutUntilMs = lockUntil
                )
            )
        }
    }
}
