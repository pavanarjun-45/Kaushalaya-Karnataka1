package com.example.kaushalyakarnataka.data

data class Worker(
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val location: String = "",
    val experience: String = "",       // e.g. "5 years"
    val description: String = "",      // detailed description / bio
    val price: String = "",            // e.g. "₹500 per day" or "Starting at ₹200"
    val phone: String = "",
    val isVerified: Boolean = false,
    val profileImageUrl: String = "",
    val portfolioImages: List<String> = emptyList(),
    val reviews: List<Review> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val addedByUid: String = ""
) {
    val averageRating: Float
        get() = if (reviews.isEmpty()) 0f else reviews.map { it.rating }.average().toFloat()

    /** Convert to a plain Map for Firestore writes. */
    fun toMap(): Map<String, Any> = mapOf(
        "id"              to id,
        "name"            to name,
        "category"        to category,
        "location"        to location,
        "experience"      to experience,
        "description"     to description,
        "price"           to price,
        "phone"           to phone,
        "isVerified"      to isVerified,
        "profileImageUrl" to profileImageUrl,
        "portfolioImages" to portfolioImages,
        "createdAt"       to createdAt,
        "addedByUid"      to addedByUid
    )

    companion object {
        /** Build a Worker from a Firestore document map. */
        fun fromMap(map: Map<String, Any>): Worker = Worker(
            id              = map["id"] as? String ?: "",
            name            = map["name"] as? String ?: "",
            category        = map["category"] as? String ?: "",
            location        = map["location"] as? String ?: "",
            experience      = map["experience"] as? String ?: "",
            description     = map["description"] as? String ?: "",
            price           = map["price"] as? String ?: "",
            phone           = map["phone"] as? String ?: "",
            isVerified      = map["isVerified"] as? Boolean ?: false,
            profileImageUrl = map["profileImageUrl"] as? String ?: "",
            portfolioImages = (map["portfolioImages"] as? List<*>)
                                  ?.filterIsInstance<String>() ?: emptyList(),
            createdAt       = map["createdAt"] as? Long ?: 0L,
            addedByUid      = map["addedByUid"] as? String ?: ""
        )
    }
}

data class Review(
    val id: String = "",
    val reviewerName: String = "",
    val rating: Float = 0f,
    val comment: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
