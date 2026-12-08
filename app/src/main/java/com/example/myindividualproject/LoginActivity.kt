package com.example.myindividualproject

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.EditText
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.myindividualproject.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private lateinit var mode: AuthAction
    private val requests by lazy { ViewModelProvider(this)[AuthRequestModel::class.java] }
    private val auth by lazy { deviceAuth(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        showScreen(binding.root)
        val initialMode = if (intent.getBooleanExtra(REGISTER, false)) AuthAction.REGISTER else AuthAction.SIGN_IN
        mode = savedInstanceState?.getString(MODE)?.let(AuthAction::valueOf) ?: initialMode
        binding.login.setOnClickListener { submit() }
        binding.forgot.setOnClickListener { changeMode(AuthAction.RESET) }
        binding.register.setOnClickListener { changeMode(AuthAction.REGISTER) }
        binding.guest.setOnClickListener { openCatalog() }
        binding.back.setOnClickListener { returnFromForm() }
        for ((field, errorView) in listOf(binding.email to binding.emailError,
            binding.password to binding.passwordError, binding.confirmPassword to binding.confirmError)) {
            field.doAfterTextChanged {
                errorView.isVisible = false
                showMessage(null)
            }
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = returnFromForm()
        })
        render()
        savedInstanceState?.takeIf { it.containsKey(MESSAGE) }?.let { showMessage(it.getInt(MESSAGE)) }
        requests.result.observe(this) { outcome ->
            if (outcome == null) return@observe
            requests.result.value = null
            render()
            if (outcome.error != null) {
                when (outcome.error) {
                    R.string.email_error, R.string.email_in_use -> fieldError(binding.email, outcome.error)
                    R.string.password_policy_error -> fieldError(binding.password, outcome.error)
                    else -> showMessage(outcome.error)
                }
            } else if (mode == AuthAction.RESET) {
                showMessage(R.string.reset_sent)
            } else if (auth.account != null) {
                if (intent.getBooleanExtra(FROM_CATALOG, false) || fromProfile) finish() else openCatalog()
            } else {
                showMessage(R.string.auth_service_error)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(MODE, mode.name)
        message?.let { outState.putInt(MESSAGE, it) }
        super.onSaveInstanceState(outState)
    }

    private fun submit() {
        if (requests.busy) return
        val email = binding.email.text.toString().trim()
        val password = binding.password.text.toString()
        val confirmation = binding.confirmPassword.text.toString()
        when {
            email.isEmpty() -> fieldError(binding.email, R.string.email_required)
            mode != AuthAction.SIGN_IN && !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                fieldError(binding.email, R.string.email_error)
            mode != AuthAction.RESET && password.isEmpty() -> fieldError(binding.password, R.string.password_error)
            mode == AuthAction.REGISTER && password.length < 8 ->
                fieldError(binding.password, R.string.password_too_short)
            mode == AuthAction.REGISTER && password.length > 4096 ->
                fieldError(binding.password, R.string.password_too_long)
            mode == AuthAction.REGISTER && password.none { it in FIREBASE_PASSWORD_SYMBOLS } ->
                fieldError(binding.password, R.string.password_missing_symbol)
            mode == AuthAction.REGISTER && confirmation.isEmpty() ->
                fieldError(binding.confirmPassword, R.string.confirm_required)
            mode == AuthAction.REGISTER && password != confirmation ->
                fieldError(binding.confirmPassword, R.string.password_mismatch)
            else -> {
                showMessage(null)
                requests.submit(auth, mode, email, password)
                render()
            }
        }
    }

    private fun fieldError(field: EditText, error: Int) {
        val errorView: TextView = when (field) {
            binding.email -> binding.emailError
            binding.password -> binding.passwordError
            else -> binding.confirmError
        }
        errorView.setText(error)
        errorView.isVisible = true
        field.requestFocus()
    }

    private var message: Int? = null

    private fun showMessage(message: Int?) {
        this.message = message
        binding.error.isVisible = message != null
        if (message != null) {
            binding.error.setTextColor(getColor(if (message == R.string.reset_sent) R.color.white else R.color.error))
            binding.error.setText(message)
        }
    }

    private fun render() {
        val signingIn = mode == AuthAction.SIGN_IN
        binding.heading.setText(when (mode) {
            AuthAction.SIGN_IN -> R.string.sign_in
            AuthAction.REGISTER -> R.string.registration
            AuthAction.RESET -> R.string.reset_title
        })
        binding.hint.isVisible = mode != AuthAction.RESET
        binding.hint.setText(if (signingIn) R.string.sign_in_hint else R.string.password_requirements)
        binding.password.isVisible = mode != AuthAction.RESET
        binding.confirmPassword.isVisible = mode == AuthAction.REGISTER
        binding.login.setText(when {
            requests.busy -> R.string.auth_wait
            signingIn -> R.string.login
            mode == AuthAction.REGISTER -> R.string.register
            else -> R.string.reset_submit
        })
        binding.forgot.isVisible = signingIn
        binding.register.isVisible = signingIn
        binding.guest.isVisible = signingIn
        binding.back.isVisible = !signingIn || fromProfile
        for (view in listOf(binding.email, binding.password, binding.confirmPassword, binding.login,
            binding.forgot, binding.register, binding.guest, binding.back)) {
            view.isEnabled = !requests.busy
        }
    }

    private fun changeMode(action: AuthAction) {
        mode = action
        binding.emailError.isVisible = false
        binding.password.text.clear()
        binding.confirmPassword.text.clear()
        showMessage(null)
        render()
    }

    private fun returnFromForm() {
        if (requests.busy) return
        when {
            fromProfile && mode != AuthAction.RESET -> finish()
            mode != AuthAction.SIGN_IN -> changeMode(AuthAction.SIGN_IN)
            intent.getBooleanExtra(FROM_CATALOG, false) -> openCatalog()
            else -> finish()
        }
    }

    private val fromProfile get() = intent.getBooleanExtra(FROM_PROFILE, false)

    private fun openCatalog() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }

    companion object {
        private const val MODE = "mode"
        private const val MESSAGE = "message"
        private const val FROM_CATALOG = "from_catalog"
        private const val FROM_PROFILE = "from_profile"
        private const val REGISTER = "register"
        private const val FIREBASE_PASSWORD_SYMBOLS = "^\$*.[]{}()?\"!@#%&/\\,><':;|_~"

        internal fun fromCatalog(context: Context): Intent =
            Intent(context, LoginActivity::class.java).putExtra(FROM_CATALOG, true)

        internal fun fromProfile(context: Context, register: Boolean = false): Intent =
            Intent(context, LoginActivity::class.java).putExtra(FROM_PROFILE, true).putExtra(REGISTER, register)
    }
}

internal class AuthRequestModel : ViewModel() {
    data class Outcome(val error: Int?)

    val result = MutableLiveData<Outcome?>()
    var busy = false
        private set

    fun submit(auth: AuthService, action: AuthAction, email: String, password: String) {
        busy = true
        auth.request(action, email, password) { error ->
            busy = false
            result.value = Outcome(error)
        }
    }
}
