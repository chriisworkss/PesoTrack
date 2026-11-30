package com.chriisworkss.pesotrack.grocery

import java.time.Instant
import java.time.LocalDate

data class ReferencePrice(val productId: String, val name: String, val brand: String, val category: String,
    val quantity: String, val unit: String, val centavos: Long, val currency: String, val retailer: String,
    val location: String, val source: String, val observedOn: LocalDate, val updatedAt: Instant)

/** Reference-only boundary. Purchase history belongs to the private ledger. */
interface GroceryCatalog {
    suspend fun referencePrices(query: String): List<ReferencePrice>
}
