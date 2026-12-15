package com.izadimbi.karfarma.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    @Query("SELECT * FROM workers ORDER BY active DESC, lastName, firstName")
    fun observeWorkers(): Flow<List<Worker>>

    @Insert
    suspend fun insertWorker(worker: Worker): Long

    @Update
    suspend fun updateWorker(worker: Worker)

    @Query("UPDATE workers SET active = 0 WHERE id = :workerId")
    suspend fun deactivateWorker(workerId: Long)

    @Insert
    suspend fun insertWorkEntry(entry: WorkEntry): Long

    @Update
    suspend fun updateWorkEntry(entry: WorkEntry)

    @Query(""" SELECT * FROM work_entries WHERE workerId = :workerId ORDER BY id DESC
    """)
    fun observeWorkEntries(workerId: Long): Flow<List<WorkEntry>>

    @Insert
    suspend fun insertPayment(payment: Payment): Long

    @Update
    suspend fun updatePayment(payment: Payment)

    @Insert
    suspend fun insertAdvance(advance: WorkerAdvance): Long

    @Update
    suspend fun updateAdvance(advance: WorkerAdvance)

    @Query("SELECT * FROM worker_advances WHERE workerId = :workerId ORDER BY id DESC")
    fun observeAdvances(workerId: Long): Flow<List<WorkerAdvance>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM worker_advances WHERE workerId = :workerId")
    fun observeAdvanceTotal(workerId: Long): Flow<Long>

    @Query("SELECT * FROM worker_advances ORDER BY dateJalali, workerId")
    fun observeAllAdvances(): Flow<List<WorkerAdvance>>

    @Insert
    suspend fun insertWorkerDocument(document: WorkerDocument): Long

    @Query("SELECT * FROM worker_documents WHERE workerId = :workerId ORDER BY id DESC")
    fun observeWorkerDocuments(workerId: Long): Flow<List<WorkerDocument>>
@Query("SELECT * FROM work_entries ORDER BY dateJalali, workerId")
fun observeAllWorkEntries(): Flow<List<WorkEntry>>

@Query("SELECT * FROM payments ORDER BY dateJalali, workerId")
fun observeAllPayments(): Flow<List<Payment>>
    @Query("""
        SELECT * FROM payments
        WHERE workerId = :workerId
        ORDER BY id DESC
    """)
    fun observePayments(workerId: Long): Flow<List<Payment>>

    @Query("""
        SELECT COALESCE(SUM(regularAmount + overtimeAmount), 0)
        FROM work_entries
        WHERE workerId = :workerId
    """)
    fun observeEarned(workerId: Long): Flow<Long>

    @Query("""
        SELECT COALESCE(SUM(amount), 0)
        FROM payments
        WHERE workerId = :workerId
    """)
    fun observePaid(workerId: Long): Flow<Long>

    // تعداد کارگران بیمه‌شده
    @Query("SELECT COUNT(*) FROM workers WHERE insured = 1")
    fun observeInsuredCount(): Flow<Int>

    // تعداد کارگران فاقد بیمه
    @Query("SELECT COUNT(*) FROM workers WHERE insured = 0")
    fun observeUninsuredCount(): Flow<Int>

    // فهرست کارگران بیمه‌شده
    @Query("""
        SELECT * FROM workers
        WHERE insured = 1
        ORDER BY lastName, firstName
    """)
    fun observeInsuredWorkers(): Flow<List<Worker>>

    // فهرست کارگران فاقد بیمه
    @Query("""
        SELECT * FROM workers
        WHERE insured = 0
        ORDER BY lastName, firstName
    """)
    fun observeUninsuredWorkers(): Flow<List<Worker>>

    // گزارش کارکرد در بازه تاریخ شمسی
    @Query("""
        SELECT * FROM work_entries
        WHERE dateJalali >= :fromDate
        AND dateJalali <= :toDate
        ORDER BY dateJalali, workerId
    """)
    fun observeEntriesBetween(
        fromDate: String,
        toDate: String
    ): Flow<List<WorkEntry>>

    // گزارش پرداخت‌ها در بازه تاریخ شمسی
    @Query("""
        SELECT * FROM payments
        WHERE dateJalali >= :fromDate
        AND dateJalali <= :toDate
        ORDER BY dateJalali, workerId
    """)
    fun observePaymentsBetween(
        fromDate: String,
        toDate: String
    ): Flow<List<Payment>>

    @Query("SELECT * FROM equipment_items ORDER BY name")
    fun observeEquipmentItems(): Flow<List<EquipmentItem>>

    @Insert
    suspend fun insertEquipmentItem(item: EquipmentItem): Long

    @Update
    suspend fun updateEquipmentItem(item: EquipmentItem)

    @Query("UPDATE equipment_items SET quantity = quantity + :change WHERE id = :itemId AND quantity + :change >= 0")
    suspend fun changeEquipmentQuantity(itemId: Long, change: Int): Int

    @Insert
    suspend fun insertEquipmentMovement(movement: EquipmentMovement): Long

    @Query("SELECT * FROM equipment_movements ORDER BY id DESC")
    fun observeEquipmentMovements(): Flow<List<EquipmentMovement>>

    @Query("SELECT * FROM equipment_movements WHERE equipmentId = :itemId ORDER BY id DESC")
    fun observeEquipmentMovements(itemId: Long): Flow<List<EquipmentMovement>>
}
