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
