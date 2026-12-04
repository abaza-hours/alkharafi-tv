package com.ipvio.stream

/**
 * الخرافي TV: word-level fallback for German texts that have no dictionary row (mostly texts composed at run time,
 * such as "Alle Filme" or "Folge 3"). Only used when the whole text found no translation. Arabic or English.
 */
object GermanLeftovers {
    // German, English, Arabic. Longer phrases first.
    private val G = listOf(
        Triple("Neu hinzugefügt", "Recently added", "أضيف حديثًا"),
        Triple("Alle Sender", "All channels", "كل القنوات"),
        Triple("Meine Liste", "My list", "قائمتي"),
        Triple("Meine Playlists", "My playlists", "قوائمي"),
        Triple("Top bewertet", "Top rated", "الأعلى تقييمًا"),
        Triple("Nicht erreichbar", "Unreachable", "غير متاح"),
        Triple("Nächste Aktualisierung", "Next refresh", "التحديث القادم"),
        Triple("Nächste Folge", "Next episode", "الحلقة التالية"),
        Triple("Nächste Sendung", "Next show", "البرنامج التالي"),
        Triple("Als Nächstes", "Up next", "التالي"),
        Triple("in dieser Playlist", "in this playlist", "في هذه القائمة"),
        Triple("Bitte Internet prüfen", "Please check the internet connection", "يرجى التحقق من الاتصال بالإنترنت"),
        Triple("Später erneut versuchen", "Try again later", "حاول لاحقًا"),
        Triple("Keine Verbindung", "No connection", "لا يوجد اتصال"),
        Triple("Einstellungen", "Settings", "الإعدادات"),
        Triple("Favoriten", "Favorites", "المفضلة"),
        Triple("Verlauf", "History", "السجل"),
        Triple("Neue", "New", "جديدة"),
        Triple("Neu", "New", "جديد"),
        Triple("Alle", "All", "الكل"),
        Triple("Filme", "Movies", "أفلام"),
        Triple("Film", "Movie", "فيلم"),
        Triple("Serien", "Series", "مسلسلات"),
        Triple("Serie", "Series", "مسلسل"),
        Triple("Sender", "Channels", "قنوات"),
        Triple("Kanäle", "Channels", "قنوات"),
        Triple("Suche", "Search", "بحث"),
        Triple("Folgen", "Episodes", "حلقات"),
        Triple("Folge", "Episode", "حلقة"),
        Triple("Staffeln", "Seasons", "مواسم"),
        Triple("Staffel", "Season", "موسم"),
        Triple("Fehler", "Error", "خطأ"),
        Triple("Keine", "No", "لا يوجد"),
        Triple("Kein", "No", "لا يوجد"),
        Triple("Laden", "Loading", "جارٍ التحميل"),
        Triple("Geladen", "Loaded", "تم التحميل"),
        Triple("Gewählt", "Selected", "المحدد"),
        Triple("Hinzugefügt", "Added", "تمت الإضافة"),
        Triple("Zurück", "Back", "رجوع"),
        Triple("Weiter", "Next", "متابعة"),
        Triple("Abbrechen", "Cancel", "إلغاء"),
        Triple("Speichern", "Save", "حفظ"),
        Triple("Löschen", "Delete", "حذف"),
        Triple("Schließen", "Close", "إغلاق"),
        Triple("Sekunden", "seconds", "ثانية"),
        Triple("zurück", "back", "للخلف"),
        Triple("vorher", "before", "قبل"),
        Triple("Programm", "Guide", "البرنامج"),
        Triple("Sendern", "channels", "قنوات"),
        Triple("Titel", "titles", "عناوين"),
        Triple("Quellen", "sources", "مصادر"),
        Triple("Besetzung", "Cast", "طاقم التمثيل"),
        Triple("Gerät", "Device", "الجهاز"),
        Triple("Ton", "Audio", "الصوت"),
        Triple("von", "of", "من"),
        Triple("und", "and", "و"),
    )
    private val RX = G.map { Regex("(?<![\\p{L}])" + Regex.escape(it.first) + "(?![\\p{L}])") to it }

    fun fix(s: String, arabic: Boolean): String {
        if (s.length < 3) return s
        var out = s
        var hit = false
        for ((rx, g) in RX) {
            if (rx.containsMatchIn(out)) { out = rx.replace(out, java.util.regex.Matcher.quoteReplacement(if (arabic) g.third else g.second)); hit = true }
        }
        return if (hit) out else s
    }
}
