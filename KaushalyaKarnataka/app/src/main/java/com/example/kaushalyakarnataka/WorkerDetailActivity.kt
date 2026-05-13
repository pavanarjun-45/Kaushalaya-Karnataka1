package com.example.kaushalyakarnataka

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.widget.RatingBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kaushalyakarnataka.adapter.PortfolioAdapter
import com.example.kaushalyakarnataka.adapter.ReviewAdapter
import com.example.kaushalyakarnataka.data.Review
import com.example.kaushalyakarnataka.data.Worker
import com.example.kaushalyakarnataka.data.WorkerRepository
import com.example.kaushalyakarnataka.util.CategoryUtils
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import java.util.UUID

class WorkerDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_WORKER_ID = "extra_worker_id"
    }

    private lateinit var workerId: String
    private lateinit var reviewAdapter: ReviewAdapter
    private lateinit var portfolioAdapter: PortfolioAdapter

    // Cached worker for Hire Me / Edit actions
    private var currentWorker: Worker? = null

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = result.data?.data
            uri?.let {
                try {
                    contentResolver.takePersistableUriPermission(
                        it, Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {}

                WorkerRepository.addPortfolioImage(
                    workerId = workerId,
                    imageUri = it.toString(),
                    onSuccess = { loadWorker() },
                    onFailure = { e -> showError("Failed to add photo: ${e.message}") }
                )
            }
        }
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_worker_detail)

        workerId = intent.getStringExtra(EXTRA_WORKER_ID) ?: run { finish(); return }

        setupRecyclerViews()
        setupButtons()
        loadWorker()
    }

    override fun onResume() {
        super.onResume()
        loadWorker()
    }

    // ── Load from Firestore ───────────────────────────────────────────────────

    private fun loadWorker() {
        WorkerRepository.fetchWorkerById(
            id = workerId,
            onSuccess = { worker ->
                if (worker == null) { finish(); return@fetchWorkerById }
                currentWorker = worker
                bindWorkerData(worker)
                loadReviews()
            },
            onFailure = { e ->
                showError("Failed to load worker: ${e.message}")
                finish()
            }
        )
    }

    private fun loadReviews() {
        WorkerRepository.fetchReviews(
            workerId = workerId,
            onSuccess = { reviews ->
                reviewAdapter.updateData(reviews)
                val tvNoReviews = findViewById<TextView>(R.id.tvNoReviews)
                tvNoReviews.visibility = if (reviews.isEmpty()) View.VISIBLE else View.GONE

                // Update rating bar with fetched reviews
                val avg = if (reviews.isEmpty()) 0f
                          else reviews.map { it.rating }.average().toFloat()
                findViewById<RatingBar>(R.id.ratingBarDetail).rating = avg
                findViewById<TextView>(R.id.tvDetailRating).text =
                    if (reviews.isNotEmpty())
                        "%.1f out of 5 (%d reviews)".format(avg, reviews.size)
                    else
                        "No ratings yet"
            }
        )
    }

    // ── Bind data to views ────────────────────────────────────────────────────

    private fun bindWorkerData(worker: Worker) {
        // Avatar initial
        findViewById<TextView>(R.id.tvDetailInitial).text =
            worker.name.firstOrNull()?.uppercase() ?: "?"

        // Basic info
        findViewById<TextView>(R.id.tvDetailName).text = worker.name
        findViewById<TextView>(R.id.tvDetailLocation).text = "📍 ${worker.location}"

        // Category badge with icon
        val tvDetailCategory = findViewById<TextView>(R.id.tvDetailCategory)
        tvDetailCategory.text = worker.category
        tvDetailCategory.setTextColor(getColor(R.color.white))
        val catIcon = CategoryUtils.getIcon(this, worker.category)
        catIcon?.setBounds(0, 0, catIcon.intrinsicWidth, catIcon.intrinsicHeight)
        tvDetailCategory.setCompoundDrawables(catIcon, null, null, null)
        tvDetailCategory.compoundDrawablePadding =
            resources.getDimensionPixelSize(R.dimen.category_icon_padding)

        // Description (was bio)
        val bio = buildString {
            if (worker.experience.isNotBlank()) append("🏅 ${worker.experience} experience\n")
            if (worker.price.isNotBlank())      append("💰 ${worker.price}\n")
            if (worker.description.isNotBlank()) append("\n${worker.description}")
        }.trim()
        findViewById<TextView>(R.id.tvDetailBio).text = bio.ifBlank { "No description provided." }

        // Verified badge
        val tvVerified = findViewById<TextView>(R.id.tvDetailVerified)
        tvVerified.visibility = if (worker.isVerified) View.VISIBLE else View.GONE

        // Portfolio
        portfolioAdapter.updateData(worker.portfolioImages)
    }

    // ── RecyclerViews ─────────────────────────────────────────────────────────

    private fun setupRecyclerViews() {
        // Portfolio grid
        val rvPortfolio = findViewById<RecyclerView>(R.id.rvPortfolio)
        rvPortfolio.layoutManager = GridLayoutManager(this, 3)
        rvPortfolio.isNestedScrollingEnabled = false
        portfolioAdapter = PortfolioAdapter(emptyList())
        rvPortfolio.adapter = portfolioAdapter

        // Reviews list
        val rvReviews = findViewById<RecyclerView>(R.id.rvReviews)
        rvReviews.layoutManager = LinearLayoutManager(this)
        rvReviews.isNestedScrollingEnabled = false
        reviewAdapter = ReviewAdapter(emptyList())
        rvReviews.adapter = reviewAdapter

        // Hide the services RecyclerView — services are now part of description/price
        val rvServices = findViewById<RecyclerView>(R.id.rvServices)
        rvServices.visibility = View.GONE
    }

    // ── Buttons ───────────────────────────────────────────────────────────────

    private fun setupButtons() {
        // Toolbar back
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        // Hire Me
        findViewById<MaterialButton>(R.id.btnDetailHireMe).setOnClickListener {
            val worker = currentWorker ?: return@setOnClickListener
            Snackbar.make(
                findViewById(android.R.id.content),
                getString(R.string.hire_call_message, worker.name),
                Snackbar.LENGTH_LONG
            ).setBackgroundTint(getColor(R.color.verified_green))
                .setTextColor(getColor(R.color.white))
                .show()
        }

        // Edit Worker
        findViewById<MaterialButton>(R.id.btnEditWorker).setOnClickListener {
            val intent = Intent(this, AddEditWorkerActivity::class.java)
            intent.putExtra(AddEditWorkerActivity.EXTRA_WORKER_ID, workerId)
            startActivity(intent)
        }

        // Add Photo
        findViewById<MaterialButton>(R.id.btnAddPhoto).setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            pickImageLauncher.launch(intent)
        }

        // Add Review
        findViewById<MaterialButton>(R.id.btnAddReview).setOnClickListener {
            showAddReviewDialog()
        }
    }

    // ── Review dialog ─────────────────────────────────────────────────────────

    private fun showAddReviewDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_review, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.white)

        val etReviewerName  = dialogView.findViewById<TextInputEditText>(R.id.etReviewerName)
        val ratingBarInput  = dialogView.findViewById<RatingBar>(R.id.ratingBarInput)
        val etReviewComment = dialogView.findViewById<TextInputEditText>(R.id.etReviewComment)

        dialogView.findViewById<MaterialButton>(R.id.btnCancelReview).setOnClickListener {
            dialog.dismiss()
        }

        dialogView.findViewById<MaterialButton>(R.id.btnSubmitReview).setOnClickListener {
            val name    = etReviewerName.text?.toString()?.trim()
            val comment = etReviewComment.text?.toString()?.trim()
            val rating  = ratingBarInput.rating

            if (name.isNullOrBlank()) {
                etReviewerName.error = "Please enter your name"
                return@setOnClickListener
            }
            if (comment.isNullOrBlank()) {
                etReviewComment.error = "Please write a review"
                return@setOnClickListener
            }

            val review = Review(
                id           = UUID.randomUUID().toString(),
                reviewerName = name,
                rating       = rating,
                comment      = comment
            )

            WorkerRepository.addReview(
                workerId  = workerId,
                review    = review,
                onSuccess = {
                    dialog.dismiss()
                    loadReviews()
                    Snackbar.make(
                        findViewById(android.R.id.content),
                        "Review submitted! Thank you.",
                        Snackbar.LENGTH_SHORT
                    ).setBackgroundTint(getColor(R.color.success))
                        .setTextColor(getColor(R.color.white))
                        .show()
                },
                onFailure = { e ->
                    dialog.dismiss()
                    showError("Failed to submit review: ${e.message}")
                }
            )
        }

        dialog.show()
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun showError(message: String) {
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_LONG)
            .setBackgroundTint(getColor(R.color.error))
            .setTextColor(getColor(R.color.white))
            .show()
    }
}
