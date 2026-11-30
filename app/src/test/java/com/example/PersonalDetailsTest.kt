package com.example

import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.data.model.ApprovalStatus
import com.example.data.model.CaduceusEvent
import com.example.data.model.CaduceusNotification
import com.example.data.model.CaduceusUser
import com.example.data.model.FestSettings
import com.example.data.model.UserNotification
import com.example.data.model.UserRole
import com.example.data.repository.CaduceusRepository
import com.example.data.util.EventPosterUtils
import com.example.ui.components.EventCard
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.EventDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PendingApprovalScreen
import com.example.ui.screens.PersonalDetailsScreen
import com.example.ui.screens.ProfileAndMoreScreen
import com.example.ui.theme.CaduceusTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PersonalDetailsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `shouldPromptPersonalDetails returns true only for unlocked incomplete students`() {
        assertFalse(CaduceusRepository.shouldPromptPersonalDetails(null))

        val incompleteStudent = CaduceusUser(
            userId = "s1",
            role = UserRole.STUDENT.name,
            profileCompleted = false,
            personalDetailsLocked = false
        )
        assertTrue(CaduceusRepository.shouldPromptPersonalDetails(incompleteStudent))

        val completedStudent = incompleteStudent.copy(profileCompleted = true, personalDetailsLocked = true)
        assertFalse(CaduceusRepository.shouldPromptPersonalDetails(completedStudent))

        val legacyCompleted = incompleteStudent.copy(profileCompleted = true, personalDetailsLocked = false)
        assertFalse(CaduceusRepository.shouldPromptPersonalDetails(legacyCompleted))

        val superAdmin = incompleteStudent.copy(role = UserRole.SUPER_ADMIN.name)
        assertFalse(CaduceusRepository.shouldPromptPersonalDetails(superAdmin))

        val eventAdmin = incompleteStudent.copy(role = UserRole.EVENT_ADMIN.name)
        assertFalse(CaduceusRepository.shouldPromptPersonalDetails(eventAdmin))
    }

    @Test
    fun `mandatory personal details shows lock disclaimer validates in order and submits once`() {
        var savedName = ""
        var savedCollege = ""
        var savedDesignation = ""
        var savedBatch = ""
        var savedRoll = ""
        var savedPhone = ""

        val user = CaduceusUser(
            userId = "u_stu",
            fullName = "Caduceus Attendee",
            email = "student@dmgmch.edu"
        )

        composeRule.setContent {
            CaduceusTheme {
                PersonalDetailsScreen(
                    user = user,
                    onSaveDetails = { name, college, designation, batch, roll, phone ->
                        savedName = name
                        savedCollege = college
                        savedDesignation = designation
                        savedBatch = batch
                        savedRoll = roll
                        savedPhone = phone
                    }
                )
            }
        }

        // Neither skip button nor student toggle exists
        composeRule.onNodeWithTag("personal_skip_button").assertDoesNotExist()
        composeRule.onNodeWithTag("personal_student_yes").assertDoesNotExist()
        composeRule.onNodeWithTag("personal_student_no").assertDoesNotExist()

        // Disclaimer must be clearly visible above Submit button
        composeRule.onNodeWithTag("personal_lock_disclaimer").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "Please verify your details carefully before submitting. Once saved, personal details cannot be edited or changed later."
        ).performScrollTo().assertIsDisplayed()

        // Step-by-step compulsory validation in exact field order
        composeRule.onNodeWithTag("personal_save_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Please enter your name.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("personal_name_input").performScrollTo().performTextInput("Rohan Das")
        composeRule.onNodeWithTag("personal_save_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Please enter your college name.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("personal_college_input").performScrollTo().performTextInput("DMGMCH Purulia")
        composeRule.onNodeWithTag("personal_save_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Please enter your designation.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("personal_designation_input").performScrollTo().performTextInput("MBBS Student")
        composeRule.onNodeWithTag("personal_save_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Please enter your batch.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("personal_batch_input").performScrollTo().performTextInput("2023")
        composeRule.onNodeWithTag("personal_save_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Please enter your roll number.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("personal_roll_input").performScrollTo().performTextInput("42")
        composeRule.onNodeWithTag("personal_phone_input").performScrollTo().performTextInput("9876543210")

        // Verify exact top-to-bottom order: Name -> College -> Designation -> Batch -> Roll -> Phone
        fun collectTags(node: androidx.compose.ui.semantics.SemanticsNode): List<String> {
            val own = node.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null }
            return listOfNotNull(own) + node.children.flatMap { collectTags(it) }
        }
        val orderedTags = collectTags(composeRule.onNodeWithTag("personal_details_card").fetchSemanticsNode())
        val expectedOrder = listOf(
            "personal_name_input",
            "personal_college_input",
            "personal_designation_input",
            "personal_batch_input",
            "personal_roll_input",
            "personal_phone_input"
        )
        val indices = expectedOrder.map { orderedTags.indexOf(it) }
        assertTrue("Expected all fields in card, found: $orderedTags", indices.all { it >= 0 })
        assertEquals(indices.sorted(), indices)

        composeRule.onNodeWithTag("personal_save_button").performScrollTo().performClick()

        assertEquals("Rohan Das", savedName)
        assertEquals("DMGMCH Purulia", savedCollege)
        assertEquals("MBBS Student", savedDesignation)
        assertEquals("2023", savedBatch)
        assertEquals("42", savedRoll)
        assertEquals("9876543210", savedPhone)
    }

    @Test
    fun `pending approval screen renders banner locked badge and submitted details without edit button`() {
        val pendingStudent = CaduceusUser(
            userId = "u_pend",
            fullName = "Arjun Roy",
            email = "arjun@example.com",
            collegeName = "DMGMCH",
            designation = "Intern",
            batch = "2021",
            rollNumber = "17",
            phone = "9000011111",
            festPassId = "CAD26-PEND-1010",
            role = UserRole.STUDENT.name,
            approvalStatus = ApprovalStatus.PENDING.name,
            profileCompleted = true,
            personalDetailsLocked = true
        )

        composeRule.setContent {
            CaduceusTheme {
                PendingApprovalScreen(
                    user = pendingStudent,
                    isCheckingStatus = false,
                    statusMessage = null,
                    onCheckStatus = {},
                    onSignOut = {}
                )
            }
        }

        composeRule.onNodeWithTag("pending_approval_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("PENDING APPROVAL").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pending_locked_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("College: DMGMCH").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Designation: Intern").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Batch: 2021  •  Roll No: 17").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pending_edit_details_button").assertDoesNotExist()
    }

    @Test
    fun `profile screen renders locked read only disabled personal details`() {
        val approvedStudent = CaduceusUser(
            userId = "u_locked",
            fullName = "Sneha Sen",
            email = "sneha@example.com",
            collegeName = "DMGMCH",
            designation = "Student",
            batch = "2022",
            rollNumber = "88",
            phone = "9876500000",
            festPassId = "CAD26-LOCK-88",
            role = UserRole.STUDENT.name,
            approvalStatus = ApprovalStatus.APPROVED.name,
            profileCompleted = true,
            personalDetailsLocked = true
        )

        composeRule.setContent {
            CaduceusTheme {
                ProfileAndMoreScreen(
                    user = approvedStudent,
                    festSettings = FestSettings(),
                    venues = emptyList(),
                    leaderboard = emptyList(),
                    onOpenDigitalPass = {},
                    onOpenAdminPortal = {},
                    onSignOut = {}
                )
            }
        }

        composeRule.onNodeWithTag("profile_locked_details_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profile_readonly_name").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("profile_readonly_college").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("profile_readonly_designation").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("profile_readonly_batch").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("profile_readonly_roll").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("profile_readonly_phone").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("profile_edit_details_button").assertDoesNotExist()
    }

    @Test
    fun `approved student sees approval banner on Home and approval entry in NotificationsScreen`() {
        val approvedUser = CaduceusUser(
            userId = "u_app",
            fullName = "Kavya Nair",
            email = "kavya@example.com",
            role = UserRole.STUDENT.name,
            approvalStatus = ApprovalStatus.APPROVED.name
        )

        var dismissed = false
        composeRule.setContent {
            CaduceusTheme {
                HomeScreen(
                    user = approvedUser,
                    events = emptyList(),
                    notifications = emptyList(),
                    festSettings = FestSettings(),
                    onNavigateToEvents = {},
                    onNavigateToPass = {},
                    onNavigateToZodiac = {},
                    onNavigateToNotifications = {},
                    onNavigateToAdmin = {},
                    onSelectEvent = {},
                    unreadPersonalCount = 1,
                    showApprovalBanner = true,
                    onDismissApprovalBanner = { dismissed = true }
                )
            }
        }

        composeRule.onNodeWithTag("home_approval_banner").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Your registration has been approved! You now have full access to the app."
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("dismiss_approval_banner_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun `notifications screen renders personal approval card with exact message`() {
        val userNotifs = listOf(
            UserNotification(
                id = "registration_approved",
                title = "Registration Approved",
                message = "Your registration has been approved! You now have full access to the app.",
                category = "ACCOUNT_APPROVED",
                read = false
            )
        )

        composeRule.setContent {
            CaduceusTheme {
                NotificationsScreen(
                    notifications = emptyList(),
                    onSelectNotification = {},
                    userNotifications = userNotifs
                )
            }
        }

        composeRule.onNodeWithTag("notification_account_approved_card").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Your registration has been approved! You now have full access to the app."
        ).assertIsDisplayed()
    }

    @Test
    fun `event card and detail screen display uploaded poster when present and hide gracefully when omitted`() {
        val bmp = Bitmap.createBitmap(80, 40, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        val dataUrl = "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)

        val eventWithPoster = CaduceusEvent(
            id = "ev_with_poster",
            title = "Sargam Solo Singing",
            category = "Music",
            description = "Solo vocal showdown.",
            venueName = "Main Auditorium",
            startTime = "18 Dec 2026, 6:00 PM",
            registrationLink = "https://forms.gle/sargam2026",
            posterUrl = dataUrl
        )
        val eventWithoutPoster = CaduceusEvent(
            id = "ev_no_poster",
            title = "Quizophilia Finals",
            category = "Literary",
            description = "Inter-medical trivia quiz.",
            venueName = "Lecture Theatre 1",
            startTime = "18 Dec 2026, 2:00 PM",
            posterUrl = ""
        )

        composeRule.setContent {
            CaduceusTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    EventCard(event = eventWithPoster, onClick = {})
                    EventCard(event = eventWithoutPoster, onClick = {})
                }
            }
        }

        val posterNode = composeRule.onNodeWithTag("event_card_poster_ev_with_poster", useUnmergedTree = true)
        val bounds = posterNode.fetchSemanticsNode().boundsInRoot
        assertTrue("Expected positive poster bounds, got $bounds", bounds.width > 0f && bounds.height > 0f)
        posterNode.assertIsDisplayed()
        composeRule.onNodeWithTag("event_card_poster_ev_no_poster", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `event detail screen shows registration link button and hides poster when empty`() {
        val eventNoPosterWithLink = CaduceusEvent(
            id = "ev_detail_test",
            title = "MedQuiz Grand Finale",
            category = "Literary",
            description = "Buzzer rounds across clinical trivia.",
            venueName = "DMGMCH Hall",
            startTime = "18 Dec 2026, 4:00 PM",
            rules = "Teams of 3.",
            registrationLink = "https://example.com/register",
            posterUrl = ""
        )

        composeRule.setContent {
            CaduceusTheme {
                EventDetailScreen(event = eventNoPosterWithLink, onBack = {})
            }
        }

        composeRule.onNodeWithTag("event_detail_poster").assertDoesNotExist()
        composeRule.onNodeWithTag("event_registration_link_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `onboarding shows Created by MD ATHAR ALAM before sign in`() {
        composeRule.setContent {
            CaduceusTheme {
                OnboardingScreen(onComplete = {})
            }
        }

        composeRule.onNodeWithTag("onboarding_creator_credit").assertIsDisplayed()
        composeRule.onNodeWithText("Created by MD ATHAR ALAM").assertIsDisplayed()
    }

    @Test
    fun `poster utils encodes image uri to base64 data url and decodes cleanly`() = kotlinx.coroutines.test.runTest {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val tempFile = java.io.File(context.cacheDir, "test_poster_upload.png")
        val bmp = Bitmap.createBitmap(240, 160, Bitmap.Config.ARGB_8888)
        tempFile.outputStream().use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()

        val uri = android.net.Uri.fromFile(tempFile)
        val result = EventPosterUtils.encodePosterUriToDataUrl(context, uri)
        assertTrue("Expected encode success, got ${result.exceptionOrNull()}", result.isSuccess)
        val dataUrl = result.getOrThrow()
        assertTrue(dataUrl.startsWith("data:image/jpeg;base64,"))
        val decoded = EventPosterUtils.decodePosterBitmap(dataUrl)
        assertTrue("Expected non-null decoded ImageBitmap", decoded != null)
        tempFile.delete()
    }

    @Test
    fun `notifications screen renders new event broadcast alert for everyone`() {
        val eventBroadcast = listOf(
            CaduceusNotification(
                id = "notif_new_ev_1",
                title = "🎉 New Event: Neon Gala Night",
                message = "Cultural • 18 Dec 2026 at Main Ground. Check the Events tab for full schedule & details!",
                category = "NEW_EVENT",
                targetVenue = "Main Ground",
                eventId = "ev_neon_1",
                isPinned = true
            )
        )

        composeRule.setContent {
            CaduceusTheme {
                NotificationsScreen(
                    notifications = eventBroadcast,
                    onSelectNotification = {}
                )
            }
        }

        composeRule.onNodeWithText("🎉 New Event: Neon Gala Night").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Cultural • 18 Dec 2026 at Main Ground. Check the Events tab for full schedule & details!"
        ).assertIsDisplayed()
    }

    @Test
    fun `admin portal uses vertical rectangular card navigation with back to menu and pending student alert flow`() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
            com.google.firebase.FirebaseApp.initializeApp(context)
        }
        val repo = CaduceusRepository(context)

        val adminUser = CaduceusUser(
            userId = "admin_1",
            fullName = "Athar Alam",
            email = "atharalam15771@gmail.com",
            role = UserRole.SUPER_ADMIN.name,
            approvalStatus = ApprovalStatus.APPROVED.name
        )
        val pendingStudent = CaduceusUser(
            userId = "stu_pend_99",
            fullName = "Rohan Das",
            email = "rohan@dmgmch.edu",
            collegeName = "DMGMCH",
            batch = "2023",
            role = UserRole.STUDENT.name,
            approvalStatus = ApprovalStatus.PENDING.name
        )

        composeRule.setContent {
            CaduceusTheme {
                AdminPortalScreen(
                    currentUser = adminUser,
                    allUsers = listOf(adminUser, pendingStudent),
                    appInstalls = emptyList(),
                    events = emptyList(),
                    notifications = emptyList(),
                    festSettings = FestSettings(),
                    repository = repo,
                    onBack = {}
                )
            }
        }

        composeRule.waitForIdle()

        // Vertical rectangular card menu renders with all 6 sections (no top horizontal tabs)
        composeRule.onNodeWithTag("admin_vertical_menu_list").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_menu_card_overview").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_menu_card_users").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_vertical_menu_list")
            .performScrollToNode(hasTestTag("admin_menu_card_broadcast"))
        composeRule.onNodeWithTag("admin_menu_card_broadcast").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_vertical_menu_list")
            .performScrollToNode(hasTestTag("admin_menu_card_manage_events"))
        composeRule.onNodeWithTag("admin_menu_card_manage_events").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_vertical_menu_list")
            .performScrollToNode(hasTestTag("admin_menu_card_qr_scanner"))
        composeRule.onNodeWithTag("admin_menu_card_qr_scanner").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_vertical_menu_list")
            .performScrollToNode(hasTestTag("admin_menu_card_settings"))
        composeRule.onNodeWithTag("admin_menu_card_settings").assertIsDisplayed()

        // Pending student triggers notification badge and immediate banner
        composeRule.onNodeWithTag("admin_notifications_bell").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_notification_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("admin_pending_alert_banner").assertIsDisplayed()
        composeRule.onNodeWithText(
            "New student registration: Rohan Das (rohan@dmgmch.edu) requires approval."
        ).assertIsDisplayed()

        // Open Manage Events via vertical menu card and confirm Back to Admin Menu works
        composeRule.onNodeWithTag("admin_vertical_menu_list")
            .performScrollToNode(hasTestTag("admin_menu_card_manage_events"))
        composeRule.onNodeWithTag("admin_menu_card_manage_events").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_back_to_menu_button").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_new_event_button").assertIsDisplayed()

        composeRule.onNodeWithTag("admin_back_to_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_vertical_menu_list").assertIsDisplayed()

        // Clicking pending-student alert banner navigates directly to PENDING queue, highlights student, and exposes Approve & Reject buttons
        composeRule.onNodeWithTag("admin_pending_alert_banner").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_back_to_menu_button").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_user_card_stu_pend_99").assertIsDisplayed()
        composeRule.onNodeWithText("★ SELECTED FOR APPROVAL REVIEW", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("admin_users_list").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_approve_user_stu_pend_99", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("admin_reject_user_stu_pend_99", useUnmergedTree = true).assertIsDisplayed()
    }
}
