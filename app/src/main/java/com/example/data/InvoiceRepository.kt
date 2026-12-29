package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class InvoiceRepository(
    private val context: Context,
    private val db: AppDatabase
) {
    private val invoiceDao = db.invoiceDao()
    private val customerDao = db.customerDao()
    private val itemDao = db.catalogItemDao()
    private val settingsDao = db.settingsDao()

    val settings: Flow<AppSettings> = settingsDao.observeSettings().map { entity ->
        InvoiceJsonCodec.decodeSettings(entity?.settingsJson)
    }

    val allInvoices: Flow<List<Invoice>> = invoiceDao.getAllInvoices().map { list ->
        list.map { it.toDomain(minRows = 0) }
    }

    val allCustomers: Flow<List<CustomerSuggestion>> = customerDao.getAllCustomers().map { list ->
        list.map { CustomerSuggestion(it.id, it.name, it.phone, it.lastUsedAt) }
    }

    val allCatalogItems: Flow<List<CatalogItemSuggestion>> = itemDao.getAllItems().map { list ->
        list.map { CatalogItemSuggestion(it.id, it.name, it.defaultPrice, it.lastUsedAt) }
    }

    suspend fun getSettingsOnce(): AppSettings =
        InvoiceJsonCodec.decodeSettings(settingsDao.getSettingsOnce()?.settingsJson)

    suspend fun saveSettings(settings: AppSettings) {
        settingsDao.saveSettings(
            SettingsEntity(id = 1, settingsJson = InvoiceJsonCodec.encodeSettings(settings))
        )
    }

    suspend fun saveInvoice(invoice: Invoice, settings: AppSettings): Long {
        val cleanedLines = trimTrailingBlankLines(invoice.lines)
        val total = invoice.copy(lines = cleanedLines).grandTotal(settings.roundingMode)
        val now = System.currentTimeMillis()
        val entity = InvoiceEntity(
            id = invoice.id,
            invoiceNumber = invoice.invoiceNumber.trim().ifBlank {
                formatInvoiceNumber(settings.nextInvoiceNumber, settings.numberPaddingDigits)
            },
            date = invoice.date.trim().ifBlank { todayFormatted() },
            customerName = invoice.customerName.trim(),
            paymentTypeCode = invoice.paymentType.code,
            linesJson = InvoiceJsonCodec.encodeLines(cleanedLines),
            notes = invoice.notes,
            grandTotalCached = total,
            itemCountCached = cleanedLines.count { !it.isBlank },
            updatedAt = now
        )
        val savedId = invoiceDao.upsertInvoice(entity)

        // Automatically remember customer name for autocomplete
        val customer = entity.customerName
        if (customer.isNotBlank()) {
            val existing = customerDao.findByName(customer)
            customerDao.upsertCustomer(
                CustomerEntity(
                    id = existing?.id ?: 0L,
                    name = customer,
                    phone = existing?.phone ?: "",
                    lastUsedAt = now
                )
            )
        }

        // Automatically remember item descriptions & last price for autocomplete
        for (line in cleanedLines) {
            val desc = line.description.trim()
            if (desc.isNotBlank()) {
                val existing = itemDao.findByName(desc)
                itemDao.upsertItem(
                    CatalogItemEntity(
                        id = existing?.id ?: 0L,
                        name = desc,
                        defaultPrice = line.price.trim().ifBlank { existing?.defaultPrice ?: "" },
                        lastUsedAt = now
                    )
                )
            }
        }

        // Advance invoice number counter when saving a brand-new invoice matching current counter
        if (invoice.id == 0L) {
            val parsedNum = normalizeDigits(entity.invoiceNumber).toIntOrNull()
            if (parsedNum != null && parsedNum >= settings.nextInvoiceNumber) {
                saveSettings(settings.copy(nextInvoiceNumber = parsedNum + 1))
            }
        }

        return savedId
    }

    suspend fun getInvoiceById(id: Long, minRows: Int): Invoice? =
        invoiceDao.getInvoiceById(id)?.toDomain(minRows)

    suspend fun deleteInvoice(id: Long) = invoiceDao.deleteInvoiceById(id)

    suspend fun saveCustomer(name: String, phone: String = "") {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val existing = customerDao.findByName(trimmed)
        customerDao.upsertCustomer(
            CustomerEntity(
                id = existing?.id ?: 0L,
                name = trimmed,
                phone = phone.trim().ifBlank { existing?.phone ?: "" },
                lastUsedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCustomer(id: Long) = customerDao.deleteCustomerById(id)

    suspend fun saveCatalogItem(name: String, defaultPrice: String = "") {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val existing = itemDao.findByName(trimmed)
        itemDao.upsertItem(
            CatalogItemEntity(
                id = existing?.id ?: 0L,
                name = trimmed,
                defaultPrice = defaultPrice.trim().ifBlank { existing?.defaultPrice ?: "" },
                lastUsedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCatalogItem(id: Long) = itemDao.deleteItemById(id)

    suspend fun copyPickedImageToInternalStorage(uri: Uri, prefix: String): String? =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, "images").apply { mkdirs() }
                val dest = File(dir, "${prefix}_${System.currentTimeMillis()}.png")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                dest.absolutePath
            } catch (_: Exception) {
                null
            }
        }

    suspend fun seedInitialItemsIfEmpty() {
        val existing = settingsDao.getSettingsOnce()
        if (existing != null) return
        // Initialize settings on first launch and seed a few handy grocery items from the user's invoice template
        saveSettings(AppSettings())
        val now = System.currentTimeMillis()
        val sampleItems = listOf(
            "بسكوت ولد",
            "تمرية عائلي",
            "بسكوت أبو مية",
            "دهنة الماس",
            "فول",
            "بازاليا",
            "قمرية صغير علب",
            "طعمية كبير علب",
            "حليب بيبي صغير",
            "أناناس",
            "خوخ",
            "راني منوع",
            "حليب موز صغير",
            "حليب موز كبير",
            "فاخر كبير",
            "حليب الأخضر",
            "سويس رول عدد 12",
            "حليب يمني",
            "عصير أبو مية",
            "زبادي",
            "فاخر زجاج"
        )
        sampleItems.forEachIndexed { idx, name ->
            itemDao.upsertItem(
                CatalogItemEntity(name = name, defaultPrice = "", lastUsedAt = now - idx * 1000L)
            )
        }
        customerDao.upsertCustomer(
            CustomerEntity(name = "معيض الضبياني", phone = "", lastUsedAt = now)
        )
    }

    private fun trimTrailingBlankLines(lines: List<InvoiceLine>): List<InvoiceLine> {
        val lastNonBlank = lines.indexOfLast { !it.isBlank }
        return if (lastNonBlank < 0) emptyList() else lines.subList(0, lastNonBlank + 1)
    }

    private fun InvoiceEntity.toDomain(minRows: Int): Invoice = Invoice(
        id = id,
        invoiceNumber = invoiceNumber,
        date = date,
        customerName = customerName,
        paymentType = PaymentType.fromCode(paymentTypeCode),
        lines = InvoiceJsonCodec.decodeLines(linesJson, minRows),
        notes = notes,
        updatedAt = updatedAt
    )
}
