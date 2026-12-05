package com.example.hairstylesuggestion

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
    private val regPrefs: SharedPreferences = context.getSharedPreferences("user_reg_data", Context.MODE_PRIVATE)

    companion object {
        const val IS_LOGGED_IN = "is_logged_in"
        const val USER_NAME = "user_name"
        const val USER_CONTACT = "user_contact"
        const val USER_AGE_RANGE = "user_age_range"
        const val REG_PASSWORD_PREFIX = "reg_pass_"
        const val REG_NAME_PREFIX = "reg_name_"
        const val REG_AGE_PREFIX = "reg_age_"
        const val DARK_MODE = "dark_mode"
    }

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(DARK_MODE, enabled).apply()
    }

    fun isDarkMode(): Boolean {
        return prefs.getBoolean(DARK_MODE, false)
    }

    fun registerUser(name: String, contact: String, password: String, ageRange: String) {
        val editor = regPrefs.edit()
        editor.putString(contact, contact) // Key is contact, value is contact (to check existence)
        editor.putString(REG_PASSWORD_PREFIX + contact, password)
        editor.putString(REG_NAME_PREFIX + contact, name)
        editor.putString(REG_AGE_PREFIX + contact, ageRange)
        editor.apply()
    }

    fun verifyLogin(contact: String, password: String): User? {
        val storedPassword = regPrefs.getString(REG_PASSWORD_PREFIX + contact, null)
        if (storedPassword == password) {
            val name = regPrefs.getString(REG_NAME_PREFIX + contact, "") ?: ""
            val age = regPrefs.getString(REG_AGE_PREFIX + contact, "") ?: ""
            return User(name, contact, age)
        }
        return null
    }

    fun saveUserSession(user: User) {
        val editor = prefs.edit()
        editor.putBoolean(IS_LOGGED_IN, true)
        editor.putString(USER_NAME, user.name)
        editor.putString(USER_CONTACT, user.contact)
        editor.putString(USER_AGE_RANGE, user.ageRange)
        editor.apply()
    }

    fun getUserDetails(): User? {
        val name = prefs.getString(USER_NAME, null) ?: return null
        val contact = prefs.getString(USER_CONTACT, "") ?: ""
        val ageRange = prefs.getString(USER_AGE_RANGE, "") ?: ""
        return User(name, contact, ageRange)
    }

    fun isLoggedIn(): Boolean {
        return prefs.getBoolean(IS_LOGGED_IN, false)
    }

    fun logout() {
        val editor = prefs.edit()
        editor.remove(IS_LOGGED_IN)
        editor.remove(USER_NAME)
        editor.remove(USER_CONTACT)
        editor.remove(USER_AGE_RANGE)
        editor.apply()
    }
}
