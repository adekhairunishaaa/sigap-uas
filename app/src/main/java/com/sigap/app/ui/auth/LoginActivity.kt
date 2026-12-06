package com.sigap.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.sigap.app.MainActivity
import com.sigap.app.R
import com.sigap.app.databinding.ActivityLoginBinding
import com.sigap.app.util.UiState
import com.sigap.app.util.Validators

class LoginActivity : AppCompatActivity() {

    private lateinit var b: ActivityLoginBinding
    private val vm: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Sesi tersimpan: pengguna yang sudah login langsung masuk tanpa login ulang.
        if (FirebaseAuth.getInstance().currentUser != null) {
            goToMain(); return
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)
        ViewCompat.setOnApplyWindowInsetsListener(b.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, 0, bars.right, bars.bottom)
            b.header.setPadding(0, bars.top + (32 * resources.displayMetrics.density).toInt(), 0, b.header.paddingBottom)
            WindowInsetsCompat.CONSUMED
        }

        renderMode()
        b.btnSubmit.setOnClickListener { submit() }
        b.btnToggle.setOnClickListener {
            vm.isRegister = !vm.isRegister
            clearErrors()
            renderMode()
        }
        b.btnForgot.setOnClickListener { forgot() }

        vm.state.observe(this) { state ->
            val loading = state is UiState.Loading
            b.progress.isVisible = loading
            b.btnSubmit.isEnabled = !loading
            b.btnToggle.isEnabled = !loading
            b.tvError.isVisible = state is UiState.Error
            if (state is UiState.Error) b.tvError.setText(state.messageRes)
            if (state is UiState.Success) goToMain()
        }
        vm.info.observe(this) { e ->
            e.getIfNotHandled()?.let { Toast.makeText(this, it, Toast.LENGTH_LONG).show() }
        }
    }

    private fun renderMode() {
        val reg = vm.isRegister
        b.tilName.isVisible = reg
        b.tilConfirm.isVisible = reg
        b.btnForgot.isVisible = !reg
        b.tvTitle.setText(if (reg) R.string.register_title else R.string.login_title)
        b.btnSubmit.setText(if (reg) R.string.action_register else R.string.action_login)
        b.btnToggle.setText(if (reg) R.string.switch_to_login else R.string.switch_to_register)
    }

    private fun clearErrors() {
        listOf(b.tilName, b.tilEmail, b.tilPassword, b.tilConfirm).forEach { it.error = null }
        b.tvError.isVisible = false
    }

    private fun TextInputLayout.fail(msg: Int): Boolean { error = getString(msg); return false }

    private fun submit() {
        clearErrors()
        val name = b.etName.text.toString().trim()
        val email = b.etEmail.text.toString().trim()
        val pass = b.etPassword.text.toString()
        val confirm = b.etConfirm.text.toString()

        var ok = true
        if (vm.isRegister && name.length < 2) ok = b.tilName.fail(R.string.val_name)
        if (email.isEmpty()) ok = b.tilEmail.fail(R.string.val_required)
        else if (!Validators.isEmail(email)) ok = b.tilEmail.fail(R.string.val_email)
        if (pass.isEmpty()) ok = b.tilPassword.fail(R.string.val_required)
        else if (pass.length < 6) ok = b.tilPassword.fail(R.string.val_password_len)
        if (vm.isRegister && confirm != pass) ok = b.tilConfirm.fail(R.string.val_password_match)
        if (!ok) return

        if (vm.isRegister) vm.register(name, email, pass) else vm.login(email, pass)
    }

    private fun forgot() {
        clearErrors()
        val email = b.etEmail.text.toString().trim()
        when {
            email.isEmpty() -> b.tilEmail.fail(R.string.val_required)
            !Validators.isEmail(email) -> b.tilEmail.fail(R.string.val_email)
            else -> vm.resetPassword(email)
        }
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
