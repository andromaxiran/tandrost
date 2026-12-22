package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.PersianFormatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Context.stepDataStore by preferencesDataStore(name = "tandorost_step_sensor")

class StepSensorTracker(context: Context) : SensorEventListener {
    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val keyDate = stringPreferencesKey("baseline_date_key")
    private val keyBaselineRaw = longPreferencesKey("baseline_raw_steps")
    private val keyAccumulated = longPreferencesKey("accumulated_today_steps")
    private val keyLastRaw = longPreferencesKey("last_raw_steps")

    val hasHardwareSensor: Boolean = stepSensor != null

    private val _todaySensorSteps = MutableStateFlow(0L)
    val todaySensorSteps: StateFlow<Long> = _todaySensorSteps.asStateFlow()

    private var registered = false

    init {
        scope.launch {
            val prefs = appContext.stepDataStore.data.first()
            val today = PersianFormatters.todayDateKey()
            if (prefs[keyDate] == today) {
                _todaySensorSteps.value = prefs[keyAccumulated] ?: 0L
            }
        }
    }

    fun startListening() {
        if (stepSensor == null || registered) return
        registered = sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_UI)
    }

    fun stopListening() {
        if (!registered) return
        sensorManager.unregisterListener(this)
        registered = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_STEP_COUNTER) return
        val rawSinceBoot = event.values.firstOrNull()?.toLong() ?: return
        val today = PersianFormatters.todayDateKey()

        scope.launch {
            var calculatedToday = 0L
            appContext.stepDataStore.edit { prefs ->
                val storedDate = prefs[keyDate]
                if (storedDate != today) {
                    prefs[keyDate] = today
                    prefs[keyBaselineRaw] = rawSinceBoot
                    prefs[keyLastRaw] = rawSinceBoot
                    prefs[keyAccumulated] = 0L
                    calculatedToday = 0L
                } else {
                    val lastRaw = prefs[keyLastRaw] ?: rawSinceBoot
                    val prevAccumulated = prefs[keyAccumulated] ?: 0L
                    val delta = if (rawSinceBoot >= lastRaw) {
                        rawSinceBoot - lastRaw
                    } else {
                        // Device rebooted since last reading
                        rawSinceBoot
                    }
                    calculatedToday = (prevAccumulated + delta).coerceIn(0L, 200000L)
                    prefs[keyLastRaw] = rawSinceBoot
                    prefs[keyAccumulated] = calculatedToday
                }
            }
            _todaySensorSteps.value = calculatedToday
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
