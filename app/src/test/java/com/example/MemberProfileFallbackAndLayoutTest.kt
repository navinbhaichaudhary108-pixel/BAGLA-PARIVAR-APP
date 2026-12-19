package com.example

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.LocalFamilyStore
import com.example.ui.screens.MemberProfileScreen
import com.example.ui.theme.BaglaParivarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MemberProfileFallbackAndLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun localFamilyStore_persistsMemberAndProfileOverridesAndTombstones() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val store = LocalFamilyStore(context)

        val updatedMember = FamilyMember(
            id = "mem_override_1",
            fullName = "Navinbhai Chaudhary",
            gujaratiName = "નવીનભાઈ ચૌધરી",
            branchName = "ગોવદાભાઈ શાખા",
            generation = 1L,
            memberCode = "BPM-2026-GLP-0006",
            profilePhotoUri = "content://media/picker/0/avatar_1",
            phone = "9876543210",
            whatsappNumber = "9876543210",
            email = "navin@example.com"
        )
        store.saveMemberOverrides(mapOf(updatedMember.id to updatedMember))
        store.saveDeletedMemberIds(setOf("mem_deleted_9"))

        val reloadedStore = LocalFamilyStore(context)
        val loadedMembers = reloadedStore.loadMemberOverrides()
        assertTrue(loadedMembers.containsKey("mem_override_1"))
        assertEquals("content://media/picker/0/avatar_1", loadedMembers["mem_override_1"]?.profilePhotoUri)
        assertTrue(reloadedStore.loadDeletedMemberIds().contains("mem_deleted_9"))

        // Verify DP removal also persists
        val dpRemoved = updatedMember.copy(profilePhotoUri = "")
        reloadedStore.saveMemberOverrides(mapOf(dpRemoved.id to dpRemoved))
        assertEquals("", LocalFamilyStore(context).loadMemberOverrides()["mem_override_1"]?.profilePhotoUri)

        // Verify family profile override and tombstone persistence
        val fp = FamilyProfile(
            id = "fp_override_1",
            familyName = "Bagla Parivar",
            gujaratiFamilyName = "બગલા પરિવાર",
            familyCode = "BF-0001"
        )
        reloadedStore.saveFamilyProfileOverrides(mapOf(fp.id to fp))
        reloadedStore.saveDeletedFamilyProfileIds(setOf("fp_deleted_2"))
        assertEquals("BF-0001", LocalFamilyStore(context).loadFamilyProfileOverrides()["fp_override_1"]?.familyCode)
        assertTrue(LocalFamilyStore(context).loadDeletedFamilyProfileIds().contains("fp_deleted_2"))
        assertFalse(LocalFamilyStore(context).loadDeletedFamilyProfileIds().contains("fp_override_1"))
    }

    @Test
    fun memberProfile_quickContactButtons_stayOnSingleLineAtCompactWidth() {
        val member = FamilyMember(
            id = "m1",
            fullName = "Navinbhai Chaudhary",
            gujaratiName = "નવીનભાઈ ચૌધરી",
            branchName = "ગોવદાભાઈ શાખા",
            generation = 1L,
            memberCode = "BPM-2026-GLP-0006",
            phone = "9876543210",
            whatsappNumber = "9876543210",
            email = "navin@example.com"
        )

        composeRule.setContent {
            BaglaParivarTheme {
                androidx.compose.foundation.layout.Box(modifier = Modifier.width(360.dp)) {
                    MemberProfileScreen(
                        member = member,
                        allMembers = listOf(member),
                        language = AppLanguage.GUJARATI,
                        onBack = {},
                        onOpenMember = {},
                        onEdit = {},
                        onSaveMember = {},
                        onDelete = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("member_profile_call_button").assertExists()
        composeRule.onNodeWithTag("member_profile_whatsapp_button").assertExists()
        composeRule.onNodeWithTag("member_profile_email_button").assertExists()

        listOf("કોલ", "WhatsApp", "Email").forEach { label ->
            val node = composeRule.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode()
            val layouts = mutableListOf<TextLayoutResult>()
            val gotLayout = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
            if (gotLayout == true && layouts.isNotEmpty()) {
                assertEquals("Expected '$label' to stay on 1 line", 1, layouts.first().lineCount)
            }
        }
    }
}
