package com.example.domain

/**
 * Global field-level fallback placeholder used consistently across the BAGLA PARIVAR app.
 */
const val MISSING_VALUE_PLACEHOLDER = "---"

/**
 * Returns [MISSING_VALUE_PLACEHOLDER] (`"---"`) when a display field is `null`, blank, empty,
 * or matches a legacy missing-data sentinel (such as `"UNKNOWN"`, `"N/A"`, `"Not Available"`,
 * `"Not recorded"`, `"Not specified"`, `"ઉપલબ્ધ નથી"`, or `"નોંધાયેલ નથી"`).
 * Otherwise returns the trimmed value.
 */
fun displayOrDash(value: String?): String {
    val cleaned = value?.trim().orEmpty()
    if (cleaned.isEmpty()) return MISSING_VALUE_PLACEHOLDER
    val isMissingSentinel = cleaned.equals("UNKNOWN", ignoreCase = true) ||
        cleaned.equals("N/A", ignoreCase = true) ||
        cleaned.equals("NA", ignoreCase = true) ||
        cleaned.equals("NULL", ignoreCase = true) ||
        cleaned.equals("Not Available", ignoreCase = true) ||
        cleaned.equals("Not recorded", ignoreCase = true) ||
        cleaned.equals("Not specified", ignoreCase = true) ||
        cleaned == "ઉપલબ્ધ નથી" ||
        cleaned == "નોંધાયેલ નથી"
    return if (isMissingSentinel) MISSING_VALUE_PLACEHOLDER else cleaned
}
