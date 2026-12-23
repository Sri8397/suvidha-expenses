package com.just_sri.suvidha.expenses.domain

import java.util.Locale

private val CATEGORY_WORDS: Map<String, Set<String>> = mapOf(
    "food" to setOf("food", "dinner", "lunch", "breakfast", "brunch", "snack", "snacks", "chai", "tea", "coffee", "cafe", "pizza", "restaurant", "drinks"),
    "travel" to setOf("travel", "cab", "taxi", "auto", "uber", "ola", "bus", "train", "flight", "fuel", "petrol", "diesel", "parking", "toll", "trip"),
    "shopping" to setOf("shopping", "clothes", "shoes", "gift", "amazon", "flipkart", "mall"),
    "groceries" to setOf("grocery", "groceries", "vegetables", "veggies", "milk", "fruits", "ration"),
    "bills" to setOf("bill", "bills", "electricity", "water", "wifi", "internet", "recharge", "gas", "maintenance"),
    "household" to setOf("rent", "home", "household", "furniture", "cleaning"),
)

/** A split is saved without a category, so every phone reads one from its name; blank when no word matches. */
internal fun splitCategory(title: String): String {
    val words: List<String> = title.lowercase(Locale.ROOT).split(Regex("[^a-z]+"))
    return words.firstNotNullOfOrNull { word: String -> CATEGORY_WORDS.entries.firstOrNull { word in it.value }?.key }.orEmpty()
}
