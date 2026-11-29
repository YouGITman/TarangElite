package com.tarang.elite.data.food

import com.tarang.elite.domain.Nutrient

/**
 * Common homemade Gujarati / Indian dishes with typical per-100 g values for home cooking
 * (moderate oil or ghee). Recipes vary a lot, so these are estimates — good for trends,
 * not exact. Salt is the big variable: papad, pickle and farsan are very salty.
 */
object HomeDishes {

    private class D(
        val name: String,
        val aliases: String,
        val kcal: Double, val protein: Double, val carbs: Double, val fat: Double,
        val fibre: Double, val salt: Double, val sugars: Double, val satFat: Double,
        val potassium: Double? = null, val calcium: Double? = null, val iron: Double? = null,
        val portions: List<Pair<String, Double>>,
    )

    private val dishes = listOf(
        D("Rotli (with ghee)", "rotli roti chapati phulka rotla", 300.0, 9.0, 48.0, 8.0, 6.0, 0.6, 1.5, 4.0, 250.0, 30.0, 2.5,
            listOf("1 rotli" to 35.0, "2 rotli" to 70.0, "3 rotli" to 105.0)),
        D("Rotli (plain, no ghee)", "rotli roti chapati phulka plain dry", 260.0, 9.0, 50.0, 3.0, 6.5, 0.6, 1.5, 0.5, 250.0, 30.0, 2.5,
            listOf("1 rotli" to 32.0, "2 rotli" to 64.0, "3 rotli" to 96.0)),
        D("Bhakri", "bhakhri bhakri", 380.0, 9.0, 55.0, 14.0, 5.0, 0.8, 1.0, 3.0, 220.0, 30.0, 2.5,
            listOf("1 bhakri" to 60.0, "2 bhakri" to 120.0)),
        D("Thepla (methi)", "thepla methi", 330.0, 9.0, 45.0, 13.0, 6.0, 1.0, 1.5, 2.0, 300.0, 60.0, 3.0,
            listOf("1 thepla" to 40.0, "2 thepla" to 80.0, "3 thepla" to 120.0)),
        D("Paratha (plain)", "paratha parotha", 330.0, 7.0, 45.0, 14.0, 4.0, 0.8, 1.5, 4.0, 180.0, 25.0, 2.0,
            listOf("1 paratha" to 70.0, "2 paratha" to 140.0)),
        D("Puri", "puri poori", 380.0, 7.0, 45.0, 19.0, 3.0, 0.7, 1.0, 3.0, 120.0, 20.0, 1.8,
            listOf("1 puri" to 25.0, "3 puri" to 75.0, "5 puri" to 125.0)),
        D("Basmati rice (cooked)", "rice bhaat chawal basmati", 130.0, 2.7, 28.0, 0.3, 0.4, 0.0, 0.1, 0.1, 35.0, 10.0, 0.2,
            listOf("Small bowl" to 100.0, "Bowl" to 150.0, "Large plate" to 250.0)),
        D("Khichdi", "khichdi khichri moong dal rice", 130.0, 4.5, 20.0, 3.5, 2.0, 0.6, 0.5, 1.8, 150.0, 20.0, 1.0,
            listOf("Small bowl" to 150.0, "Bowl" to 250.0, "Large bowl" to 350.0)),
        D("Gujarati dal (toor)", "dal daal toor tuvar gujarati", 90.0, 4.5, 12.0, 2.5, 2.5, 0.8, 3.0, 1.0, 200.0, 25.0, 1.2,
            listOf("Small bowl" to 150.0, "Bowl" to 200.0, "Large bowl" to 300.0)),
        D("Dal tadka", "dal tadka daal yellow moong masoor", 110.0, 6.0, 13.0, 4.0, 3.0, 0.8, 1.0, 1.5, 250.0, 25.0, 1.5,
            listOf("Small bowl" to 150.0, "Bowl" to 200.0)),
        D("Kadhi (Gujarati)", "kadhi kadi", 70.0, 2.5, 7.0, 3.5, 0.5, 0.7, 4.0, 1.8, 120.0, 90.0, 0.4,
            listOf("Small bowl" to 150.0, "Bowl" to 200.0)),
        D("Bateta nu shaak (potato curry)", "bateta batata nu shaak shak sabzi potato aloo", 110.0, 2.0, 15.0, 5.0, 2.0, 0.8, 1.5, 0.6, 350.0, 15.0, 0.8,
            listOf("Small bowl" to 100.0, "Bowl" to 150.0, "Large bowl" to 200.0)),
        D("Mixed veg shaak", "mix veg shaak shak sabzi vegetable", 90.0, 2.5, 9.0, 5.0, 3.0, 0.7, 3.0, 0.6, 280.0, 30.0, 0.9,
            listOf("Small bowl" to 100.0, "Bowl" to 150.0)),
        D("Bhindi shaak (okra)", "bhindi bhinda okra shaak shak", 100.0, 2.2, 8.0, 7.0, 3.5, 0.7, 2.0, 0.8, 300.0, 80.0, 0.8,
            listOf("Small bowl" to 100.0, "Bowl" to 150.0)),
        D("Ringan / baingan bharta", "ringan ringna baingan bharta olo aubergine brinjal", 90.0, 2.0, 8.0, 6.0, 3.0, 0.7, 3.5, 0.7, 250.0, 15.0, 0.5,
            listOf("Small bowl" to 100.0, "Bowl" to 150.0)),
        D("Undhiyu", "undhiyu undhiya", 150.0, 4.0, 15.0, 8.0, 4.0, 0.9, 3.0, 1.0, 350.0, 50.0, 1.2,
            listOf("Bowl" to 150.0, "Large bowl" to 250.0)),
        D("Chana masala", "chana chole chickpea", 140.0, 7.0, 18.0, 5.0, 5.5, 0.9, 2.5, 0.7, 280.0, 45.0, 2.2,
            listOf("Small bowl" to 150.0, "Bowl" to 200.0)),
        D("Rajma", "rajma kidney bean", 125.0, 6.5, 16.0, 4.0, 5.0, 0.8, 2.0, 0.6, 330.0, 35.0, 2.0,
            listOf("Small bowl" to 150.0, "Bowl" to 200.0)),
        D("Moong usal / sprouted moong", "moong mag usal sprout sprouted salad", 100.0, 7.0, 14.0, 2.5, 4.0, 0.6, 2.0, 0.4, 250.0, 25.0, 1.5,
            listOf("Bowl" to 150.0, "Large bowl" to 250.0)),
        D("Palak paneer", "palak paneer spinach", 150.0, 8.0, 6.0, 11.0, 2.0, 0.8, 1.5, 5.0, 350.0, 200.0, 2.0,
            listOf("Small bowl" to 150.0, "Bowl" to 200.0)),
        D("Paneer tikka / bhurji", "paneer tikka bhurji", 260.0, 15.0, 6.0, 20.0, 1.0, 1.0, 2.5, 11.0, 150.0, 350.0, 0.4,
            listOf("50 g" to 50.0, "100 g" to 100.0, "150 g" to 150.0)),
        D("Dhokla", "dhokla khaman", 160.0, 6.0, 25.0, 4.0, 1.5, 1.2, 4.0, 0.5, 150.0, 40.0, 1.5,
            listOf("2 pieces" to 60.0, "4 pieces" to 120.0)),
        D("Handvo", "handvo handva", 200.0, 7.0, 25.0, 8.0, 3.0, 1.0, 2.0, 1.0, 220.0, 45.0, 1.6,
            listOf("1 slice" to 100.0, "2 slices" to 200.0)),
        D("Poha", "poha pauva batata poha", 160.0, 3.5, 27.0, 4.5, 1.5, 0.8, 2.0, 0.6, 150.0, 15.0, 2.0,
            listOf("Small plate" to 150.0, "Plate" to 200.0)),
        D("Upma", "upma uppuma", 150.0, 3.5, 22.0, 5.0, 1.5, 0.8, 1.0, 1.5, 100.0, 15.0, 1.0,
            listOf("Small plate" to 150.0, "Plate" to 200.0)),
        D("Idli", "idli idly", 135.0, 4.0, 28.0, 0.5, 1.5, 0.6, 0.5, 0.1, 80.0, 15.0, 0.6,
            listOf("1 idli" to 40.0, "2 idli" to 80.0, "4 idli" to 160.0)),
        D("Sambar", "sambar sambhar", 70.0, 3.5, 9.0, 2.5, 2.5, 0.8, 2.5, 0.4, 230.0, 30.0, 1.0,
            listOf("Small bowl" to 150.0, "Bowl" to 200.0)),
        D("Veg biryani / pulao", "biryani pulao pulav", 160.0, 4.0, 24.0, 5.5, 2.0, 0.9, 1.5, 1.5, 150.0, 20.0, 0.8,
            listOf("Small plate" to 200.0, "Plate" to 300.0)),
        D("Cucumber raita", "raita raitu kakdi cucumber", 60.0, 3.0, 4.0, 3.5, 0.3, 0.4, 3.5, 2.2, 150.0, 110.0, 0.1,
            listOf("Small bowl" to 100.0, "Bowl" to 150.0)),
        D("Dahi (plain yoghurt, whole milk)", "dahi curd yoghurt yogurt", 65.0, 3.5, 4.7, 3.5, 0.0, 0.1, 4.7, 2.3, 155.0, 120.0, 0.1,
            listOf("Small bowl" to 100.0, "Bowl" to 150.0)),
        D("Masala chai (milk, sugar)", "chai tea masala", 55.0, 1.8, 8.0, 1.7, 0.0, 0.05, 7.5, 1.1, 80.0, 60.0, 0.05,
            listOf("1 cup" to 200.0, "1 mug" to 300.0)),
        D("Papad (roasted)", "papad papadum poppadom", 370.0, 25.0, 60.0, 3.0, 10.0, 6.5, 1.0, 0.5, 900.0, 80.0, 6.0,
            listOf("1 papad" to 12.0, "2 papad" to 24.0)),
        D("Mango pickle (achaar)", "pickle achar athanu keri", 200.0, 1.0, 6.0, 19.0, 2.0, 7.0, 2.0, 2.5, 100.0, 20.0, 1.0,
            listOf("1 tsp" to 10.0, "1 tbsp" to 20.0)),
        D("Farsan (sev, chevdo, gathiya)", "farsan sev chevdo chevda gathiya namkeen bhujia", 540.0, 15.0, 45.0, 34.0, 6.0, 1.8, 2.0, 5.0, 400.0, 50.0, 4.0,
            listOf("Small bowl" to 30.0, "Bowl" to 60.0)),
    )

    private fun D.toProduct() = FoodProduct(
        barcode = null,
        name = name,
        brand = "",
        servingGrams = portions.getOrNull(portions.size / 2)?.second,
        servingLabel = null,
        per100 = buildMap<Nutrient, Double> {
            put(Nutrient.KCAL, kcal); put(Nutrient.PROTEIN, protein); put(Nutrient.CARBS, carbs); put(Nutrient.FAT, fat)
            put(Nutrient.FIBRE, fibre); put(Nutrient.SALT, salt); put(Nutrient.SUGARS, sugars); put(Nutrient.SAT_FAT, satFat)
            potassium?.let { put(Nutrient.POTASSIUM, it) }
            calcium?.let { put(Nutrient.CALCIUM, it) }
            iron?.let { put(Nutrient.IRON, it) }
        },
        source = "Home-cooked (typical)",
        portions = portions,
        note = "Typical homemade estimate — recipes vary",
    )

    val all: List<FoodProduct> by lazy { dishes.map { it.toProduct() } }

    fun search(query: String): List<FoodProduct> {
        val words = query.lowercase().split(" ", ",").filter { it.length >= 2 }
        if (words.isEmpty()) return emptyList()
        return dishes.filter { d ->
            val hay = (d.name + " " + d.aliases).lowercase()
            words.any { w -> hay.contains(w) }
        }.sortedByDescending { d ->
            val hay = (d.name + " " + d.aliases).lowercase()
            words.count { hay.contains(it) }
        }.map { it.toProduct() }
    }
}
