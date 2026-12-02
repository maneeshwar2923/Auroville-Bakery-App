package com.example.aurovillebakeryfinal

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        lifecycleScope.launch {
            // Show splash for at least 2 seconds
            delay(2000)

            // Try to restore existing session
            val destination = try {
                val restored = SessionHelper.restoreSession(this@SplashActivity)
                if (restored) MainActivity::class.java else LoginActivity::class.java
            } catch (e: Exception) {
                // No valid session or expired token
                LoginActivity::class.java
            }

            startActivity(Intent(this@SplashActivity, destination))
            finish()
        }
    }
}
