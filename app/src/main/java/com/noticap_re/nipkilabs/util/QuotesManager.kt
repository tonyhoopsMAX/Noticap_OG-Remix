package com.noticap_re.nipkilabs.util

import com.noticap_re.nipkilabs.data.DailyQuote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

/**
 * Provides curated multilingual quotes offline in all 6 languages,
 * with optional online syncing (OFF by default) using zenquotes.io / dummyjson.com
 * and seamless offline fallback on network timeout or failure.
 */
object QuotesManager {

    private val enQuotes = listOf(
        DailyQuote("Peace begins the moment you choose what gets your attention.", "NotiCap"),
        DailyQuote("Silence between notifications is where deep work lives.", "NotiCap"),
        DailyQuote("You don't have to answer every ping to stay connected.", "NotiCap"),
        DailyQuote("A quiet status bar is a calmer afternoon.", "NotiCap"),
        DailyQuote("Guard your focus first; your held inbox keeps everything safe.", "NotiCap"),
        DailyQuote("Small daily caps compound into hours of reclaimed calm.", "NotiCap"),
    )

    private val bnQuotes = listOf(
        DailyQuote("কী আপনার মনোযোগ পাবে তা ঠিক করার মুহূর্তেই শান্তি শুরু হয়।", "NotiCap"),
        DailyQuote("অপ্রয়োজনীয় পিং কমালেই কাজে গভীর মনোযোগ ফেরে।", "NotiCap"),
        DailyQuote("সব নোটিফিকেশনের উত্তর সাথে সাথে না দিলেও চলবে।", "NotiCap"),
        DailyQuote("নীরব স্ট্যাটাস বার মানেই আরও শান্ত একটি দিন।", "NotiCap"),
    )

    private val esQuotes = listOf(
        DailyQuote("La calma empieza cuando eliges qué merece tu atención.", "NotiCap"),
        DailyQuote("El silencio entre avisos es donde nace el enfoque profundo.", "NotiCap"),
        DailyQuote("No tienes que responder cada vibración al instante.", "NotiCap"),
        DailyQuote("Una barra de estado tranquila te regala mejores horas.", "NotiCap"),
    )

    private val hiQuotes = listOf(
        DailyQuote("शांति तब शुरू होती है जब आप चुनते हैं कि आपका ध्यान कहाँ जाएगा।", "NotiCap"),
        DailyQuote("अनावश्यक सूचनाओं के बिना ही गहरा काम संभव होता है।", "NotiCap"),
        DailyQuote("हर पिंग का तुरंत जवाब देना ज़रूरी नहीं है।", "NotiCap"),
        DailyQuote("शांत स्टेटस बार, शांत और बेहतर दिन।", "NotiCap"),
    )

    private val arQuotes = listOf(
        DailyQuote("يبدأ الهدوء لحظة تختار ما يستحق انتباهك.", "NotiCap"),
        DailyQuote("المساحة الصامتة بين التنبيهات هي موطن التركيز العميق.", "NotiCap"),
        DailyQuote("ليس عليك الرد على كل إشعار فور وصوله.", "NotiCap"),
        DailyQuote("شريط حالة هادئ يعني يومًا أكثر صفاءً.", "NotiCap"),
    )

    private val frQuotes = listOf(
        DailyQuote("Le calme commence lorsque vous choisissez ce qui mérite votre attention.", "NotiCap"),
        DailyQuote("Le silence entre les alertes est l'espace du travail profond.", "NotiCap"),
        DailyQuote("Inutile de répondre à chaque notification à la seconde.", "NotiCap"),
        DailyQuote("Une barre d'état apaisée offre une journée plus sereine.", "NotiCap"),
    )

    fun offlineQuote(language: AppLanguage, nowMs: Long = System.currentTimeMillis()): DailyQuote {
        val pool = when (language) {
            AppLanguage.ENGLISH -> enQuotes
            AppLanguage.BANGLA -> bnQuotes
            AppLanguage.SPANISH -> esQuotes
            AppLanguage.HINDI -> hiQuotes
            AppLanguage.ARABIC -> arQuotes
            AppLanguage.FRENCH -> frQuotes
        }
        val dayOfYear = Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.DAY_OF_YEAR)
        return pool[dayOfYear % pool.size]
    }

    suspend fun loadDailyQuote(
        language: AppLanguage,
        allowOnline: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): DailyQuote {
        val fallback = offlineQuote(language, nowMs)
        if (!allowOnline) return fallback

        return withContext(Dispatchers.IO) {
            fetchZenQuote() ?: fetchDummyJsonQuote() ?: fallback
        }
    }

    private fun fetchZenQuote(): DailyQuote? = runCatching {
        val conn = (URL("https://zenquotes.io/api/today").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 4_500
            readTimeout = 4_500
            setRequestProperty("User-Agent", "NotiCapOG/0.9.1.0")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = JSONArray(body)
            if (arr.length() == 0) return@runCatching null
            val obj = arr.getJSONObject(0)
            val q = obj.optString("q").trim()
            val a = obj.optString("a").trim().ifBlank { "Calm Wisdom" }
            if (q.isBlank()) null else DailyQuote(text = q, author = a, isOnline = true)
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun fetchDummyJsonQuote(): DailyQuote? = runCatching {
        val conn = (URL("https://dummyjson.com/quotes/random").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 4_500
            readTimeout = 4_500
            setRequestProperty("User-Agent", "NotiCapOG/0.9.1.0")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val obj = JSONObject(body)
            val q = obj.optString("quote").trim()
            val a = obj.optString("author").trim().ifBlank { "Calm Wisdom" }
            if (q.isBlank()) null else DailyQuote(text = q, author = a, isOnline = true)
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
