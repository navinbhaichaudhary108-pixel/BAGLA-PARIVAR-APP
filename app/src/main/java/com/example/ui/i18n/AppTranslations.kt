package com.example.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.AppLanguage

/**
 * Global reactive language CompositionLocal backed by BaglaViewModel / LocalBaglaViewModel
 * and persisted under `bagla_app_lang` in device preferences + Firestore user profile.
 */
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.GUJARATI }

/**
 * Clean bilingual translation helper usable inside domain/non-composable and composable scopes.
 */
fun t(language: AppLanguage, guText: String, enText: String): String =
    if (language == AppLanguage.GUJARATI) guText else enText

@Composable
@ReadOnlyComposable
fun t(guText: String, enText: String): String =
    if (LocalAppLanguage.current == AppLanguage.GUJARATI) guText else enText

enum class AppStringKey {
    APP_TITLE,
    LANGUAGE_LABEL,
    LANGUAGE_GUJARATI,
    LANGUAGE_ENGLISH,
    NAV_HOME,
    NAV_TREE,
    NAV_NAVIN_AI,
    NAV_BUSINESS,
    NAV_PROFILE,
    SERVICE_SMART_NOTEBOOK,
    SERVICE_FAMILY_HERITAGE,
    SERVICE_BAL_GOPAL,
    SERVICE_FAMILY_BULLETIN,
    SERVICE_DIGITAL_ID_CARD,
    SERVICE_APP_CREATOR,
    SERVICE_SETTINGS_APK,
    SERVICE_FAMILY_PROFILE,
    SERVICE_BLOOD_DONATE,
    SERVICE_STATS_PDF,
    SERVICE_FESTIVE_MUSIC,
    SERVICE_DADA_MEMORIAL,
    ACTION_SAVE,
    ACTION_EDIT,
    ACTION_DELETE,
    ACTION_SHARE,
    ACTION_CANCEL,
    ACTION_ADD_NEW,
    ACTION_CLOSE,
    ACTION_BACK,
    ACTION_OK,
    ACTION_RETRY,
    ACTION_SEARCH
}

object AppTranslations {
    private val gu: Map<AppStringKey, String> = mapOf(
        AppStringKey.APP_TITLE to "બગલા પરિવાર",
        AppStringKey.LANGUAGE_LABEL to "ભાષા (Language)",
        AppStringKey.LANGUAGE_GUJARATI to "ગુજરાતી",
        AppStringKey.LANGUAGE_ENGLISH to "English",
        AppStringKey.NAV_HOME to "હોમ",
        AppStringKey.NAV_TREE to "વંશવૃક્ષ",
        AppStringKey.NAV_NAVIN_AI to "Navin AI",
        AppStringKey.NAV_BUSINESS to "બિઝનેસ",
        AppStringKey.NAV_PROFILE to "પ્રોફાઈલ",
        AppStringKey.SERVICE_SMART_NOTEBOOK to "સ્માર્ટ નોટબુક",
        AppStringKey.SERVICE_FAMILY_HERITAGE to "પરિવાર વારસો",
        AppStringKey.SERVICE_BAL_GOPAL to "બાળ ગોપાલ",
        AppStringKey.SERVICE_FAMILY_BULLETIN to "પરિવાર બુલેટિન",
        AppStringKey.SERVICE_DIGITAL_ID_CARD to "ડિજિટલ પરિવાર આઈડી કાર્ડ",
        AppStringKey.SERVICE_APP_CREATOR to "એપ નિર્માતા",
        AppStringKey.SERVICE_SETTINGS_APK to "સેટિંગ્સ & APK",
        AppStringKey.SERVICE_FAMILY_PROFILE to "પરિવાર પ્રોફાઇલ",
        AppStringKey.SERVICE_BLOOD_DONATE to "બ્લડ ડોનેટ",
        AppStringKey.SERVICE_STATS_PDF to "આંકડા & PDF",
        AppStringKey.SERVICE_FESTIVE_MUSIC to "શુભ પ્રસંગ મ્યુઝિક",
        AppStringKey.SERVICE_DADA_MEMORIAL to "દાદાની સ્મૃતિ",
        AppStringKey.ACTION_SAVE to "સેવ કરો",
        AppStringKey.ACTION_EDIT to "સુધારો",
        AppStringKey.ACTION_DELETE to "ડીલીટ કરો",
        AppStringKey.ACTION_SHARE to "શેર",
        AppStringKey.ACTION_CANCEL to "રદ કરો",
        AppStringKey.ACTION_ADD_NEW to "નવું ઉમેરો",
        AppStringKey.ACTION_CLOSE to "બંધ કરો",
        AppStringKey.ACTION_BACK to "પાછા જાઓ",
        AppStringKey.ACTION_OK to "બરાબર",
        AppStringKey.ACTION_RETRY to "ફરી પ્રયાસ કરો",
        AppStringKey.ACTION_SEARCH to "શોધો"
    )

    private val en: Map<AppStringKey, String> = mapOf(
        AppStringKey.APP_TITLE to "Bagla Parivar",
        AppStringKey.LANGUAGE_LABEL to "Language (ભાષા)",
        AppStringKey.LANGUAGE_GUJARATI to "ગુજરાતી",
        AppStringKey.LANGUAGE_ENGLISH to "English",
        AppStringKey.NAV_HOME to "Home",
        AppStringKey.NAV_TREE to "Tree",
        AppStringKey.NAV_NAVIN_AI to "Navin AI",
        AppStringKey.NAV_BUSINESS to "Business",
        AppStringKey.NAV_PROFILE to "Profile",
        AppStringKey.SERVICE_SMART_NOTEBOOK to "Smart Notebook",
        AppStringKey.SERVICE_FAMILY_HERITAGE to "Family Heritage",
        AppStringKey.SERVICE_BAL_GOPAL to "Bal Gopal",
        AppStringKey.SERVICE_FAMILY_BULLETIN to "Family Bulletin",
        AppStringKey.SERVICE_DIGITAL_ID_CARD to "Digital ID Card",
        AppStringKey.SERVICE_APP_CREATOR to "App Creator",
        AppStringKey.SERVICE_SETTINGS_APK to "Settings & APK",
        AppStringKey.SERVICE_FAMILY_PROFILE to "Family Profile",
        AppStringKey.SERVICE_BLOOD_DONATE to "Blood Donate",
        AppStringKey.SERVICE_STATS_PDF to "Stats & PDF",
        AppStringKey.SERVICE_FESTIVE_MUSIC to "Festive Music",
        AppStringKey.SERVICE_DADA_MEMORIAL to "Dada Memorial",
        AppStringKey.ACTION_SAVE to "Save",
        AppStringKey.ACTION_EDIT to "Edit",
        AppStringKey.ACTION_DELETE to "Delete",
        AppStringKey.ACTION_SHARE to "Share",
        AppStringKey.ACTION_CANCEL to "Cancel",
        AppStringKey.ACTION_ADD_NEW to "Add New",
        AppStringKey.ACTION_CLOSE to "Close",
        AppStringKey.ACTION_BACK to "Back",
        AppStringKey.ACTION_OK to "OK",
        AppStringKey.ACTION_RETRY to "Retry",
        AppStringKey.ACTION_SEARCH to "Search"
    )

    fun get(key: AppStringKey, language: AppLanguage): String =
        if (language == AppLanguage.GUJARATI) {
            gu[key] ?: en[key].orEmpty()
        } else {
            en[key] ?: gu[key].orEmpty()
        }
}

@Composable
@ReadOnlyComposable
fun t(key: AppStringKey): String = AppTranslations.get(key, LocalAppLanguage.current)
