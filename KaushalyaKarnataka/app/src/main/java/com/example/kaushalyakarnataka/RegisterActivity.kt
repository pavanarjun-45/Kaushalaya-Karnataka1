package com.example.kaushalyakarnataka

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tilName: TextInputLayout
    private lateinit var tilEmailOrPhone: TextInputLayout
    private lateinit var tilPassword: TextInputLayout
    private lateinit var tilConfirmPassword: TextInputLayout
    private lateinit var etName: TextInputEditText
    private lateinit var etEmailOrPhone: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var etConfirmPassword: TextInputEditText
    private lateinit var btnRegister: MaterialButton
    private lateinit var progressRegister: ProgressBar
    private lateinit var tvGoToLogin: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        bindViews()
        setupClickListeners()
    }

    private fun bindViews() {
        tilName = findViewById(R.id.tilName)
        tilEmailOrPhone = findViewById(R.id.tilEmailOrPhone)
        tilPassword = findViewById(R.id.tilPassword)
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword)
        etName = findViewById(R.id.etName)
        etEmailOrPhone = findViewById(R.id.etEmailOrPhone)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        btnRegister = findViewById(R.id.btnRegister)
        progressRegister = findViewById(R.id.progressRegister)
        tvGoToLogin = findViewById(R.id.tvGoToLogin)
    }

    private fun setupClickListeners() {
        btnRegister.setOnClickListener { attemptRegister() }

        tvGoToLogin.setOnClickListener { finish() }

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
    }

    private fun attemptRegister() {
        // Clear errors
        tilName.error = null
        tilEmailOrPhone.error = null
        tilPassword.error = null
        tilConfirmPassword.error = null

        val name = etName.text?.toString()?.trim() ?: ""
        val emailOrPhone = etEmailOrPhone.text?.toString()?.trim() ?: ""
        val password = etPassword.text?.toString() ?: ""
        val confirmPassword = etConfirmPassword.text?.toString() ?: ""

        // --- Validation ---
        if (name.isEmpty()) {
            tilName.error = getString(R.string.error_empty_name)
            etName.requestFocus()
            return
        }

        if (emailOrPhone.isEmpty()) {
            tilEmailOrPhone.error = getString(R.string.error_empty_email)
            etEmailOrPhone.requestFocus()
            return
        }

        // Determine if input is email or phone
        val isEmail = Patterns.EMAIL_ADDRESS.matcher(emailOrPhone).matches()
        val isPhone = Patterns.PHONE.matcher(emailOrPhone).matches() && emailOrPhone.length == 10

        if (!isEmail && !isPhone) {
            tilEmailOrPhone.error = if (emailOrPhone.any { it.isLetter() })
                getString(R.string.error_invalid_email)
            else
                getString(R.string.error_invalid_phone)
            etEmailOrPhone.requestFocus()
            return
        }

        if (password.isEmpty()) {
            tilPassword.error = getString(R.string.error_empty_password)
            etPassword.requestFocus()
            return
        }
        if (password.length < 6) {
            tilPassword.error = getString(R.string.error_password_length)
            etPassword.requestFocus()
            return
        }
        if (confirmPassword.isEmpty()) {
            tilConfirmPassword.error = getString(R.string.error_empty_confirm)
            etConfirmPassword.requestFocus()
            return
        }
        if (password != confirmPassword) {
            tilConfirmPassword.error = getString(R.string.error_password_mismatch)
            etConfirmPassword.requestFocus()
            return
        }

        // If phone number, create a synthetic email for Firebase Auth
        val email = if (isEmail) emailOrPhone else "${emailOrPhone}@kaushalya.app"

        setLoading(true)

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    // Update display name
                    val profileUpdate = UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build()
                    user?.updateProfile(profileUpdate)

                    // Save user data to Firestore
                    val userData = hashMapOf(
                        "name" to name,
                        "emailOrPhone" to emailOrPhone,
                        "email" to email,
                        "uid" to (user?.uid ?: ""),
                        "createdAt" to System.currentTimeMillis()
                    )
                    db.collection("users")
                        .document(user?.uid ?: "")
                        .set(userData)
                        .addOnCompleteListener {
                            setLoading(false)
                            navigateToDashboard()
                        }
                } else {
                    setLoading(false)
                    val errorMsg = when (task.exception) {
                        is FirebaseAuthUserCollisionException ->
                            getString(R.string.error_email_in_use)
                        else -> getString(R.string.error_register_failed)
                    }
                    showError(errorMsg)
                }
            }
    }

    private fun navigateToDashboard() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun setLoading(loading: Boolean) {
        btnRegister.isEnabled = !loading
        progressRegister.visibility = if (loading) View.VISIBLE else View.GONE
        btnRegister.text = if (loading) "" else getString(R.string.btn_register)
    }

    private fun showError(message: String) {
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_LONG)
            .setBackgroundTint(getColor(R.color.error))
            .setTextColor(getColor(R.color.white))
            .show()
    }
}
