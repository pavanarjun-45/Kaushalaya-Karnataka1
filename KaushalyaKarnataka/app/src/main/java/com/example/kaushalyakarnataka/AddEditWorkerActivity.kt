package com.example.kaushalyakarnataka

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.kaushalyakarnataka.data.Worker
import com.example.kaushalyakarnataka.data.WorkerRepository
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth

class AddEditWorkerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_WORKER_ID = "extra_worker_id"
    }

    private var editWorkerId: String? = null
    private lateinit var auth: FirebaseAuth

    // ── Views ─────────────────────────────────────────────────────────────────
    private lateinit var tilName: TextInputLayout
    private lateinit var tilCategory: TextInputLayout
    private lateinit var tilLocation: TextInputLayout
    private lateinit var tilExperience: TextInputLayout
    private lateinit var tilDescription: TextInputLayout
    private lateinit var tilPrice: TextInputLayout
    private lateinit var tilPhone: TextInputLayout

    private lateinit var etName: TextInputEditText
    private lateinit var actvCategory: AutoCompleteTextView
    private lateinit var etLocation: TextInputEditText
    private lateinit var etExperience: TextInputEditText
    private lateinit var etDescription: TextInputEditText
    private lateinit var etPrice: TextInputEditText
    private lateinit var etPhone: TextInputEditText

    private lateinit var switchVerified: SwitchMaterial
    private lateinit var btnSave: MaterialButton
    private lateinit var progressSave: CircularProgressIndicator

    private val categoryOptions = listOf(
        "Electrician", "Plumber", "Carpenter", "Painter",
        "AC Technician", "Tailor", "Mason", "Welder",
        "Mechanic", "Gardener", "Cook", "Driver", "Cleaner",
        "Security Guard", "Delivery Person", "Other"
    )

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_worker)

        auth = FirebaseAuth.getInstance()
        editWorkerId = intent.getStringExtra(EXTRA_WORKER_ID)

        bindViews()
        setupToolbar()
        setupCategoryDropdown()
        btnSave.setOnClickListener { attemptSave() }

        editWorkerId?.let { loadWorkerForEdit(it) }
    }

    // ── Bind views ────────────────────────────────────────────────────────────

    private fun bindViews() {
        tilName        = findViewById(R.id.tilName)
        tilCategory    = findViewById(R.id.tilCategory)
        tilLocation    = findViewById(R.id.tilLocation)
        tilExperience  = findViewById(R.id.tilExperience)
        tilDescription = findViewById(R.id.tilDescription)
        tilPrice       = findViewById(R.id.tilPrice)
        tilPhone       = findViewById(R.id.tilPhone)

        etName        = findViewById(R.id.etName)
        actvCategory  = findViewById(R.id.actvCategory)
        etLocation    = findViewById(R.id.etLocation)
        etExperience  = findViewById(R.id.etExperience)
        etDescription = findViewById(R.id.etDescription)
        etPrice       = findViewById(R.id.etPrice)
        etPhone       = findViewById(R.id.etPhone)

        switchVerified = findViewById(R.id.switchVerified)
        btnSave        = findViewById(R.id.btnSave)
        progressSave   = findViewById(R.id.progressSave)
    }

    private fun setupToolbar() {
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }
        toolbar.title = if (editWorkerId != null)
            getString(R.string.edit_worker)
        else
            getString(R.string.add_worker)
    }

    private fun setupCategoryDropdown() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            categoryOptions
        )
        actvCategory.setAdapter(adapter)
    }

    // ── Load for edit ─────────────────────────────────────────────────────────

    private fun loadWorkerForEdit(workerId: String) {
        setLoading(true)
        WorkerRepository.fetchWorkerById(
            id = workerId,
            onSuccess = { worker ->
                // Always runs on main thread — safe to touch views directly
                setLoading(false)
                if (worker == null) {
                    showToast("Worker not found.")
                    finish()
                    return@fetchWorkerById
                }
                populateFields(worker)
            },
            onFailure = { e ->
                setLoading(false)
                showToast("Failed to load worker: ${e.message}")
                finish()
            }
        )
    }

    private fun populateFields(worker: Worker) {
        etName.setText(worker.name)
        actvCategory.setText(worker.category, false)
        etLocation.setText(worker.location)
        etExperience.setText(worker.experience)
        etDescription.setText(worker.description)
        etPrice.setText(worker.price)
        etPhone.setText(worker.phone)
        switchVerified.isChecked = worker.isVerified
    }

    // ── Validate & Save ───────────────────────────────────────────────────────

    private fun attemptSave() {
        clearErrors()

        val name        = etName.text?.toString()?.trim() ?: ""
        val category    = actvCategory.text?.toString()?.trim() ?: ""
        val location    = etLocation.text?.toString()?.trim() ?: ""
        val experience  = etExperience.text?.toString()?.trim() ?: ""
        val description = etDescription.text?.toString()?.trim() ?: ""
        val price       = etPrice.text?.toString()?.trim() ?: ""
        val phone       = etPhone.text?.toString()?.trim() ?: ""
        val isVerified  = switchVerified.isChecked

        // ── Field validation — collect all errors before returning ────────────
        var hasError = false

        if (name.isEmpty()) {
            tilName.error = getString(R.string.error_empty_worker_name)
            hasError = true
        }
        if (category.isEmpty()) {
            tilCategory.error = getString(R.string.error_empty_category)
            hasError = true
        }
        if (location.isEmpty()) {
            tilLocation.error = getString(R.string.error_empty_location)
            hasError = true
        }
        if (experience.isEmpty()) {
            tilExperience.error = getString(R.string.error_empty_experience)
            hasError = true
        }
        if (description.isEmpty()) {
            tilDescription.error = getString(R.string.error_empty_description)
            hasError = true
        }
        if (price.isEmpty()) {
            tilPrice.error = getString(R.string.error_empty_price)
            hasError = true
        }
        if (phone.isEmpty()) {
            tilPhone.error = getString(R.string.error_empty_phone)
            hasError = true
        } else if (phone.length != 10 || !phone.all { it.isDigit() }) {
            tilPhone.error = getString(R.string.error_invalid_phone_worker)
            hasError = true
        }

        // Stop here — do NOT call setLoading(true) before validation passes
        if (hasError) return

        // ── Build Worker ──────────────────────────────────────────────────────
        val workerId = editWorkerId ?: WorkerRepository.generateId()
        val worker = Worker(
            id          = workerId,
            name        = name,
            category    = category,
            location    = location,
            experience  = experience,
            description = description,
            price       = price,
            phone       = phone,
            isVerified  = isVerified,
            addedByUid  = auth.currentUser?.uid ?: "",
            createdAt   = System.currentTimeMillis()
        )

        // ── Show loading state ────────────────────────────────────────────────
        setLoading(true)

        // ── Write to Firestore ────────────────────────────────────────────────
        if (editWorkerId != null) {
            WorkerRepository.updateWorker(
                worker    = worker,
                onSuccess = { onSaveSuccess(isEdit = true) },
                onFailure = { e -> onSaveFailure(e) }
            )
        } else {
            WorkerRepository.addWorker(
                worker    = worker,
                onSuccess = { onSaveSuccess(isEdit = false) },
                onFailure = { e -> onSaveFailure(e) }
            )
        }
    }

    // ── Firestore result handlers ─────────────────────────────────────────────

    /**
     * Called on the main thread when Firestore write succeeds.
     *
     * Order matters:
     *  1. Stop loading (re-enables button, hides spinner)
     *  2. Show Toast  (Toast survives finish() — Snackbar does NOT)
     *  3. Finish the activity
     */
    private fun onSaveSuccess(isEdit: Boolean) {
        setLoading(false)

        val message = if (isEdit)
            getString(R.string.worker_updated)
        else
            getString(R.string.worker_saved)

        // Toast is the correct choice here — it outlives the activity window.
        // Snackbar requires an attached window and will silently fail after finish().
        showToast(message)

        // Small delay so the Toast is visible before the screen closes
        Handler(Looper.getMainLooper()).postDelayed({ finish() }, 400)
    }

    /**
     * Called on the main thread when Firestore write fails.
     *
     * Always stops loading so the user can retry.
     */
    private fun onSaveFailure(e: Exception) {
        setLoading(false)

        val message = "${getString(R.string.worker_save_failed)}\n${e.message ?: "Unknown error"}"

        // Snackbar is fine here — the activity is still alive
        Snackbar.make(
            findViewById(android.R.id.content),
            message,
            Snackbar.LENGTH_LONG
        )
            .setBackgroundTint(getColor(R.color.error))
            .setTextColor(getColor(R.color.white))
            .setAction("Retry") { attemptSave() }
            .show()
    }

    // ── UI helpers ────────────────────────────────────────────────────────────

    /**
     * Toggle loading state:
     * - Hides the button text and shows the spinner (or vice versa)
     * - Disables the button while loading to prevent double-taps
     */
    private fun setLoading(loading: Boolean) {
        btnSave.isEnabled = !loading
        btnSave.text = if (loading) "" else getString(R.string.save)
        btnSave.icon = if (loading) null
                       else getDrawable(android.R.drawable.ic_menu_save)
        progressSave.visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun clearErrors() {
        tilName.error        = null
        tilCategory.error    = null
        tilLocation.error    = null
        tilExperience.error  = null
        tilDescription.error = null
        tilPrice.error       = null
        tilPhone.error       = null
    }

    private fun showToast(message: String) {
        Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
    }
}
