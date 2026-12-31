package com.focusly.app.data.repository

import com.focusly.app.core.security.SecurityUtils
import com.focusly.app.data.local.PreferencesManager
import com.focusly.app.data.local.UserDao
import com.focusly.app.data.local.UserEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

sealed interface AuthOutcome {
    data class Success(val user: UserEntity) : AuthOutcome
    data class Error(val message: String) : AuthOutcome
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AuthRepository(
    private val userDao: UserDao,
    private val prefs: PreferencesManager
) {
    val activeUser: Flow<UserEntity?> = prefs.settingsFlow.flatMapLatest { settings ->
        if (settings.activeUserId > 0L) userDao.observeById(settings.activeUserId)
        else flowOf(null)
    }

    suspend fun register(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
        academicLevel: String,
        subjectsCsv: String
    ): AuthOutcome {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) return AuthOutcome.Error("Please enter your full name.")
        if (!SecurityUtils.isValidEmail(cleanEmail)) return AuthOutcome.Error("Please enter a valid email address.")
        SecurityUtils.validatePassword(password)?.let { return AuthOutcome.Error(it) }
        if (password != confirmPassword) return AuthOutcome.Error("Passwords do not match.")

        if (userDao.getByEmail(cleanEmail) != null) {
            return AuthOutcome.Error("An account with this email already exists on this device.")
        }

        val salt = SecurityUtils.generateSaltBase64()
        val hash = SecurityUtils.hashPassword(password, salt)
        val user = UserEntity(
            fullName = cleanName,
            email = cleanEmail,
            passwordHash = hash,
            passwordSalt = salt,
            academicLevel = academicLevel.ifBlank { "High School" },
            subjectsCsv = subjectsCsv
        )
        val id = userDao.insert(user)
        prefs.setActiveSession(id, rememberMe = true)
        prefs.setOnboardingCompleted(true)
        return AuthOutcome.Success(user.copy(id = id))
    }

    suspend fun login(email: String, password: String, rememberMe: Boolean): AuthOutcome {
        val cleanEmail = email.trim().lowercase()
        if (!SecurityUtils.isValidEmail(cleanEmail)) return AuthOutcome.Error("Please enter a valid email address.")
        if (password.isEmpty()) return AuthOutcome.Error("Please enter your password.")

        val existing = userDao.getByEmail(cleanEmail)
            ?: return AuthOutcome.Error("No local account found for $cleanEmail. Register or continue in Local Guest Mode.")

        if (existing.isGuest) {
            return AuthOutcome.Error("This is a local guest profile. Please create an account with a password.")
        }

        val valid = SecurityUtils.verifyPassword(password, existing.passwordSalt, existing.passwordHash)
        if (!valid) return AuthOutcome.Error("Incorrect password. Please try again.")

        prefs.setActiveSession(existing.id, rememberMe)
        return AuthOutcome.Success(existing)
    }

    /**
     * Clearly labelled Local Guest Mode for offline use without claiming remote authentication.
     */
    suspend fun enterLocalGuestMode(
        displayName: String = "Student",
        academicLevel: String = "University",
        subjectsCsv: String = "Mathematics, Science, English",
        studyGoals: String = "Build daily focus habits",
        preferredLanguage: String = "English",
        dailyTargetMinutes: Int = 120
    ): AuthOutcome {
        val guestEmail = "guest@local.focusly"
        val existing = userDao.getByEmail(guestEmail)
        val user = if (existing != null) {
            val updated = existing.copy(
                fullName = displayName.ifBlank { existing.fullName },
                academicLevel = academicLevel.ifBlank { existing.academicLevel },
                subjectsCsv = subjectsCsv.ifBlank { existing.subjectsCsv },
                studyGoals = studyGoals.ifBlank { existing.studyGoals },
                preferredLanguage = preferredLanguage.ifBlank { existing.preferredLanguage },
                dailyTargetMinutes = dailyTargetMinutes.coerceIn(15, 720)
            )
            userDao.update(updated)
            updated
        } else {
            val salt = SecurityUtils.generateSaltBase64()
            val entity = UserEntity(
                fullName = displayName.ifBlank { "Student" },
                email = guestEmail,
                passwordHash = "",
                passwordSalt = salt,
                academicLevel = academicLevel,
                subjectsCsv = subjectsCsv,
                studyGoals = studyGoals,
                preferredLanguage = preferredLanguage,
                dailyTargetMinutes = dailyTargetMinutes.coerceIn(15, 720),
                isGuest = true
            )
            val id = userDao.insert(entity)
            entity.copy(id = id)
        }
        prefs.setActiveSession(user.id, rememberMe = true)
        prefs.setOnboardingCompleted(true)
        return AuthOutcome.Success(user)
    }

    suspend fun resetLocalPassword(email: String, newPassword: String): AuthOutcome {
        val cleanEmail = email.trim().lowercase()
        if (!SecurityUtils.isValidEmail(cleanEmail)) return AuthOutcome.Error("Enter a valid email address.")
        SecurityUtils.validatePassword(newPassword)?.let { return AuthOutcome.Error(it) }
        val user = userDao.getByEmail(cleanEmail)
            ?: return AuthOutcome.Error("No local account matches $cleanEmail.")
        val newSalt = SecurityUtils.generateSaltBase64()
        val newHash = SecurityUtils.hashPassword(newPassword, newSalt)
        val updated = user.copy(passwordSalt = newSalt, passwordHash = newHash)
        userDao.update(updated)
        return AuthOutcome.Success(updated)
    }

    suspend fun updateProfile(user: UserEntity) {
        userDao.update(user)
    }

    suspend fun logout() {
        prefs.clearSession()
    }

    suspend fun deleteActiveAccount() {
        val uid = prefs.settingsFlow.first().activeUserId
        if (uid > 0L) {
            userDao.deleteById(uid)
        }
        prefs.clearSession()
    }

    suspend fun addXp(delta: Int) {
        val uid = prefs.settingsFlow.first().activeUserId
        if (uid > 0L && delta > 0) userDao.addXp(uid, delta)
    }

    suspend fun updatePlantTheme(theme: String) {
        val uid = prefs.settingsFlow.first().activeUserId
        if (uid > 0L) userDao.updatePlantTheme(uid, theme)
    }
}
