package com.nutritrack.service

import com.nutritrack.dto.*
import com.nutritrack.model.*
import com.nutritrack.repository.*
import com.nutritrack.security.JwtUtils
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

// ── Auth Service ──────────────────────────────────────────────────────

@Service
class AuthService(
    private val userRepository: AppUserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtUtils: JwtUtils,
    private val goalsRepository: UserGoalsRepository
) {
    @Transactional
    fun register(req: RegisterRequest): AuthResponse {
        if (userRepository.existsByEmail(req.email))
            throw IllegalArgumentException("Email already registered")

        val user = userRepository.save(AppUser(
            email = req.email,
            password = passwordEncoder.encode(req.password),
            name = req.name
        ))

        // Create default goals
        goalsRepository.save(UserGoals(userId = user.id))

        val token = jwtUtils.generateToken(user.id, user.email)
        return AuthResponse(token, UserDto(user.id, user.name, user.email))
    }

    fun login(req: LoginRequest): AuthResponse {
        val user = userRepository.findByEmail(req.email)
            ?: throw IllegalArgumentException("Invalid email or password")

        if (!passwordEncoder.matches(req.password, user.password))
            throw IllegalArgumentException("Invalid email or password")

        val token = jwtUtils.generateToken(user.id, user.email)
        return AuthResponse(token, UserDto(user.id, user.name, user.email))
    }

    fun getUser(userId: UUID): UserDto {
        val user = userRepository.findById(userId).orElseThrow()
        return UserDto(user.id, user.name, user.email)
    }
}

// ── Food Service ──────────────────────────────────────────────────────

@Service
class FoodService(private val repo: FoodItemRepository) {

    fun getAll(): List<FoodResponse> =
        repo.findAllByOrderByName().map { it.toResponse() }

    fun getPage(page: Int, size: Int, query: String?): FoodPageResponse {
        val safePage = page.coerceAtLeast(0)
        val safeSize = size.coerceIn(1, 50)
        val pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Order.asc("name").ignoreCase()))
        val result = query
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { repo.findByNameContainingIgnoreCaseOrBrandContainingIgnoreCase(it, it, pageable) }
            ?: repo.findAll(pageable)

        return FoodPageResponse(
            items = result.content.map { it.toResponse() },
            page = result.number,
            size = result.size,
            totalItems = result.totalElements,
            totalPages = result.totalPages
        )
    }

    @Transactional
    fun create(userId: UUID, req: FoodRequest): FoodResponse {
        val food = repo.save(FoodItem(
            userId = userId, name = req.name, brand = req.brand,
            kcal = req.kcal, protein = req.protein, carbs = req.carbs,
            fats = req.fats, fiber = req.fiber, unit = req.unit
        ))
        return food.toResponse()
    }

    @Transactional
    fun update(id: UUID, req: FoodRequest): FoodResponse {
        val food = repo.findById(id).orElse(null)
            ?: throw NoSuchElementException("Food not found")
        food.apply {
            name = req.name; brand = req.brand; kcal = req.kcal
            protein = req.protein; carbs = req.carbs; fats = req.fats
            fiber = req.fiber; unit = req.unit
        }
        return repo.save(food).toResponse()
    }

    @Transactional
    fun delete(id: UUID) {
        val food = repo.findById(id).orElse(null)
            ?: throw NoSuchElementException("Food not found")
        repo.delete(food)
    }

    private fun FoodItem.toResponse() = FoodResponse(
        id, name, brand, kcal, protein, carbs, fats, fiber, unit
    )
}

// ── Recipe Service ────────────────────────────────────────────────────

@Service
class RecipeService(
    private val recipeRepo: RecipeRepository,
    private val foodRepo: FoodItemRepository
) {
    fun getAll(userId: UUID): List<RecipeResponse> =
        recipeRepo.findByUserIdOrderByName(userId).map { it.toResponse(foodRepo) }

    @Transactional
    fun create(userId: UUID, req: RecipeRequest): RecipeResponse {
        val recipe = Recipe(userId = userId, name = req.name, finalWeight = req.finalWeight, notes = req.notes, unit = req.unit)
        req.ingredients.forEach { ing ->
            recipe.ingredients.add(RecipeIngredient(recipe = recipe, foodItemId = ing.foodItemId, grams = ing.grams))
        }
        return recipeRepo.save(recipe).toResponse(foodRepo)
    }

    @Transactional
    fun update(userId: UUID, id: UUID, req: RecipeRequest): RecipeResponse {
        val recipe = recipeRepo.findByIdAndUserId(id, userId)
            ?: throw NoSuchElementException("Recipe not found")
        recipe.apply {
            name = req.name; finalWeight = req.finalWeight; notes = req.notes; unit = req.unit
            ingredients.clear()
            req.ingredients.forEach { ing ->
                ingredients.add(RecipeIngredient(recipe = recipe, foodItemId = ing.foodItemId, grams = ing.grams))
            }
        }
        return recipeRepo.save(recipe).toResponse(foodRepo)
    }

    @Transactional
    fun delete(userId: UUID, id: UUID) {
        val recipe = recipeRepo.findByIdAndUserId(id, userId)
            ?: throw NoSuchElementException("Recipe not found")
        recipeRepo.delete(recipe)
    }
}

fun Recipe.toResponse(foodRepo: FoodItemRepository): RecipeResponse {
    // Calculate nutrition per 100g from ingredients
    var totalKcal = 0.0; var totalProtein = 0.0
    var totalCarbs = 0.0; var totalFats = 0.0

    ingredients.forEach { ing ->
        val food = foodRepo.findById(ing.foodItemId).orElse(null) ?: return@forEach
        val factor = macroFactor(food, ing.grams)
        totalKcal += food.kcal * factor
        totalProtein += food.protein * factor
        totalCarbs += food.carbs * factor
        totalFats += food.fats * factor
    }

    val factor = if (unit == "unidad") 1.0 else if (finalWeight > 0) 100.0 / finalWeight else 0.0
    return RecipeResponse(
        id = id, name = name, finalWeight = finalWeight, notes = notes, unit = unit,
        ingredients = ingredients.map { RecipeIngredientResponse(it.foodItemId, it.grams) },
        kcalPer100g = totalKcal * factor,
        proteinPer100g = totalProtein * factor,
        carbsPer100g = totalCarbs * factor,
        fatsPer100g = totalFats * factor
    )
}

private fun macroFactor(food: FoodItem, amount: Double): Double =
    if (food.unit == "unidad") amount else amount / 100.0

// ── Daily Log Service ─────────────────────────────────────────────────

@Service
class DailyLogService(
    private val dailyLogRepo: DailyLogRepository,
    private val mealLogRepo: MealLogRepository,
    private val foodRepo: FoodItemRepository,
    private val recipeRepo: RecipeRepository
) {
    fun getOrCreate(userId: UUID, date: LocalDate): DailyLog =
        dailyLogRepo.findByUserIdAndDate(userId, date)
            ?: dailyLogRepo.save(DailyLog(userId = userId, date = date))

    fun getDailyLog(userId: UUID, date: LocalDate): DailyLogResponse {
        val log = getOrCreate(userId, date)
        val meals = mealLogRepo.findByDailyLogIdOrderByLoggedAt(log.id)
        return log.toResponse(meals)
    }

    @Transactional
    fun updateDailyLog(userId: UUID, date: LocalDate, req: UpdateDailyLogRequest): DailyLogResponse {
        val log = getOrCreate(userId, date)
        req.waterMl?.let { log.waterMl = it }
        req.hunger?.let { log.hunger = it }
        req.energy?.let { log.energy = it }
        req.digestion?.let { log.digestion = it }
        dailyLogRepo.save(log)
        val meals = mealLogRepo.findByDailyLogIdOrderByLoggedAt(log.id)
        return log.toResponse(meals)
    }

    @Transactional
    fun logMeal(userId: UUID, req: LogMealRequest): MealLogResponse {
        val date = req.date ?: LocalDate.now()
        val log = getOrCreate(userId, date)

        // Calculate macros
        val macros = when {
            req.foodItemId != null -> {
                val food = foodRepo.findById(req.foodItemId).orElse(null)
                    ?: throw NoSuchElementException("Food not found")
                val f = macroFactor(food, req.grams)
                MacroCalc(food.kcal * f, food.protein * f, food.carbs * f, food.fats * f, food.fiber * f)
            }
            req.recipeId != null -> {
                val recipe = recipeRepo.findByIdAndUserId(req.recipeId, userId)
                    ?: throw NoSuchElementException("Recipe not found")
                // compute recipe per 100g then scale
                var rKcal = 0.0; var rProt = 0.0; var rCarbs = 0.0; var rFats = 0.0
                recipe.ingredients.forEach { ing ->
                    val food = foodRepo.findById(ing.foodItemId).orElse(null) ?: return@forEach
                    val f = macroFactor(food, ing.grams)
                    rKcal += food.kcal * f; rProt += food.protein * f
                    rCarbs += food.carbs * f; rFats += food.fats * f
                }
                val baseFactor = if (recipe.unit == "unidad") 1.0 else if (recipe.finalWeight > 0) 100.0 / recipe.finalWeight else 0.0
                val amountFactor = if (recipe.unit == "unidad") req.grams else req.grams / 100.0
                MacroCalc(rKcal * baseFactor * amountFactor, rProt * baseFactor * amountFactor, rCarbs * baseFactor * amountFactor, rFats * baseFactor * amountFactor, 0.0)
            }
            else -> throw IllegalArgumentException("Must provide foodItemId or recipeId")
        }

        val mealLog = mealLogRepo.save(MealLog(
            dailyLogId = log.id, mealType = req.mealType,
            foodItemId = req.foodItemId, recipeId = req.recipeId,
            grams = req.grams, kcal = macros.kcal, protein = macros.protein,
            carbs = macros.carbs, fats = macros.fats, fiber = macros.fiber
        ))
        return mealLog.toResponse()
    }

    @Transactional
    fun deleteMealLog(userId: UUID, mealLogId: UUID) {
        // Verify ownership via daily log
        val today = LocalDate.now()
        // Get all daily logs for user in last 30 days and verify
        val logs = dailyLogRepo.findByUserIdAndDateBetweenOrderByDate(
            userId, today.minusDays(30), today.plusDays(1)
        )
        val logIds = logs.map { it.id }
        val meal = mealLogRepo.findByIdAndDailyLogIdIn(mealLogId, logIds)
            ?: throw NoSuchElementException("Meal not found")
        mealLogRepo.delete(meal)
    }

    private data class MacroCalc(val kcal: Double, val protein: Double, val carbs: Double, val fats: Double, val fiber: Double)

    private fun DailyLog.toResponse(meals: List<MealLog>) = DailyLogResponse(
        id = id, date = date, waterMl = waterMl,
        hunger = hunger, energy = energy, digestion = digestion,
        meals = meals.map { it.toResponse() },
        totals = MacroTotals(
            kcal = meals.sumOf { it.kcal },
            protein = meals.sumOf { it.protein },
            carbs = meals.sumOf { it.carbs },
            fats = meals.sumOf { it.fats },
            fiber = meals.sumOf { it.fiber }
        )
    )

    private fun MealLog.toResponse() = MealLogResponse(
        id, mealType, foodItemId, recipeId, grams, kcal, protein, carbs, fats, fiber, loggedAt
    )
}

// ── Measurements Service ──────────────────────────────────────────────

@Service
class MeasurementService(private val repo: MeasurementRepository) {

    fun getAll(userId: UUID): List<MeasurementResponse> =
        repo.findByUserIdOrderByDateDesc(userId).map { it.toResponse() }

    @Transactional
    fun upsert(userId: UUID, req: MeasurementRequest): MeasurementResponse {
        val date = req.date ?: LocalDate.now()
        val existing = repo.findByUserIdAndDate(userId, date)
        val measurement = (existing ?: Measurement(userId = userId, date = date)).apply {
            req.weight?.let { weight = it }
            req.waist?.let { waist = it }
            req.hips?.let { hips = it }
            req.thigh?.let { thigh = it }
            req.arm?.let { arm = it }
            req.underbust?.let { underbust = it }
        }
        return repo.save(measurement).toResponse()
    }

    private fun Measurement.toResponse() = MeasurementResponse(id, date, weight, waist, hips, thigh, arm, underbust)
}

// ── Goals Service ─────────────────────────────────────────────────────

@Service
class GoalsService(
    private val repo: UserGoalsRepository,
    private val historyRepo: UserGoalHistoryRepository,
    private val periodRepo: NutritionGoalPeriodRepository
) {

    fun get(userId: UUID, date: LocalDate? = null): GoalsResponse {
        val effectiveDate = date ?: LocalDate.now()
        val period = periodRepo
            .findTopByUserIdAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateDesc(
                userId,
                effectiveDate,
                effectiveDate
            )

        if (period != null) {
            return period.toGoalsResponse(effectiveDate)
        }

        val history = historyRepo.findTopByUserIdAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(userId, effectiveDate)

        if (history != null) {
            return history.toResponse()
        }

        val goals = repo.findByUserId(userId) ?: UserGoals(userId = userId)
        return goals.toResponse(effectiveDate = null)
    }

    @Transactional
    fun update(userId: UUID, req: GoalsRequest): GoalsResponse {
        validate(req)

        val effectiveDate = req.effectiveDate ?: LocalDate.now()
        val goals = repo.findByUserId(userId) ?: repo.save(UserGoals(userId = userId))
        goals.apply {
            kcal = req.kcal; maintenanceKcal = req.maintenanceKcal
            deficitKcal = req.deficitKcal; targetWeight = req.targetWeight
            protein = req.protein; carbs = req.carbs
            fats = req.fats; water = req.water; fiber = req.fiber
            updatedAt = LocalDateTime.now()
        }

        val history = historyRepo.findByUserIdAndEffectiveDate(userId, effectiveDate)
            ?: UserGoalHistory(
                userId = userId,
                effectiveDate = effectiveDate,
                kcal = req.kcal,
                protein = req.protein,
                carbs = req.carbs,
                fats = req.fats,
                water = req.water,
                fiber = req.fiber
            )

        history.apply {
            kcal = req.kcal; maintenanceKcal = req.maintenanceKcal
            deficitKcal = req.deficitKcal; targetWeight = req.targetWeight
            protein = req.protein; carbs = req.carbs
            fats = req.fats; water = req.water; fiber = req.fiber
            updatedAt = LocalDateTime.now()
        }

        repo.save(goals)
        return historyRepo.save(history).toResponse()
    }

    private fun validate(req: GoalsRequest) {
        require(req.kcal > 0) { "Calories must be greater than zero" }
        require(req.protein >= 0) { "Protein must be non-negative" }
        require(req.carbs >= 0) { "Carbs must be non-negative" }
        require(req.fats >= 0) { "Fats must be non-negative" }
        require(req.water >= 0) { "Water must be non-negative" }
        require(req.fiber >= 0) { "Fiber must be non-negative" }
    }

    private fun UserGoals.toResponse(effectiveDate: LocalDate?) = GoalsResponse(
        effectiveDate, kcal, maintenanceKcal, deficitKcal, targetWeight, protein, carbs, fats, water, fiber
    )

    private fun UserGoalHistory.toResponse() = GoalsResponse(
        effectiveDate, kcal, maintenanceKcal, deficitKcal, targetWeight, protein, carbs, fats, water, fiber
    )

    private fun NutritionGoalPeriod.toGoalsResponse(effectiveDate: LocalDate): GoalsResponse {
        val training = goalValuesFor(DAY_TYPE_TRAINING)
        val base = goalValuesFor(DAY_TYPE_BASE)
        val trainingDays = dayType(DAY_TYPE_TRAINING)
            ?.weekdays
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            ?: emptySet()
        val values = if (trainingDays.contains(effectiveDate.dayOfWeek.value)) training else base

        return values.toGoalsResponse(effectiveDate)
    }

    private fun GoalValuesResponse.toGoalsResponse(effectiveDate: LocalDate) = GoalsResponse(
        effectiveDate, kcal, maintenanceKcal, deficitKcal, targetWeight, protein, carbs, fats, water, fiber
    )
}

@Service
class NutritionGoalPeriodService(
    private val repo: NutritionGoalPeriodRepository
) {

    fun getAll(userId: UUID): List<NutritionGoalPeriodResponse> =
        repo.findByUserIdOrderByStartDateDesc(userId).map { it.toResponse() }

    @Transactional
    fun create(userId: UUID, req: NutritionGoalPeriodRequest): NutritionGoalPeriodResponse {
        validate(req)
        assertNoOverlap(userId, req.startDate, req.endDate)

        val period = NutritionGoalPeriod(
            userId = userId,
            name = req.name.trim(),
            startDate = req.startDate,
            endDate = req.endDate
        )
        period.applyGoalValues(req)

        return repo.save(period).toResponse()
    }

    @Transactional
    fun update(userId: UUID, id: UUID, req: NutritionGoalPeriodRequest): NutritionGoalPeriodResponse {
        validate(req)
        val period = repo.findByIdAndUserId(id, userId)
            ?: throw NoSuchElementException("Nutrition goal period not found")

        assertNoOverlap(userId, req.startDate, req.endDate, excludedId = id)

        period.applyRequest(req)
        return repo.save(period).toResponse()
    }

    @Transactional
    fun delete(userId: UUID, id: UUID) {
        val period = repo.findByIdAndUserId(id, userId)
            ?: throw NoSuchElementException("Nutrition goal period not found")

        repo.delete(period)
    }

    private fun validate(req: NutritionGoalPeriodRequest) {
        require(req.name.isNotBlank()) { "Period name is required" }
        require(!req.endDate.isBefore(req.startDate)) { "Period endDate must be on or after startDate" }
        validate(req.training)
        validate(req.base)

        val invalidWeekday = req.trainingWeekdays.firstOrNull { it !in 1..7 }
        require(invalidWeekday == null) { "trainingWeekdays must contain values from 1 to 7" }
    }

    private fun validate(values: GoalValuesRequest) {
        require(values.kcal > 0) { "Calories must be greater than zero" }
        require(values.protein >= 0) { "Protein must be non-negative" }
        require(values.carbs >= 0) { "Carbs must be non-negative" }
        require(values.fats >= 0) { "Fats must be non-negative" }
        require(values.water >= 0) { "Water must be non-negative" }
        require(values.fiber >= 0) { "Fiber must be non-negative" }
    }

    private fun assertNoOverlap(userId: UUID, startDate: LocalDate, endDate: LocalDate, excludedId: UUID? = null) {
        val overlaps = if (excludedId == null) {
            repo.findOverlapping(userId, startDate, endDate)
        } else {
            repo.findOverlappingExcluding(userId, startDate, endDate, excludedId)
        }

        if (overlaps.isNotEmpty()) {
            val period = overlaps.first()
            throw IllegalArgumentException(
                "Este período se pisa con ${period.name} (${period.startDate} al ${period.endDate})."
            )
        }
    }

    private fun NutritionGoalPeriod.applyRequest(req: NutritionGoalPeriodRequest) {
        name = req.name.trim()
        startDate = req.startDate
        endDate = req.endDate
        applyGoalValues(req)
        updatedAt = LocalDateTime.now()
    }

    private fun NutritionGoalPeriod.applyGoalValues(req: NutritionGoalPeriodRequest) {
        upsertGoalDayType(DAY_TYPE_TRAINING, req.trainingWeekdays.normalizedWeekdays(), req.training)
        upsertGoalDayType(DAY_TYPE_BASE, "", req.base)
        dayTypes.removeIf { it.type !in setOf(DAY_TYPE_TRAINING, DAY_TYPE_BASE) }
    }

    private fun NutritionGoalPeriod.upsertGoalDayType(
        type: String,
        weekdays: String,
        values: GoalValuesRequest
    ) {
        val dayType = dayType(type) ?: goalDayType(type, weekdays, values).also { dayTypes.add(it) }
        dayType.weekdays = weekdays
        dayType.updatedAt = LocalDateTime.now()
        dayType.applyGoalValues(values)
    }

    private fun NutritionGoalDayTypeConfig.applyGoalValues(values: GoalValuesRequest) {
        val nextValues = values.toGoalValues(this)
        val nextKeys = nextValues.map { it.key }.toSet()
        this.values.removeIf { it.key !in nextKeys }

        nextValues.forEach { nextValue ->
            val existing = this.values.firstOrNull { it.key == nextValue.key }
            if (existing == null) {
                this.values.add(nextValue)
            } else {
                existing.value = nextValue.value
                existing.unit = nextValue.unit
                existing.updatedAt = LocalDateTime.now()
            }
        }
    }

    private fun NutritionGoalPeriod.goalDayType(
        type: String,
        weekdays: String,
        values: GoalValuesRequest
    ): NutritionGoalDayTypeConfig {
        val dayType = NutritionGoalDayTypeConfig(
            period = this,
            type = type,
            weekdays = weekdays
        )
        dayType.values.addAll(values.toGoalValues(dayType))
        return dayType
    }

    private fun GoalValuesRequest.toGoalValues(dayType: NutritionGoalDayTypeConfig): List<NutritionGoalValue> =
        buildList {
            add(dayType.goalValue(KEY_KCAL, kcal, UNIT_KCAL))
            maintenanceKcal?.let { add(dayType.goalValue(KEY_MAINTENANCE_KCAL, it, UNIT_KCAL)) }
            deficitKcal?.let { add(dayType.goalValue(KEY_DEFICIT_KCAL, it, UNIT_KCAL)) }
            targetWeight?.let { add(dayType.goalValue(KEY_TARGET_WEIGHT, it, UNIT_KG)) }
            add(dayType.goalValue(KEY_PROTEIN, protein, UNIT_G))
            add(dayType.goalValue(KEY_CARBS, carbs, UNIT_G))
            add(dayType.goalValue(KEY_FATS, fats, UNIT_G))
            add(dayType.goalValue(KEY_WATER, water, UNIT_ML))
            add(dayType.goalValue(KEY_FIBER, fiber, UNIT_G))
        }

    private fun NutritionGoalDayTypeConfig.goalValue(key: String, value: Double, unit: String) =
        NutritionGoalValue(dayType = this, key = key, value = value, unit = unit)

    private fun NutritionGoalPeriod.toResponse() = NutritionGoalPeriodResponse(
        id = id,
        name = name,
        startDate = startDate,
        endDate = endDate,
        trainingWeekdays = dayType(DAY_TYPE_TRAINING)
            ?.weekdays
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?: emptyList(),
        training = goalValuesFor(DAY_TYPE_TRAINING),
        base = goalValuesFor(DAY_TYPE_BASE)
    )

    private fun List<Int>.normalizedWeekdays(): String =
        distinct()
            .sorted()
            .joinToString(",")
}

private const val DAY_TYPE_TRAINING = "training"
private const val DAY_TYPE_BASE = "base"
private const val KEY_KCAL = "kcal"
private const val KEY_MAINTENANCE_KCAL = "maintenance_kcal"
private const val KEY_DEFICIT_KCAL = "deficit_kcal"
private const val KEY_TARGET_WEIGHT = "target_weight"
private const val KEY_PROTEIN = "protein"
private const val KEY_CARBS = "carbs"
private const val KEY_FATS = "fats"
private const val KEY_WATER = "water"
private const val KEY_FIBER = "fiber"
private const val UNIT_KCAL = "kcal"
private const val UNIT_G = "g"
private const val UNIT_ML = "ml"
private const val UNIT_KG = "kg"

private fun NutritionGoalPeriod.dayType(type: String): NutritionGoalDayTypeConfig? =
    dayTypes.firstOrNull { it.type == type }

private fun NutritionGoalPeriod.goalValuesFor(type: String): GoalValuesResponse {
    val values = dayType(type)
        ?.values
        ?.associate { it.key to it.value }
        ?: emptyMap()

    return GoalValuesResponse(
        kcal = values.requiredGoalValue(KEY_KCAL, type),
        maintenanceKcal = values[KEY_MAINTENANCE_KCAL],
        deficitKcal = values[KEY_DEFICIT_KCAL],
        targetWeight = values[KEY_TARGET_WEIGHT],
        protein = values.requiredGoalValue(KEY_PROTEIN, type),
        carbs = values.requiredGoalValue(KEY_CARBS, type),
        fats = values.requiredGoalValue(KEY_FATS, type),
        water = values.requiredGoalValue(KEY_WATER, type),
        fiber = values.requiredGoalValue(KEY_FIBER, type)
    )
}

private fun Map<String, Double>.requiredGoalValue(key: String, type: String): Double =
    this[key] ?: throw IllegalStateException("Nutrition goal period is missing $key for $type")

// ── Week Service ──────────────────────────────────────────────────────

@Service
class WeekService(
    private val dailyLogRepo: DailyLogRepository,
    private val mealLogRepo: MealLogRepository,
    private val measurementRepo: MeasurementRepository
) {
    fun getWeek(userId: UUID, monday: LocalDate): List<WeekDayResponse> {
        val today = LocalDate.now()
        val dates = (0..6).map { monday.plusDays(it.toLong()) }

        val logs = dailyLogRepo.findByUserIdAndDateBetweenOrderByDate(userId, monday, monday.plusDays(6))
        val measurements = measurementRepo.findByUserIdOrderByDateDesc(userId)
            .filter { it.date in dates }
            .associateBy { it.date }

        val dayLabels = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")

        return dates.mapIndexed { i, date ->
            val log = logs.find { it.date == date }
            val meals = if (log != null) mealLogRepo.findByDailyLogIdOrderByLoggedAt(log.id) else emptyList()
            WeekDayResponse(
                date = date,
                dayLabel = dayLabels[i],
                kcal = meals.sumOf { it.kcal },
                protein = meals.sumOf { it.protein },
                weight = measurements[date]?.weight,
                isToday = date == today
            )
        }
    }
}

// ── Workout Plan Service ─────────────────────────────────────────────

@Service
class WorkoutPlanService(private val repo: WorkoutPlanRepository) {

    fun getAll(userId: UUID): List<WorkoutPlanResponse> =
        repo.findByUserIdAndArchivedAtIsNullOrderByUpdatedAtDesc(userId).map { it.toResponse() }

    @Transactional
    fun create(userId: UUID, req: WorkoutPlanRequest): WorkoutPlanResponse {
        validatePlan(req)
        val plan = WorkoutPlan(userId = userId, name = req.name.trim())
        replaceIntervals(plan, req.intervals)
        return repo.save(plan).toResponse()
    }

    @Transactional
    fun update(userId: UUID, id: UUID, req: WorkoutPlanRequest): WorkoutPlanResponse {
        validatePlan(req)
        val plan = repo.findByIdAndUserIdAndArchivedAtIsNull(id, userId)
            ?: throw NoSuchElementException("Workout plan not found")
        plan.name = req.name.trim()
        plan.updatedAt = LocalDateTime.now()
        replaceIntervals(plan, req.intervals)
        return repo.save(plan).toResponse()
    }

    @Transactional
    fun archive(userId: UUID, id: UUID) {
        val plan = repo.findByIdAndUserIdAndArchivedAtIsNull(id, userId)
            ?: throw NoSuchElementException("Workout plan not found")
        val now = LocalDateTime.now()
        plan.archivedAt = now
        plan.updatedAt = now
        repo.save(plan)
    }

    private fun validatePlan(req: WorkoutPlanRequest) {
        if (req.name.isBlank()) throw IllegalArgumentException("Workout plan name is required")
        if (req.intervals.isEmpty()) throw IllegalArgumentException("Workout plan must include at least one interval")
        req.intervals.forEach { validateInterval(it) }
    }

    private fun validateInterval(req: WorkoutIntervalRequest) {
        if (req.position < 0) throw IllegalArgumentException("Interval position must be greater than or equal to zero")
        parseWorkoutActivity(req.activity)
        parseWorkoutTargetKind(req.targetKind)
        if (req.targetValue <= 0) throw IllegalArgumentException("Interval targetValue must be greater than zero")
    }

    private fun replaceIntervals(plan: WorkoutPlan, intervals: List<WorkoutIntervalRequest>) {
        plan.intervals.clear()
        intervals.sortedBy { it.position }.forEach { interval ->
            plan.intervals.add(
                WorkoutInterval(
                    workoutPlan = plan,
                    position = interval.position,
                    activity = parseWorkoutActivity(interval.activity),
                    targetKind = parseWorkoutTargetKind(interval.targetKind),
                    targetValue = interval.targetValue
                )
            )
        }
    }

    private fun WorkoutPlan.toResponse() = WorkoutPlanResponse(
        id = id,
        name = name,
        createdAt = createdAt,
        updatedAt = updatedAt,
        archivedAt = archivedAt,
        intervals = intervals.sortedBy { it.position }.map { interval ->
            WorkoutIntervalResponse(
                id = interval.id,
                position = interval.position,
                activity = interval.activity.name,
                targetKind = interval.targetKind.name,
                targetValue = interval.targetValue
            )
        }
    )
}

// ── Workout Session Service ──────────────────────────────────────────

@Service
class WorkoutSessionService(
    private val sessionRepo: WorkoutSessionRepository,
    private val planRepo: WorkoutPlanRepository
) {

    fun getAll(userId: UUID): List<WorkoutSessionSummaryResponse> =
        sessionRepo.findByUserIdOrderByStartedAtDesc(userId).map { it.toSummaryResponse() }

    fun get(userId: UUID, id: UUID): WorkoutSessionResponse =
        (sessionRepo.findByIdAndUserId(id, userId)
            ?: throw NoSuchElementException("Workout session not found")).toResponse()

    @Transactional
    fun create(userId: UUID, req: WorkoutSessionRequest): WorkoutSessionResponse {
        sessionRepo.findByUserIdAndLocalId(userId, req.localId)?.let {
            return it.toResponse()
        }

        validateSession(userId, req)
        val session = WorkoutSession(
            userId = userId,
            workoutPlanId = req.workoutPlanId,
            localId = req.localId,
            startedAt = req.startedAt,
            endedAt = req.endedAt,
            totalDurationSeconds = req.totalDurationSeconds,
            totalDistanceMeters = req.totalDistanceMeters,
            status = parseWorkoutSessionStatus(req.status)
        )
        req.intervals.sortedBy { it.intervalIndex }.forEach { interval ->
            session.intervalResults.add(
                WorkoutIntervalResult(
                    workoutSession = session,
                    intervalIndex = interval.intervalIndex,
                    activity = parseWorkoutActivity(interval.activity),
                    targetKind = parseWorkoutTargetKind(interval.targetKind),
                    targetValue = interval.targetValue,
                    completedDistanceMeters = interval.completedDistanceMeters,
                    elapsedSeconds = interval.elapsedSeconds,
                    completed = interval.completed
                )
            )
        }

        return sessionRepo.save(session).toResponse()
    }

    private fun validateSession(userId: UUID, req: WorkoutSessionRequest) {
        req.workoutPlanId?.let { planId ->
            if (!planRepo.existsByIdAndUserId(planId, userId)) {
                throw NoSuchElementException("Workout plan not found")
            }
        }
        if (req.endedAt.isBefore(req.startedAt)) throw IllegalArgumentException("endedAt must be after startedAt")
        if (req.totalDurationSeconds < 0) throw IllegalArgumentException("totalDurationSeconds must be greater than or equal to zero")
        if (req.totalDistanceMeters < 0) throw IllegalArgumentException("totalDistanceMeters must be greater than or equal to zero")
        parseWorkoutSessionStatus(req.status)
        req.intervals.forEach { validateIntervalResult(it) }
    }

    private fun validateIntervalResult(req: WorkoutIntervalResultRequest) {
        if (req.intervalIndex < 0) throw IllegalArgumentException("intervalIndex must be greater than or equal to zero")
        parseWorkoutActivity(req.activity)
        parseWorkoutTargetKind(req.targetKind)
        if (req.targetValue <= 0) throw IllegalArgumentException("targetValue must be greater than zero")
        if (req.completedDistanceMeters < 0) throw IllegalArgumentException("completedDistanceMeters must be greater than or equal to zero")
        if (req.elapsedSeconds < 0) throw IllegalArgumentException("elapsedSeconds must be greater than or equal to zero")
    }

    private fun WorkoutSession.toSummaryResponse() = WorkoutSessionSummaryResponse(
        id = id,
        localId = localId,
        workoutPlanId = workoutPlanId,
        startedAt = startedAt,
        endedAt = endedAt,
        totalDurationSeconds = totalDurationSeconds,
        totalDistanceMeters = totalDistanceMeters,
        status = status.name,
        createdAt = createdAt
    )

    private fun WorkoutSession.toResponse() = WorkoutSessionResponse(
        id = id,
        localId = localId,
        workoutPlanId = workoutPlanId,
        startedAt = startedAt,
        endedAt = endedAt,
        totalDurationSeconds = totalDurationSeconds,
        totalDistanceMeters = totalDistanceMeters,
        status = status.name,
        createdAt = createdAt,
        intervals = intervalResults.sortedBy { it.intervalIndex }.map { interval ->
            WorkoutIntervalResultResponse(
                id = interval.id,
                intervalIndex = interval.intervalIndex,
                activity = interval.activity.name,
                targetKind = interval.targetKind.name,
                targetValue = interval.targetValue,
                completedDistanceMeters = interval.completedDistanceMeters,
                elapsedSeconds = interval.elapsedSeconds,
                completed = interval.completed
            )
        }
    )
}

private fun parseWorkoutActivity(value: String): WorkoutActivity =
    enumValueOf(value.trim().uppercase())

private fun parseWorkoutTargetKind(value: String): WorkoutTargetKind =
    enumValueOf(value.trim().uppercase())

private fun parseWorkoutSessionStatus(value: String): WorkoutSessionStatus =
    enumValueOf(value.trim().uppercase())
