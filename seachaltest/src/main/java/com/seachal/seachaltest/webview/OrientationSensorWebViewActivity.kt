package com.seachal.seachaltest.webview

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * 演示在锁定竖屏的情况下，原生如何获取设备的物理方向。
 */
class OrientationSensorWebViewActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "OrientationSensor"
        private const val INVALID_ORIENTATION = -1
    }

    private lateinit var sensorManager: SensorManager
    private lateinit var orientationText: TextView

    private var orientationEventListener: android.view.OrientationEventListener? = null
    private var sensorListener: SensorEventListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        orientationText = TextView(this).apply {
            setPadding(32, 48, 32, 48)
            textSize = 16f
        }
        setContentView(orientationText)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager

        setupOrientationEventListener()
        setupSensorFusionListener()
        updateText("Activity 已锁定竖屏 (requestedOrientation = PORTRAIT)\n")
    }

    private fun setupOrientationEventListener() {
        orientationEventListener = object : android.view.OrientationEventListener(this) {
            override fun onOrientationChanged(orientation: Int) {
//                 锁定方向的情况下， 这个方法会执行， 可以获取到角度。
                Log.d(TAG, "[OrientationEventListener] $orientation")
                if (orientation == INVALID_ORIENTATION) {
                    Log.d(TAG, "[OrientationEventListener] 设备方向不可用")
                    return
                }
                val bucket = when {
                    orientation in 315..359 || orientation in 0..44 -> "竖屏 (0°)"
                    orientation in 45..134 -> "横屏 (90°)"
                    orientation in 135..224 -> "倒立 (180°)"
                    orientation in 225..314 -> "反向横屏 (270°)"
                    else -> "未知"
                }
                val message = "OrientationEventListener -> $bucket (raw=$orientation)"
                Log.d(TAG, message)
                appendText("$message\n")
            }
        }

        if (orientationEventListener?.canDetectOrientation() == true) {
            orientationEventListener?.enable()
            Log.d(TAG, "[OrientationEventListener] 已启用，可检测物理方向")
        } else {
            Log.w(TAG, "[OrientationEventListener] 当前设备不支持方向检测")
            orientationEventListener = null
        }
    }

    private fun setupSensorFusionListener() {
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (accelerometer == null || magnetometer == null) {
            Log.w(TAG, "[SensorFusion] 加速度计或磁力计不可用，无法计算方向")
            return
        }

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        val rotationMatrix = FloatArray(9)
        val inclinationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)

        sensorListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, gravity.size)
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, geomagnetic.size)
                    }
                }

                if (SensorManager.getRotationMatrix(rotationMatrix, inclinationMatrix, gravity, geomagnetic)) {
                    SensorManager.getOrientation(rotationMatrix, orientationAngles)
                    val azimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                    val pitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
                    val roll = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()

                    val message = "[SensorFusion] azimuth=${azimuth.format()}, pitch=${pitch.format()}, roll=${roll.format()}"
                    Log.d(TAG, message)
                    appendText("$message\n")
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                Log.d(TAG, "[SensorFusion] 传感器精度变化: ${sensor?.name} -> $accuracy")
            }
        }

        sensorManager.registerListener(sensorListener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        sensorManager.registerListener(sensorListener, magnetometer, SensorManager.SENSOR_DELAY_UI)
        Log.d(TAG, "[SensorFusion] 已注册加速度计与磁力计监听")
    }

    private fun updateText(text: String) {
        orientationText.text = text
    }

    private fun appendText(text: String) {
        orientationText.append(text)
    }

    private fun Float.format(): String = String.format("%.1f", this)

    override fun onDestroy() {
        super.onDestroy()
        orientationEventListener?.disable()
        sensorListener?.let { sensorManager.unregisterListener(it) }
    }
}










