package com.example.kaushalyakarnataka.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

/**
 * Firestore-backed repository for Worker documents.
 *
 * Collection path: "workers"
 * Each document ID == worker.id (a UUID generated client-side).
 *
 * All write operations accept success/failure callbacks so the UI
 * can react without coupling to Firestore directly.
 */
object WorkerRepository {

    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val collection get() = db.collection("workers")

    // ── Real-time listener ────────────────────────────────────────────────────

    /**
     * Attach a real-time listener that fires [onUpdate] whenever the workers
     * collection changes. Returns a [ListenerRegistration] — call .remove()
     * in onStop/onDestroy to avoid leaks.
     */
    fun listenToWorkers(onUpdate: (List<Worker>) -> Unit): ListenerRegistration {
        return collection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    onUpdate(emptyList())
                    return@addSnapshotListener
                }
                val workers = snapshot.documents.mapNotNull { doc ->
                    doc.data?.let { Worker.fromMap(it) }
                }
                onUpdate(workers)
            }
    }

    // ── One-shot fetch ────────────────────────────────────────────────────────

    fun fetchAllWorkers(
        onSuccess: (List<Worker>) -> Unit,
        onFailure: (Exception) -> Unit = {}
    ) {
        collection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                val workers = snapshot.documents.mapNotNull { doc ->
                    doc.data?.let { Worker.fromMap(it) }
                }
                onSuccess(workers)
            }
            .addOnFailureListener(onFailure)
    }

    fun fetchWorkerById(
        id: String,
        onSuccess: (Worker?) -> Unit,
        onFailure: (Exception) -> Unit = {}
    ) {
        collection.document(id).get()
            .addOnSuccessListener { doc ->
                onSuccess(doc.data?.let { Worker.fromMap(it) })
            }
            .addOnFailureListener(onFailure)
    }

    // ── Write operations ──────────────────────────────────────────────────────

    fun addWorker(
        worker: Worker,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        collection.document(worker.id)
            .set(worker.toMap())
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { e ->
                android.util.Log.e("WorkerRepository", "addWorker failed: ${e.message}", e)
                onFailure(e)
            }
    }

    fun updateWorker(
        worker: Worker,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        collection.document(worker.id)
            .set(worker.toMap())
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { e ->
                android.util.Log.e("WorkerRepository", "updateWorker failed: ${e.message}", e)
                onFailure(e)
            }
    }

    fun deleteWorker(
        id: String,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        collection.document(id)
            .delete()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { e ->
                android.util.Log.e("WorkerRepository", "deleteWorker failed: ${e.message}", e)
                onFailure(e)
            }
    }

    // ── Reviews ───────────────────────────────────────────────────────────────

    fun addReview(
        workerId: String,
        review: Review,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val reviewMap = mapOf(
            "id"           to review.id,
            "reviewerName" to review.reviewerName,
            "rating"       to review.rating,
            "comment"      to review.comment,
            "timestamp"    to review.timestamp
        )
        collection.document(workerId)
            .collection("reviews")
            .document(review.id)
            .set(reviewMap)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener(onFailure)
    }

    fun fetchReviews(
        workerId: String,
        onSuccess: (List<Review>) -> Unit,
        onFailure: (Exception) -> Unit = {}
    ) {
        collection.document(workerId)
            .collection("reviews")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                val reviews = snapshot.documents.mapNotNull { doc ->
                    val m = doc.data ?: return@mapNotNull null
                    Review(
                        id           = m["id"] as? String ?: "",
                        reviewerName = m["reviewerName"] as? String ?: "",
                        rating       = (m["rating"] as? Number)?.toFloat() ?: 0f,
                        comment      = m["comment"] as? String ?: "",
                        timestamp    = m["timestamp"] as? Long ?: 0L
                    )
                }
                onSuccess(reviews)
            }
            .addOnFailureListener(onFailure)
    }

    // ── Portfolio images ──────────────────────────────────────────────────────

    fun addPortfolioImage(
        workerId: String,
        imageUri: String,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        collection.document(workerId)
            .update("portfolioImages", com.google.firebase.firestore.FieldValue.arrayUnion(imageUri))
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener(onFailure)
    }

    // ── Search / filter (client-side after fetch) ─────────────────────────────

    fun searchWorkers(
        allWorkers: List<Worker>,
        query: String,
        category: String
    ): List<Worker> = allWorkers.filter { worker ->
        val matchesCategory = category == "All" || worker.category == category
        val matchesQuery = query.isBlank() ||
                worker.name.contains(query, ignoreCase = true) ||
                worker.category.contains(query, ignoreCase = true) ||
                worker.location.contains(query, ignoreCase = true)
        matchesCategory && matchesQuery
    }

    fun getCategories(allWorkers: List<Worker>): List<String> =
        listOf("All") + allWorkers.map { it.category }.distinct().sorted()

    // ── ID generation ─────────────────────────────────────────────────────────

    fun generateId(): String = collection.document().id
}
