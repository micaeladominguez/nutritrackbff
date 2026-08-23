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
    val effectiveDate: LocalDate? = null,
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
    val effectiveDate: LocalDate?,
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

data class GoalValuesRequest(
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

data class GoalValuesResponse(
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

data class NutritionGoalPeriodRequest(
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val trainingWeekdays: List<Int> = emptyList(),
    val training: GoalValuesRequest,
    val base: GoalValuesRequest
)

data class NutritionGoalPeriodResponse(
    val id: UUID,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val trainingWeekdays: List<Int>,
    val training: GoalValuesResponse,
    val base: GoalValuesResponse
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

// ── Workout Plans ────────────────────────────────────────────────────

data class WorkoutIntervalRequest(
    val position: Int,
    val activity: String,
    val targetKind: String,
    val targetValue: Double
)

data class WorkoutPlanRequest(
    val name: String,
    val intervals: List<WorkoutIntervalRequest>
)

data class WorkoutIntervalResponse(
    val id: UUID,
    val position: Int,
    val activity: String,
    val targetKind: String,
    val targetValue: Double
)

data class WorkoutPlanResponse(
    val id: UUID,
    val name: String,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
    val archivedAt: LocalDateTime?,
    val intervals: List<WorkoutIntervalResponse>
)

// ── Workout Sessions ─────────────────────────────────────────────────

data class WorkoutIntervalResultRequest(
    val intervalIndex: Int,
    val activity: String,
    val targetKind: String,
    val targetValue: Double,
    val completedDistanceMeters: Double,
    val elapsedSeconds: Double,
    val completed: Boolean
)

data class WorkoutSessionRequest(
    val localId: UUID,
    val workoutPlanId: UUID? = null,
    val startedAt: LocalDateTime,
    val endedAt: LocalDateTime,
    val totalDurationSeconds: Double,
    val totalDistanceMeters: Double,
    val status: String,
    val intervals: List<WorkoutIntervalResultRequest>
)

data class WorkoutIntervalResultResponse(
    val id: UUID,
    val intervalIndex: Int,
    val activity: String,
    val targetKind: String,
    val targetValue: Double,
    val completedDistanceMeters: Double,
    val elapsedSeconds: Double,
    val completed: Boolean
)

data class WorkoutSessionSummaryResponse(
    val id: UUID,
    val localId: UUID,
    val workoutPlanId: UUID?,
    val startedAt: LocalDateTime,
    val endedAt: LocalDateTime,
    val totalDurationSeconds: Double,
    val totalDistanceMeters: Double,
    val status: String,
    val createdAt: LocalDateTime
)

data class WorkoutSessionResponse(
    val id: UUID,
    val localId: UUID,
    val workoutPlanId: UUID?,
    val startedAt: LocalDateTime,
    val endedAt: LocalDateTime,
    val totalDurationSeconds: Double,
    val totalDistanceMeters: Double,
    val status: String,
    val createdAt: LocalDateTime,
    val intervals: List<WorkoutIntervalResultResponse>
)
