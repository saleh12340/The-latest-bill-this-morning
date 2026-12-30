package com.example

import android.webkit.JavascriptInterface
import com.example.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject

/**
 * Read-only, one-time export of the existing Room database for the HTML5 UI.
 * The bridge never deletes or modifies Room records.
 */
class LegacyDataBridge(private val database: AppDatabase) {
    @JavascriptInterface
    fun exportLegacyData(): String = runBlocking(Dispatchers.IO) {
        val invoices = JSONArray()
        database.invoiceDao().getAllInvoicesOnce().forEach { row ->
            val invoice = JSONObject()
                .put("id", row.id)
                .put("invoiceNumber", row.invoiceNumber)
                .put("date", row.date)
                .put("customerName", row.customerName)
                .put("paymentType", row.paymentTypeCode)
                .put("lines", JSONArray(row.linesJson))
                .put("notes", row.notes)
                .put("grandTotal", row.grandTotalCached)
                .put("itemCount", row.itemCountCached)
                .put("updatedAt", row.updatedAt)
            invoices.put(invoice)
        }

        val customers = JSONArray()
        database.customerDao().getAllCustomersOnce().forEach { row ->
            customers.put(
                JSONObject()
                    .put("id", row.id)
                    .put("name", row.name)
                    .put("phone", row.phone)
                    .put("lastUsedAt", row.lastUsedAt)
            )
        }

        val items = JSONArray()
        database.catalogItemDao().getAllItemsOnce().forEach { row ->
            items.put(
                JSONObject()
                    .put("id", row.id)
                    .put("name", row.name)
                    .put("defaultPrice", row.defaultPrice)
                    .put("lastUsedAt", row.lastUsedAt)
            )
        }

        val settingsJson = database.settingsDao().getSettingsOnce()?.settingsJson
        val settings = try {
            if (settingsJson.isNullOrBlank()) JSONObject() else JSONObject(settingsJson)
        } catch (_: Exception) {
            JSONObject()
        }

        JSONObject()
            .put("format", "alazzi-room-export-v1")
            .put("invoices", invoices)
            .put("customers", customers)
            .put("items", items)
            .put("settings", settings)
            .toString()
    }
}