package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

data class PostOfficeOption(
    val name: String,
    val taluka: String,
    val district: String,
    val state: String,
    val country: String,
    val branchType: String = ""
)

sealed class PinCodeLookupResult {
    data object Idle : PinCodeLookupResult()
    data object Loading : PinCodeLookupResult()
    data class Success(
        val pinCode: String,
        val taluka: String,
        val district: String,
        val state: String,
        val country: String,
        val postOffices: List<PostOfficeOption>
    ) : PinCodeLookupResult()

    data class NotFound(val pinCode: String) : PinCodeLookupResult()
    data class NetworkError(val pinCode: String) : PinCodeLookupResult()
}

/**
 * Automatic Indian PIN Code lookup powered by the official India Post API:
 * https://api.postalpincode.in/pincode/{pincode}
 *
 * Includes strict 6-digit validation, in-memory session caching, and graceful
 * offline/invalid error handling so forms are never blocked.
 */
object IndianPinCodeLookup {
    private val PIN_REGEX = Regex("^\\d{6}$")
    private val cache = ConcurrentHashMap<String, PinCodeLookupResult.Success>()

    fun isValidPinCode(pinCode: String): Boolean = PIN_REGEX.matches(pinCode.trim())

    suspend fun lookup(rawPinCode: String): PinCodeLookupResult {
        val pin = rawPinCode.trim()
        if (!isValidPinCode(pin)) return PinCodeLookupResult.Idle

        cache[pin]?.let { return it }

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("https://api.postalpincode.in/pincode/$pin")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 7_000
                    readTimeout = 8_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "BaglaParivarAndroid/1.0")
                }

                val code = connection.responseCode
                if (code !in 200..299) {
                    return@withContext PinCodeLookupResult.NetworkError(pin)
                }

                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseIndiaPostResponse(pin, body).also { result ->
                    if (result is PinCodeLookupResult.Success) {
                        cache[pin] = result
                    }
                }
            } catch (_: Exception) {
                PinCodeLookupResult.NetworkError(pin)
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun parseIndiaPostResponse(pin: String, jsonBody: String): PinCodeLookupResult {
        return try {
            val rootArray = JSONArray(jsonBody)
            if (rootArray.length() == 0) return PinCodeLookupResult.NotFound(pin)

            val firstObj = rootArray.optJSONObject(0) ?: return PinCodeLookupResult.NotFound(pin)
            val status = firstObj.optString("Status", "")
            val postOfficeArray = firstObj.optJSONArray("PostOffice")

            if (!status.equals("Success", ignoreCase = true) || postOfficeArray == null || postOfficeArray.length() == 0) {
                return PinCodeLookupResult.NotFound(pin)
            }

            val options = mutableListOf<PostOfficeOption>()
            val seenNames = LinkedHashSet<String>()

            for (i in 0 until postOfficeArray.length()) {
                val item = postOfficeArray.optJSONObject(i) ?: continue
                val name = cleanField(item.optString("Name"))
                val block = cleanField(item.optString("Block"))
                val taluk = cleanField(item.optString("Taluk"))
                val division = cleanField(item.optString("Division"))
                val district = cleanField(item.optString("District"))
                val state = cleanField(item.optString("State"))
                val country = cleanField(item.optString("Country")).ifBlank { "India" }
                val branchType = cleanField(item.optString("BranchType"))

                val resolvedTaluka = when {
                    block.isNotBlank() -> block
                    taluk.isNotBlank() -> taluk
                    division.isNotBlank() -> division
                    else -> ""
                }

                if (name.isNotBlank() && seenNames.add(name.lowercase())) {
                    options.add(
                        PostOfficeOption(
                            name = name,
                            taluka = resolvedTaluka,
                            district = district,
                            state = state,
                            country = country,
                            branchType = branchType
                        )
                    )
                }
            }

            if (options.isEmpty()) return PinCodeLookupResult.NotFound(pin)

            val primaryTaluka = options.firstNotNullOfOrNull { it.taluka.takeIf(String::isNotBlank) }.orEmpty()
            val primaryDistrict = options.firstNotNullOfOrNull { it.district.takeIf(String::isNotBlank) }.orEmpty()
            val primaryState = options.firstNotNullOfOrNull { it.state.takeIf(String::isNotBlank) }.orEmpty()
            val primaryCountry = options.firstNotNullOfOrNull { it.country.takeIf(String::isNotBlank) } ?: "India"

            PinCodeLookupResult.Success(
                pinCode = pin,
                taluka = primaryTaluka,
                district = primaryDistrict,
                state = primaryState,
                country = primaryCountry,
                postOffices = options
            )
        } catch (_: Exception) {
            PinCodeLookupResult.NotFound(pin)
        }
    }

    private fun cleanField(raw: String?): String {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty() || value.equals("NA", ignoreCase = true) ||
            value.equals("N/A", ignoreCase = true) || value.equals("null", ignoreCase = true)
        ) {
            return ""
        }
        return value
    }
}
