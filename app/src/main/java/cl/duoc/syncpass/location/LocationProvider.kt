package cl.duoc.syncpass.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class LocationProvider(contexto: Context) {
    private val app = contexto.applicationContext
    private val cliente = LocationServices.getFusedLocationProviderClient(app)

    fun tienePermiso(): Boolean =
        ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun ubicacionActual(): Location? {
        if (!tienePermiso()) return null
        return try {
            val reciente = cliente.lastLocation.await()
            if (reciente != null && System.currentTimeMillis() - reciente.time < 120_000) return reciente
            val token = CancellationTokenSource()
            withTimeoutOrNull(6_000) {
                cliente.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token.token).await()
            } ?: run {
                token.cancel()
                cliente.lastLocation.await()
            }
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }
}
