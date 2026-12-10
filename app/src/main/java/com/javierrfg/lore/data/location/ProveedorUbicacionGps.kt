package com.javierrfg.lore.data.location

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
import kotlinx.coroutines.withTimeoutOrNull

sealed class ResultadoUbicacion {
    data class Exito(val latitud: Double, val longitud: Double) : ResultadoUbicacion()
    data object SinPermiso : ResultadoUbicacion()
    data object GpsDesactivado : ResultadoUbicacion()
    data object NoDisponible : ResultadoUbicacion()
    data class Error(val mensaje: String) : ResultadoUbicacion()
}

class ProveedorUbicacionGps(private val context: Context) {

    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    fun tienePermisoUbicacion(): Boolean {
        val permisoFino = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val permisoAproximado = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return permisoFino || permisoAproximado
    }

    fun estaUbicacionActivada(): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            locationManager.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun obtenerUbicacionActual(): ResultadoUbicacion {
        if (!tienePermisoUbicacion()) {
            return ResultadoUbicacion.SinPermiso
        }

        if (!estaUbicacionActivada()) {
            return ResultadoUbicacion.GpsDesactivado
        }

        val tokenSource = CancellationTokenSource()
        return try {
            val ubicacionFresca = withTimeoutOrNull(12_000L) {
                fusedLocationClient
                    .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
                    .await()
            }

            val ubicacionFinal = ubicacionFresca ?: fusedLocationClient.lastLocation.await()

            if (ubicacionFinal != null) {
                ResultadoUbicacion.Exito(
                    latitud = ubicacionFinal.latitude,
                    longitud = ubicacionFinal.longitude
                )
            } else {
                ResultadoUbicacion.NoDisponible
            }
        } catch (e: SecurityException) {
            ResultadoUbicacion.SinPermiso
        } catch (e: Exception) {
            ResultadoUbicacion.Error(
                e.localizedMessage ?: "No se pudo obtener la ubicación del dispositivo."
            )
        } finally {
            tokenSource.cancel()
        }
    }
}