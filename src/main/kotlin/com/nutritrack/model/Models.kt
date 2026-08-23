package com.nutritrack.model

import jakarta.persistence.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "profiles")
data class Profile(
    @Id val id: UUID,
    @Column(nullable = false) var name: String,
    @Column(name = "updated_at") val updatedAt: LocalDateTime = LocalDateTime.now()
)

@Entity
@Table(name = "food_items")
data class FoodItem(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) val userId: UUID,
    @Column(nullable = false) var name: String,
    var brand: String? = null,
    @Column(nullable = false) var kcal: Double,
    @Column(nullable = false) var protein: Double,
    @Column(nullable = false) var carbs: Double,
    @Column(nullable = false) var fats: Double,
    @Column(nullable = false) var fiber: Double = 0.0,
    @Column(nullable = false) var unit: String = "g",
    @Column(name = "created_at") val createdAt: LocalDateTime = LocalDateTime.now()
)

@Entity
@Table(name = "recipes")
data class Recipe(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) val userId: UUID,
    @Column(nullable = false) var name: String,
    @Column(name = "final_weight", nullable = false) var finalWeight: Double,
    var notes: String = "",
    @Column(nullable = false) var unit: String = "g",
    @Column(name = "created_at") val createdAt: LocalDateTime = LocalDateTime.now(),
    @OneToMany(mappedBy = "recipe", cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
    val ingredients: MutableList<RecipeIngredient> = mutableListOf()
)

@Entity
@Table(name = "recipe_ingredients")
data class RecipeIngredient(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipe_id", nullable = false)
    val recipe: Recipe,
    @Column(name = "food_item_id", nullable = false) val foodItemId: UUID,
    @Column(nullable = false) var grams: Double
)

@Entity
@Table(name = "daily_logs")
data class DailyLog(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) val userId: UUID,
    @Column(nullable = false) val date: LocalDate,
    @Column(name = "water_ml") var waterMl: Double = 0.0,
    var hunger: Int? = null,
    var energy: Int? = null,
    var digestion: String = ""
)

@Entity
@Table(name = "meal_logs")
data class MealLog(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @Column(name = "daily_log_id", nullable = false) val dailyLogId: UUID,
    @Column(name = "meal_type", nullable = false) val mealType: String,
    @Column(name = "food_item_id") val foodItemId: UUID? = null,
    @Column(name = "recipe_id") val recipeId: UUID? = null,
    @Column(nullable = false) val grams: Double,
    @Column(nullable = false) val kcal: Double,
    @Column(nullable = false) val protein: Double,
    @Column(nullable = false) val carbs: Double,
    @Column(nullable = false) val fats: Double,
    @Column(nullable = false) val fiber: Double,
    @Column(name = "logged_at") val loggedAt: LocalDateTime = LocalDateTime.now()
)

@Entity
@Table(name = "measurements")
data class Measurement(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) val userId: UUID,
    @Column(nullable = false) val date: LocalDate,
    var weight: Double? = null,
    var waist: Double? = null,
    var hips: Double? = null,
    var thigh: Double? = null,
    var arm: Double? = null,
    var underbust: Double? = null,
    @Column(name = "created_at") val createdAt: LocalDateTime = LocalDateTime.now()
)

@Entity
@Table(name = "user_goals")
data class UserGoals(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) val userId: UUID,
    var kcal: Double = 2400.0,
    @Column(name = "maintenance_kcal") var maintenanceKcal: Double? = null,
    @Column(name = "deficit_kcal") var deficitKcal: Double? = null,
    @Column(name = "target_weight") var targetWeight: Double? = null,
    var protein: Double = 180.0,
    var carbs: Double = 260.0,
    var fats: Double = 75.0,
    var water: Double = 3000.0,
    var fiber: Double = 30.0,
    @Column(name = "updated_at") var updatedAt: LocalDateTime = LocalDateTime.now()
)

@Entity
@Table(
    name = "user_goal_history",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uk_user_goal_history_user_effective_date",
            columnNames = ["user_id", "effective_date"]
        )
    ]
)
data class UserGoalHistory(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) val userId: UUID,
    @Column(name = "effective_date", nullable = false) val effectiveDate: LocalDate,
    var kcal: Double,
    @Column(name = "maintenance_kcal") var maintenanceKcal: Double? = null,
    @Column(name = "deficit_kcal") var deficitKcal: Double? = null,
    @Column(name = "target_weight") var targetWeight: Double? = null,
    var protein: Double,
    var carbs: Double,
    var fats: Double,
    var water: Double,
    var fiber: Double,
    @Column(name = "created_at") val createdAt: LocalDateTime = LocalDateTime.now(),
    @Column(name = "updated_at") var updatedAt: LocalDateTime = LocalDateTime.now()
)

@Entity
@Table(name = "nutrition_goal_periods")
data class NutritionGoalPeriod(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) val userId: UUID,
    @Column(nullable = false) var name: String,
    @Column(name = "start_date", nullable = false) var startDate: LocalDate,
    @Column(name = "end_date", nullable = false) var endDate: LocalDate,
    @Column(name = "created_at") val createdAt: LocalDateTime = LocalDateTime.now(),
    @Column(name = "updated_at") var updatedAt: LocalDateTime = LocalDateTime.now(),
    @OneToMany(mappedBy = "period", cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
    val dayTypes: MutableList<NutritionGoalDayTypeConfig> = mutableListOf()
)

@Entity
@Table(
    name = "nutrition_goal_day_types",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uk_nutrition_goal_day_types_period_type",
            columnNames = ["period_id", "type"]
        )
    ]
)
data class NutritionGoalDayTypeConfig(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "period_id", nullable = false)
    val period: NutritionGoalPeriod,
    @Column(nullable = false) var type: String,
    @Column(nullable = false) var weekdays: String = "",
    @Column(name = "created_at") val createdAt: LocalDateTime = LocalDateTime.now(),
    @Column(name = "updated_at") var updatedAt: LocalDateTime = LocalDateTime.now(),
    @OneToMany(mappedBy = "dayType", cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
    val values: MutableList<NutritionGoalValue> = mutableListOf()
)

@Entity
@Table(
    name = "nutrition_goal_values",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uk_nutrition_goal_values_day_type_key",
            columnNames = ["day_type_id", "key"]
        )
    ]
)
data class NutritionGoalValue(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "day_type_id", nullable = false)
    val dayType: NutritionGoalDayTypeConfig,
    @Column(nullable = false) var key: String,
    @Column(nullable = false) var value: Double,
    @Column(nullable = false) var unit: String,
    @Column(name = "created_at") val createdAt: LocalDateTime = LocalDateTime.now(),
    @Column(name = "updated_at") var updatedAt: LocalDateTime = LocalDateTime.now()
)

enum class WorkoutActivity {
    RUN,
    WALK,
    EASY_RUN
}

enum class WorkoutTargetKind {
    DISTANCE,
    TIME
}

enum class WorkoutSessionStatus {
    COMPLETED,
    ENDED_EARLY
}

@Entity
@Table(name = "workout_plans")
data class WorkoutPlan(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) val userId: UUID,
    @Column(nullable = false) var name: String,
    @Column(name = "created_at") val createdAt: LocalDateTime = LocalDateTime.now(),
    @Column(name = "updated_at") var updatedAt: LocalDateTime = LocalDateTime.now(),
    @Column(name = "archived_at") var archivedAt: LocalDateTime? = null,
    @OneToMany(mappedBy = "workoutPlan", cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
    val intervals: MutableList<WorkoutInterval> = mutableListOf()
)

@Entity
@Table(name = "workout_intervals")
data class WorkoutInterval(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_plan_id", nullable = false)
    val workoutPlan: WorkoutPlan,
    @Column(nullable = false) var position: Int,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false) var activity: WorkoutActivity,
    @Enumerated(EnumType.STRING)
    @Column(name = "target_kind", nullable = false) var targetKind: WorkoutTargetKind,
    @Column(name = "target_value", nullable = false) var targetValue: Double
)

@Entity
@Table(
    name = "workout_sessions",
    uniqueConstraints = [UniqueConstraint(name = "uk_workout_sessions_user_local", columnNames = ["user_id", "local_id"])]
)
data class WorkoutSession(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) val userId: UUID,
    @Column(name = "workout_plan_id") val workoutPlanId: UUID? = null,
    @Column(name = "local_id", nullable = false) val localId: UUID,
    @Column(name = "started_at", nullable = false) val startedAt: LocalDateTime,
    @Column(name = "ended_at", nullable = false) val endedAt: LocalDateTime,
    @Column(name = "total_duration_seconds", nullable = false) val totalDurationSeconds: Double,
    @Column(name = "total_distance_meters", nullable = false) val totalDistanceMeters: Double,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false) val status: WorkoutSessionStatus,
    @Column(name = "created_at") val createdAt: LocalDateTime = LocalDateTime.now(),
    @OneToMany(mappedBy = "workoutSession", cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
    val intervalResults: MutableList<WorkoutIntervalResult> = mutableListOf()
)

@Entity
@Table(name = "workout_interval_results")
data class WorkoutIntervalResult(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_session_id", nullable = false)
    val workoutSession: WorkoutSession,
    @Column(name = "interval_index", nullable = false) val intervalIndex: Int,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false) val activity: WorkoutActivity,
    @Enumerated(EnumType.STRING)
    @Column(name = "target_kind", nullable = false) val targetKind: WorkoutTargetKind,
    @Column(name = "target_value", nullable = false) val targetValue: Double,
    @Column(name = "completed_distance_meters", nullable = false) val completedDistanceMeters: Double,
    @Column(name = "elapsed_seconds", nullable = false) val elapsedSeconds: Double,
    @Column(nullable = false) val completed: Boolean
)
