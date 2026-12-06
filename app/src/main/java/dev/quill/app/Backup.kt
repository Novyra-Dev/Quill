package dev.quill.app

import org.json.JSONArray
import org.json.JSONObject

/** JSON backup: one file with every quote. Importing adds new quotes and skips ones you already have. */
object Backup {
    fun toJson(list: List<Quote>): String {
        val arr = JSONArray()
        for (q in list) {
            arr.put(
                JSONObject()
                    .put("text", q.text)
                    .put("author", q.author)
                    .put("source", q.source)
                    .put("kind", q.kind)
                    .put("note", q.note)
                    .put("tags", q.tags)
                    .put("favorite", q.favorite)
                    .put("createdAt", q.createdAt)
            )
        }
        return JSONObject().put("app", "Quill").put("version", 1).put("quotes", arr).toString(2)
    }

    fun fromJson(s: String): List<Quote> {
        val arr = JSONObject(s).getJSONArray("quotes")
        val out = ArrayList<Quote>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val text = o.optString("text").trim()
            if (text.isEmpty()) continue
            out += Quote(
                text = text,
                author = o.optString("author"),
                source = o.optString("source"),
                kind = o.optString("kind", "Book").ifBlank { "Book" },
                note = o.optString("note"),
                tags = o.optString("tags"),
                favorite = o.optBoolean("favorite", false),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
        }
        return out
    }

    fun key(q: Quote): String = (q.text.trim() + "|" + q.author.trim()).lowercase()
}
