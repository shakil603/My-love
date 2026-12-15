package com.amora.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object Store {
    private fun p(ctx: Context) = ctx.getSharedPreferences("amora", Context.MODE_PRIVATE)

    fun get(ctx: Context, key: String, def: String): String =
        p(ctx).getString(key, null)?.takeIf { it.isNotBlank() } ?: def

    fun set(ctx: Context, key: String, value: String) {
        p(ctx).edit().putString(key, value).apply()
    }

    fun loadChat(ctx: Context, chatId: String): List<Message> = try {
        val arr = JSONArray(p(ctx).getString("chat_" + chatId, "[]") ?: "[]")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Message(true, text = o.optString("t"), time = o.optString("at", "earlier"))
        }
    } catch (e: Exception) { emptyList() }

    /* ---- full backup: every saved setting, account and chat as one JSON ---- */
    fun exportAll(ctx: Context): String {
        val o = org.json.JSONObject()
        for ((kk, v) in p(ctx).all) if (v is String) o.put(kk, v)
        return o.toString()
    }

    fun importAll(ctx: Context, json: String): Boolean = try {
        val o = org.json.JSONObject(json)
        val e = p(ctx).edit()
        for (kk in o.keys()) e.putString(kk, o.getString(kk))
        e.apply()
        true
    } catch (_: Exception) { false }

    /* ---- account registry: username + email/phone + password; soft delete & restore ---- */
    private fun accArr(ctx: Context): org.json.JSONArray =
        try { org.json.JSONArray(get(ctx, "accounts", "[]")) } catch (_: Exception) { org.json.JSONArray() }

    private fun saveAcc(ctx: Context, a: org.json.JSONArray) = set(ctx, "accounts", a.toString())

    fun findAccount(ctx: Context, idOrContact: String): org.json.JSONObject? {
        val a = accArr(ctx)
        val q = idOrContact.trim().removePrefix("@").lowercase()
        if (q.isEmpty()) return null
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            if (o.getString("u").lowercase() == q || o.getString("c").lowercase() == q) return o
        }
        return null
    }

    fun addAccount(ctx: Context, user: String, contact: String, pass: String): String? {
        if (findAccount(ctx, user) != null) return "That username is already taken"
        if (findAccount(ctx, contact) != null) return "That email / phone is already registered"
        val a = accArr(ctx)
        a.put(
            org.json.JSONObject()
                .put("u", user.trim().removePrefix("@"))
                .put("c", contact.trim())
                .put("p", pass)
                .put("del", false)
        )
        saveAcc(ctx, a)
        return null
    }

    fun setAccountDeleted(ctx: Context, user: String, deleted: Boolean) {
        val a = accArr(ctx)
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            if (o.getString("u").equals(user.trim().removePrefix("@"), true)) o.put("del", deleted)
        }
        saveAcc(ctx, a)
    }

    fun blocked(ctx: Context): Set<String> =
        get(ctx, "blocked", "").split(",").filter { it.isNotBlank() }.toSet()

    fun setBlocked(ctx: Context, ids: Set<String>) = set(ctx, "blocked", ids.joinToString(","))

    fun following(ctx: Context): Set<String> =
        get(ctx, "following", "").split(",").filter { it.isNotBlank() }.toSet()

    fun setFollowing(ctx: Context, ids: Set<String>) = set(ctx, "following", ids.joinToString(","))

    fun avatar(ctx: Context): String =
        get(ctx, "pavatar", "")

    fun loadFiles(ctx: Context): List<Array<String>> = try {
        val arr = JSONArray(p(ctx).getString("files", "[]") ?: "[]")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            arrayOf(o.optString("n"), o.optString("u"), o.optString("m"), o.optString("s"))
        }
    } catch (_: Exception) { emptyList() }

    fun addFile(ctx: Context, name: String, uri: String, mime: String, size: String) {
        try {
            val arr = JSONArray(p(ctx).getString("files", "[]") ?: "[]")
            arr.put(JSONObject().put("n", name).put("u", uri).put("m", mime).put("s", size))
            p(ctx).edit().putString("files", arr.toString()).apply()
        } catch (_: Exception) {}
    }

    fun removeFile(ctx: Context, index: Int) {
        try {
            val arr = JSONArray(p(ctx).getString("files", "[]") ?: "[]")
            val out = JSONArray()
            for (i in 0 until arr.length()) if (i != index) out.put(arr.getJSONObject(i))
            p(ctx).edit().putString("files", out.toString()).apply()
        } catch (_: Exception) {}
    }

    fun appendChat(ctx: Context, chatId: String, text: String) {
        try {
            val key = "chat_" + chatId
            val arr = JSONArray(p(ctx).getString(key, "[]") ?: "[]")
            arr.put(JSONObject().put("t", text).put("at", "earlier"))
            p(ctx).edit().putString(key, arr.toString()).apply()
        } catch (_: Exception) {}
    }
}

data class Story(val name: String, val url: String, val isAdd: Boolean = false)

data class Post(
    val authorId: String,
    val author: String,
    val avatar: String,
    val meta: String,
    val text: String,
    val image: String?,
    val likes: String,
    val comments: String,
    val verified: Boolean = false,
    val fileName: String? = null,
    val fileMeta: String? = null,
    val allowDl: Boolean = true
)

data class Chat(
    val id: String,
    val name: String,
    val avatar: String,
    val last: String,
    val time: String,
    val unread: Int,
    val online: Boolean,
    val kind: String = "friend",   // friend | match | group | work
    val pinned: Boolean = false
)

data class Message(
    val mine: Boolean,
    val text: String? = null,
    val fileName: String? = null,
    val fileMeta: String? = null,
    val image: String? = null,
    val time: String,
    val sender: String? = null,
    val senderAvatar: String? = null,
    val voice: Boolean = false,
    val voiceLen: String = "0:42",
    val reaction: String? = null,
    val quoted: String? = null
)

data class User(
    val id: String,
    val name: String,
    val handle: String,
    val avatar: String,
    val cover: String,
    val bio: String,
    val job: String,
    val location: String,
    val distance: String,
    val followers: String,
    val following: String,
    val postCount: String,
    val interests: List<String>,
    val photos: List<String>,
    val verified: Boolean = false,
    val online: Boolean = false,
    val match: Int = 0
)

object Mock {
    private const val U = "https://images.unsplash.com"

    val usersAll = listOf(
        User(
            "1", "Amara Okoye", "@amara.o", "$U/photo-1524504388940-b1c1722653e1?w=400", "$U/photo-1507525428034-b723cf961d3e?w=900",
            "Sunset chaser · UX designer by day, salsa dancer by night. Looking for someone who laughs at bad puns.",
            "UX Designer · Figma Expert", "Lagos → Dhaka", "4 km away", "12.8k", "341", "208",
            listOf("Design", "Afrobeats", "Travel", "Salsa", "Photography"),
            listOf("$U/photo-1506905925346-21bda4d32df4?w=300", "$U/photo-1470770841072-f978cf4d019e?w=300", "$U/photo-1501785888041-af3ef285b470?w=300", "$U/photo-1519904981063-b0cf448d479e?w=300", "$U/photo-1507525428034-b723cf961d3e?w=300", "$U/photo-1540959733332-eab4deabeeaf?w=300"),
            verified = true, online = true, match = 94
        ),
        User(
            "3", "Rafi Ahmed", "@rafi.codes", "$U/photo-1500648767791-00dcc994a43e?w=400", "$U/photo-1519904981063-b0cf448d479e?w=900",
            "Full-stack dev · open-source maintainer · cricket on weekends \uD83C\uDFCF",
            "Senior Engineer · Phoenix Team", "Dhaka, Bangladesh", "2 km away", "8.4k", "512", "164",
            listOf("Coding", "Cricket", "Coffee", "Gaming"),
            listOf("$U/photo-1519389950473-47ba0277781c?w=300", "$U/photo-1498050108023-c5249f4df085?w=300", "$U/photo-1517180102446-f3ece451e9d8?w=300", "$U/photo-1515879218367-8466d910aaa4?w=300", "$U/photo-1550745165-9bc0b252726f?w=300", "$U/photo-1526374965328-7f61d4dc18c5?w=300"),
            online = true
        ),
        User(
            "5", "Yuki Tanaka", "@yuki.t", "$U/photo-1534528741775-53994a69daeb?w=400", "$U/photo-1540959733332-eab4deabeeaf?w=900",
            "Filmmaker in Tokyo · neon nights & quiet mornings · currently editing my first short film \uD83C\uDFAC",
            "Filmmaker · Studio Hikari", "Tokyo, Japan", "8,912 km away", "31.2k", "127", "482",
            listOf("Film", "City walks", "Ramen", "Jazz"),
            listOf("$U/photo-1540959733332-eab4deabeeaf?w=300", "$U/photo-1503899036084-c55cdd92da26?w=300", "$U/photo-1493976040374-85c8e12f0c0e?w=300", "$U/photo-1480796927426-f609979314bd?w=300", "$U/photo-1526481280693-3bfa7568e0f3?w=300", "$U/photo-1542051841857-5f90071e7989?w=300"),
            verified = true
        ),
        User(
            "6", "Omar Haddad", "@omarh", "$U/photo-1506794778202-cad84cf45f1d?w=400", "$U/photo-1470770841072-f978cf4d019e?w=900",
            "Brand designer & weekend mountaineer. Ask me about typography or trail routes.",
            "Brand Designer · Freelance", "Beirut, Lebanon", "6,204 km away", "5.1k", "289", "97",
            listOf("Branding", "Hiking", "Espresso"),
            listOf("$U/photo-1464822759023-fed622ff2c3b?w=300", "$U/photo-1454496522488-7a8e488e8606?w=300", "$U/photo-1486870591958-9b9d0d1dda99?w=300", "$U/photo-1522163182402-834f871fd851?w=300", "$U/photo-1508963493744-76fce69379c0?w=300", "$U/photo-1519681393784-d120267933ba?w=300")
        ),
        User(
            "7", "Sofia Martínez", "@sofia.mz", "$U/photo-1494790108377-be9c29b29330?w=400", "$U/photo-1507525428034-b723cf961d3e?w=900",
            "Travel writer · 34 countries and counting · Barcelona is home but the world is the office \uD83C\uDF0D",
            "Travel Writer · Nómada Mag", "Barcelona, Spain", "9,804 km away", "48.2k", "203", "612",
            listOf("Travel", "Writing", "Surf", "Tapas"),
            listOf("$U/photo-1507525428034-b723cf961d3e?w=300", "$U/photo-1506905925346-21bda4d32df4?w=300", "$U/photo-1476514525535-07fb3b4ae5f1?w=300", "$U/photo-1530521954074-e64f6810b32d?w=300", "$U/photo-1476900543704-4312b78632f8?w=300", "$U/photo-1502791451862-7bd8c1df43a7?w=300"),
            verified = true, online = true
        ),
        User(
            "8", "Daniel Okafor", "@dan.builds", "$U/photo-1472099645785-5658abf4ff4e?w=400", "$U/photo-1519389950473-47ba0277781c?w=900",
            "Product lead · building open tools for creators · mentor at StartupHub",
            "Product Lead · Forge Labs", "Nairobi, Kenya", "5,311 km away", "22.6k", "418", "289",
            listOf("Product", "Open source", "Running"),
            listOf("$U/photo-1498050108023-c5249f4df085?w=300", "$U/photo-1515879218367-8466d910aaa4?w=300", "$U/photo-1531482615713-2afd69097998?w=300", "$U/photo-1522202176988-66273c2fd55f?w=300", "$U/photo-1517245386807-bb43f82c33c4?w=300", "$U/photo-1552664730-d307ca884978?w=300"),
            verified = true
        )
    )

    val users: List<User> get() = if (DemoX.on.value) usersAll else emptyList()

    fun user(id: String): User = usersAll.firstOrNull { it.id == id } ?: usersAll.first()

    val storiesAll = listOf(
        Story("You", "", isAdd = true),
        Story("Sofia", "$U/photo-1494790108377-be9c29b29330?w=200"),
        Story("Rafi", "$U/photo-1500648767791-00dcc994a43e?w=200"),
        Story("Yuki", "$U/photo-1534528741775-53994a69daeb?w=200"),
        Story("Omar", "$U/photo-1506794778202-cad84cf45f1d?w=200"),
        Story("Amara", "$U/photo-1524504388940-b1c1722653e1?w=200")
    )

    val postsAll = listOf(
        Post(
            "7", "Sofia Martínez", "$U/photo-1494790108377-be9c29b29330?w=200",
            "Barcelona · 12 min · Public",
            "Golden hour on the coast — sometimes the best plans are no plans at all \uD83E\uDDE1",
            "$U/photo-1507525428034-b723cf961d3e?w=800",
            "2.4k", "186", verified = true
        ),
        Post(
            "8", "Daniel Okafor", "$U/photo-1472099645785-5658abf4ff4e?w=200",
            "Product Lead · 1 h · Network",
            "Sharing our open-source launch playbook — 40 pages, free for everyone \uD83D\uDE80",
            null, "891", "92",
            fileName = "Launch-Playbook-2026.pdf", fileMeta = "40 pages · 8.2 MB · Tap to preview"
        ),
        Post(
            "5", "Yuki Tanaka", "$U/photo-1534528741775-53994a69daeb?w=200",
            "Tokyo · 31 min · Public",
            "Night walk in Shibuya. The city never sleeps and honestly, same \uD83C\uDF03",
            "$U/photo-1540959733332-eab4deabeeaf?w=800",
            "8.1k", "432", allowDl = false
        )
    )

    val chatsAll = listOf(
        Chat("1", "Amara \uD83D\uDC98", "$U/photo-1524504388940-b1c1722653e1?w=200", "typing…", "now", 2, true, kind = "match", pinned = true),
        Chat("2", "Project Phoenix \uD83D\uDCBC", "$U/photo-1522071820081-009f0129c71c?w=200", "\uD83D\uDCCA Nadia: Q3-Forecast.xlsx · 2.1 MB", "09:12", 5, false, kind = "work", pinned = true),
        Chat("3", "Rafi Ahmed", "$U/photo-1500648767791-00dcc994a43e?w=200", "\uD83C\uDF99 Voice message · 0:42", "08:47", 0, true),
        Chat("4", "Family ❤️", "$U/photo-1511895426328-dc8714191300?w=200", "\uD83D\uDCF7 Mum shared 4 photos", "Yesterday", 0, false, kind = "group"),
        Chat("5", "Yuki Tanaka", "$U/photo-1534528741775-53994a69daeb?w=200", "\uD83C\uDFAC trailer_final_v3.mp4 · seen", "Yesterday", 0, false),
        Chat("6", "Omar Haddad", "$U/photo-1506794778202-cad84cf45f1d?w=200", "\uD83D\uDDDC assets-pack.zip · 48 files", "Mon", 0, false)
    )

    val stories get() = if (DemoX.on.value) storiesAll else storiesAll.take(0)
    val posts get() = if (DemoX.on.value) postsAll else postsAll.take(0)
    val chats: List<Chat> get() = if (DemoX.on.value) chatsAll else emptyList()

    val messages = listOf(
        Message(false, text = "Hey! Did you check the gallery I sent? \uD83D\uDDBC", time = "09:02"),
        Message(false, image = "$U/photo-1506905925346-21bda4d32df4?w=500", time = "09:02", reaction = "\uD83D\uDE0D"),
        Message(true, fileName = "Trip-Itinerary-Bali.pdf", fileMeta = "12 pages · 3.4 MB · tap to preview", time = "09:05"),
        Message(false, voice = true, voiceLen = "0:42", time = "09:06"),
        Message(true, text = "Can't wait! Also sending the budget sheet \uD83E\uDDFE", time = "09:07",
            quoted = "Voice message · 0:42"),
        Message(true, fileName = "Bali-Budget.xlsx", fileMeta = "3 sheets · 214 KB · live preview ✓", time = "09:07", reaction = "\uD83D\uDD25")
    )

    val groupMessages = listOf(
        Message(false, text = "Morning team! Stand-up in 20 minutes \uD83D\uDE80", time = "08:50",
            sender = "Nadia Hossain", senderAvatar = "$U/photo-1494790108377-be9c29b29330?w=200"),
        Message(false, fileName = "Q3-Forecast.xlsx", fileMeta = "3 sheets · 2.1 MB · live preview ✓", time = "08:56",
            sender = "Nadia Hossain", senderAvatar = "$U/photo-1494790108377-be9c29b29330?w=200", reaction = "\uD83D\uDC4D"),
        Message(false, text = "Numbers are looking great this quarter \uD83D\uDCC8", time = "09:01",
            sender = "Rafi Ahmed", senderAvatar = "$U/photo-1500648767791-00dcc994a43e?w=200"),
        Message(true, text = "Reviewed ✅ adding two comments on sheet 2", time = "09:08",
            quoted = "Q3-Forecast.xlsx"),
        Message(false, voice = true, voiceLen = "0:18", time = "09:10",
            sender = "Rafi Ahmed", senderAvatar = "$U/photo-1500648767791-00dcc994a43e?w=200")
    )

    val replies = listOf(
        "Haha yes!! \uD83D\uDE02",
        "That sounds perfect \uD83D\uDC98",
        "Okay okay, send it over \uD83D\uDE4C",
        "I was just thinking the same thing!",
        "Deal. Coffee's on me ☕"
    )

    val profileGrid = listOf(
        "$U/photo-1506905925346-21bda4d32df4?w=300",
        "$U/photo-1470770841072-f978cf4d019e?w=300",
        "$U/photo-1501785888041-af3ef285b470?w=300",
        "$U/photo-1519904981063-b0cf448d479e?w=300",
        "$U/photo-1507525428034-b723cf961d3e?w=300",
        "$U/photo-1540959733332-eab4deabeeaf?w=300"
    )

    val discover = Triple(
        "$U/photo-1524504388940-b1c1722653e1?w=700",
        "Amara, 26",
        "4 km away · UX Designer · 94% match"
    )
}
