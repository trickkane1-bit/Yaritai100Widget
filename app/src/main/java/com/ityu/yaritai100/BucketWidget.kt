package com.ityu.yaritai100

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import kotlin.concurrent.thread

class BucketWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(context, manager, it) }
        // スプレッドシートから最新を取り直す
        val pr = goAsync()
        thread { try { fetchList(context); refreshAll(context) } finally { pr.finish() } }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val p = prefs(context)
        when (intent.action) {
            ACTION_NEXT -> {
                p.edit().putInt(KEY_OFFSET, p.getInt(KEY_OFFSET, 0) + 1).putInt(KEY_PENDING, -1).apply()
                refreshAll(context)
            }
            ACTION_DONE -> {
                val no = intent.getIntExtra(EXTRA_NO, -1)
                if (p.getInt(KEY_PENDING, -1) != no) {
                    p.edit().putInt(KEY_PENDING, no).apply()      // 1回目：確認表示
                    refreshAll(context)
                    return
                }
                // 2回目：確定 → まず手元を更新して表示、裏でスプレッドシートへ送る
                p.edit().putInt(KEY_PENDING, -1).apply()
                saveCache(context, loadItems(context).map { if (it.no == no) it.copy(s = 3) else it })
                refreshAll(context)
                val pr = goAsync()
                thread {
                    try {
                        val body = get("$APP_URL&api=set&id=$no&s=3")
                        if (body != null) parseAndCache(context, body)
                        refreshAll(context)
                    } finally { pr.finish() }
                }
            }
            ACTION_SYNC -> {
                val pr = goAsync()
                thread { try { fetchList(context); refreshAll(context) } finally { pr.finish() } }
            }
        }
    }

    companion object {
        private const val ACTION_NEXT = "com.ityu.yaritai100.NEXT"
        private const val ACTION_DONE = "com.ityu.yaritai100.DONE"
        private const val ACTION_SYNC = "com.ityu.yaritai100.SYNC"
        private const val EXTRA_NO = "no"
        private const val KEY_OFFSET = "offset"
        private const val KEY_DATE = "date"
        private const val KEY_PENDING = "pending"
        private const val KEY_CACHE = "items_json"
        private const val KEY_SYNCED = "synced"

        private fun prefs(c: Context) = c.getSharedPreferences("y100", Context.MODE_PRIVATE)

        fun refreshAll(c: Context) {
            val m = AppWidgetManager.getInstance(c)
            m.getAppWidgetIds(ComponentName(c, BucketWidget::class.java)).forEach { render(c, m, it) }
        }

        fun requestSync(c: Context) {
            c.sendBroadcast(Intent(c, BucketWidget::class.java).setAction(ACTION_SYNC))
        }

        /* ---------- 通信 ---------- */
        private fun get(url: String): String? = try {
            val con = URL(url).openConnection() as HttpURLConnection
            con.connectTimeout = 8000; con.readTimeout = 8000
            con.instanceFollowRedirects = true
            con.inputStream.bufferedReader().use { it.readText() }.also { con.disconnect() }
        } catch (e: Exception) { null }

        private fun fetchList(c: Context) {
            if (API_URL.isEmpty()) return
            get("$APP_URL&api=list")?.let { parseAndCache(c, it) }
        }

        private fun parseAndCache(c: Context, body: String) {
            try {
                val arr = JSONObject(body).optJSONArray("items") ?: return
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    Item(o.getInt("id"), o.getString("t"), o.optString("c", "体験"), o.optInt("s", 0))
                }
                saveCache(c, list)
                prefs(c).edit().putLong(KEY_SYNCED, System.currentTimeMillis()).apply()
            } catch (e: Exception) { /* 合言葉違いなどは無視して前回の内容を使う */ }
        }

        /* ---------- 手元の保存 ---------- */
        private fun saveCache(c: Context, list: List<Item>) {
            val arr = JSONArray()
            list.forEach { arr.put(JSONObject().put("id", it.no).put("t", it.title).put("c", it.cat).put("s", it.s)) }
            prefs(c).edit().putString(KEY_CACHE, arr.toString()).apply()
        }

        private fun loadItems(c: Context): List<Item> {
            val s = prefs(c).getString(KEY_CACHE, null) ?: return ITEMS
            return try {
                val arr = JSONArray(s)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    Item(o.getInt("id"), o.getString("t"), o.getString("c"), o.getInt("s"))
                }
            } catch (e: Exception) { ITEMS }
        }

        /** 日付ごとに決まる1枚（未達成の中から）。「もう1枚」でずらす。 */
        private fun pick(c: Context, items: List<Item>): Item? {
            if (items.isEmpty()) return null
            val p = prefs(c)
            val today = LocalDate.now().toString()
            if (p.getString(KEY_DATE, "") != today) {
                p.edit().putString(KEY_DATE, today).putInt(KEY_OFFSET, 0).putInt(KEY_PENDING, -1).apply()
            }
            val pool = items.filter { it.s < 3 }.ifEmpty { items }
            val seed = today.fold(2166136261L) { h, ch -> ((h xor ch.code.toLong()) * 16777619L) and 0xFFFFFFFFL }
            return pool[((seed + p.getInt(KEY_OFFSET, 0)) % pool.size).toInt()]
        }

        private fun broadcast(c: Context, action: String, code: Int, no: Int = -1): PendingIntent {
            val i = Intent(c, BucketWidget::class.java).setAction(action).putExtra(EXTRA_NO, no)
            return PendingIntent.getBroadcast(c, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        fun render(c: Context, m: AppWidgetManager, id: Int) {
            val items = loadItems(c)
            val item = pick(c, items) ?: return
            val p = prefs(c)
            val doneCount = items.count { it.s == 3 }
            val pending = p.getInt(KEY_PENDING, -1) == item.no
            val stLabel = arrayOf("", " ・調べた", " ・計画中", " ・達成")[item.s.coerceIn(0, 3)]

            val v = RemoteViews(c.packageName, R.layout.widget_bucket)
            v.setTextViewText(R.id.label, "★ 今日の1枚  No.${item.no}$stLabel   達成 $doneCount/${items.size}")
            v.setTextViewText(R.id.cat, item.cat)
            v.setTextViewText(R.id.title, item.title)
            v.setTextViewText(R.id.hint, HINTS[item.cat] ?: "")
            v.setTextViewText(R.id.btnDone, if (pending) "もう一度で確定" else "達成！")

            val open = PendingIntent.getActivity(
                c, 0, Intent(Intent.ACTION_VIEW, Uri.parse(APP_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            v.setOnClickPendingIntent(R.id.title, open)
            v.setOnClickPendingIntent(R.id.label, broadcast(c, ACTION_SYNC, 3))   // ラベルをタップで手動同期
            v.setOnClickPendingIntent(R.id.btnNext, broadcast(c, ACTION_NEXT, 1))
            v.setOnClickPendingIntent(R.id.btnDone, broadcast(c, ACTION_DONE, 2, item.no))
            m.updateAppWidget(id, v)
        }
    }
}
