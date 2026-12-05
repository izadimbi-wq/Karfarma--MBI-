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
    val insured: Boolean = false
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
    val createdAt: Long = System.currentTimeMillis()
)
