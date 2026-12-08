package com.jiro.app.data.repository

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset

/**
 * Cloud sync for Focus history/streaks and Scheduling.
 * Local SharedPreferences are retained as an offline cache and migration source.
 */
class JiroCloudDataRepository(context: Context) {
    private val app = context.applicationContext
    private val authPrefs = app.getSharedPreferences("jiro_secure_auth", Context.MODE_PRIVATE)
    private val historyPrefs = app.getSharedPreferences("jiro_focus_history", Context.MODE_PRIVATE)
    private val streakPrefs = app.getSharedPreferences("jiro_focus_streak", Context.MODE_PRIVATE)
    private val schedulePrefs = app.getSharedPreferences("jiro_schedules", Context.MODE_PRIVATE)

    companion object {
        private const val BASE_URL = "https://kkwprxvngxjeerjewrox.supabase.co"
        private const val PUBLISHABLE_KEY = "sb_publishable_xwbZvWHvy40I1eZUWYTmAw_lcHzaWMP"
    }

    private fun token(): String = authPrefs.getString("access_token", null)
        ?: throw IllegalStateException("Please sign in before syncing.")

    private fun userId(jwt: String): String {
        val payload = jwt.split(".").getOrNull(1) ?: error("Invalid session token.")
        val decoded = Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return JSONObject(String(decoded, Charsets.UTF_8)).getString("sub")
    }

    private fun request(path: String, method: String, body: JSONArray? = null, conflict: String? = null): String {
        val jwt = token()
        val url = buildString {
            append(BASE_URL).append("/rest/v1/").append(path)
            if (conflict != null) append(if (path.contains("?")) "&" else "?").append("on_conflict=").append(conflict)
        }
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("apikey", PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer $jwt")
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
            }
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) throw IllegalStateException("Cloud sync failed ($status): $response")
            return response
        } finally {
            connection.disconnect()
        }
    }

    suspend fun migrateAndPull(): Unit = withContext(Dispatchers.IO) {
        val jwt = token()
        val uid = userId(jwt)
        uploadFocus(uid)
        uploadStreak(uid)
        uploadSchedules(uid)
        pullFocus()
        pullStreak()
        pullSchedules()
        app.getSharedPreferences("jiro_cloud_sync", Context.MODE_PRIVATE)
            .edit().putBoolean("initial_migration_complete", true).putLong("last_sync_at", System.currentTimeMillis()).apply()
    }

    suspend fun syncLocalChanges(): Unit = withContext(Dispatchers.IO) {
        val uid = userId(token())
        uploadFocus(uid)
        uploadStreak(uid)
        uploadSchedules(uid)
        app.getSharedPreferences("jiro_cloud_sync", Context.MODE_PRIVATE)
            .edit().putLong("last_sync_at", System.currentTimeMillis()).apply()
    }

    private fun uploadFocus(uid: String) {
        val records = historyPrefs.getStringSet("sessions", emptySet()).orEmpty()
        if (records.isEmpty()) return
        val rows = JSONArray()
        records.forEach { raw ->
            val parts = raw.split("|")
            val date = parts.getOrNull(0)?.takeIf { runCatching { LocalDate.parse(it) }.isSuccess } ?: return@forEach
            val seconds = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 } ?: return@forEach
            val millis = parts.getOrNull(2)?.toLongOrNull() ?: return@forEach
            rows.put(JSONObject()
                .put("user_id", uid)
                .put("legacy_key", raw)
                .put("focus_date", date)
                .put("duration_seconds", seconds)
                .put("completed_at", Instant.ofEpochMilli(millis).toString()))
        }
        if (rows.length() > 0) request("focus_sessions", "POST", rows, "user_id,legacy_key")
    }

    private fun uploadStreak(uid: String) {
        val first = historyPrefs.getString("first_focus_date", null)
        val last = streakPrefs.getString("last_day", null)
        val rows = JSONArray().put(JSONObject()
            .put("user_id", uid)
            .put("days", streakPrefs.getInt("days", 0))
            .put("last_day", last ?: JSONObject.NULL)
            .put("first_focus_date", first ?: JSONObject.NULL))
        request("focus_streaks", "POST", rows, "user_id")
    }

    private fun uploadSchedules(uid: String) {
        val raw = schedulePrefs.getString("plans", "[]") ?: "[]"
        val plans = JSONArray(raw)
        if (plans.length() == 0) return
        val rows = JSONArray()
        for (i in 0 until plans.length()) {
            val plan = plans.getJSONObject(i)
            rows.put(JSONObject()
                .put("user_id", uid)
                .put("local_plan_id", plan.getLong("id"))
                .put("title", plan.getString("title"))
                .put("plan_date", plan.getString("date"))
                .put("start_time", plan.getString("start"))
                .put("end_time", plan.getString("end"))
                .put("enabled", plan.optBoolean("enabled", true)))
        }
        request("schedule_plans", "POST", rows, "user_id,local_plan_id")
    }

    private fun pruneDeletedSchedules() {
        val local = JSONArray(schedulePrefs.getString("plans", "[]") ?: "[]")
        val localIds = (0 until local.length()).map { local.getJSONObject(it).optLong("id") }.toSet()
        val remote = JSONArray(request("schedule_plans?select=local_plan_id", "GET"))
        val staleIds = (0 until remote.length()).map { remote.getJSONObject(it).optLong("local_plan_id") }
            .filterNot { it in localIds }
        if (staleIds.isEmpty()) return
        val filter = staleIds.joinToString(",")
        request("schedule_plans?local_plan_id=not.in.($filter)", "DELETE")
    }

    private fun pullFocus() {
        val response = request("focus_sessions?select=legacy_key", "GET")
        val rows = JSONArray(response)
        val merged = historyPrefs.getStringSet("sessions", emptySet()).orEmpty().toMutableSet()
        val days = historyPrefs.getStringSet("focused_days", emptySet()).orEmpty().toMutableSet()
        for (i in 0 until rows.length()) {
            val key = rows.getJSONObject(i).optString("legacy_key")
            if (key.isNotBlank()) {
                merged.add(key)
                key.substringBefore("|").takeIf { runCatching { LocalDate.parse(it) }.isSuccess }?.let(days::add)
            }
        }
        historyPrefs.edit().putStringSet("sessions", merged).putStringSet("focused_days", days).apply()
    }

    private fun pullStreak() {
        val rows = JSONArray(request("focus_streaks?select=days,last_day,first_focus_date", "GET"))
        if (rows.length() == 0) return
        val row = rows.getJSONObject(0)
        val editor = streakPrefs.edit().putInt("days", row.optInt("days", 0))
        if (!row.isNull("last_day")) editor.putString("last_day", row.getString("last_day"))
        editor.apply()
        if (!row.isNull("first_focus_date")) historyPrefs.edit().putString("first_focus_date", row.getString("first_focus_date")).apply()
    }

    private fun pullSchedules() {
        val rows = JSONArray(request("schedule_plans?select=local_plan_id,title,plan_date,start_time,end_time,enabled", "GET"))
        val merged = linkedMapOf<Long, JSONObject>()
        val local = JSONArray(schedulePrefs.getString("plans", "[]") ?: "[]")
        for (i in 0 until local.length()) {
            val p = local.getJSONObject(i)
            merged[p.optLong("id")] = p
        }
        for (i in 0 until rows.length()) {
            val p = rows.getJSONObject(i)
            val id = p.getLong("local_plan_id")
            merged[id] = JSONObject()
                .put("id", id)
                .put("title", p.getString("title"))
                .put("date", p.getString("plan_date"))
                .put("start", p.getString("start_time"))
                .put("end", p.getString("end_time"))
                .put("enabled", p.optBoolean("enabled", true))
        }
        val result = JSONArray()
        merged.values.forEach(result::put)
        schedulePrefs.edit().putString("plans", result.toString()).apply()
    }
}
