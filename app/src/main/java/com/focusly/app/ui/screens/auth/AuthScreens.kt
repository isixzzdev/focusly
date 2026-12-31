package com.focusly.app.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.focusly.app.R
import com.focusly.app.data.repository.AuthOutcome
import com.focusly.app.data.repository.AuthRepository
import com.focusly.app.ui.components.AuroraBackground
import com.focusly.app.ui.components.FocuslyPrimaryButton
import com.focusly.app.ui.components.FocuslyTextField
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.components.GlassPill
import com.focusly.app.ui.screens.onboarding.OnboardingPreferences
import com.focusly.app.ui.theme.MintAccentDeep
import com.focusly.app.ui.theme.PrimaryPurple
import kotlinx.coroutines.launch

private enum class AuthMode { LOGIN, REGISTER, FORGOT }

@Composable
fun AuthScreen(
    authRepository: AuthRepository,
    pendingPrefs: OnboardingPreferences?,
    onAuthenticated: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }

    var fullName by remember { mutableStateOf(pendingPrefs?.studentName.orEmpty()) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var academicLevel by remember { mutableStateOf(pendingPrefs?.academicLevel ?: "University") }
    var subjectsCsv by remember { mutableStateOf(pendingPrefs?.subjectsCsv ?: "Mathematics, Science") }
    var rememberMe by remember { mutableStateOf(true) }
    var passwordVisible by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    AuroraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Image(
                painter = painterResource(id = R.drawable.ic_focusly_logo),
                contentDescription = "FOCUSLY",
                modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when (mode) {
                    AuthMode.LOGIN -> "Welcome Back"
                    AuthMode.REGISTER -> "Create Your Space"
                    AuthMode.FORGOT -> "Recover Local Account"
                },
                style = MaterialTheme.typography.displayMedium
            )
            Text(
                text = "Focus Today. A Brighter You.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            GlassPill(tint = MintAccentDeep) {
                Text(
                    text = "Local Secure Storage · Online sync optional",
                    style = MaterialTheme.typography.labelSmall,
                    color = MintAccentDeep
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            GlassCard {
                if (mode == AuthMode.REGISTER) {
                    FocuslyTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = "Full Name"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                FocuslyTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Email Address"
                )
                Spacer(modifier = Modifier.height(10.dp))

                FocuslyTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = if (mode == AuthMode.FORGOT) "New Password" else "Password",
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "Toggle password visibility"
                            )
                        }
                    }
                )

                if (mode == AuthMode.REGISTER) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FocuslyTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = "Confirm Password",
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FocuslyTextField(
                        value = academicLevel,
                        onValueChange = { academicLevel = it },
                        label = "Student Level"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FocuslyTextField(
                        value = subjectsCsv,
                        onValueChange = { subjectsCsv = it },
                        label = "Preferred Subjects (comma separated)"
                    )
                }

                if (mode == AuthMode.LOGIN) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = rememberMe,
                                onCheckedChange = { rememberMe = it },
                                colors = CheckboxDefaults.colors(checkedColor = PrimaryPurple)
                            )
                            Text("Remember me", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = {
                            mode = AuthMode.FORGOT
                            errorMessage = null
                            infoMessage = null
                        }) {
                            Text("Forgot password?", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                AnimatedVisibility(visible = !infoMessage.isNullOrBlank()) {
                    Text(
                        text = infoMessage.orEmpty(),
                        color = MintAccentDeep,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                FocuslyPrimaryButton(
                    text = when {
                        loading -> "Please wait..."
                        mode == AuthMode.LOGIN -> "Sign In"
                        mode == AuthMode.REGISTER -> "Create Account"
                        else -> "Update Local Password"
                    },
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        errorMessage = null
                        infoMessage = null
                        loading = true
                        scope.launch {
                            val outcome = when (mode) {
                                AuthMode.LOGIN -> authRepository.login(email, password, rememberMe)
                                AuthMode.REGISTER -> authRepository.register(
                                    fullName, email, password, confirmPassword, academicLevel, subjectsCsv
                                )
                                AuthMode.FORGOT -> authRepository.resetLocalPassword(email, password)
                            }
                            loading = false
                            when (outcome) {
                                is AuthOutcome.Success -> {
                                    if (mode == AuthMode.FORGOT) {
                                        infoMessage = "Password updated locally. You can sign in now."
                                        mode = AuthMode.LOGIN
                                    } else {
                                        onAuthenticated()
                                    }
                                }
                                is AuthOutcome.Error -> errorMessage = outcome.message
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (mode == AuthMode.LOGIN) "New to FOCUSLY? " else "Already have an account? ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (mode == AuthMode.LOGIN) "Register" else "Sign In",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple,
                        modifier = Modifier.clickable {
                            mode = if (mode == AuthMode.LOGIN) AuthMode.REGISTER else AuthMode.LOGIN
                            errorMessage = null
                            infoMessage = null
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = {
                    scope.launch {
                        authRepository.enterLocalGuestMode(
                            displayName = pendingPrefs?.studentName?.ifBlank { "Student" } ?: "Student",
                            academicLevel = pendingPrefs?.academicLevel ?: "University",
                            subjectsCsv = pendingPrefs?.subjectsCsv ?: "Mathematics, Science, English",
                            studyGoals = pendingPrefs?.studyGoals ?: "Build daily focus habits",
                            preferredLanguage = pendingPrefs?.preferredLanguage ?: "English",
                            dailyTargetMinutes = pendingPrefs?.dailyTargetMinutes ?: 120
                        )
                        onAuthenticated()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    "Continue in Local Guest Mode (Offline)",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Online Google Sign-In is disabled until OAuth client IDs are configured in your cloud project.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
