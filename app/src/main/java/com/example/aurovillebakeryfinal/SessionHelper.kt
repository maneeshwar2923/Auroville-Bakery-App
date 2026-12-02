package com.example.aurovillebakeryfinal

import android.content.Context
import io.github.jan.supabase.auth.auth

object SessionHelper {

    fun saveSession(context: Context) {
        val session = SupabaseManager.client.auth.currentSessionOrNull()
        if (session != null) {
            val prefs = context.getSharedPreferences("bakery_auth", Context.MODE_PRIVATE)
            prefs.edit()
                .putString("access_token", session.accessToken)
                .putString("refresh_token", session.refreshToken)
                .apply()
        }
    }

    suspend fun restoreSession(context: Context): Boolean {
        // If already authenticated in memory, return true
        if (SupabaseManager.client.auth.currentSessionOrNull() != null) return true

        val prefs = context.getSharedPreferences("bakery_auth", Context.MODE_PRIVATE)
        val accessToken = prefs.getString("access_token", null)
        val refreshToken = prefs.getString("refresh_token", null)

        if (accessToken != null && refreshToken != null) {
            try {
                SupabaseManager.client.auth.importAuthToken(accessToken, refreshToken)
                return true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return false
    }

    fun clearSession(context: Context) {
        context.getSharedPreferences("bakery_auth", Context.MODE_PRIVATE).edit().clear().apply()
    }
}
