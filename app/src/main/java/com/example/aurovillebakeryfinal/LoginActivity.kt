package com.example.aurovillebakeryfinal

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class LoginActivity : AppCompatActivity() {

    @Serializable
    private data class ProfileInsert(
        val id: String,
        @SerialName("full_name") val fullName: String,
        val email: String,
        val phone: String,
        val crumbs: Int = 0
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvSignupLink = findViewById<TextView>(R.id.tvSignupLink)
        val tvLoginTitle = findViewById<TextView>(R.id.tvLoginTitle)

        val isLoggedOut = intent.getBooleanExtra("is_logged_out", false)
        tvLoginTitle.text = if (isLoggedOut) getString(R.string.login_title) else "Welcome"

        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                showSnack("Please fill in all fields", isError = true)
                return@setOnClickListener
            }

            btnLogin.isEnabled = false
            lifecycleScope.launch {
                try {
                    SupabaseManager.client.auth.signInWith(Email) {
                        this.email = email
                        this.password = password
                    }

                    // Check for pending profile from signup
                    createPendingProfileIfNeeded()

                    SessionHelper.saveSession(this@LoginActivity)

                    showSnack("Welcome, ${email.substringBefore("@")}!")
                    kotlinx.coroutines.delay(500)
                    startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                    finish()
                } catch (e: Exception) {
                    val errorMsg = e.message?.lowercase() ?: ""
                    when {
                        errorMsg.contains("email_not_confirmed") || errorMsg.contains("email not confirmed") -> {
                            showSnack("Please verify your email first. Check your inbox! ✉\uFE0F", isError = true, duration = Snackbar.LENGTH_LONG)
                        }
                        errorMsg.contains("invalid") && errorMsg.contains("credentials") -> {
                            showSnack("Invalid email or password", isError = true)
                        }
                        else -> {
                            showSnack("Login failed: ${e.message}", isError = true, duration = Snackbar.LENGTH_LONG)
                        }
                    }
                    btnLogin.isEnabled = true
                }
            }
        }

        tvSignupLink.setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }
    }

    private suspend fun createPendingProfileIfNeeded() {
        try {
            val prefs = getSharedPreferences("pending_profile", MODE_PRIVATE)
            val pendingName = prefs.getString("full_name", null)
            val pendingEmail = prefs.getString("email", null)
            val pendingPhone = prefs.getString("phone", null)

            if (pendingName != null && pendingEmail != null) {
                val userId = SupabaseManager.client.auth.currentUserOrNull()?.id ?: return
                android.util.Log.d("LoginActivity", "Creating pending profile for $userId")

                val profile = ProfileInsert(
                    id = userId,
                    fullName = pendingName,
                    email = pendingEmail,
                    phone = pendingPhone ?: ""
                )
                SupabaseManager.client.postgrest["profiles"].insert(profile)
                android.util.Log.d("LoginActivity", "Profile created for $userId")

                // Clear pending data
                prefs.edit().clear().apply()
            }
        } catch (e: Exception) {
            android.util.Log.e("LoginActivity", "Pending profile error (non-fatal): ${e.message}")
        }
    }

    private fun showSnack(msg: String, isError: Boolean = false, duration: Int = Snackbar.LENGTH_SHORT) {
        val rootView = findViewById<android.view.View>(android.R.id.content)
        Snackbar.make(rootView, msg, duration)
            .setBackgroundTint(if (isError) 0xFF3D2020.toInt() else 0xFF1A3320.toInt())
            .setTextColor(0xFFFFFFFF.toInt())
            .show()
    }
}
