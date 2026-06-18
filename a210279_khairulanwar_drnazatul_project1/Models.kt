package com.example.a210279_khairulanwar_drnazatul_project1

import java.util.UUID

// ── Navigation ──
sealed class Screen(val route: String) {
    object ProfileSetup : Screen("profile_setup")
    object Home : Screen("home")
    object Scan : Screen("scan?barcode={barcode}") {
        fun createRoute(barcode: String? = null) = if (barcode != null) "scan?barcode=$barcode" else "scan"
    }
    object ProductList : Screen("product_list")
    object ProductDetail : Screen("product_detail")
    object EditProfile : Screen("edit_profile/{editType}") {
        fun createRoute(editType: String) = "edit_profile/$editType"
    }
}

// ── Profile Data ──
data class UserProfile(
    val name: String = "",
    val skinType: String = "",
    val skinCondition: String = "",
    val hairCondition: String = "",
    val bodyCondition: String = "",
    val allergens: String = "",
    val dietType: String = "",
    val bannedIngredients: String = "",
    val safeIngredients: String = ""
)

// ── Product & AI Data ──
data class Product(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val barcode: String = "N/A",
    val category: String,
    val ingredients: String,
    val healthScore: Int = 0,
    val isSafe: Boolean = true,
    val scoreLabel: String = "",
    val safetyNote: String = "",
    val dateScanned: String = "",
    val foundBannedList: List<String> = emptyList(),
    val foundAllergenList: List<String> = emptyList(),
    val ingredientDetails: List<IngredientDetail> = emptyList(),
    val alternatives: List<String> = emptyList(),
    val aiSummary: String = "",
    val alerts: List<String> = emptyList()
)

data class IngredientDetail(
    val name: String,
    val riskLevel: RiskLevel,
    val description: String
)

enum class RiskLevel { SAFE, LOW, MODERATE, HIGH }
data class ChatMessage(val role: String, val content: String)

data class ScanResult(
    val success: Boolean,
    val found: Boolean = true,
    val productName: String = "",
    val category: String = "",
    val ingredients: String = ""
)

sealed class AddProductResult {
    object Success : AddProductResult()
    object AlreadyExists : AddProductResult()
}

// ── UI Selection Constants (Fixes ProfileSetupScreen Errors) ──
val SKIN_TYPES = listOf("Normal", "Oily", "Dry", "Combination", "Sensitive")

val SKIN_CONDITIONS = listOf(
    "Acne-prone", "Eczema", "Psoriasis", "Rosacea",
    "Hyperpigmentation", "Fine Lines", "Large Pores", "Dullness"
)

val HAIR_CONDITIONS = listOf(
    "Dandruff", "Hair Loss", "Dry Scalp", "Oily Scalp",
    "Frizzy", "Damaged", "Color-treated"
)

val BODY_CONDITIONS = listOf(
    "Sensitive Skin", "Sunburn", "Scarring", "Stretch Marks",
    "Dryness", "Sweaty Pores"
)

val ALLERGEN_OPTIONS = listOf(
    "Fragrance", "Parabens", "Sulfates", "Silicones",
    "Peanuts", "Dairy", "Gluten", "Soy", "Eggs"
)

val DIET_OPTIONS = listOf(
    "Vegan", "Vegetarian", "Halal", "Gluten-Free", "Dairy-Free", "Keto"
)