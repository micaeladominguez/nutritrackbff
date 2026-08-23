package com.nutritrack.repository

import com.nutritrack.model.*
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.LocalDate
import java.util.UUID

@Repository
interface AppUserRepository : JpaRepository<AppUser, UUID> {
    fun findByEmail(email: String): AppUser?
    fun existsByEmail(email: String): Boolean
}

@Repository
interface FoodItemRepository : JpaRepository<FoodItem, UUID> {
    fun findAllByOrderByName(): List<FoodItem>
    fun findByNameContainingIgnoreCaseOrBrandContainingIgnoreCase(name: String, brand: String, pageable: Pageable): Page<FoodItem>
    fun findByUserIdOrderByName(userId: UUID): List<FoodItem>
    fun findByIdAndUserId(id: UUID, userId: UUID): FoodItem?
}

@Repository
interface RecipeRepository : JpaRepository<Recipe, UUID> {
    fun findByUserIdOrderByName(userId: UUID): List<Recipe>
    fun findByIdAndUserId(id: UUID, userId: UUID): Recipe?
}

@Repository
interface DailyLogRepository : JpaRepository<DailyLog, UUID> {
    fun findByUserIdAndDate(userId: UUID, date: LocalDate): DailyLog?
    fun findByUserIdAndDateBetweenOrderByDate(userId: UUID, from: LocalDate, to: LocalDate): List<DailyLog>
}

@Repository
interface MealLogRepository : JpaRepository<MealLog, UUID> {
    fun findByDailyLogIdOrderByLoggedAt(dailyLogId: UUID): List<MealLog>
    fun findByIdAndDailyLogIdIn(id: UUID, dailyLogIds: List<UUID>): MealLog?

    @Query("""
        SELECT ml FROM MealLog ml 
        WHERE ml.dailyLogId IN (
            SELECT dl.id FROM DailyLog dl WHERE dl.userId = :userId AND dl.date = :date
        )
        ORDER BY ml.loggedAt
    """)
    fun findByUserIdAndDate(userId: UUID, date: LocalDate): List<MealLog>
}

@Repository
interface MeasurementRepository : JpaRepository<Measurement, UUID> {
    fun findByUserIdOrderByDateDesc(userId: UUID): List<Measurement>
    fun findByIdAndUserId(id: UUID, userId: UUID): Measurement?
    fun findByUserIdAndDate(userId: UUID, date: LocalDate): Measurement?
}

@Repository
interface UserGoalsRepository : JpaRepository<UserGoals, UUID> {
    fun findByUserId(userId: UUID): UserGoals?
}

@Repository
interface UserGoalHistoryRepository : JpaRepository<UserGoalHistory, UUID> {
    fun findByUserIdAndEffectiveDate(userId: UUID, effectiveDate: LocalDate): UserGoalHistory?
    fun findTopByUserIdAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(userId: UUID, effectiveDate: LocalDate): UserGoalHistory?
}

@Repository
interface NutritionGoalPeriodRepository : JpaRepository<NutritionGoalPeriod, UUID> {
    fun findByUserIdOrderByStartDateDesc(userId: UUID): List<NutritionGoalPeriod>
    fun findByIdAndUserId(id: UUID, userId: UUID): NutritionGoalPeriod?

    @Query("""
        SELECT p FROM NutritionGoalPeriod p
        WHERE p.userId = :userId
          AND p.startDate <= :endDate
          AND p.endDate >= :startDate
        ORDER BY p.startDate
    """)
    fun findOverlapping(userId: UUID, startDate: LocalDate, endDate: LocalDate): List<NutritionGoalPeriod>

    @Query("""
        SELECT p FROM NutritionGoalPeriod p
        WHERE p.userId = :userId
          AND p.id <> :excludedId
          AND p.startDate <= :endDate
          AND p.endDate >= :startDate
        ORDER BY p.startDate
    """)
    fun findOverlappingExcluding(userId: UUID, startDate: LocalDate, endDate: LocalDate, excludedId: UUID): List<NutritionGoalPeriod>

    fun findTopByUserIdAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateDesc(
        userId: UUID,
        startDate: LocalDate,
        endDate: LocalDate
    ): NutritionGoalPeriod?
}

@Repository
interface WorkoutPlanRepository : JpaRepository<WorkoutPlan, UUID> {
    fun findByUserIdAndArchivedAtIsNullOrderByUpdatedAtDesc(userId: UUID): List<WorkoutPlan>
    fun findByIdAndUserIdAndArchivedAtIsNull(id: UUID, userId: UUID): WorkoutPlan?
    fun existsByIdAndUserId(id: UUID, userId: UUID): Boolean
}

@Repository
interface WorkoutSessionRepository : JpaRepository<WorkoutSession, UUID> {
    fun findByUserIdOrderByStartedAtDesc(userId: UUID): List<WorkoutSession>
    fun findByIdAndUserId(id: UUID, userId: UUID): WorkoutSession?
    fun findByUserIdAndLocalId(userId: UUID, localId: UUID): WorkoutSession?
}
