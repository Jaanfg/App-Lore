package com.javierrfg.lore.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

sealed class ResultadoGpsProximidad {
    data class Exito(val latitudAproximada: Double, val longitudAproximada: Double) : ResultadoGpsProximidad()
    data object SinPermiso : ResultadoGpsProximidad()
    data object GpsDesactivado : ResultadoGpsProximidad()
    data object NoDisponible : ResultadoGpsProximidad()
    data class Error(val mensaje: String) : ResultadoGpsProximidad()
}

object ProximidadGpsHelper {

    private const val RADIO_TIERRA_METROS = 6_371_000.0

    fun tienePermisoUbicacion(context: Context): Boolean {
        val fino = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val aproximado = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fino || aproximado
    }

    fun gpsEstaActivo(context: Context): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            manager.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    /**
     * Redondea a 3 decimales (~110 m) para proteger la privacidad: nunca se guarda la dirección exacta.
     */
    fun redondearCoordenadaPrivada(valor: Double): Double {
        return (valor * 1000.0).roundToLong() / 1000.0
    }

    @SuppressLint("MissingPermission")
    suspend fun capturarUbicacionAproximada(context: Context): ResultadoGpsProximidad {
        if (!tienePermisoUbicacion(context)) {
            return ResultadoGpsProximidad.SinPermiso
        }
        if (!gpsEstaActivo(context)) {
            return ResultadoGpsProximidad.GpsDesactivado
        }

        return try {
            val client = LocationServices.getFusedLocationProviderClient(context.applicationContext)
            val cts = CancellationTokenSource()
            val ubicacion = runCatching {
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token).await()
            }.getOrNull() ?: runCatching {
                client.lastLocation.await()
            }.getOrNull()

            if (ubicacion != null) {
                ResultadoGpsProximidad.Exito(
                    latitudAproximada = redondearCoordenadaPrivada(ubicacion.latitude),
                    longitudAproximada = redondearCoordenadaPrivada(ubicacion.longitude)
                )
            } else {
                ResultadoGpsProximidad.NoDisponible
            }
        } catch (e: Exception) {
            ResultadoGpsProximidad.Error(
                e.localizedMessage ?: "No se pudo leer tu ubicación aproximada."
            )
        }
    }

    fun calcularDistanciaMetros(
        latA: Double,
        lonA: Double,
        latB: Double,
        lonB: Double
    ): Int {
        val dLat = Math.toRadians(latB - latA)
        val dLon = Math.toRadians(lonB - lonA)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(latA)) * cos(Math.toRadians(latB)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (RADIO_TIERRA_METROS * c).roundToInt().coerceAtLeast(0)
    }

    fun formatearDistanciaAproximada(distanciaMetros: Int, esIngles: Boolean = false): String {
        return when {
            distanciaMetros < 120 -> if (esIngles) "< 100 m away" else "A menos de 100 m"
            distanciaMetros < 1000 -> {
                val redondeado = ((distanciaMetros + 25) / 50) * 50
                if (esIngles) "~$redondeado m away" else "A ~$redondeado m"
            }
            else -> {
                val km = String.format(Locale.US, "%.1f", distanciaMetros / 1000.0)
                if (esIngles) "~$km km away" else "A ~$km km"
            }
        }
    }
}