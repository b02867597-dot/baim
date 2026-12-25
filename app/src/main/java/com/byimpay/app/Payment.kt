package com.byimpay.app

// Logika murni (tanpa Android) untuk transaksi SIMULASI.

const val MIN_AMOUNT = 1_000L
const val MAX_AMOUNT = 100_000_000L
const val TTL_MILLIS = 15 * 60 * 1000L

enum class Status(val label: String) {
    PENDING("Menunggu"),
    PAID("Lunas (simulasi)"),
    EXPIRED("Kedaluwarsa")
}

data class Payment(
    val id: String,
    val amount: Long,
    val createdAt: Long,
    val status: Status = Status.PENDING
) {
    val expiresAt: Long get() = createdAt + TTL_MILLIS
    val payload: String get() = "byimpay-demo://payment?order=$id&amount=$amount&currency=IDR&mode=simulation"
}

fun isValidAmount(amount: Long?): Boolean = amount != null && amount in MIN_AMOUNT..MAX_AMOUNT

fun Payment.refreshed(now: Long): Payment =
    if (status == Status.PENDING && now >= expiresAt) copy(status = Status.EXPIRED) else this

/** Hanya transaksi yang masih menunggu dan belum kedaluwarsa yang bisa ditandai lunas. */
fun Payment.settled(now: Long): Payment {
    val current = refreshed(now)
    return if (current.status == Status.PENDING) current.copy(status = Status.PAID) else current
}

fun totalPaid(payments: List<Payment>): Long =
    payments.filter { it.status == Status.PAID }.sumOf { it.amount }
