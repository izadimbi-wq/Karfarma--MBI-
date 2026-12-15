package com.izadimbi.karfarma.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workers")
data class Worker(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val firstName: String,
    val lastName: String,
    val phone: String = "",
    val accountNumber: String = "",
    val cardNumber: String = "",
    val skills: String = "",
    val dailyWage: Long = 0,
    val defaultOvertimeHourlyRate: Long = 0,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),

    // وضعیت بیمه: false = فاقد بیمه، true = بیمه‌شده
    // کارگران قبلی پس از مهاجرت به‌صورت پیش‌فرض فاقد بیمه هستند.
    val insured: Boolean = false,
    val maritalStatus: String = "نامشخص",
    val childrenCount: Int = 0,
    val address: String = "",
    val contractDuration: String = "",
    val contractNumber: String = "",
    val photoUri: String = ""
)

@Entity(tableName = "worker_advances")
data class WorkerAdvance(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workerId: Long,
    val dateJalali: String,
    val amount: Long,
    val dueDateJalali: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "worker_documents")
data class WorkerDocument(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workerId: Long,
    val title: String,
    val uri: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "work_entries")
data class WorkEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workerId: Long,
    val dateJalali: String,
    val regularMinutes: Int,
    val overtimeMinutes: Int,
    val dailyWageSnapshot: Long,
    val overtimeHourlyRateSnapshot: Long,
    val regularAmount: Long,
    val overtimeAmount: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "payments")
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workerId: Long,
    val dateJalali: String,
    val amount: Long,
    val method: String,
    val trackingCode: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val receiptUri: String = ""
)


@Entity(tableName = "equipment_items")
data class EquipmentItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "",
    val unit: String = "عدد",
    val quantity: Int = 0,
    val minimumQuantity: Int = 0,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "equipment_movements")
data class EquipmentMovement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val equipmentId: Long,
    val movementType: String,
    val quantity: Int,
    val dateJalali: String,
    val receiver: String = "",
    val reason: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
