package com.sigap.app.data.model

import androidx.annotation.StringRes
import com.google.gson.annotations.SerializedName
import com.sigap.app.R

/** Kategori perlengkapan tas siaga. Disimpan di Firestore memakai name (mis. "FOOD"). */
enum class Category(@StringRes val label: Int) {
    FOOD(R.string.cat_food),
    MEDICAL(R.string.cat_medical),
    POWER(R.string.cat_power),
    DOCS(R.string.cat_docs),
    CLOTHING(R.string.cat_clothing),
    OTHER(R.string.cat_other);

    companion object {
        fun fromKey(key: String): Category = entries.firstOrNull { it.name == key } ?: OTHER
        /** Kategori inti yang dihitung dalam Skor Kesiapan. */
        val core = entries.filter { it != OTHER }
    }
}

/** Entitas utama: satu perlengkapan di tas siaga bencana (7 atribut selain ID). */
data class SupplyItem(
    val id: String = "",
    val name: String = "",
    val category: String = Category.OTHER.name,
    val quantity: Int = 0,
    val unit: String = "",
    val expiryDate: Long = 0L,   // 0 = tidak punya tanggal kedaluwarsa
    val location: String = "",
    val notes: String = "",
    val createdAt: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name,
        "category" to category,
        "quantity" to quantity,
        "unit" to unit,
        "expiryDate" to expiryDate,
        "location" to location,
        "notes" to notes,
        "createdAt" to createdAt
    )
}

/** Kontak darurat keluarga/kerabat. */
data class Contact(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val relation: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf("name" to name, "phone" to phone, "relation" to relation)
}

/** Skor kesiapan: berapa kategori inti yang sudah punya item layak pakai. */
data class Readiness(val covered: Int, val total: Int, val missing: List<Category>) {
    val percent: Int get() = if (total == 0) 0 else covered * 100 / total
}

// ---- Model respons API BMKG (data.bmkg.go.id) ----
data class QuakeResponse(@SerializedName("Infogempa") val info: QuakeInfo?)

data class QuakeInfo(@SerializedName("gempa") val gempa: List<Quake>?)

data class Quake(
    @SerializedName("Tanggal") val date: String? = null,
    @SerializedName("Jam") val time: String? = null,
    @SerializedName("Coordinates") val coordinates: String? = null,
    @SerializedName("Magnitude") val magnitude: String? = null,
    @SerializedName("Kedalaman") val depth: String? = null,
    @SerializedName("Wilayah") val region: String? = null,
    @SerializedName("Dirasakan") val felt: String? = null,
    @SerializedName("Potensi") val potential: String? = null
) {
    val magValue: Double get() = magnitude?.replace(',', '.')?.toDoubleOrNull() ?: 0.0
    val latLon: Pair<Double, Double>?
        get() {
            val p = coordinates?.split(",") ?: return null
            val lat = p.getOrNull(0)?.trim()?.toDoubleOrNull() ?: return null
            val lon = p.getOrNull(1)?.trim()?.toDoubleOrNull() ?: return null
            return lat to lon
        }
}
