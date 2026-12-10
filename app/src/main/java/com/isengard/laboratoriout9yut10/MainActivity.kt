package com.isengard.laboratoriout9yut10

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var proximitySensor: Sensor? = null

    private lateinit var estadoPermiso: TextView
    private lateinit var desvelarBoton: Button
    private lateinit var ajusteBoton: Button
    private lateinit var panelSensores: LinearLayout
    private lateinit var inventario: TextView
    private lateinit var acelerometro: TextView
    private lateinit var alertaSacudida: TextView
    private lateinit var proximidad: TextView
    private lateinit var alertaProximidad: TextView

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            activarVigilancia()
        } else {
            gestionarDenegacion()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        estadoPermiso = findViewById(R.id.permiso)
        desvelarBoton = findViewById(R.id.desvelar)
        ajusteBoton = findViewById(R.id.ajuste)
        panelSensores = findViewById(R.id.panelSensores)
        inventario = findViewById(R.id.inventario)
        acelerometro = findViewById(R.id.acelerometro)
        alertaSacudida = findViewById(R.id.textoSacudida)
        proximidad = findViewById(R.id.proximidad)
        alertaProximidad = findViewById(R.id.alertaProximidad)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        desvelarBoton.setOnClickListener {
            comprobarYSolicitarPermiso()
        }

        ajusteBoton.setOnClickListener {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            startActivity(intent)
        }
    }

    private fun tienePermiso(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun comprobarYSolicitarPermiso() {
        when {
            tienePermiso() -> {
                activarVigilancia()
            }
            ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA) -> {
                AlertDialog.Builder(this)
                    .setTitle("Permiso requerido para el Palantír")
                    .setMessage("Es necesario conceder acceso a la cámara para desvelar la visión de Orthanc y activar los sensores arcanos.")
                    .setPositiveButton("Conceder") { _, _ ->
                        requestPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    private fun activarVigilancia() {
        estadoPermiso.text = "El Palantír está activo. Vigilancia en curso."
        estadoPermiso.setTextColor(Color.parseColor("#2ECC71"))
        desvelarBoton.visibility = View.GONE
        ajusteBoton.visibility = View.GONE
        panelSensores.visibility = View.VISIBLE

        val totalSensores = sensorManager.getSensorList(Sensor.TYPE_ALL).size
        inventario.text = "Hardware: $totalSensores sensores detectados"

        if (accelerometer == null) {
            acelerometro.text = "Hardware ausente: Acelerómetro no disponible"
        }
        if (proximitySensor == null) {
            proximidad.text = "Hardware ausente: Sensor de proximidad no disponible"
        }

        registrarSensores()
    }

    private fun gestionarDenegacion() {
        panelSensores.visibility = View.GONE
        if (!ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA)) {
            estadoPermiso.text = "Acceso bloqueado permanentemente. Habilita el permiso en los Ajustes del sistema."
            estadoPermiso.setTextColor(Color.parseColor("#E74C3C"))
            ajusteBoton.visibility = View.VISIBLE
        } else {
            estadoPermiso.text = "Permiso denegado. Pulsa 'Desvelar el Palantír' para intentarlo de nuevo."
            estadoPermiso.setTextColor(Color.parseColor("#F39C12"))
            ajusteBoton.visibility = View.GONE
        }
    }

    private fun registrarSensores() {
        if (tienePermiso()) {
            accelerometer?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
            proximitySensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (tienePermiso()) {
            activarVigilancia()
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return

        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                acelerometro.text = String.format(
                    Locale.getDefault(),
                    "X: %.2f | Y: %.2f | Z: %.2f m/s²",
                    x, y, z
                )

                val modulo = sqrt(x * x + y * y + z * z)
                if (modulo > 15.0f) {
                    alertaSacudida.text = String.format(
                        Locale.getDefault(),
                        "⚠️ ¡SACUDIDA DETECTADA! (%.2f m/s²)",
                        modulo
                    )
                    alertaSacudida.setBackgroundColor(Color.parseColor("#C0392B"))
                } else {
                    alertaSacudida.text = String.format(
                        Locale.getDefault(),
                        "Estabilidad normal (%.2f m/s²)",
                        modulo
                    )
                    alertaSacudida.setBackgroundColor(Color.parseColor("#27AE60"))
                }
            }

            Sensor.TYPE_PROXIMITY -> {
                val distancia = event.values[0]
                val maxRange = event.sensor.maximumRange

                proximidad.text = String.format(
                    Locale.getDefault(),
                    "Distancia: %.1f cm (Máx: %.1f cm)",
                    distancia, maxRange
                )

                if (distancia < 5.0f && distancia < maxRange) {
                    alertaProximidad.text = "⚠️ ¡INTRUSO DETECTADO! (Objeto cercano)"
                    alertaProximidad.setBackgroundColor(Color.parseColor("#C0392B"))
                } else {
                    alertaProximidad.text = "Perímetro despejado"
                    alertaProximidad.setBackgroundColor(Color.parseColor("#27AE60"))
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        //Lo dejamos vacio pero es necesario dejarlo para que funcione
    }
}
