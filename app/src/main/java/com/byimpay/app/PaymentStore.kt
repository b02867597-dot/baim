package com.byimpay.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Riwayat simulasi disimpan lokal di perangkat. */
class PaymentStore(context: Context) {
    private val prefs = context.getSharedPreferences("byimpay_demo", Context.MODE_PRIVATE)

    fun load(): List<Payment> = runCatching {
        val array = JSONArray(prefs.getString("payments", "[]"))
        List(array.length()) { i ->
            val o = array.getJSONObject(i)
            Payment(o.getString("id"), o.getLong("amount"), o.getLong("createdAt"), Status.valueOf(o.getString("status")))
        }
    }.getOrDefault(emptyList())

    fun save(payments: List<Payment>) {
        val array = JSONArray()
        payments.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("amount", it.amount)
                    .put("createdAt", it.createdAt)
                    .put("status", it.status.name)
            )
        }
        prefs.edit().putString("payments", array.toString()).apply()
    }
}
