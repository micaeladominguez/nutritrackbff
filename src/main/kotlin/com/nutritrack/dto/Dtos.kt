package com.nutritrack.dto

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

// ── Auth ─────────────────────────────────────────────────────────────

data class RegisterRequest(val name: String, val email: String, val password: String)
data class LoginRequest(val email: String, val password: String)
data class AuthResponse(val token: String, val user: UserDto)
data class UserDto(val id: UUID, val name: String, val email: String)

// ── Foods ─────────────────────────────────────────────────────────────

data class FoodRequest(
    val name: String,
    val brand: String? = null,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fats: Double,
    val fiber: Double = 0.0,
    val unit: String = "g"
)

data class FoodResponse(
    val id: UUID,
    val name: String,
    val brand: String?,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fats: Double,
    val fiber: Double,
    val unit: String
)

data class FoodPageResponse(
    val items: List<FoodResponse>,
    val page: Int,
    val size: Int,
    val totalItems: Long,
    val totalPages: Int
)

// ── Recipes ───────────────────────────────────────────────────────────

data class RecipeIngredientRequest(val foodItemId: UUID, val grams: Double)
data class RecipeRequest(
    val name: String,
    val finalWeight: Double,
    val notes: String = "",
    val unit: String = "g",
    val ingredients: List<RecipeIngredientRequest>
)

data class RecipeIngredientResponse(val foodItemId: UUID, val grams: Double)
data class RecipeResponse(
    val id: UUID,
    val name: String,
    val finalWeight: Double,
    val notes: String,
    val unit: String,
    val ingredients: List<RecipeIngredientResponse>,
    // computed
    val kcalPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatsPer100g: Double
)

// ── Meals ─────────────────────────────────────────────────────────────

data class LogMealRequest(
    val mealType: String,
    val foodItemId: UUID? = null,
    val recipeId: UUID? = null,
    val grams: Double,
    val date: LocalDate? = null
)

data class MealLogResponse(
    val id: UUID,
    val mealType: String,
    val foodItemId: UUID?,
    val recipeId: UUID?,
    val grams: Double,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fats: Double,
    val fiber: Double,
    val loggedAt: LocalDateTime
)

// ── Daily Log ─────────────────────────────────────────────────────────

data class DailyLogResponse(
    val id: UUID,
    val date: LocalDate,
    val waterMl: Double,
    val hunger: Int?,
    val energy: Int?,
    val digestion: String,
    val meals: List<MealLogResponse>,
    val totals: MacroTotals
)

data class MacroTotals(
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fats: Double,
    val fiber: Double
)

data class UpdateDailyLogRequest(
    val waterMl: Double? = null,
    val hunger: Int? = null,
    val energy: Int? = null,
    val digestion: String? = null
)

// ── Measurements ──────────────────────────────────────────────────────

data class MeasurementRequest(
    val date: LocalDate? = null,
    val weight: Double? = null,
    val waist: Double? = null,
    val hips: Double? = null,
    val thigh: Double? = null,
    val arm: Double? = null,
    val underbust: Double? = null
)

data class MeasurementResponse(
    val id: UUID,
    val date: LocalDate,
    val weight: Double?,
    val waist: Double?,
    val hips: Double?,
    val thigh: Double?,
    val arm: Double?,
    val underbust: Double?
)

// ── Goals ─────────────────────────────────────────────────────────────

data class GoalsRequest(
    val kcal: Double,
    val maintenanceKcal: Double? = null,
    val deficitKcal: Double? = null,
    val targetWeight: Double? = null,
    val protein: Double,
    val carbs: Double,
    val fats: Double,
    val water: Double,
    val fiber: Double
)

data class GoalsResponse(
    val kcal: Double,
    val maintenanceKcal: Double?,
    val deficitKcal: Double?,
    val targetWeight: Double?,
    val protein: Double,
    val carbs: Double,
    val fats: Double,
    val water: Double,
    val fiber: Double
)

// ── Week ──────────────────────────────────────────────────────────────

data class WeekDayResponse(
    val date: LocalDate,
    val dayLabel: String,
    val kcal: Double,
    val protein: Double,
    val weight: Double?,
    val isToday: Boolean
)
