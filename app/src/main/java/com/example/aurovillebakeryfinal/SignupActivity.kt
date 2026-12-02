package com.example.aurovillebakeryfinal

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.launch

class SignupActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup)

        val etFullName = findViewById<EditText>(R.id.etFullName)
        val etEmail = findViewById<EditText>(R.id.etSignupEmail)
        val etPhone = findViewById<EditText>(R.id.etPhone)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val spinnerGender = findViewById<Spinner>(R.id.spinnerGender)
        val btnSignup = findViewById<Button>(R.id.btnSignup)
        val tvLoginLink = findViewById<TextView>(R.id.tvLoginLink)

        val genderOptions = resources.getStringArray(R.array.gender_options)
        val spinnerAdapter = ArrayAdapter(this, R.layout.spinner_item, genderOptions)
        spinnerAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item)
        spinnerGender.adapter = spinnerAdapter

        btnSignup.setOnClickListener {
            handleSignup(etFullName, etEmail, etPhone, etPassword, btnSignup)
        }

        tvLoginLink.setOnClickListener { finish() }
    }

    private fun showSnack(msg: String, isError: Boolean = false, duration: Int = Snackbar.LENGTH_SHORT) {
        val rootView = findViewById<android.view.View>(android.R.id.content)
        Snackbar.make(rootView, msg, duration)
            .setBackgroundTint(if (isError) 0xFF3D2020.toInt() else 0xFF1A3320.toInt())
            .setTextColor(0xFFFFFFFF.toInt())
            .show()
    }

    private fun redirectToLogin(message: String) {
        val rootView = findViewById<android.view.View>(android.R.id.content)
        Snackbar.make(rootView, message, Snackbar.LENGTH_LONG)
            .setBackgroundTint(0xFF3D2020.toInt())
            .setTextColor(0xFFFFFFFF.toInt())
            .setAction("LOGIN") {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
            .setActionTextColor(0xFFFFCC80.toInt())
            .show()
    }

    private fun handleSignup(
        etName: EditText,
        etEmail: EditText,
        etPhone: EditText,
        etPassword: EditText,
        btnSignup: Button
    ) {
        val name = etName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val pwd = etPassword.text.toString().trim()

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || pwd.isEmpty()) {
            showSnack("Please fill in all fields", isError = true)
            return
        }

        if (phone.length < 10) {
            showSnack("Please enter a valid 10-digit phone number", isError = true)
            return
        }

        if (pwd.length < 6) {
            showSnack("Password must be at least 6 characters", isError = true)
            return
        }

        btnSignup.isEnabled = false
        lifecycleScope.launch {
            try {
                // Step 1: Create auth user (Supabase sends confirmation email)
                SupabaseManager.client.auth.signUpWith(Email) {
                    this.email = email
                    this.password = pwd
                }

                // Step 2: Cache profile data locally for after email confirmation
                val prefs = getSharedPreferences("pending_profile", MODE_PRIVATE)
                prefs.edit()
                    .putString("full_name", name)
                    .putString("email", email)
                    .putString("phone", phone)
                    .apply()

                android.util.Log.d("SignupActivity", "Profile cached for $email")

                // Step 3: Show success + redirect to login
                showSnack("Account created! Please check your email to verify, then log in. ✉\uFE0F", duration = Snackbar.LENGTH_LONG)
                kotlinx.coroutines.delay(2000)
                startActivity(Intent(this@SignupActivity, LoginActivity::class.java))
                finish()

            } catch (e: Exception) {
                android.util.Log.e("SignupActivity", "Signup error: ${e.message}")
                val errorMsg = e.message?.lowercase() ?: ""
                when {
                    errorMsg.contains("rate_limit") || errorMsg.contains("rate limit") -> {
                        showSnack("Too many attempts. Please wait a few minutes.", isError = true, duration = Snackbar.LENGTH_LONG)
                    }
                    errorMsg.contains("already registered") ||
                    errorMsg.contains("user already exists") -> {
                        redirectToLogin("Account already exists. Tap LOGIN to sign in.")
                    }
                    errorMsg.contains("invalid email") -> {
                        showSnack("Please enter a valid email address", isError = true)
                    }
                    else -> {
                        showSnack("Signup failed: ${e.message}", isError = true, duration = Snackbar.LENGTH_LONG)
                    }
                }
                btnSignup.isEnabled = true
            }
        }
    }
}
