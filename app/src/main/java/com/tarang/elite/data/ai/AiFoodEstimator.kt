package com.tarang.elite.data.ai

import com.tarang.elite.data.food.FoodProduct
import com.tarang.elite.domain.Nutrient
import org.json.JSONObject

sealed interface EstimateResult {
    data class Ok(val items: List<FoodProduct>, val summary: String?) : EstimateResult
    data class Fail(val message: String) : EstimateResult
}

/** Turns a description or photo of a meal into loggable foods with portion options. */
class AiFoodEstimator(private val claude: ClaudeClient) {

    private val system = """
        You estimate nutrition for a UK user who mostly eats homemade Gujarati and other Indian food.
        Identify each distinct food in the description or photo. If you are unsure what a food is, give up to 3
        alternative guesses for it (most likely first) using the same "group" number, so the user can pick.
        Give per-100 g values for typical HOME cooking (moderate oil/ghee), realistic portion options in grams
        (e.g. "1 rotli" 35 g, "bowl" 150-200 g) and your best guess of the amount actually shown or described.
        Reply with ONLY minified JSON, no prose, in exactly this shape:
        {"summary":"short sentence","items":[{"group":1,"name":"Bateta nu shaak","confidence":"high|medium|low",
        "suggested_grams":150,"portions":[{"label":"Small bowl","grams":100}],
        "per100":{"kcal":0,"protein":0,"carbs":0,"fat":0,"sugars":0,"sat_fat":0,"fibre":0,"salt":0,
        "potassium_mg":0,"calcium_mg":0,"iron_mg":0,"magnesium_mg":0,"vit_c_mg":0}}]}
        Use grams for macros and salt (not sodium). Omit a micronutrient key if you have no reasonable estimate.
    """.trimIndent()

    suspend fun fromText(description: String): EstimateResult =
        run(listOf(ChatTurn("user", "Meal: $description")))

    suspend fun fromPhoto(jpegBase64: String, hint: String?): EstimateResult =
        run(listOf(ChatTurn("user", "Identify this meal." + (hint?.takeIf { it.isNotBlank() }?.let { " Note from me: $it" } ?: ""), jpegBase64)))

    private suspend fun run(turns: List<ChatTurn>): EstimateResult =
        when (val r = claude.send(system, turns, maxTokens = 2000)) {
            is AiResult.Fail -> EstimateResult.Fail(r.message)
            is AiResult.Ok -> parse(r.text)
        }

    private fun parse(text: String): EstimateResult = try {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        val json = JSONObject(text.substring(start, end + 1))
        val arr = json.getJSONArray("items")
        val items = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val p = o.optJSONObject("per100") ?: JSONObject()
            fun d(k: String): Double? = if (p.has(k)) p.optDouble(k, Double.NaN).takeIf { !it.isNaN() && it >= 0 } else null
            val per100 = buildMap<Nutrient, Double> {
                put(Nutrient.KCAL, d("kcal") ?: 0.0)
                put(Nutrient.PROTEIN, d("protein") ?: 0.0)
                put(Nutrient.CARBS, d("carbs") ?: 0.0)
                put(Nutrient.FAT, d("fat") ?: 0.0)
                d("sugars")?.let { put(Nutrient.SUGARS, it) }
                d("sat_fat")?.let { put(Nutrient.SAT_FAT, it) }
                d("fibre")?.let { put(Nutrient.FIBRE, it) }
                d("salt")?.let { put(Nutrient.SALT, it) }
                d("potassium_mg")?.let { put(Nutrient.POTASSIUM, it) }
                d("calcium_mg")?.let { put(Nutrient.CALCIUM, it) }
                d("iron_mg")?.let { put(Nutrient.IRON, it) }
                d("magnesium_mg")?.let { put(Nutrient.MAGNESIUM, it) }
                d("vit_c_mg")?.let { put(Nutrient.VIT_C, it) }
            }
            val portions = o.optJSONArray("portions")?.let { pa ->
                (0 until pa.length()).mapNotNull { j ->
                    pa.optJSONObject(j)?.let { po ->
                        val g = po.optDouble("grams", Double.NaN)
                        if (g.isNaN() || g <= 0) null else po.optString("label", "${g.toInt()} g") to g
                    }
                }
            }.orEmpty()
            val group = o.optInt("group", i + 1)
            FoodProduct(
                barcode = null,
                name = o.optString("name", "Food"),
                brand = "",
                servingGrams = o.optDouble("suggested_grams", Double.NaN).takeIf { !it.isNaN() && it > 0 },
                servingLabel = "Estimate",
                per100 = per100,
                source = "AI estimate",
                portions = portions,
                note = "Item $group · ${o.optString("confidence", "medium")} confidence",
            )
        }
        if (items.isEmpty()) EstimateResult.Fail("Couldn't identify any food. Try describing it in words.")
        else EstimateResult.Ok(items, json.optString("summary").ifBlank { null })
    } catch (e: Exception) {
        EstimateResult.Fail("Couldn't read the estimate. Try again or describe it differently.")
    }
}
