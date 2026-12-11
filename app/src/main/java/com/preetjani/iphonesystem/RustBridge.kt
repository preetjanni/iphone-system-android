package com.preetjani.iphonesystem

/**
 * JNI bridge to the Rust core (libiphone_core.so), mirroring AURA's
 * architecture. If the .so is absent (Kotlin-only build), identical Kotlin
 * fallback logic is used so the app can never crash.
 */
object RustBridge {
    private val loaded: Boolean = try {
        System.loadLibrary("iphone_core")
        true
    } catch (t: Throwable) {
        false
    }

    val isNativeLoaded: Boolean get() = loaded

    private external fun nativeVersion(): String
    private external fun nativeRank(query: String, labels: String): String
    private external fun nativeCatalog(): String
    private external fun nativeEval(expr: String): String

    fun version(): String =
        if (loaded) runCatching { nativeVersion() }.getOrElse { "iphone_core (kotlin fallback)" }
        else "iphone_core (kotlin fallback)"

    /** Returns indices of matching labels, best first. */
    fun rank(query: String, labels: List<String>): List<Int> {
        if (loaded) {
            runCatching {
                val out = nativeRank(query, labels.joinToString("\n"))
                if (out.isEmpty()) return emptyList()
                return out.split(",").mapNotNull { it.trim().toIntOrNull() }
            }
        }
        return labels.indices
            .map { it to fallbackScore(query, labels[it]) }
            .filter { it.second >= 0 }
            .sortedWith(compareByDescending<Pair<Int, Int>> { it.second }.thenBy { it.first })
            .map { it.first }
    }

    private fun fallbackScore(query: String, candidate: String): Int {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return 0
        val c = candidate.lowercase()
        if (c == q) return 1000
        if (c.startsWith(q)) return 800
        if (c.split(Regex("[^a-z0-9]")).any { it.startsWith(q) }) return 600
        val pos = c.indexOf(q)
        if (pos >= 0) return 400 - minOf(pos, 100)
        var i = 0
        for (ch in c) if (i < q.length && ch == q[i]) i++
        return if (i == q.length) 100 else -1
    }

    data class StoreEntry(val name: String, val packageName: String, val section: String, val tagline: String)

    fun catalog(): List<StoreEntry> {
        val raw: String = if (loaded) {
            runCatching { nativeCatalog() }.getOrElse { FALLBACK_CATALOG }
        } else FALLBACK_CATALOG
        return raw.lines().filter { it.isNotBlank() }.mapNotNull { line ->
            val p = line.split("|")
            if (p.size == 4) StoreEntry(p[0], p[1], p[2], p[3]) else null
        }
    }

    fun eval(expr: String): String =
        if (loaded) runCatching { nativeEval(expr) }.getOrElse { fallbackEval(expr) }
        else fallbackEval(expr)

    private fun fallbackEval(expr: String): String {
        val clean = expr.replace(" ", "").replace("×", "*").replace("÷", "/").replace("−", "-")
        if (clean.isEmpty()) return "0"
        return try {
            val parser = FallbackParser(clean)
            val v = parser.parseAdd()
            if (!parser.atEnd() || !v.isFinite()) "Error"
            else if (v == v.toLong().toDouble() && kotlin.math.abs(v) < 1e15) v.toLong().toString()
            else v.toString().trimEnd('0').trimEnd('.')
        } catch (e: Exception) {
            "Error"
        }
    }

    private class FallbackParser(private val s: String) {
        private var pos = 0
        fun atEnd() = pos >= s.length
        fun parseAdd(): Double {
            var v = parseMul()
            while (pos < s.length && (s[pos] == '+' || s[pos] == '-')) {
                val op = s[pos++]
                val r = parseMul()
                v = if (op == '+') v + r else v - r
            }
            return v
        }
        private fun parseMul(): Double {
            var v = parseFactor()
            while (pos < s.length && (s[pos] == '*' || s[pos] == '/' || s[pos] == '%')) {
                val op = s[pos++]
                if (op == '%') { v /= 100.0; continue }
                val r = parseFactor()
                v = if (op == '*') v * r else {
                    if (r == 0.0) throw ArithmeticException("div0")
                    v / r
                }
            }
            return v
        }
        private fun parseFactor(): Double {
            if (pos >= s.length) throw IllegalArgumentException("eof")
            return when (s[pos]) {
                '-' -> { pos++; -parseFactor() }
                '+' -> { pos++; parseFactor() }
                '(' -> {
                    pos++
                    val v = parseAdd()
                    if (pos >= s.length || s[pos] != ')') throw IllegalArgumentException("paren")
                    pos++; v
                }
                else -> {
                    val start = pos
                    var dot = false
                    while (pos < s.length && (s[pos].isDigit() || (s[pos] == '.' && !dot))) {
                        if (s[pos] == '.') dot = true
                        pos++
                    }
                    if (start == pos) throw IllegalArgumentException("num")
                    s.substring(start, pos).toDouble()
                }
            }
        }
    }

    private const val FALLBACK_CATALOG = """WhatsApp Messenger|com.whatsapp|today|Simple, reliable messaging
Instagram|com.instagram.android|today|Photos, reels and stories
YouTube|com.google.android.youtube|today|Videos and music for everyone
Spotify|com.spotify.music|today|Music and podcasts
Telegram|org.telegram.messenger|apps|Fast, secure messaging
Google Pay|com.google.android.apps.nbu.paisa.user|apps|Payments made simple
PhonePe|com.phonepe.app|apps|UPI payments and recharges
Flipkart|com.flipkart.android|apps|Online shopping
Amazon India|in.amazon.mShop.android.shopping|apps|Shop millions of products
Meesho|com.meesho.supply|apps|Online shopping at low prices
Zomato|com.application.zomato|apps|Food delivery and dining
Swiggy|in.swiggy.android|apps|Food and grocery delivery
Google Maps|com.google.android.apps.maps|apps|Navigation and places
Gmail|com.google.android.gm|apps|Email by Google
Google Chrome|com.android.chrome|apps|Fast, secure browser
Truecaller|com.truecaller|apps|Caller ID and spam block
ShareChat|in.mohalla.sharechat|apps|Indian social network
JioCinema|com.jio.media.ondemand|today|Movies, shows and live sports
Hotstar|in.startv.hotstar|today|Disney+ Hotstar streaming
MX Player|com.mxtech.videoplayer.ad|apps|Video player and OTT
VLC|org.videolan.vlc|apps|Plays every video format
Adobe Acrobat|com.adobe.reader|apps|PDF reader and editor
Microsoft Word|com.microsoft.office.word|apps|Documents on the go
Canva|com.canva.editor|apps|Design anything easily
CapCut|com.lemon.lvoverseas|today|Video editor with effects
Snapchat|com.snapchat.android|today|Camera, snaps and stories
X (Twitter)|com.twitter.android|apps|News and conversations
Facebook|com.facebook.katana|apps|Connect with friends
LinkedIn|com.linkedin.android|apps|Professional network
Zoom|us.zoom.videomeetings|apps|Video meetings
BGMI|com.pubg.imobile|games|Battlegrounds Mobile India
Free Fire MAX|com.dts.freefiremax|games|Battle royale action
Candy Crush Saga|com.king.candycrushsaga|games|Match-3 puzzle fun
Subway Surfers|com.kiloo.subwaysurf|games|Endless runner adventure
Ludo King|com.ludo.king|games|Classic board game with friends
8 Ball Pool|com.miniclip.eightballpool|games|Play pool with the world
Asphalt Legends|com.gameloft.android.ANMP.GloftA9HM|games|Arcade racing
Call of Duty Mobile|com.activision.callofduty.shooter|games|FPS action on mobile
Temple Run 2|com.imangi.templerun2|games|Run from the demon monkeys
Hill Climb Racing|com.fingersoft.hillclimb|games|Physics driving fun
Dream11|com.dream11|games|Fantasy sports
Chess.com|com.chess|games|Play chess online"""
}
