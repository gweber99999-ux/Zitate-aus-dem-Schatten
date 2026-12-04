package com.example

import com.example.data.quotes.QuoteCatalog
import com.example.model.QuoteCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuoteCatalogTest {
    @Test
    fun everyCategoryHasAtLeastFiftyUniqueQuotes() {
        val allIds = mutableSetOf<String>()
        val allTexts = mutableSetOf<String>()

        QuoteCategory.entries.forEach { category ->
            val quotes = QuoteCatalog.getByCategory(category)
            assertTrue(
                "Kategorie ${category.title} hat nur ${quotes.size} Sprüche (mindestens 50 erforderlich)",
                quotes.size >= 50
            )
            quotes.forEach { quote ->
                assertTrue("Leerer Spruchtext in ${quote.id}", quote.text.isNotBlank())
                assertTrue("Leerer Anlass-Tipp in ${quote.id}", quote.occasionTip.isNotBlank())
                assertTrue("Doppelte ID: ${quote.id}", allIds.add(quote.id))
                assertTrue("Doppelter Spruch: ${quote.text}", allTexts.add(quote.text))
            }
        }

        assertEquals(572, QuoteCatalog.allQuotes.size)
        assertTrue(QuoteCatalog.countForCategory(QuoteCategory.ALLTAG_CID) >= 50)
        assertTrue(QuoteCatalog.countForCategory(QuoteCategory.NACHT_SHADOW) >= 50)
        assertTrue(QuoteCatalog.countForCategory(QuoteCategory.SCHULE) >= 50)
        assertTrue(QuoteCatalog.countForCategory(QuoteCategory.FAMILIE) >= 50)
        assertTrue(QuoteCatalog.countForCategory(QuoteCategory.CHAT) >= 50)
    }
}
