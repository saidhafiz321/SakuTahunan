package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_expenses")
data class LocalExpenseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Long,
    val category: String,
    val spendingType: String,
    val paymentMethod: String,
    val dateKey: String,
    val yearMonth: String,
    val year: Int,
    val month: Int,
    val dayOfMonth: Int,
    val note: String?,
    val recurringId: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "local_incomes")
data class LocalIncomeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Long,
    val category: String,
    val paymentMethod: String,
    val dateKey: String,
    val yearMonth: String,
    val year: Int,
    val month: Int,
    val dayOfMonth: Int,
    val note: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "local_settings")
data class LocalSettingsEntity(
    @PrimaryKey val key: String = "settings",
    val startYear: Int,
    val startMonth: Int,
    val defaultMonthlyBudget: Long,
    val categoryBudgetsJson: String,
    val cycleStartDay: Int = 1
)

@Entity(tableName = "local_monthly_plans")
data class LocalMonthlyPlanEntity(
    @PrimaryKey val yearMonth: String,
    val budgetOverride: Long?,
    val reflectionNote: String?,
    val focusGoal: String?
)

@Entity(tableName = "local_recurring")
data class LocalRecurringEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Long,
    val category: String,
    val spendingType: String,
    val paymentMethod: String,
    val dueDay: Int,
    val active: Boolean
)

@Entity(tableName = "local_savings_goals")
data class LocalSavingsGoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val targetAmount: Long,
    val currentAmount: Long,
    val targetDateKey: String?,
    val category: String,
    val note: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Dao
interface SakuLocalDao {
    @Query("SELECT * FROM local_expenses ORDER BY dateKey DESC, createdAtMillis DESC")
    fun observeExpenses(): Flow<List<LocalExpenseEntity>>

    @Query("SELECT * FROM local_expenses")
    suspend fun getAllExpensesOnce(): List<LocalExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(entity: LocalExpenseEntity)

    @Query("SELECT * FROM local_expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: String): LocalExpenseEntity?

    @Query("DELETE FROM local_expenses WHERE id = :id")
    suspend fun deleteExpense(id: String)

    @Query("DELETE FROM local_expenses")
    suspend fun clearExpenses()

    @Query("SELECT * FROM local_incomes ORDER BY dateKey DESC, createdAtMillis DESC")
    fun observeIncomes(): Flow<List<LocalIncomeEntity>>

    @Query("SELECT * FROM local_incomes")
    suspend fun getAllIncomesOnce(): List<LocalIncomeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIncome(entity: LocalIncomeEntity)

    @Query("SELECT * FROM local_incomes WHERE id = :id LIMIT 1")
    suspend fun getIncomeById(id: String): LocalIncomeEntity?

    @Query("DELETE FROM local_incomes WHERE id = :id")
    suspend fun deleteIncome(id: String)

    @Query("DELETE FROM local_incomes")
    suspend fun clearIncomes()

    @Query("SELECT * FROM local_settings WHERE `key` = 'settings' LIMIT 1")
    fun observeSettings(): Flow<LocalSettingsEntity?>

    @Query("SELECT * FROM local_settings WHERE `key` = 'settings' LIMIT 1")
    suspend fun getSettingsOnce(): LocalSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(entity: LocalSettingsEntity)

    @Query("DELETE FROM local_settings")
    suspend fun clearSettings()

    @Query("SELECT * FROM local_monthly_plans")
    fun observeMonthlyPlans(): Flow<List<LocalMonthlyPlanEntity>>

    @Query("SELECT * FROM local_monthly_plans")
    suspend fun getAllPlansOnce(): List<LocalMonthlyPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonthlyPlan(entity: LocalMonthlyPlanEntity)

    @Query("DELETE FROM local_monthly_plans")
    suspend fun clearPlans()

    @Query("SELECT * FROM local_recurring ORDER BY dueDay ASC")
    fun observeRecurring(): Flow<List<LocalRecurringEntity>>

    @Query("SELECT * FROM local_recurring")
    suspend fun getAllRecurringOnce(): List<LocalRecurringEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurring(entity: LocalRecurringEntity)

    @Query("DELETE FROM local_recurring WHERE id = :id")
    suspend fun deleteRecurring(id: String)

    @Query("DELETE FROM local_recurring")
    suspend fun clearRecurring()

    @Query("SELECT * FROM local_savings_goals ORDER BY createdAtMillis DESC")
    fun observeSavingsGoals(): Flow<List<LocalSavingsGoalEntity>>

    @Query("SELECT * FROM local_savings_goals")
    suspend fun getAllSavingsGoalsOnce(): List<LocalSavingsGoalEntity>

    @Query("SELECT * FROM local_savings_goals WHERE id = :id LIMIT 1")
    suspend fun getSavingsGoalById(id: String): LocalSavingsGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavingsGoal(entity: LocalSavingsGoalEntity)

    @Query("DELETE FROM local_savings_goals WHERE id = :id")
    suspend fun deleteSavingsGoal(id: String)

    @Query("DELETE FROM local_savings_goals")
    suspend fun clearSavingsGoals()

    @Query(
        "SELECT (SELECT COUNT(*) FROM local_expenses) + " +
            "(SELECT COUNT(*) FROM local_incomes) + " +
            "(SELECT COUNT(*) FROM local_recurring) + " +
            "(SELECT COUNT(*) FROM local_monthly_plans) + " +
            "(SELECT COUNT(*) FROM local_savings_goals)"
    )
    fun observeTotalLocalRecordCount(): Flow<Int>
}

@Database(
    entities = [
        LocalExpenseEntity::class,
        LocalIncomeEntity::class,
        LocalSettingsEntity::class,
        LocalMonthlyPlanEntity::class,
        LocalRecurringEntity::class,
        LocalSavingsGoalEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class SakuLocalDatabase : RoomDatabase() {
    abstract fun dao(): SakuLocalDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `local_incomes` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `yearMonth` TEXT NOT NULL,
                        `year` INTEGER NOT NULL,
                        `month` INTEGER NOT NULL,
                        `dayOfMonth` INTEGER NOT NULL,
                        `note` TEXT,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `local_settings` ADD COLUMN `cycleStartDay` INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `local_savings_goals` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `targetAmount` INTEGER NOT NULL,
                        `currentAmount` INTEGER NOT NULL,
                        `targetDateKey` TEXT,
                        `category` TEXT NOT NULL,
                        `note` TEXT,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: SakuLocalDatabase? = null

        fun getInstance(context: Context): SakuLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SakuLocalDatabase::class.java,
                    "sakutahun_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
