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

    @Query("SELECT * FROM work_entries WHERE workerId = :workerId ORDER BY id DESC")
    fun observeWorkEntries(workerId: Long): Flow<List<WorkEntry>>

    @Insert
    suspend fun insertPayment(payment: Payment): Long

    @Query("SELECT * FROM payments WHERE workerId = :workerId ORDER BY id DESC")
    fun observePayments(workerId: Long): Flow<List<Payment>>

    @Query("SELECT COALESCE(SUM(regularAmount + overtimeAmount), 0) FROM work_entries WHERE workerId = :workerId")
    fun observeEarned(workerId: Long): Flow<Long>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM payments WHERE workerId = :workerId")
    fun observePaid(workerId: Long): Flow<Long>
}
