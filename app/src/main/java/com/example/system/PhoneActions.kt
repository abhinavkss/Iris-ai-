package com.example.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.Settings
import android.view.KeyEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.pow
import kotlin.math.sqrt

data class InstalledAppInfo(
    val label: String,
    val packageName: String
)

data class BatteryTelemetry(
    val levelPercent: Int,
    val isCharging: Boolean,
    val statusLabel: String,
    val temperatureCelsius: Float,
    val voltageMillivolts: Int,
    val healthLabel: String
)

data class DeviceTelemetry(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val ramUsedGb: Float,
    val ramTotalGb: Float,
    val storageFreeGb: Float,
    val storageTotalGb: Float,
    val uptimeLabel: String,
    val architecture: String
)

data class WeatherSnapshot(
    val city: String,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val condition: String,
    val weatherCode: Int
)

class PhoneActions(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun getBatteryTelemetry(): BatteryTelemetry {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percent = if (level >= 0 && scale > 0) (level * 100) / scale else 0

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val statusLabel = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
            else -> "Unknown"
        }

        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val health = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) ?: -1
        val healthLabel = when (health) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Normal"
        }

        return BatteryTelemetry(
            levelPercent = percent,
            isCharging = isCharging,
            statusLabel = statusLabel,
            temperatureCelsius = tempTenths / 10f,
            voltageMillivolts = voltage,
            healthLabel = healthLabel
        )
    }

    fun getDeviceTelemetry(): DeviceTelemetry {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        val totalRamGb = memInfo.totalMem / (1024f * 1024f * 1024f)
        val availRamGb = memInfo.availMem / (1024f * 1024f * 1024f)

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalStorageGb = (statFs.blockCountLong * statFs.blockSizeLong) / (1024f * 1024f * 1024f)
        val freeStorageGb = (statFs.availableBlocksLong * statFs.blockSizeLong) / (1024f * 1024f * 1024f)

        val uptimeMin = SystemClock.elapsedRealtime() / 60_000L
        val uptimeLabel = if (uptimeMin >= 60) "${uptimeMin / 60}h ${uptimeMin % 60}m" else "${uptimeMin}m"

        return DeviceTelemetry(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            ramUsedGb = (totalRamGb - availRamGb).coerceAtLeast(0f),
            ramTotalGb = totalRamGb,
            storageFreeGb = freeStorageGb,
            storageTotalGb = totalStorageGb,
            uptimeLabel = uptimeLabel,
            architecture = Build.SUPPORTED_ABIS.firstOrNull() ?: "ARM"
        )
    }

    fun getCurrentDateTimeLabel(): String {
        val dateFormat = SimpleDateFormat("EEEE, MMM d, yyyy • h:mm a", Locale.getDefault())
        return dateFormat.format(Date())
    }

    fun getInstalledLaunchableApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }
        return resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm).toString().trim()
                if (label.isBlank()) null else InstalledAppInfo(label = label, packageName = pkg)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    fun launchAppByPackage(packageName: String): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } ?: return false
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun launchAppByName(name: String): InstalledAppInfo? {
        val query = name.trim().lowercase(Locale.ROOT)
        if (query.isBlank()) return null
        val apps = getInstalledLaunchableApps()
        val match = apps.firstOrNull { it.label.lowercase(Locale.ROOT) == query }
            ?: apps.firstOrNull { it.label.lowercase(Locale.ROOT).contains(query) }
            ?: return null
        return if (launchAppByPackage(match.packageName)) match else null
    }

    fun openYouTube(): Boolean {
        val pm = context.packageManager
        val appIntent = pm.getLaunchIntentForPackage("com.google.android.youtube")
        if (appIntent != null) {
            appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return safeStart(appIntent)
        }
        return openUrl("https://www.youtube.com")
    }

    fun searchYouTube(query: String): Boolean {
        val clean = query.trim()
        if (clean.isBlank()) return openYouTube()
        val appSearch = Intent(Intent.ACTION_SEARCH).apply {
            setPackage("com.google.android.youtube")
            putExtra("query", clean)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (safeStart(appSearch)) return true
        val encoded = URLEncoder.encode(clean, "UTF-8")
        return openUrl("https://www.youtube.com/results?search_query=$encoded")
    }

    fun openUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        val normalized = when {
            trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            trimmed.contains('.') -> "https://$trimmed"
            else -> return webSearch(trimmed)
        }
        val uri = Uri.parse(normalized)
        return safeStart(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun webSearch(query: String): Boolean {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return openUrl("https://www.google.com/search?q=$encoded")
    }

    fun openSystemSettings(section: String = "main"): Boolean {
        val action = when (section.lowercase(Locale.ROOT)) {
            "wifi", "wi-fi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "display", "brightness" -> Settings.ACTION_DISPLAY_SETTINGS
            "sound", "volume", "audio" -> Settings.ACTION_SOUND_SETTINGS
            "battery" -> Intent.ACTION_POWER_USAGE_SUMMARY
            "app", "permissions" -> Settings.ACTION_APPLICATION_DETAILS_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        val intent = if (action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS) {
            Intent(action, Uri.fromParts("package", context.packageName, null))
        } else {
            Intent(action)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return safeStart(intent) || safeStart(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openDialerWithConfirmation(phoneNumber: String): Boolean {
        val digits = phoneNumber.filter { it.isDigit() || it == '+' }
        if (digits.isBlank()) return false
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return safeStart(intent)
    }

    fun openSmsComposerWithConfirmation(phoneNumber: String, messageBody: String): Boolean {
        val digits = phoneNumber.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$digits")).apply {
            putExtra("sms_body", messageBody)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return safeStart(intent)
    }

    fun sendMediaKey(keyCode: Int): Boolean {
        return try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val now = SystemClock.uptimeMillis()
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
            true
        } catch (e: Exception) {
            false
        }
    }

    fun adjustMediaVolume(direction: Int) {
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI
            )
        } catch (_: Exception) {
        }
    }

    fun setAlarm(hour: Int, minute: Int, label: String = "IRIS Alarm"): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return safeStart(intent)
    }

    fun setTimer(seconds: Int, label: String = "IRIS Timer"): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return safeStart(intent)
    }

    suspend fun fetchWeatherByCity(city: String): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(city.trim(), "UTF-8")
            val geoReq = Request.Builder()
                .url("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
                .build()
            val geoBody = httpClient.newCall(geoReq).execute().use { res ->
                if (!res.isSuccessful) return@withContext Result.failure(Exception("Geocoding failed (${res.code})"))
                res.body?.string().orEmpty()
            }
            val geoJson = JSONObject(geoBody)
            val results = geoJson.optJSONArray("results")
                ?: return@withContext Result.failure(Exception("City \"$city\" not found."))
            if (results.length() == 0) return@withContext Result.failure(Exception("City \"$city\" not found."))
            val first = results.getJSONObject(0)
            val lat = first.getDouble("latitude")
            val lon = first.getDouble("longitude")
            val resolvedName = first.optString("name", city)
            fetchWeatherByCoordinates(lat, lon, resolvedName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchWeatherByCoordinates(
        lat: Double,
        lon: Double,
        displayCity: String = "Current Location"
    ): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m"
            val req = Request.Builder().url(url).build()
            val body = httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext Result.failure(Exception("Weather request failed (${res.code})"))
                res.body?.string().orEmpty()
            }
            val json = JSONObject(body)
            val current = json.getJSONObject("current")
            val code = current.optInt("weather_code", 0)
            Result.success(
                WeatherSnapshot(
                    city = displayCity,
                    temperatureC = current.optDouble("temperature_2m", 0.0),
                    feelsLikeC = current.optDouble("apparent_temperature", 0.0),
                    humidityPercent = current.optInt("relative_humidity_2m", 0),
                    windKmh = current.optDouble("wind_speed_10m", 0.0),
                    condition = describeWmoCode(code),
                    weatherCode = code
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun describeWmoCode(code: Int): String = when (code) {
        0 -> "Clear sky"
        1, 2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Light drizzle"
        61, 63, 65 -> "Rain"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Rain showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Variable conditions"
    }

    private fun safeStart(intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    // Safe recursive-descent math evaluator (supports + - * / % ^ parentheses sqrt)
    fun evaluateMath(rawExpression: String): Result<Double> {
        val cleaned = rawExpression
            .lowercase(Locale.ROOT)
            .replace("×", "*")
            .replace("÷", "/")
            .replace("x", "*")
            .replace("plus", "+")
            .replace("minus", "-")
            .replace("times", "*")
            .replace("divided by", "/")
            .replace("multiplied by", "*")
            .replace("percent of", "*0.01*")
            .replace(" ", "")
        if (cleaned.isBlank()) return Result.failure(IllegalArgumentException("Empty expression"))

        return try {
            val parser = MathParser(cleaned)
            val value = parser.parse()
            if (value.isNaN() || value.isInfinite()) {
                Result.failure(ArithmeticException("Undefined result"))
            } else {
                Result.success(value)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private class MathParser(private val str: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < str.length) throw IllegalArgumentException("Unexpected character: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> x / parseFactor()
                    eat('%'.code) -> x % parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return +parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                eat(')'.code)
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = str.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code) {
                while (ch in 'a'.code..'z'.code) nextChar()
                val func = str.substring(startPos, pos)
                val arg = parseFactor()
                x = when (func) {
                    "sqrt" -> sqrt(arg)
                    else -> throw IllegalArgumentException("Unknown function: $func")
                }
            } else {
                throw IllegalArgumentException("Unexpected token")
            }
            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
    }
}
