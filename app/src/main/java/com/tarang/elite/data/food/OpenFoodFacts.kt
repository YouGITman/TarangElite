package com.tarang.elite.data.food

import com.tarang.elite.domain.Nutrient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** A food from a database or typed in by hand, with nutrients per 100 g. */
data class FoodProduct(
    val barcode: String?,
    val name: String,
    val brand: String,
    val servingGrams: Double?,
    val servingLabel: String?,
    val per100: Map<Nutrient, Double>,
    val source: String,
    /** Named portion options, e.g. "1 rotli" to 35.0. */
    val portions: List<Pair<String, Double>> = emptyList(),
    /** Extra context, e.g. AI confidence or "typical homemade estimate". */
    val note: String? = null,
)

sealed interface LookupResult {
    data class Found(val product: FoodProduct) : LookupResult
    data object NotFound : LookupResult
    data class Failed(val message: String) : LookupResult
}

/**
 * Open Food Facts — free, open food database (no key needed). UK products are well covered.
 * Docs: https://openfoodfacts.github.io/openfoodfacts-server/api/
 */
object OpenFoodFacts {

    private const val BASE = "https://world.openfoodfacts.org"
    private const val USER_AGENT = "TarangElite/4.2 (personal Android app)"
    private const val FIELDS =
        "code,product_name,product_name_en,generic_name,brands,serving_quantity,serving_size,product_quantity,quantity,nutriments"

    suspend fun lookup(barcode: String): LookupResult = withContext(Dispatchers.IO) {
        try {
            val json = get("$BASE/api/v2/product/${enc(barcode)}.json?fields=$FIELDS")
            val product = json.optJSONObject("product")
            if (json.optInt("status", 0) != 1 || product == null) return@withContext LookupResult.NotFound
            val parsed = parse(product, barcode) ?: return@withContext LookupResult.NotFound
            LookupResult.Found(parsed)
        } catch (e: IOException) {
            LookupResult.Failed("Couldn't reach Open Food Facts. Check your connection.")
        } catch (e: Exception) {
            LookupResult.Failed("Something went wrong reading that product.")
        }
    }

    /** Text search. Returns an empty list on failure; [onError] gets a message. */
    suspend fun search(query: String, onError: (String) -> Unit = {}): List<FoodProduct> = withContext(Dispatchers.IO) {
        try {
            val json = get(
                "$BASE/cgi/search.pl?search_terms=${enc(query)}&search_simple=1&action=process&json=1" +
                    "&page_size=30&fields=$FIELDS",
            )
            val arr = json.optJSONArray("products") ?: return@withContext emptyList()
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { parse(it, it.optString("code").ifBlank { null }) }
            }.filter { it.per100.containsKey(Nutrient.KCAL) }
        } catch (e: Exception) {
            onError(if (e is IOException) "Couldn't reach Open Food Facts. Check your connection." else "Search failed.")
            emptyList()
        }
    }

    private fun enc(s: String) = URLEncoder.encode(s.trim(), "UTF-8")

    private fun get(url: String): JSONObject {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Accept", "application/json")
            val code = conn.responseCode
            if (code == 404) return JSONObject().put("status", 0)
            if (code !in 200..299) throw IOException("HTTP $code")
            return JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
    }

    private fun parse(p: JSONObject, barcode: String?): FoodProduct? {
        val name = listOf("product_name_en", "product_name", "generic_name")
            .map { p.optString(it).trim() }
            .firstOrNull { it.isNotBlank() } ?: return null
        val n = p.optJSONObject("nutriments") ?: JSONObject()
        fun v(key: String): Double? {
            if (!n.has(key)) return null
            val d = n.optDouble(key, Double.NaN)
            return if (d.isNaN() || d < 0) null else d
        }
        val kcal = v("energy-kcal_100g") ?: v("energy_100g")?.let { it / 4.184 }
        val per100 = buildMap<Nutrient, Double> {
            kcal?.let { put(Nutrient.KCAL, it) }
            v("proteins_100g")?.let { put(Nutrient.PROTEIN, it) }
            v("carbohydrates_100g")?.let { put(Nutrient.CARBS, it) }
            v("fat_100g")?.let { put(Nutrient.FAT, it) }
            v("sugars_100g")?.let { put(Nutrient.SUGARS, it) }
            v("saturated-fat_100g")?.let { put(Nutrient.SAT_FAT, it) }
            v("fiber_100g")?.let { put(Nutrient.FIBRE, it) }
            (v("salt_100g") ?: v("sodium_100g")?.let { it * 2.5 })?.let { put(Nutrient.SALT, it) }
            // Open Food Facts stores minerals and vitamins in grams per 100 g.
            v("potassium_100g")?.let { put(Nutrient.POTASSIUM, it * 1000) }
            v("calcium_100g")?.let { put(Nutrient.CALCIUM, it * 1000) }
            v("iron_100g")?.let { put(Nutrient.IRON, it * 1000) }
            v("magnesium_100g")?.let { put(Nutrient.MAGNESIUM, it * 1000) }
            v("vitamin-c_100g")?.let { put(Nutrient.VIT_C, it * 1000) }
            v("vitamin-d_100g")?.let { put(Nutrient.VIT_D, it * 1_000_000) }
        }
        val serving = p.optDouble("serving_quantity", Double.NaN).takeIf { !it.isNaN() && it > 0 }
        // Pack size (e.g. a 415 g tin) so half or a quarter of the pack is one tap.
        val pack = p.optDouble("product_quantity", Double.NaN).takeIf { !it.isNaN() && it in 5.0..5000.0 }
        val packLabel = p.optString("quantity").trim().ifBlank { null }
        val portions = buildList {
            serving?.let { add("1 serving" to it) }
            pack?.let {
                add("¼ pack" to it / 4)
                add("½ pack" to it / 2)
                add("Whole pack" + (packLabel?.let { l -> " ($l)" } ?: "") to it)
            }
        }.distinctBy { it.second }
        return FoodProduct(
            barcode = barcode,
            name = name,
            brand = p.optString("brands").split(",").firstOrNull()?.trim().orEmpty(),
            servingGrams = serving,
            servingLabel = p.optString("serving_size").trim().ifBlank { null },
            per100 = per100,
            source = "Open Food Facts",
            portions = portions,
        )
    }
}
