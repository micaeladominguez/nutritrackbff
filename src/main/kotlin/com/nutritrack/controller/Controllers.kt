package com.nutritrack.controller

import com.nutritrack.dto.*
import com.nutritrack.security.currentUserId
import com.nutritrack.service.*
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDate
import java.util.UUID

// ── Auth ──────────────────────────────────────────────────────────────

@RestController
@RequestMapping("/api/auth")
class AuthController(private val authService: AuthService) {

    @PostMapping("/register")
    fun register(@RequestBody req: RegisterRequest): ResponseEntity<AuthResponse> =
        ResponseEntity.status(HttpStatus.CREATED).body(authService.register(req))

    @PostMapping("/login")
    fun login(@RequestBody req: LoginRequest): ResponseEntity<AuthResponse> =
        ResponseEntity.ok(authService.login(req))

    @GetMapping("/me")
    fun me(): ResponseEntity<UserDto> =
        ResponseEntity.ok(authService.getUser(currentUserId()))
}

// ── Foods ─────────────────────────────────────────────────────────────

@RestController
@RequestMapping("/api/foods")
class FoodController(private val foodService: FoodService) {

    @GetMapping
    fun getAll(): List<FoodResponse> = foodService.getAll()

    @GetMapping("/page")
    fun getPage(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "8") size: Int,
        @RequestParam(required = false) q: String?
    ): FoodPageResponse = foodService.getPage(page, size, q)

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@RequestBody req: FoodRequest): FoodResponse =
        foodService.create(currentUserId(), req)

    @PutMapping("/{id}")
    fun update(@PathVariable id: UUID, @RequestBody req: FoodRequest): FoodResponse =
        foodService.update(id, req)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: UUID) = foodService.delete(id)
}

// ── Recipes ───────────────────────────────────────────────────────────

@RestController
@RequestMapping("/api/recipes")
class RecipeController(private val recipeService: RecipeService) {

    @GetMapping
    fun getAll(): List<RecipeResponse> = recipeService.getAll(currentUserId())

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@RequestBody req: RecipeRequest): RecipeResponse =
        recipeService.create(currentUserId(), req)

    @PutMapping("/{id}")
    fun update(@PathVariable id: UUID, @RequestBody req: RecipeRequest): RecipeResponse =
        recipeService.update(currentUserId(), id, req)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: UUID) = recipeService.delete(currentUserId(), id)
}

// ── Daily Log ─────────────────────────────────────────────────────────

@RestController
@RequestMapping("/api/log")
class DailyLogController(private val dailyLogService: DailyLogService) {

    @GetMapping
    fun getToday(): DailyLogResponse =
        dailyLogService.getDailyLog(currentUserId(), LocalDate.now())

    @GetMapping("/{date}")
    fun getByDate(
        @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate
    ): DailyLogResponse = dailyLogService.getDailyLog(currentUserId(), date)

    @PatchMapping("/{date}")
    fun update(
        @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate,
        @RequestBody req: UpdateDailyLogRequest
    ): DailyLogResponse = dailyLogService.updateDailyLog(currentUserId(), date, req)

    @PostMapping("/meals")
    @ResponseStatus(HttpStatus.CREATED)
    fun logMeal(@RequestBody req: LogMealRequest): MealLogResponse =
        dailyLogService.logMeal(currentUserId(), req)

    @DeleteMapping("/meals/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteMeal(@PathVariable id: UUID) = dailyLogService.deleteMealLog(currentUserId(), id)
}

// ── Measurements ──────────────────────────────────────────────────────

@RestController
@RequestMapping("/api/measurements")
class MeasurementController(private val measurementService: MeasurementService) {

    @GetMapping
    fun getAll(): List<MeasurementResponse> = measurementService.getAll(currentUserId())

    @PostMapping
    fun upsert(@RequestBody req: MeasurementRequest): MeasurementResponse =
        measurementService.upsert(currentUserId(), req)
}

// ── Goals ─────────────────────────────────────────────────────────────

@RestController
@RequestMapping("/api/goals")
class GoalsController(private val goalsService: GoalsService) {

    @GetMapping
    fun get(
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        date: LocalDate?
    ): GoalsResponse = goalsService.get(currentUserId(), date)

    @PutMapping
    fun update(@RequestBody req: GoalsRequest): GoalsResponse =
        goalsService.update(currentUserId(), req)
}

@RestController
@RequestMapping("/api/goals/periods")
class NutritionGoalPeriodController(private val nutritionGoalPeriodService: NutritionGoalPeriodService) {

    @GetMapping
    fun getAll(): List<NutritionGoalPeriodResponse> =
        nutritionGoalPeriodService.getAll(currentUserId())

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@RequestBody req: NutritionGoalPeriodRequest): NutritionGoalPeriodResponse =
        nutritionGoalPeriodService.create(currentUserId(), req)

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: UUID,
        @RequestBody req: NutritionGoalPeriodRequest
    ): NutritionGoalPeriodResponse =
        nutritionGoalPeriodService.update(currentUserId(), id, req)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: UUID) =
        nutritionGoalPeriodService.delete(currentUserId(), id)
}

// ── Week ──────────────────────────────────────────────────────────────

@RestController
@RequestMapping("/api/week")
class WeekController(private val weekService: WeekService) {

    @GetMapping
    fun getWeek(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) monday: LocalDate?
    ): List<WeekDayResponse> {
        val mondayDate = monday ?: LocalDate.now().let { today ->
            val dayOfWeek = today.dayOfWeek.value
            today.minusDays((dayOfWeek - 1).toLong())
        }
        return weekService.getWeek(currentUserId(), mondayDate)
    }
}

// ── Workout Plans ────────────────────────────────────────────────────

@RestController
@RequestMapping("/api/workout-plans")
class WorkoutPlanController(private val workoutPlanService: WorkoutPlanService) {

    @GetMapping
    fun getAll(): List<WorkoutPlanResponse> =
        workoutPlanService.getAll(currentUserId())

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@RequestBody req: WorkoutPlanRequest): WorkoutPlanResponse =
        workoutPlanService.create(currentUserId(), req)

    @PutMapping("/{id}")
    fun update(@PathVariable id: UUID, @RequestBody req: WorkoutPlanRequest): WorkoutPlanResponse =
        workoutPlanService.update(currentUserId(), id, req)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun archive(@PathVariable id: UUID) =
        workoutPlanService.archive(currentUserId(), id)
}

// ── Workout Sessions ─────────────────────────────────────────────────

@RestController
@RequestMapping("/api/workout-sessions")
class WorkoutSessionController(private val workoutSessionService: WorkoutSessionService) {

    @GetMapping
    fun getAll(): List<WorkoutSessionSummaryResponse> =
        workoutSessionService.getAll(currentUserId())

    @GetMapping("/{id}")
    fun get(@PathVariable id: UUID): WorkoutSessionResponse =
        workoutSessionService.get(currentUserId(), id)

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@RequestBody req: WorkoutSessionRequest): WorkoutSessionResponse =
        workoutSessionService.create(currentUserId(), req)
}

// ── Global exception handler ──────────────────────────────────────────

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(NoSuchElementException::class)
    fun handleNotFound(e: NoSuchElementException): ResponseEntity<Map<String, String>> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("error" to (e.message ?: "Not found")))

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleBadRequest(e: IllegalArgumentException): ResponseEntity<Map<String, String>> =
        ResponseEntity.status(HttpStatus.BAD_REQUEST).body(mapOf("error" to (e.message ?: "Bad request")))

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleDataIntegrity(e: DataIntegrityViolationException): ResponseEntity<Map<String, String>> {
        val message = e.mostSpecificCause.message.orEmpty()
        val error = if (message.contains("excl_nutrition_goal_periods_user_date_overlap")) {
            "Este período se pisa con otro período nutricional."
        } else {
            "No se pudo guardar porque los datos no cumplen una restricción."
        }

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(mapOf("error" to error))
    }

    @ExceptionHandler(Exception::class)
    fun handleGeneric(e: Exception): ResponseEntity<Map<String, String>> =
        ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(mapOf("error" to (e.message ?: "Internal error")))
}
