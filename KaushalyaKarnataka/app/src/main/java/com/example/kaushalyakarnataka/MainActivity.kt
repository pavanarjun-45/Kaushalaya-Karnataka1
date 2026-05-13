package com.example.kaushalyakarnataka

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kaushalyakarnataka.adapter.WorkerAdapter
import com.example.kaushalyakarnataka.data.Worker
import com.example.kaushalyakarnataka.data.WorkerRepository
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration
import com.example.kaushalyakarnataka.util.CategoryUtils

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    private lateinit var rvWorkers: RecyclerView
    private lateinit var workerAdapter: WorkerAdapter
    private lateinit var chipGroupCategories: ChipGroup
    private lateinit var etSearch: TextInputEditText
    private lateinit var layoutEmpty: View
    private lateinit var fabAddWorker: ExtendedFloatingActionButton

    private var selectedCategory = "All"
    private var searchQuery = ""

    // All workers fetched from Firestore — filtered locally for search/chips
    private var allWorkers: List<Worker> = emptyList()

    // Real-time Firestore listener — must be removed in onStop
    private var firestoreListener: ListenerRegistration? = null

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()

        if (auth.currentUser == null) {
            goToLogin()
            return
        }

        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupViews()
        setupUserHeader()
        setupSearch()
        setupRecyclerView()
        attachFirestoreListener()
    }

    override fun onStop() {
        super.onStop()
        // Detach listener to avoid memory leaks when activity is not visible
        firestoreListener?.remove()
        firestoreListener = null
    }

    override fun onStart() {
        super.onStart()
        // Re-attach if we're logged in and the listener was removed
        if (auth.currentUser != null && firestoreListener == null) {
            attachFirestoreListener()
        }
    }

    // ── Firestore real-time listener ──────────────────────────────────────────

    private fun attachFirestoreListener() {
        firestoreListener = WorkerRepository.listenToWorkers { workers ->
            allWorkers = workers
            rebuildCategoryChips()
            applyFilter()
        }
    }

    // ── Setup ─────────────────────────────────────────────────────────────────

    private fun setupViews() {
        rvWorkers          = findViewById(R.id.rvWorkers)
        chipGroupCategories = findViewById(R.id.chipGroupCategories)
        etSearch           = findViewById(R.id.etSearch)
        layoutEmpty        = findViewById(R.id.layoutEmpty)
        fabAddWorker       = findViewById(R.id.fabAddWorker)

        fabAddWorker.setOnClickListener {
            startActivity(Intent(this, AddEditWorkerActivity::class.java))
        }

        findViewById<View>(R.id.btnLogout).setOnClickListener {
            confirmLogout()
        }
    }

    private fun setupUserHeader() {
        val user = auth.currentUser
        val displayName = user?.displayName?.takeIf { it.isNotBlank() }
            ?: user?.email?.substringBefore("@")
            ?: "User"

        val initial = displayName.firstOrNull()?.uppercase() ?: "U"
        findViewById<android.widget.TextView>(R.id.tvUserInitial).text = initial
        findViewById<android.widget.TextView>(R.id.tvWelcome).text =
            getString(R.string.dashboard_welcome, displayName)
    }

    private fun rebuildCategoryChips() {
        chipGroupCategories.removeAllViews()
        val categories = WorkerRepository.getCategories(allWorkers)
        if (selectedCategory !in categories) selectedCategory = "All"

        categories.forEach { category ->
            val chip = Chip(this).apply {
                text = category
                isCheckable = true
                isChecked = category == selectedCategory

                // Dark background when selected, semi-transparent when not
                chipBackgroundColor = android.content.res.ColorStateList.valueOf(
                    if (category == selectedCategory) getColor(R.color.white)
                    else 0x33FFFFFF.toInt()
                )
                setTextColor(getColor(R.color.white))
                chipStrokeWidth = if (category == selectedCategory) 2f else 0f
                chipStrokeColor = android.content.res.ColorStateList.valueOf(getColor(R.color.white))

                // Category icon — skip "All" (no specific icon)
                if (category != "All") {
                    val icon = CategoryUtils.getIcon(context, category)
                    chipIcon = icon
                    chipIconTint = android.content.res.ColorStateList.valueOf(getColor(R.color.white))
                    isChipIconVisible = true
                } else {
                    isChipIconVisible = false
                }

                setOnClickListener {
                    selectedCategory = category
                    rebuildCategoryChips()
                    applyFilter()
                }
            }
            chipGroupCategories.addView(chip)
        }
    }

    private fun setupSearch() {
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString() ?: ""
                applyFilter()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupRecyclerView() {
        workerAdapter = WorkerAdapter(
            workers = emptyList(),
            onWorkerClick = { worker -> openWorkerDetail(worker) },
            onHireMeClick = { worker -> showHireMeNotification(worker) }
        )
        rvWorkers.layoutManager = LinearLayoutManager(this)
        rvWorkers.adapter = workerAdapter
    }

    // ── Filter & display ──────────────────────────────────────────────────────

    private fun applyFilter() {
        val filtered = WorkerRepository.searchWorkers(allWorkers, searchQuery, selectedCategory)
        workerAdapter.updateData(filtered)
        rvWorkers.visibility  = if (filtered.isEmpty()) View.GONE else View.VISIBLE
        layoutEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    // ── Navigation ────────────────────────────────────────────────────────────

    private fun openWorkerDetail(worker: Worker) {
        val intent = Intent(this, WorkerDetailActivity::class.java)
        intent.putExtra(WorkerDetailActivity.EXTRA_WORKER_ID, worker.id)
        startActivity(intent)
    }

    private fun showHireMeNotification(worker: Worker) {
        Snackbar.make(
            findViewById(R.id.main),
            getString(R.string.hire_call_message, worker.name),
            Snackbar.LENGTH_LONG
        ).setBackgroundTint(getColor(R.color.verified_green))
            .setTextColor(getColor(R.color.white))
            .show()
    }

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.logout_confirm_title))
            .setMessage(getString(R.string.logout_confirm_msg))
            .setPositiveButton(getString(R.string.btn_logout)) { _, _ -> logout() }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun logout() {
        firestoreListener?.remove()
        auth.signOut()
        goToLogin()
    }

    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
