package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class ExpenseRepository(private val db: FirebaseFirestore) : SakuDataSource {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
        }
        return uid
    }

    private fun logStreamError(error: Throwable, uid: String, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: error
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    override fun observeExpenses(): Flow<List<ExpenseRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/expenses"
        emitAll(
            db.collection("users").document(uid).collection("expenses")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ExpenseRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareByDescending<ExpenseRecord> { it.dateKey }.thenByDescending { it.createdAt?.seconds ?: 0L })
                }
                .catch { error ->
                    logStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    override fun observeIncomes(): Flow<List<IncomeRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/incomes"
        emitAll(
            db.collection("users").document(uid).collection("incomes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        IncomeRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareByDescending<IncomeRecord> { it.dateKey }.thenByDescending { it.createdAt?.seconds ?: 0L })
                }
                .catch { error ->
                    logStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    override fun observeSettings(): Flow<UserSettings> = flow {
        val uid = requireUserId()
        val path = "users/$uid/profile/settings"
        emitAll(
            db.collection("users").document(uid).collection("profile").document("settings")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        val ym = currentYearMonth()
                        UserSettings(
                            userId = uid,
                            startYear = ym.year,
                            startMonth = ym.month,
                            defaultMonthlyBudget = 5_000_000L
                        )
                    } else {
                        snapshot.toObject(
                            UserSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: run {
                            val ym = currentYearMonth()
                            UserSettings(userId = uid, startYear = ym.year, startMonth = ym.month)
                        }
                    }
                }
                .catch { error ->
                    logStreamError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    override fun observeMonthlyPlans(): Flow<Map<String, MonthlyPlan>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/monthlyEvaluations"
        emitAll(
            db.collection("users").document(uid).collection("monthlyEvaluations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MonthlyPlan::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associateBy { it.yearMonth }
                }
                .catch { error ->
                    logStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    override fun observeRecurringExpenses(): Flow<List<RecurringExpense>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/recurringExpenses"
        emitAll(
            db.collection("users").document(uid).collection("recurringExpenses")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RecurringExpense::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.dueDay }
                }
                .catch { error ->
                    logStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    override fun observeSavingsGoals(): Flow<List<SavingsGoal>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/savingsGoals"
        emitAll(
            db.collection("users").document(uid).collection("savingsGoals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavingsGoal::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<SavingsGoal> { it.isCompleted }
                            .thenByDescending { it.progress }
                            .thenBy { it.title.lowercase() }
                    )
                }
                .catch { error ->
                    logStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    override suspend fun saveExpense(
        expenseId: String?,
        title: String,
        amount: Long,
        category: ExpenseCategory,
        spendingType: SpendingType,
        paymentMethod: PaymentMethod,
        year: Int,
        month: Int,
        dayOfMonth: Int,
        note: String?,
        recurringId: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses"
        val isCreate = expenseId.isNullOrBlank()
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Judul pengeluaran wajib diisi." }
            require(amount in 1L..10_000_000_000L) { "Nominal harus lebih dari Rp 0." }
            require(year in 2020..2050) { "Tahun tidak valid (2020–2050)." }
            require(month in 1..12) { "Bulan tidak valid." }
            val ym = YearMonthKey(year, month)
            val clampedDay = dayOfMonth.coerceIn(1, ym.daysInMonth())
            val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, clampedDay)
            val cleanNote = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            val cleanRecurringId = recurringId?.trim()?.take(128)?.takeIf { it.isNotEmpty() }

            val col = db.collection("users").document(uid).collection("expenses")
            val docRef = if (isCreate) col.document() else col.document(expenseId!!)
            docPath = docRef.path

            if (isCreate) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "amount" to amount,
                    "category" to category.name,
                    "spendingType" to spendingType.name,
                    "paymentMethod" to paymentMethod.name,
                    "dateKey" to dateKey,
                    "yearMonth" to ym.key,
                    "year" to year,
                    "month" to month,
                    "dayOfMonth" to clampedDay,
                    "note" to cleanNote,
                    "recurringId" to cleanRecurringId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "amount" to amount,
                    "category" to category.name,
                    "spendingType" to spendingType.name,
                    "paymentMethod" to paymentMethod.name,
                    "dateKey" to dateKey,
                    "yearMonth" to ym.key,
                    "year" to year,
                    "month" to month,
                    "dayOfMonth" to clampedDay,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates["note"] = cleanNote ?: FieldValue.delete()
                if (cleanRecurringId != null) {
                    updates["recurringId"] = cleanRecurringId
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteExpense(expenseId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            require(expenseId.isNotBlank()) { "ID transaksi tidak valid." }
            val docRef = db.collection("users").document(uid).collection("expenses").document(expenseId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveIncome(
        incomeId: String?,
        title: String,
        amount: Long,
        category: IncomeCategory,
        paymentMethod: PaymentMethod,
        year: Int,
        month: Int,
        dayOfMonth: Int,
        note: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/incomes"
        val isCreate = incomeId.isNullOrBlank()
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Sumber pemasukan wajib diisi." }
            require(amount in 1L..10_000_000_000L) { "Nominal harus lebih dari Rp 0." }
            require(year in 2020..2050) { "Tahun tidak valid (2020–2050)." }
            require(month in 1..12) { "Bulan tidak valid." }
            val ym = YearMonthKey(year, month)
            val clampedDay = dayOfMonth.coerceIn(1, ym.daysInMonth())
            val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, clampedDay)
            val cleanNote = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }

            val col = db.collection("users").document(uid).collection("incomes")
            val docRef = if (isCreate) col.document() else col.document(incomeId!!)
            docPath = docRef.path

            if (isCreate) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "amount" to amount,
                    "category" to category.name,
                    "paymentMethod" to paymentMethod.name,
                    "dateKey" to dateKey,
                    "yearMonth" to ym.key,
                    "year" to year,
                    "month" to month,
                    "dayOfMonth" to clampedDay,
                    "note" to cleanNote,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "amount" to amount,
                    "category" to category.name,
                    "paymentMethod" to paymentMethod.name,
                    "dateKey" to dateKey,
                    "yearMonth" to ym.key,
                    "year" to year,
                    "month" to month,
                    "dayOfMonth" to clampedDay,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates["note"] = cleanNote ?: FieldValue.delete()
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteIncome(incomeId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/incomes/$incomeId"
        return try {
            val uid = requireUserId()
            require(incomeId.isNotBlank()) { "ID pemasukan tidak valid." }
            val docRef = db.collection("users").document(uid).collection("incomes").document(incomeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveSettings(
        startYear: Int,
        startMonth: Int,
        defaultMonthlyBudget: Long,
        categoryBudgets: Map<String, Long>,
        cycleStartDay: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/profile/settings"
        return try {
            val uid = requireUserId()
            require(startYear in 2020..2050) { "Tahun mulai harus antara 2020 dan 2050." }
            require(startMonth in 1..12) { "Bulan mulai tidak valid." }
            require(defaultMonthlyBudget in 0L..10_000_000_000L) { "Anggaran bulanan tidak valid." }
            val clampedCycleDay = cycleStartDay.coerceIn(1, 28)
            val sanitizedCategoryBudgets = categoryBudgets
                .filter { (k, v) -> ExpenseCategory.entries.any { it.name == k } && v > 0L && v <= 10_000_000_000L }

            val docRef = db.collection("users").document(uid).collection("profile").document("settings")
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "startYear" to startYear,
                    "startMonth" to startMonth,
                    "defaultMonthlyBudget" to defaultMonthlyBudget,
                    "cycleStartDay" to clampedCycleDay,
                    "categoryBudgets" to sanitizedCategoryBudgets,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "startYear" to startYear,
                    "startMonth" to startMonth,
                    "defaultMonthlyBudget" to defaultMonthlyBudget,
                    "cycleStartDay" to clampedCycleDay,
                    "categoryBudgets" to sanitizedCategoryBudgets,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveMonthlyPlan(
        ym: YearMonthKey,
        budgetOverride: Long?,
        reflectionNote: String?,
        focusGoal: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/monthlyEvaluations/${ym.key}"
        return try {
            val uid = requireUserId()
            require(budgetOverride == null || budgetOverride in 0L..10_000_000_000L) {
                "Target anggaran bulan ini tidak valid."
            }
            val cleanNote = reflectionNote?.trim()?.take(500)?.takeIf { it.isNotEmpty() }
            val cleanGoal = focusGoal?.trim()?.take(160)?.takeIf { it.isNotEmpty() }

            val docRef = db.collection("users").document(uid).collection("monthlyEvaluations").document(ym.key)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "yearMonth" to ym.key,
                    "budgetOverride" to budgetOverride,
                    "reflectionNote" to cleanNote,
                    "focusGoal" to cleanGoal,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates["budgetOverride"] = budgetOverride ?: FieldValue.delete()
                updates["reflectionNote"] = cleanNote ?: FieldValue.delete()
                updates["focusGoal"] = cleanGoal ?: FieldValue.delete()
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveRecurringExpense(
        recurringId: String?,
        title: String,
        amount: Long,
        category: ExpenseCategory,
        spendingType: SpendingType,
        paymentMethod: PaymentMethod,
        dueDay: Int,
        active: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/recurringExpenses"
        val isCreate = recurringId.isNullOrBlank()
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Nama pengeluaran rutin wajib diisi." }
            require(amount in 1L..10_000_000_000L) { "Nominal harus lebih dari Rp 0." }
            val clampedDay = dueDay.coerceIn(1, 31)

            val col = db.collection("users").document(uid).collection("recurringExpenses")
            val docRef = if (isCreate) col.document() else col.document(recurringId!!)
            docPath = docRef.path

            if (isCreate) {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "amount" to amount,
                    "category" to category.name,
                    "spendingType" to spendingType.name,
                    "paymentMethod" to paymentMethod.name,
                    "dueDay" to clampedDay,
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "title" to cleanTitle,
                    "amount" to amount,
                    "category" to category.name,
                    "spendingType" to spendingType.name,
                    "paymentMethod" to paymentMethod.name,
                    "dueDay" to clampedDay,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteRecurringExpense(recurringId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/recurringExpenses/$recurringId"
        return try {
            val uid = requireUserId()
            require(recurringId.isNotBlank()) { "ID pengeluaran rutin tidak valid." }
            val docRef = db.collection("users").document(uid).collection("recurringExpenses").document(recurringId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveSavingsGoal(
        goalId: String?,
        title: String,
        targetAmount: Long,
        currentAmount: Long,
        category: SavingsCategory,
        targetDateKey: String?,
        note: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savingsGoals"
        val isCreate = goalId.isNullOrBlank()
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Nama target tabungan wajib diisi." }
            require(targetAmount in 1L..100_000_000_000L) { "Target nominal harus lebih dari Rp 0." }
            val clampedCurrent = currentAmount.coerceIn(0L, 100_000_000_000L)
            val cleanDate = targetDateKey?.trim()?.takeIf { Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(it) }
            val cleanNote = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }

            val col = db.collection("users").document(uid).collection("savingsGoals")
            val docRef = if (isCreate) col.document() else col.document(goalId!!)
            docPath = docRef.path

            if (isCreate) {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "targetAmount" to targetAmount,
                    "currentAmount" to clampedCurrent,
                    "targetDateKey" to cleanDate,
                    "category" to category.name,
                    "note" to cleanNote,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "targetAmount" to targetAmount,
                    "currentAmount" to clampedCurrent,
                    "category" to category.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates["targetDateKey"] = cleanDate ?: FieldValue.delete()
                updates["note"] = cleanNote ?: FieldValue.delete()
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteSavingsGoal(goalId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savingsGoals/$goalId"
        return try {
            val uid = requireUserId()
            require(goalId.isNotBlank()) { "ID target tabungan tidak valid." }
            val docRef = db.collection("users").document(uid).collection("savingsGoals").document(goalId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
