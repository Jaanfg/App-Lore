package com.javierrfg.lore.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

sealed class ResultadoUbicacion {
    data class Exito(
        val latitud: Double,
        val longitud: Double,
        val lugarSugerido: String = ""
    ) : ResultadoUbicacion()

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
    suspend fun obtenerUbicacionActual(incluirNombreLugar: Boolean = false): ResultadoUbicacion {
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
                val lugar = if (incluirNombreLugar) {
                    resolverNombreLugar(ubicacionFinal.latitude, ubicacionFinal.longitude)
                } else {
                    ""
                }
                ResultadoUbicacion.Exito(
                    latitud = ubicacionFinal.latitude,
                    longitud = ubicacionFinal.longitude,
                    lugarSugerido = lugar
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

    private suspend fun resolverNombreLugar(latitud: Double, longitud: Double): String {
        if (!Geocoder.isPresent()) return ""
        return withTimeoutOrNull(2_500L) {
            runCatching {
                val geocoder = Geocoder(context, Locale.getDefault())
                val direccion: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(
                            latitud,
                            longitud,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (cont.isActive) cont.resume(addresses.firstOrNull())
                                }

                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            }
                        )
                    }
                } else {
                    withContext(Dispatchers.IO) {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(latitud, longitud, 1)?.firstOrNull()
                    }
                }
                formatearNombreLugar(direccion)
            }.getOrDefault("")
        }.orEmpty()
    }

    private fun formatearNombreLugar(direccion: Address?): String {
        if (direccion == null) return ""
        val calleOSector = listOfNotNull(
            direccion.thoroughfare?.trim(),
            direccion.subLocality?.trim()
        ).firstOrNull { it.isNotBlank() }

        val ciudad = listOfNotNull(
            direccion.locality?.trim(),
            direccion.subAdminArea?.trim(),
            direccion.adminArea?.trim()
        ).firstOrNull { it.isNotBlank() && !it.equals(calleOSector, ignoreCase = true) }

        return listOfNotNull(calleOSector, ciudad)
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(2)
            .joinToString(", ")
    }

    companion object {
        fun calcularDistanciaMetros(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double
        ): Float {
            val resultado = FloatArray(1)
            Location.distanceBetween(lat1, lon1, lat2, lon2, resultado)
            return resultado[0]
        }
    }
}