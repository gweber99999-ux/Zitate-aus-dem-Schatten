package com.example.model

enum class QuotePersona(val displayName: String, val badge: String) {
    SHADOW("Shadow", "Eminenz im Schatten"),
    CID("Cid Kagenou", "Meister der Mob-Kunst"),
    JOHN_SMITH("John Smith", "Super-Agent"),
    MUNDANE("Mundane Mann", "Verborgene Klinge"),
    JACK("Jack the Ripper", "Mitternachts-Urteil")
}

enum class QuoteIntensity(val label: String) {
    ATOMIC("Atomic"),
    LEGENDARY("Legendär"),
    EPIC("Episch"),
    MOB("Mob-Taktik")
}

enum class QuoteCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val personaHighlight: String
) {
    ALLTAG_CID(
        id = "alltag",
        title = "Alltag (Cid Kagenou)",
        subtitle = "Mob-Fu, Schule, Büro & perfekte Unauffälligkeit",
        personaHighlight = "Cid Kagenou"
    ),
    NACHT_SHADOW(
        id = "nacht",
        title = "Nacht (Shadow)",
        subtitle = "Mondschein, Mitternacht & verborgene Macht",
        personaHighlight = "Shadow"
    ),
    AUFTRITT(
        id = "auftritt",
        title = "Auftritt & Dominanz",
        subtitle = "Große Momente, Prüfungen & Boss-Energie",
        personaHighlight = "Shadow"
    ),
    MOTIVATION(
        id = "motivation",
        title = "Motivation & Ehrgeiz",
        subtitle = "Training, eiserne Disziplin & Selbstvertrauen",
        personaHighlight = "Cid & Shadow"
    ),
    KONTER(
        id = "konter",
        title = "Konter & Schlagfertigkeit",
        subtitle = "Eiskalte Antworten auf Neider und Kritiker",
        personaHighlight = "Shadow"
    ),
    ERFOLG(
        id = "erfolg",
        title = "Geld, Glück & Erfolg",
        subtitle = "Finanzen, Deals & Zufälle, die wie Planung wirken",
        personaHighlight = "John Smith"
    ),
    LOYALITAET(
        id = "loyalitaet",
        title = "Team & Loyalität",
        subtitle = "Für Verbündete, Freunde & Shadow Garden Vibes",
        personaHighlight = "Shadow"
    ),
    ANLASS(
        id = "anlass",
        title = "Feier, Start & Grüße",
        subtitle = "Geburtstage, Neuanfänge, Abschiede & Toasts",
        personaHighlight = "Cid & Shadow"
    ),
    SCHULE(
        id = "schule",
        title = "Schule & Akademie",
        subtitle = "Unterricht, Prüfungen, Pausen & perfekte Durchschnittlichkeit",
        personaHighlight = "Cid Kagenou"
    ),
    FAMILIE(
        id = "familie",
        title = "Familie & Zuhause",
        subtitle = "Geschwister, Eltern, Esstisch & verborgene Stärke",
        personaHighlight = "Cid Kagenou"
    ),
    CHAT(
        id = "chat",
        title = "Chat & Nachrichten",
        subtitle = "Gruppenchats, Status-Updates, schnelle Replies & Konter",
        personaHighlight = "Cid & Shadow"
    )
}

data class ShadowQuote(
    val id: String,
    val category: QuoteCategory,
    val text: String,
    val occasionTip: String,
    val persona: QuotePersona,
    val intensity: QuoteIntensity
)
