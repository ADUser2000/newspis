package ru.mkb.changepassword.validator

private const val SPECIAL_CHARACTERS = "!\"#\$%&'()*+,-./:;<=>?@[\\]^_`{|}~"
private val ALLOWED_CHARACTERS = ('A'..'Z') + ('a'..'z') + ('0'..'9') + SPECIAL_CHARACTERS.toList()

sealed class ValidationResult {
    data object Success : ValidationResult()
    data class Failure(val errorMessage: String) : ValidationResult()

    val isSuccess: Boolean get() = this is Success
    val errorOrNull: String? get() = (this as? Failure)?.errorMessage
}

enum class PasswordRule(
    private val predicate: (String) -> Boolean,
    val errorMessage: String
) {
    NOT_EMPTY(
        predicate = { it.isNotEmpty() },
        errorMessage = "Password must not be empty"
    ),
    LENGTH(
        predicate = { it.length in 8..64 },
        errorMessage = "Password must be at least 8 characters and at most 64 characters"
    ),
    HAS_DIGIT(
        predicate = { it.any { c -> c.isDigit() } },
        errorMessage = "Password must contain at least one digit"
    ),
    HAS_LOWERCASE(
        predicate = { it.any { c -> c in 'a'..'z' } },
        errorMessage = "Password must contain at least one lowercase letter"
    ),
    HAS_UPPERCASE(
        predicate = { it.any { c -> c in 'A'..'Z' } },
        errorMessage = "Password must contain at least one uppercase letter"
    ),
    HAS_SPECIAL_CHAR(
        predicate = { password -> password.any { it in SPECIAL_CHARACTERS } },
        errorMessage = "Password must contain at least one special character"
    ),
    ALLOWED_CHARS_ONLY(
        predicate = { password -> password.all { it in ALLOWED_CHARACTERS } },
        errorMessage = "Password must contain only latin characters, one digit, one lowercase letter, one uppercase letter, one special character"
    );

    fun validate(password: String): ValidationResult =
        if (predicate(password)) ValidationResult.Success
        else ValidationResult.Failure(errorMessage)
}

class PasswordValidator {

    fun validatePassword(password: String?): String? {
        if (password == null) {
            return PasswordRule.NOT_EMPTY.errorMessage
        }

        return PasswordRule.entries
            .asSequence()
            .map { it.validate(password) }
            .filterIsInstance<ValidationResult.Failure>()
            .firstOrNull()
            ?.errorMessage
    }

    fun validate(password: String?): ValidationResult {
        val error = validatePassword(password)
        return if (error == null) ValidationResult.Success
        else ValidationResult.Failure(error)
    }
}