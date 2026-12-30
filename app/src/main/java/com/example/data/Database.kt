package com.example.data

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
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceNumber: String,
    val date: String,
    val customerName: String,
    val paymentTypeCode: String,
    val linesJson: String,
    val notes: String,
    val grandTotalCached: Double,
    val itemCountCached: Int,
    val updatedAt: Long
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "catalog_items")
data class CatalogItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val defaultPrice: String = "",
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val settingsJson: String
)

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoices ORDER BY updatedAt DESC")
    fun getAllInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices ORDER BY updatedAt DESC")
    suspend fun getAllInvoicesOnce(): List<InvoiceEntity>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun getInvoiceById(id: Long): InvoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoice(entity: InvoiceEntity): Long

    @Query("DELETE FROM invoices WHERE id = :id")
    suspend fun deleteInvoiceById(id: Long)
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY lastUsedAt DESC")
    fun getAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY lastUsedAt DESC")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(entity: CustomerEntity)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteCustomerById(id: Long)
}

@Dao
interface CatalogItemDao {
    @Query("SELECT * FROM catalog_items ORDER BY lastUsedAt DESC")
    fun getAllItems(): Flow<List<CatalogItemEntity>>

    @Query("SELECT * FROM catalog_items ORDER BY lastUsedAt DESC")
    suspend fun getAllItemsOnce(): List<CatalogItemEntity>

    @Query("SELECT * FROM catalog_items WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): CatalogItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(entity: CatalogItemEntity)

    @Query("DELETE FROM catalog_items WHERE id = :id")
    suspend fun deleteItemById(id: Long)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsOnce(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(entity: SettingsEntity)
}

@Database(
    entities = [
        InvoiceEntity::class,
        CustomerEntity::class,
        CatalogItemEntity::class,
        SettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun invoiceDao(): InvoiceDao
    abstract fun customerDao(): CustomerDao
    abstract fun catalogItemDao(): CatalogItemDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "fayez_invoices.db"
                ).build().also { instance = it }
            }
    }
}

object InvoiceJsonCodec {
    fun encodeLines(lines: List<InvoiceLine>): String {
        val arr = JSONArray()
        for (line in lines) {
            if (line.isBlank) continue
            val obj = JSONObject()
                .put("id", line.id)
                .put("qty", line.qty)
                .put("description", line.description)
                .put("price", line.price)
                .put("manualTotal", line.manualTotal)
                .put("isReceivedInWarehouse", line.isReceivedInWarehouse)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeLines(json: String, minRows: Int): List<InvoiceLine> {
        val result = mutableListOf<InvoiceLine>()
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                result.add(
                    InvoiceLine(
                        id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        qty = obj.optString("qty"),
                        description = obj.optString("description"),
                        price = obj.optString("price"),
                        isReceivedInWarehouse = obj.optBoolean("isReceivedInWarehouse", false),
                        manualTotal = obj.optString("manualTotal", "")
                    )
                )
            }
        } catch (_: Exception) {
            // Leave empty if malformed
        }
        while (result.size < minRows) {
            result.add(InvoiceLine())
        }
        return result
    }

    fun encodeSettings(s: AppSettings): String = JSONObject()
        .put("shopNameAr", s.shopNameAr)
        .put("shopSubtitleAr", s.shopSubtitleAr)
        .put("shopAddressAr", s.shopAddressAr)
        .put("shopPhoneAr", s.shopPhoneAr)
        .put("shopNameEn", s.shopNameEn)
        .put("shopSubtitleEn", s.shopSubtitleEn)
        .put("shopAddressEn", s.shopAddressEn)
        .put("shopPhoneEn", s.shopPhoneEn)
        .put("logoArchText", s.logoArchText)
        .put("logoMonogram", s.logoMonogram)
        .put("customLogoPath", s.customLogoPath)
        .put("customBackgroundPath", s.customBackgroundPath)
        .put("backgroundOpacity", s.backgroundOpacity.toDouble())
        .put("bannerTitle", s.bannerTitle)
        .put("customerLabelPrefix", s.customerLabelPrefix)
        .put("customerLabelSuffix", s.customerLabelSuffix)
        .put("footerRightText", s.footerRightText)
        .put("footerLeftText", s.footerLeftText)
        .put("sellerSignatureLabel", s.sellerSignatureLabel)
        .put("buyerSignatureLabel", s.buyerSignatureLabel)
        .put("sidePrinterText", s.sidePrinterText)
        .put("showSidePrinterText", s.showSidePrinterText)
        .put("paymentDetailsText", s.paymentDetailsText)
        .put("showPaymentDetails", s.showPaymentDetails)
        .put("currencySymbol", s.currencySymbol)
        .put("showPriceColumn", s.showPriceColumn)
        .put("showTotalColumn", s.showTotalColumn)
        .put("showCurrencyInTotals", s.showCurrencyInTotals)
        .put("showGrandTotalBar", s.showGrandTotalBar)
        .put("invoiceFontKey", s.invoiceFontKey)
        .put("invoiceFontSizeSp", s.invoiceFontSizeSp.toDouble())
        .put("invoiceInkColorHex", s.invoiceInkColorHex)
        .put("roundingMode", s.roundingMode.code)
        .put("rowsPerHalf", s.rowsPerHalf)
        .put("nextInvoiceNumber", s.nextInvoiceNumber)
        .put("numberPaddingDigits", s.numberPaddingDigits)
        .put("useArabicDigits", s.useArabicDigits)
        .put("showWarehouseCheckmarks", s.showWarehouseCheckmarks)
        .put("includeWarehouseChecksInExport", s.includeWarehouseChecksInExport)
        .toString()

    fun decodeSettings(json: String?): AppSettings {
        val d = AppSettings()
        if (json.isNullOrBlank()) return d
        return try {
            val o = JSONObject(json)
            AppSettings(
                shopNameAr = o.optString("shopNameAr", d.shopNameAr),
                shopSubtitleAr = o.optString("shopSubtitleAr", d.shopSubtitleAr),
                shopAddressAr = o.optString("shopAddressAr", d.shopAddressAr),
                shopPhoneAr = o.optString("shopPhoneAr", d.shopPhoneAr),
                shopNameEn = o.optString("shopNameEn", d.shopNameEn),
                shopSubtitleEn = o.optString("shopSubtitleEn", d.shopSubtitleEn),
                shopAddressEn = o.optString("shopAddressEn", d.shopAddressEn),
                shopPhoneEn = o.optString("shopPhoneEn", d.shopPhoneEn),
                logoArchText = o.optString("logoArchText", d.logoArchText),
                logoMonogram = o.optString("logoMonogram", d.logoMonogram),
                customLogoPath = o.optString("customLogoPath", d.customLogoPath),
                customBackgroundPath = o.optString("customBackgroundPath", d.customBackgroundPath),
                backgroundOpacity = o.optDouble("backgroundOpacity", d.backgroundOpacity.toDouble()).toFloat(),
                bannerTitle = o.optString("bannerTitle", d.bannerTitle),
                customerLabelPrefix = o.optString("customerLabelPrefix", d.customerLabelPrefix),
                customerLabelSuffix = o.optString("customerLabelSuffix", d.customerLabelSuffix),
                footerRightText = o.optString("footerRightText", d.footerRightText),
                footerLeftText = o.optString("footerLeftText", d.footerLeftText),
                sellerSignatureLabel = o.optString("sellerSignatureLabel", d.sellerSignatureLabel),
                buyerSignatureLabel = o.optString("buyerSignatureLabel", d.buyerSignatureLabel),
                sidePrinterText = o.optString("sidePrinterText", d.sidePrinterText),
                showSidePrinterText = o.optBoolean("showSidePrinterText", d.showSidePrinterText),
                paymentDetailsText = o.optString("paymentDetailsText", d.paymentDetailsText),
                showPaymentDetails = o.optBoolean("showPaymentDetails", d.showPaymentDetails),
                currencySymbol = o.optString("currencySymbol", d.currencySymbol),
                showPriceColumn = o.optBoolean("showPriceColumn", d.showPriceColumn),
                showTotalColumn = o.optBoolean("showTotalColumn", d.showTotalColumn),
                showCurrencyInTotals = o.optBoolean("showCurrencyInTotals", d.showCurrencyInTotals),
                showGrandTotalBar = o.optBoolean("showGrandTotalBar", d.showGrandTotalBar),
                invoiceFontKey = o.optString("invoiceFontKey", d.invoiceFontKey),
                invoiceFontSizeSp = o.optDouble("invoiceFontSizeSp", d.invoiceFontSizeSp.toDouble()).toFloat(),
                invoiceInkColorHex = o.optLong("invoiceInkColorHex", d.invoiceInkColorHex),
                roundingMode = NumberRounding.fromCode(o.optString("roundingMode")),
                rowsPerHalf = o.optInt("rowsPerHalf", d.rowsPerHalf).coerceIn(10, 30),
                nextInvoiceNumber = o.optInt("nextInvoiceNumber", d.nextInvoiceNumber).coerceAtLeast(1),
                numberPaddingDigits = o.optInt("numberPaddingDigits", d.numberPaddingDigits).coerceIn(1, 8),
                useArabicDigits = o.optBoolean("useArabicDigits", d.useArabicDigits),
                showWarehouseCheckmarks = o.optBoolean("showWarehouseCheckmarks", d.showWarehouseCheckmarks),
                includeWarehouseChecksInExport = o.optBoolean("includeWarehouseChecksInExport", d.includeWarehouseChecksInExport)
            )
        } catch (_: Exception) {
            d
        }
    }
}
