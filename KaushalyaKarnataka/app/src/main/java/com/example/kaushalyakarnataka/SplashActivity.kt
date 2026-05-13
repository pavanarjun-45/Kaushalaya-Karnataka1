package com.example.kaushalyakarnataka

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.firebase.auth.FirebaseAuth

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        auth = FirebaseAuth.getInstance()

        // Show splash for 2 seconds, then route based on auth state
        Handler(Looper.getMainLooper()).postDelayed({
            routeUser()
        }, 2000)
    }

    private fun routeUser() {
        val currentUser = auth.currentUser
        val destination = if (currentUser != null) {
            // User is already logged in — go straight to dashboard
            Intent(this, MainActivity::class.java)
        } else {
            // Not logged in — go to login
            Intent(this, LoginActivity::class.java)
        }
        destination.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(destination)
        finish()
    }
}
