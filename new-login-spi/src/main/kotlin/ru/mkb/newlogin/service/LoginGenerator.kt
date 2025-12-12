package ru.mkb.newlogin.service

import kotlin.random.Random

class LoginGenerator(
    private val random: Random = Random.Default
) {
    
    fun generateOne(lastname: String, isAvailable: (String) -> Boolean): String =
        generateUnique(lastname, count = 1, isAvailable).firstOrNull().orEmpty()

    fun generateUnique(
        lastname: String,
        count: Int = MAX_LOGINS,
        isAvailable: (String) -> Boolean
    ): Set<String> {
        val normalizedLastname = lastname
            .replace(Regex("[^a-zA-Z]"), "")
            .lowercase()

        val uniqueLogins = mutableSetOf<String>()
        var attempts = 0

        while (uniqueLogins.size < count && attempts < MAX_ATTEMPTS) {
            val newLogin = generateLoginWithRandomDigits(normalizedLastname)
            if (isAvailable(newLogin)) {
                uniqueLogins.add(newLogin)
            }
            attempts++
        }

        return uniqueLogins
    }

    private fun generateLoginWithRandomDigits(lastname: String): String = buildString {
        append(lastname)

        repeat(MIN_RANDOM_DIGITS) {
            append(random.nextInt(10))
        }

        while (length < MIN_LOGIN_LENGTH) {
            append(random.nextInt(10))
        }
    }

    companion object {
        const val MAX_LOGINS = 3
        private const val MIN_LOGIN_LENGTH = 6
        private const val MIN_RANDOM_DIGITS = 3
        private const val MAX_ATTEMPTS = 1000
    }
}
