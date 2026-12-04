package com.example.data.quotes

import com.example.model.QuoteCategory
import com.example.model.ShadowQuote

object QuoteCatalog {
    val allQuotes: List<ShadowQuote> by lazy {
        alltagCidQuotes +
            nachtShadowQuotes +
            auftrittQuotes +
            motivationQuotes +
            konterQuotes +
            erfolgQuotes +
            loyalitaetQuotes +
            anlassQuotes +
            schuleQuotes +
            familieQuotes +
            chatQuotes
    }

    private val byCategory: Map<QuoteCategory, List<ShadowQuote>> by lazy {
        allQuotes.groupBy { it.category }
    }

    private val byId: Map<String, ShadowQuote> by lazy {
        allQuotes.associateBy { it.id }
    }

    fun getByCategory(category: QuoteCategory): List<ShadowQuote> =
        byCategory[category].orEmpty()

    fun getById(id: String): ShadowQuote? = byId[id]

    fun countForCategory(category: QuoteCategory): Int =
        byCategory[category]?.size ?: 0
}
