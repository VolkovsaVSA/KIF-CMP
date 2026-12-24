package io.github.kifcmp.sample.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.kifcmp.sample.contract.LoginContract
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/** Entry point used by the app navigation: takes dependencies from Koin. */
@Composable
fun LoginRoute() {
    val dependencies = remember { KoinPlatform.getKoin().get<LoginDependencies>() }
    LoginScreen(dependencies)
}

@Composable
fun LoginScreen(dependencies: LoginDependencies) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(false) }
    var inProgress by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<LoginOutcome?>(null) }
    val scope = rememberCoroutineScope()

    MaterialTheme {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth().testTag(LoginContract.email.value),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth().testTag(LoginContract.password.value),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Remember me", modifier = Modifier.padding(end = 8.dp))
                Switch(
                    checked = rememberMe,
                    onCheckedChange = { rememberMe = it },
                    modifier = Modifier.testTag(LoginContract.rememberMe.value),
                )
            }
            Button(
                onClick = {
                    inProgress = true
                    scope.launch {
                        outcome = dependencies.signIn(email, password, rememberMe)
                        inProgress = false
                    }
                },
                enabled = email.isNotBlank() && password.isNotBlank() && !inProgress,
                modifier = Modifier.fillMaxWidth().testTag(LoginContract.submit.value),
            ) {
                Text("Sign in")
            }
            when (val current = outcome) {
                is LoginOutcome.SignedIn -> {
                    Text(current.greeting, modifier = Modifier.testTag(LoginContract.greeting.value))
                    Text(current.signedInAt, modifier = Modifier.testTag(LoginContract.signedInAt.value))
                }
                is LoginOutcome.Error -> Text(
                    current.message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag(LoginContract.error.value),
                )
                null -> Unit
            }
        }
    }
}
