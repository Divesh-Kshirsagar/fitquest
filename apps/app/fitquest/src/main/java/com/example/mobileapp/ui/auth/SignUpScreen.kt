package com.example.mobileapp.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.example.mobileapp.core.auth.AuthSession
import com.example.mobileapp.core.auth.SupabaseAuthClient
import com.example.mobileapp.core.data.local.UserProfileRepository
import com.example.mobileapp.ui.main.MainHubScreen
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * M11 — create an account.
 *
 * Registration goes to **Supabase Auth** (`POST /auth/v1/signup`) and nowhere
 * else. The password is the credential for the identity provider; the FitQuest
 * backend never sees it, cannot verify it and has no endpoint that would accept
 * it. That is a property of the wiring, not a convention: this screen is handed
 * an [AuthSession] — the only thing that can mint a session — and the backend
 * client is not reachable from it.
 *
 * ### The two ways signup can succeed
 *
 * Supabase decides, from the project's email-confirmation setting, whether a
 * signup produces a session or a pending account. Both are handled and neither
 * is guessed at:
 *
 *  * **Session returned** (confirmation off) — the tokens are adopted by
 *    [AuthSession] through the same path sign-in uses, and the user continues
 *    into the app by the identical rule: onboarding for a first-timer, the hub
 *    for anyone who has already completed it. A first signup always lands on
 *    onboarding, because a brand-new account has no completed profile.
 *  * **No session** (confirmation on) — the account exists but is unusable
 *    until the address is verified. The form is replaced by the confirmation
 *    notice and the way back to sign-in.
 *
 * ### Why the confirmation notice does not auto-navigate
 *
 * It would be easy to `pop()` the moment the response lands, but that destroys
 * the one piece of information the user now needs ("go and check your email")
 * at the exact moment it becomes relevant, and leaves a sign-in screen that
 * looks like nothing happened. The notice stays on screen until the user
 * dismisses it, and that dismissal is the route back to login.
 */
class SignUpScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val authSession = koinInject<AuthSession>()
        val userProfileRepository = koinInject<UserProfileRepository>()
        val coroutineScope = rememberCoroutineScope()
        val keyboard = LocalSoftwareKeyboardController.current

        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var confirmPassword by remember { mutableStateOf("") }
        var fieldError by remember { mutableStateOf<SignUpFieldError?>(null) }
        var formError by remember { mutableStateOf<String?>(null) }
        var submitting by remember { mutableStateOf(false) }

        // Non-null once Supabase has created an account that must be verified by
        // email. Holds the address the mail was sent to, so the notice can name
        // it — "check your email" is much weaker than "we sent it to this one".
        var confirmationSentTo by remember { mutableStateOf<String?>(null) }

        fun submit() {
            if (submitting) return

            val problem = SignUpValidation.validate(email, password, confirmPassword)
            if (problem != null) {
                fieldError = problem
                formError = null
                return
            }

            keyboard?.hide()
            fieldError = null
            formError = null
            submitting = true
            coroutineScope.launch {
                val outcome = authSession.signUp(email.trim(), password)
                submitting = false
                when (outcome) {
                    is SupabaseAuthClient.SignUpOutcome.SessionCreated -> {
                        // Same routing rule as sign-in and cold start: a new
                        // account has no completed profile, so this is normally
                        // onboarding — but the rule is shared rather than
                        // assumed, so it stays correct if that ever changes.
                        val profile = userProfileRepository.getProfile()
                        val destination =
                            if (profile.isOnboardingCompleted) MainHubScreen()
                            else OnboardingScreen()
                        navigator.replaceAll(destination)
                    }

                    SupabaseAuthClient.SignUpOutcome.ConfirmationRequired -> {
                        confirmationSentTo = email.trim()
                    }

                    else -> formError = signUpErrorMessage(outcome)
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val pendingAddress = confirmationSentTo
            if (pendingAddress != null) {
                ConfirmationNotice(
                    address = pendingAddress,
                    onBackToSignIn = { navigator.pop() },
                )
                return@Surface
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Create your account",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Start claiming territory on your next run.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(32.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; fieldError = null; formError = null },
                    label = { Text("Email") },
                    singleLine = true,
                    enabled = !submitting,
                    isError = fieldError is SignUpFieldError.EmailRequired ||
                        fieldError is SignUpFieldError.EmailInvalid,
                    leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; fieldError = null; formError = null },
                    label = { Text("Password") },
                    singleLine = true,
                    enabled = !submitting,
                    isError = fieldError is SignUpFieldError.PasswordRequired ||
                        fieldError is SignUpFieldError.PasswordTooShort,
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; fieldError = null; formError = null },
                    label = { Text("Confirm password") },
                    singleLine = true,
                    enabled = !submitting,
                    isError = fieldError is SignUpFieldError.ConfirmRequired ||
                        fieldError is SignUpFieldError.PasswordMismatch,
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // The server's message wins when both exist: a form-level
                // rejection from Supabase ("that email is taken") is newer
                // information than a field error the user has already been
                // shown and has since edited away.
                val message = formError ?: fieldError?.message
                if (message != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Button(
                    onClick = { submit() },
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (submitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.size(12.dp))
                    }
                    Text(if (submitting) "Creating account…" else "Create account")
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = { navigator.pop() },
                    enabled = !submitting,
                ) {
                    Text("Already have an account? Sign in")
                }
            }
        }
    }
}

/**
 * Shown when Supabase created the account but requires the address to be
 * verified before it can be used.
 *
 * There is deliberately no "resend" action here: Supabase rate-limits the
 * confirmation mail, and a button that mostly fails with a 429 teaches the user
 * that the app is broken. The address is repeated so they can go straight to
 * the right inbox.
 */
@Composable
private fun ConfirmationNotice(address: String, onBackToSignIn: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Email,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Check your email to verify your account",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "We sent a confirmation link to $address. Open it, then sign in.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onBackToSignIn,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Back to sign in")
        }
    }
}

/**
 * The sentence to show for a signup that did not create a usable session.
 *
 * [SupabaseAuthClient.SignUpOutcome.ConfirmationRequired] and `SessionCreated`
 * never reach here — both are handled by the caller, because neither is a
 * failure. The `else` branch exists so that adding an outcome to the sealed
 * type without deciding what to say about it cannot silently render nothing.
 */
private fun signUpErrorMessage(outcome: SupabaseAuthClient.SignUpOutcome): String =
    when (outcome) {
        SupabaseAuthClient.SignUpOutcome.EmailAlreadyRegistered ->
            "An account already exists for that email. Try signing in instead."

        SupabaseAuthClient.SignUpOutcome.WeakPassword ->
            "That password is too weak. Try a longer one."

        SupabaseAuthClient.SignUpOutcome.InvalidEmail ->
            "That email address was rejected. Check it and try again."

        SupabaseAuthClient.SignUpOutcome.NotConfigured ->
            "This build has no Supabase project configured. " +
                "Set SUPABASE_URL and SUPABASE_ANON_KEY and rebuild."

        SupabaseAuthClient.SignUpOutcome.NetworkError ->
            "Can't reach FitQuest. Check your connection and try again."

        is SupabaseAuthClient.SignUpOutcome.ServerError ->
            if (outcome.status == 429) {
                "Too many attempts. Wait a moment and try again."
            } else {
                "FitQuest couldn't create your account (error ${outcome.status}). " +
                    "Try again in a moment."
            }

        SupabaseAuthClient.SignUpOutcome.MalformedResponse ->
            "Unexpected response from the sign-up service. Try again."

        // Unreachable for the two success shapes, which the caller handles
        // first. Worded as a retryable failure rather than an accusation, since
        // reaching it means we do not know what happened.
        is SupabaseAuthClient.SignUpOutcome.SessionCreated,
        SupabaseAuthClient.SignUpOutcome.ConfirmationRequired ->
            "Something went wrong creating your account. Try again."
    }
