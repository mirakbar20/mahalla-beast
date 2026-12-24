package uz.mahalla.beast.core.common

object Validators {
    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val usernameRegex = Regex("^[a-z0-9_]{3,20}$")

    fun isEmailValid(value: String): Boolean = emailRegex.matches(value.trim())

    fun normalizeUsername(value: String): String = value.trim().lowercase().replace(Regex("\\s+"), "_")

    fun isUsernameValid(value: String): Boolean = usernameRegex.matches(value)

    fun isPasswordValid(value: String): Boolean = value.length >= 8 && value.any { it.isDigit() } && value.any { it.isLetter() }

    fun isDisplayNameValid(value: String): Boolean = value.trim().length in 2..40
}
