package com.example.kaushalyakarnataka.util

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import com.example.kaushalyakarnataka.R

/**
 * Maps a worker category name to its Material icon drawable.
 * Used by WorkerAdapter (card list), WorkerDetailActivity (profile header),
 * and MainActivity (filter chips).
 */
object CategoryUtils {

    /**
     * Returns the icon drawable for [category], or a generic work icon if
     * the category is unknown.
     */
    fun getIcon(context: Context, category: String): Drawable? {
        val resId = getIconResId(category)
        return ContextCompat.getDrawable(context, resId)
    }

    /**
     * Returns the drawable resource ID for [category].
     * Matching is case-insensitive and trims whitespace.
     */
    fun getIconResId(category: String): Int = when (category.trim().lowercase()) {
        "electrician"       -> R.drawable.ic_cat_electrician
        "plumber"           -> R.drawable.ic_cat_plumber
        "carpenter"         -> R.drawable.ic_cat_carpenter
        "painter"           -> R.drawable.ic_cat_painter
        "ac technician"     -> R.drawable.ic_cat_ac_technician
        "tailor"            -> R.drawable.ic_cat_tailor
        "mason"             -> R.drawable.ic_cat_mason
        "welder"            -> R.drawable.ic_cat_welder
        "mechanic"          -> R.drawable.ic_cat_mechanic
        "gardener"          -> R.drawable.ic_cat_gardener
        "cook"              -> R.drawable.ic_cat_cook
        "driver"            -> R.drawable.ic_cat_driver
        "cleaner"           -> R.drawable.ic_cat_cleaner
        "security guard"    -> R.drawable.ic_cat_security_guard
        "delivery person"   -> R.drawable.ic_cat_delivery
        else                -> R.drawable.ic_cat_other
    }
}
