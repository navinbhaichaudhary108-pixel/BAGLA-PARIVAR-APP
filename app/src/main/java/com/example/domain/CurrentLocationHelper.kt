package com.example.domain

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

sealed class CurrentLocationResult {
    data class Success(
        val displayAddress: String,
        val latitude: Double,
        val longitude: Double,
        val taluka: String = "",
        val district: String = "",
        val state: String = "",
        val country: String = "",
        val pinCode: String = ""
    ) : CurrentLocationResult()

    data class Error(val gujaratiMessage: String, val englishMessage: String) : CurrentLocationResult()
}

private data class ReverseGeocodedAddress(
    val displayAddress: String,
    val taluka: String = "",
    val district: String = "",
    val state: String = "",
    val country: String = "",
    val pinCode: String = ""
)

/**
 * Real Android LocationManager + Geocoder helper to fetch the user's current GPS/Network
 * location and resolve it to a clean readable Village/City/State address.
 */
object CurrentLocationHelper {

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): CurrentLocationResult = withContext(Dispatchers.IO) {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext CurrentLocationResult.Error(
                gujaratiMessage = "આ ફોનમાં લોકેશન સેવા ઉપલબ્ધ નથી.",
                englishMessage = "Location service is not available on this device."
            )

        val enabledProviders = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).filter { provider -> runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false) }

        if (enabledProviders.isEmpty()) {
            return@withContext CurrentLocationResult.Error(
                gujaratiMessage = "કૃપા કરીને ફોનનું GPS / Location ચાલુ કરો અથવા મેન્યુઅલી સ્થળ લખો.",
                englishMessage = "Please turn on device GPS / Location or enter your location manually."
            )
        }

        // 1. Try fresh current fix on API 30+ (with short timeout)
        var location: Location? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val activeProvider = when {
                enabledProviders.contains(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                enabledProviders.contains(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> enabledProviders.first()
            }
            location = withTimeoutOrNull(7_000L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val cancelSignal = android.os.CancellationSignal()
                    cont.invokeOnCancellation { cancelSignal.cancel() }
                    runCatching {
                        lm.getCurrentLocation(activeProvider, cancelSignal, context.mainExecutor) { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        }

        // 2. Fallback to best recent lastKnownLocation across enabled providers
        if (location == null) {
            location = enabledProviders
                .mapNotNull { provider -> runCatching { lm.getLastKnownLocation(provider) }.getOrNull() }
                .maxByOrNull { it.time }
        }

        val resolved = location
            ?: return@withContext CurrentLocationResult.Error(
                gujaratiMessage = "હાલનું GPS સિગ્નલ મળ્યું નથી. કૃપા કરીને બહાર ખુલ્લી જગ્યાએ ફરી પ્રયાસ કરો અથવા મેપમાંથી પસંદ કરો.",
                englishMessage = "Could not acquire GPS fix yet. Please try again outdoors or type/pick from Map."
            )

        val geocoded = reverseGeocode(context, resolved.latitude, resolved.longitude)
        val addressLabel = geocoded?.displayAddress
            ?: String.format(Locale.US, "%.5f, %.5f", resolved.latitude, resolved.longitude)

        CurrentLocationResult.Success(
            displayAddress = addressLabel,
            latitude = resolved.latitude,
            longitude = resolved.longitude,
            taluka = geocoded?.taluka.orEmpty(),
            district = geocoded?.district.orEmpty(),
            state = geocoded?.state.orEmpty(),
            country = geocoded?.country.orEmpty(),
            pinCode = geocoded?.pinCode.orEmpty()
        )
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocode(context: Context, lat: Double, lng: Double): ReverseGeocodedAddress? {
        if (!Geocoder.isPresent()) return null
        return runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val list = geocoder.getFromLocation(lat, lng, 1)
            val addr = list?.firstOrNull() ?: return null
            val parts = listOfNotNull(
                addr.subLocality?.takeIf { it.isNotBlank() },
                addr.locality?.takeIf { it.isNotBlank() },
                addr.subAdminArea?.takeIf { it.isNotBlank() && it != addr.locality },
                addr.adminArea?.takeIf { it.isNotBlank() }
            ).distinct()
            val label = if (parts.isNotEmpty()) parts.joinToString(", ") else addr.getAddressLine(0).orEmpty()
            if (label.isBlank()) return null
            ReverseGeocodedAddress(
                displayAddress = label,
                taluka = addr.locality?.trim().orEmpty().ifBlank { addr.subLocality?.trim().orEmpty() },
                district = addr.subAdminArea?.trim().orEmpty(),
                state = addr.adminArea?.trim().orEmpty(),
                country = addr.countryName?.trim().orEmpty(),
                pinCode = addr.postalCode?.filter { it.isDigit() }?.take(6).orEmpty()
            )
        }.getOrNull()
    }
}
