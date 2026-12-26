package io.github.kifcmp.sample.views

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import io.github.kifcmp.sample.contract.LoginContract
import io.github.kifcmp.sample.login.LoginOutcome
import io.github.kifcmp.sample.login.signIn
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Login screen built with Android Views. Identifiers are view tags from [LoginContract]. */
class LoginActivity : Activity() {
    private val scope = MainScope()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dependencies = SampleServices.login

        val email = EditText(this).apply {
            tag = LoginContract.email.value
            hint = "Email"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        }
        val password = EditText(this).apply {
            tag = LoginContract.password.value
            hint = "Password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val rememberMe = Switch(this).apply {
            tag = LoginContract.rememberMe.value
            text = "Remember me"
        }
        val submit = Button(this).apply {
            tag = LoginContract.submit.value
            text = "Sign in"
            isEnabled = false
        }
        val greeting = TextView(this).apply {
            tag = LoginContract.greeting.value
            visibility = View.GONE
        }
        val signedInAt = TextView(this).apply {
            tag = LoginContract.signedInAt.value
            visibility = View.GONE
        }
        val error = TextView(this).apply {
            tag = LoginContract.error.value
            setTextColor(Color.RED)
            visibility = View.GONE
        }

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                submit.isEnabled = email.text.isNotBlank() && password.text.isNotBlank()
            }
        }
        email.addTextChangedListener(watcher)
        password.addTextChangedListener(watcher)

        submit.setOnClickListener {
            submit.isEnabled = false
            scope.launch {
                when (val outcome = dependencies.signIn(email.text.toString(), password.text.toString(), rememberMe.isChecked)) {
                    is LoginOutcome.SignedIn -> {
                        greeting.text = outcome.greeting
                        signedInAt.text = outcome.signedInAt
                        greeting.visibility = View.VISIBLE
                        signedInAt.visibility = View.VISIBLE
                        error.visibility = View.GONE
                    }
                    is LoginOutcome.Error -> {
                        error.text = outcome.message
                        error.visibility = View.VISIBLE
                        greeting.visibility = View.GONE
                        signedInAt.visibility = View.GONE
                    }
                }
                submit.isEnabled = true
            }
        }

        setContentView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(48, 48, 48, 48)
                listOf(email, password, rememberMe, submit, greeting, signedInAt, error).forEach(::addView)
            }.let { form ->
                // Android 15+ draws edge to edge: keep the form out of the system bars.
                FrameLayout(this).apply {
                    fitsSystemWindows = true
                    addView(form)
                }
            },
        )
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
