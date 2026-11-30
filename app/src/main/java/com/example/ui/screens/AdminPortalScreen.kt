package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppInstallRecord
import com.example.data.model.ApprovalStatus
import com.example.data.model.CaduceusEvent
import com.example.data.model.CaduceusNotification
import com.example.data.model.CaduceusUser
import com.example.data.model.EventStatus
import com.example.data.model.FestSettings
import com.example.data.model.UserRole
import com.example.data.repository.CaduceusRepository
import com.example.data.util.CaduceusAudioManager
import com.example.data.util.CaduceusNotificationHelper
import com.example.data.util.EventPosterImage
import com.example.data.util.EventPosterUtils
import com.example.ui.components.EventStatusBadge
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BorderDark
import com.example.ui.theme.DarkBloodRed
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.PrimaryCrimson
import com.example.ui.theme.SolarGold
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusStartingSoon
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TextLightGrey
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.VoidBlack
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private data class AdminSectionOption(
    val index: Int,
    val tagSlug: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val badgeText: String? = null,
    val badgeBg: Color = DarkBloodRed,
    val badgeFg: Color = AntiqueGold
)

internal fun formatAdminStudentLabel(student: CaduceusUser): String {
    val cleanName = student.fullName.trim().takeIf {
        it.isNotBlank() && !it.equals("Caduceus Attendee", ignoreCase = true)
    }
    val cleanEmail = student.email.trim()
    return when {
        cleanName != null && cleanEmail.isNotBlank() -> "$cleanName ($cleanEmail)"
        cleanName != null -> cleanName
        cleanEmail.isNotBlank() -> cleanEmail
        else -> "New Attendee"
    }
}

@Composable
fun AdminPortalScreen(
    currentUser: CaduceusUser,
    allUsers: List<CaduceusUser>,
    appInstalls: List<AppInstallRecord>,
    events: List<CaduceusEvent>,
    notifications: List<CaduceusNotification>,
    festSettings: FestSettings,
    repository: CaduceusRepository,
    onBack: () -> Unit
) {
    val isAuthorized = currentUser.role == UserRole.SUPER_ADMIN.name ||
        currentUser.role == UserRole.EVENT_ADMIN.name

    if (!isAuthorized) {
        AdminUnauthorizedScreen(
            user = currentUser,
            onSwitchAccount = onBack,
            onReturnToApp = onBack
        )
        return
    }

    val context = LocalContext.current
    var selectedSectionIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var usersFilterStatus by rememberSaveable { mutableStateOf("ALL") }
    var highlightedStudentUid by rememberSaveable { mutableStateOf<String?>(null) }
    var showNotificationsDialog by remember { mutableStateOf(false) }

    val sectionTitles = listOf("Overview", "Users & Approvals", "Broadcast", "Manage Events", "QR Scanner", "Settings")

    val pendingStudents = remember(allUsers) {
        allUsers.filter {
            it.role == UserRole.STUDENT.name &&
                it.approvalStatus == ApprovalStatus.PENDING.name
        }.sortedByDescending { it.createdAt?.seconds ?: it.lastLoginAt?.seconds ?: 0L }
    }

    var notifiedPendingIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(pendingStudents) {
        val currentIds = pendingStudents.map { it.userId.ifBlank { it.id } }.toSet()
        val newlyDetected = pendingStudents.filter {
            val uid = it.userId.ifBlank { it.id }
            uid.isNotBlank() && uid !in notifiedPendingIds
        }
        if (newlyDetected.isNotEmpty()) {
            val latest = newlyDetected.first()
            Toast.makeText(
                context,
                "New student registration: ${formatAdminStudentLabel(latest)} requires approval.",
                Toast.LENGTH_LONG
            ).show()
        }
        notifiedPendingIds = currentIds
    }

    val navigateToPendingStudent: (CaduceusUser?) -> Unit = { student ->
        usersFilterStatus = "PENDING"
        highlightedStudentUid = student?.userId?.takeIf { it.isNotBlank() } ?: student?.id
        selectedSectionIndex = 1
        showNotificationsDialog = false
    }

    BackHandler(enabled = selectedSectionIndex != null) {
        selectedSectionIndex = null
        highlightedStudentUid = null
    }

    if (showNotificationsDialog) {
        AdminPendingNotificationsDialog(
            pendingStudents = pendingStudents,
            onDismiss = { showNotificationsDialog = false },
            onSelectStudent = { student -> navigateToPendingStudent(student) }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .safeDrawingPadding()
            .testTag("admin_portal_root")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .testTag("admin_top_header"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (selectedSectionIndex != null) {
                        selectedSectionIndex = null
                        highlightedStudentUid = null
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier.testTag("admin_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (selectedSectionIndex != null) "Back to Admin Menu" else "Back to Festival App",
                    tint = TextWhite
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Image(
                painter = painterResource(id = R.drawable.caduceus_logo),
                contentDescription = "CADUCEUS 2026 Official Logo",
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, AntiqueGold, CircleShape),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ADMIN COMMAND PORTAL",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MaterialTheme.typography.displaySmall.fontFamily,
                        color = AntiqueGold,
                        letterSpacing = 1.sp
                    )
                )
                Text(
                    text = "${currentUser.role} • ${currentUser.email}",
                    style = MaterialTheme.typography.labelSmall.copy(color = TextLightGrey),
                    maxLines = 1
                )
            }

            BadgedBox(
                badge = {
                    if (pendingStudents.isNotEmpty()) {
                        Badge(
                            containerColor = PrimaryCrimson,
                            contentColor = TextWhite,
                            modifier = Modifier.testTag("admin_notification_badge")
                        ) {
                            Text(text = pendingStudents.size.toString())
                        }
                    }
                }
            ) {
                IconButton(
                    onClick = { showNotificationsDialog = true },
                    modifier = Modifier.testTag("admin_notifications_bell")
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Pending Student Notifications",
                        tint = if (pendingStudents.isNotEmpty()) AntiqueGold else TextLightGrey
                    )
                }
            }
        }

        // Immediate Admin Notification Banner when any student registration awaits approval
        if (pendingStudents.isNotEmpty() && !(selectedSectionIndex == 1 && usersFilterStatus == "PENDING")) {
            val latestPending = pendingStudents.first()
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { navigateToPendingStudent(latestPending) }
                    .testTag("admin_pending_alert_banner"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = DarkBloodRed.copy(alpha = 0.92f)),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = Brush.horizontalGradient(listOf(PrimaryCrimson, AntiqueGold)),
                    width = 1.5.dp
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(PrimaryCrimson),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = "Pending Student Registration",
                            tint = TextWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "New student registration: ${formatAdminStudentLabel(latestPending)} requires approval.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = TextWhite,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        val extraText = if (pendingStudents.size > 1) {
                            "+${pendingStudents.size - 1} more awaiting review • Tap to approve"
                        } else {
                            "Tap to open approval queue"
                        }
                        Text(
                            text = extraText,
                            style = MaterialTheme.typography.labelSmall.copy(color = AntiqueGold)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open Approval Queue",
                        tint = AntiqueGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (selectedSectionIndex == null) {
            val menuSections = remember(allUsers.size, pendingStudents.size, events.size, notifications.size) {
                listOf(
                    AdminSectionOption(
                        index = 0,
                        tagSlug = "overview",
                        title = "Overview",
                        subtitle = "Live festival telemetry, total downloads & quick stats",
                        icon = Icons.Default.Analytics,
                        accentColor = AntiqueGold
                    ),
                    AdminSectionOption(
                        index = 1,
                        tagSlug = "users",
                        title = "Users & Approvals",
                        subtitle = "Approve or reject pending students, edit details & roles",
                        icon = Icons.Default.People,
                        accentColor = PrimaryCrimson,
                        badgeText = if (pendingStudents.isNotEmpty()) "${pendingStudents.size} PENDING" else "${allUsers.size} USERS",
                        badgeBg = if (pendingStudents.isNotEmpty()) PrimaryCrimson else DarkObsidian,
                        badgeFg = if (pendingStudents.isNotEmpty()) TextWhite else AntiqueGold
                    ),
                    AdminSectionOption(
                        index = 2,
                        tagSlug = "broadcast",
                        title = "Broadcast",
                        subtitle = "Send urgent mobile tray & Home screen notifications",
                        icon = Icons.Default.Campaign,
                        accentColor = SolarGold,
                        badgeText = if (notifications.isNotEmpty()) "${notifications.size} SENT" else null
                    ),
                    AdminSectionOption(
                        index = 3,
                        tagSlug = "manage_events",
                        title = "Manage Events",
                        subtitle = "Create events, upload posters, registration links & status",
                        icon = Icons.Default.Event,
                        accentColor = AntiqueGold,
                        badgeText = "${events.size} EVENTS"
                    ),
                    AdminSectionOption(
                        index = 4,
                        tagSlug = "qr_scanner",
                        title = "QR Scanner",
                        subtitle = "Verify Digital Fest Passes & mark gate check-ins",
                        icon = Icons.Default.QrCodeScanner,
                        accentColor = StatusCompleted
                    ),
                    AdminSectionOption(
                        index = 5,
                        tagSlug = "settings",
                        title = "Settings",
                        subtitle = "Countdown target, official channels & pass registration",
                        icon = Icons.Default.Settings,
                        accentColor = TextLightGrey
                    )
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("admin_vertical_menu_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "ADMIN CONTROLS MENU",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MaterialTheme.typography.displaySmall.fontFamily,
                            color = AntiqueGold,
                            letterSpacing = 1.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Select a management section below to open its controls.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                    )
                }

                items(menuSections, key = { it.index }) { option ->
                    AdminVerticalMenuCard(
                        option = option,
                        onClick = {
                            highlightedStudentUid = null
                            if (option.index == 1 && pendingStudents.isNotEmpty() && usersFilterStatus == "ALL") {
                                usersFilterStatus = "PENDING"
                            }
                            selectedSectionIndex = option.index
                        }
                    )
                }
            }
        } else {
            // Back to Admin Menu bar when inside an opened section
            Surface(
                color = DarkObsidian,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = {
                            selectedSectionIndex = null
                            highlightedStudentUid = null
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_back_to_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Admin Menu",
                            tint = AntiqueGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Back to Admin Menu",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = AntiqueGold,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Text(
                        text = sectionTitles.getOrElse(selectedSectionIndex!!) { "" }.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    )
                }
            }

            when (selectedSectionIndex) {
                0 -> AdminOverviewTab(
                    allUsers = allUsers,
                    appInstalls = appInstalls,
                    events = events,
                    notifications = notifications,
                    onJumpToTab = { target ->
                        if (target == 1 && pendingStudents.isNotEmpty()) {
                            usersFilterStatus = "PENDING"
                        }
                        selectedSectionIndex = target
                    }
                )
                1 -> UsersMonitorTab(
                    currentUser = currentUser,
                    allUsers = allUsers,
                    repository = repository,
                    filterStatus = usersFilterStatus,
                    onFilterStatusChange = { usersFilterStatus = it },
                    highlightedStudentUid = highlightedStudentUid,
                    onClearHighlight = { highlightedStudentUid = null }
                )
                2 -> BroadcastComposerTab(
                    repository = repository,
                    events = events,
                    notifications = notifications
                )
                3 -> EventManagerTab(
                    events = events,
                    repository = repository
                )
                4 -> QrVerifierTab(
                    allUsers = allUsers,
                    currentAdminEmail = currentUser.email,
                    repository = repository
                )
                5 -> FestSettingsTab(
                    festSettings = festSettings,
                    repository = repository
                )
            }
        }
    }
}

@Composable
private fun AdminVerticalMenuCard(
    option: AdminSectionOption,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val containerColor by animateColorAsState(
        targetValue = if (isHovered) SurfaceCardElevated else SurfaceCard,
        label = "menuCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isHovered) AntiqueGold else option.accentColor.copy(alpha = 0.55f),
        label = "menuCardBorder"
    )

    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .hoverable(interactionSource = interactionSource)
            .testTag("admin_menu_card_${option.tagSlug}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(listOf(borderColor, BorderDark)),
            width = if (isHovered) 1.5.dp else 1.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(option.accentColor.copy(alpha = 0.16f))
                    .border(1.dp, option.accentColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = option.icon,
                    contentDescription = option.title,
                    tint = option.accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = option.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = TextWhite,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = option.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextLightGrey)
                )
            }

            if (!option.badgeText.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = option.badgeBg,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = option.badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = option.badgeFg,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open ${option.title}",
                tint = AntiqueGold,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AdminPendingNotificationsDialog(
    pendingStudents: List<CaduceusUser>,
    onDismiss: () -> Unit,
    onSelectStudent: (CaduceusUser) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = "Admin Notifications",
                    tint = AntiqueGold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ADMIN NOTIFICATIONS (${pendingStudents.size})",
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = AntiqueGold,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        },
        text = {
            if (pendingStudents.isEmpty()) {
                Text(
                    text = "All student registrations are up to date. No pending approvals right now.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextLightGrey)
                )
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pendingStudents.forEach { student ->
                        val studentUid = student.userId.ifBlank { student.id }
                        Card(
                            onClick = { onSelectStudent(student) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_notif_item_$studentUid"),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkObsidian),
                            border = CardDefaults.outlinedCardBorder().copy(
                                brush = Brush.horizontalGradient(listOf(PrimaryCrimson, AntiqueGold)),
                                width = 1.dp
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "New student registration: ${formatAdminStudentLabel(student)} requires approval.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = TextWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = listOfNotNull(
                                        student.collegeName.takeIf { it.isNotBlank() },
                                        student.batch.takeIf { it.isNotBlank() }?.let { "Batch $it" },
                                        "Tap to review & approve"
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall.copy(color = AntiqueGold)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (pendingStudents.isNotEmpty()) {
                Button(
                    onClick = { onSelectStudent(pendingStudents.first()) },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryCrimson)
                ) {
                    Text("GO TO APPROVALS", color = TextWhite)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CLOSE", color = TextLightGrey)
            }
        }
    )
}

@Composable
private fun AdminOverviewTab(
    allUsers: List<CaduceusUser>,
    appInstalls: List<AppInstallRecord>,
    events: List<CaduceusEvent>,
    notifications: List<CaduceusNotification>,
    onJumpToTab: (Int) -> Unit
) {
    val totalDownloads = maxOf(appInstalls.size, allUsers.size)
    val checkedInCount = allUsers.count { it.checkedIn }
    val approvedCount = allUsers.count { it.approvalStatus == ApprovalStatus.APPROVED.name }
    val sortedRecentUsers = remember(allUsers) {
        allUsers.sortedByDescending { it.lastLoginAt?.seconds ?: it.createdAt?.seconds ?: 0L }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "LIVE FESTIVAL TELEMETRY",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MaterialTheme.typography.displaySmall.fontFamily,
                    color = AntiqueGold,
                    letterSpacing = 1.sp
                )
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = "TOTAL DOWNLOADS",
                    value = totalDownloads.toString(),
                    subtitle = "${appInstalls.size} tracked devices",
                    icon = Icons.Default.Download,
                    accentColor = AntiqueGold,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "SIGNED-IN USERS",
                    value = allUsers.size.toString(),
                    subtitle = "$approvedCount verified passes",
                    icon = Icons.Default.People,
                    accentColor = PrimaryCrimson,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = "GATE CHECKED-IN",
                    value = checkedInCount.toString(),
                    subtitle = "QR verified entries",
                    icon = Icons.Default.Verified,
                    accentColor = StatusCompleted,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "ACTIVE EVENTS",
                    value = events.size.toString(),
                    subtitle = "${notifications.size} broadcasts sent",
                    icon = Icons.Default.Event,
                    accentColor = SolarGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = "QUICK ADMIN ACTIONS",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MaterialTheme.typography.displaySmall.fontFamily,
                    color = AntiqueGold,
                    letterSpacing = 1.sp
                )
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onJumpToTab(4) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryCrimson),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SCAN PASS QR", style = MaterialTheme.typography.labelSmall.copy(color = TextWhite))
                }
                Button(
                    onClick = { onJumpToTab(2) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBloodRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Campaign, contentDescription = "Broadcast", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SEND ALERT", style = MaterialTheme.typography.labelSmall.copy(color = TextWhite))
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECENT SIGNED-IN ATTENDEES",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MaterialTheme.typography.displaySmall.fontFamily,
                        color = AntiqueGold,
                        letterSpacing = 1.sp
                    )
                )
                Text(
                    text = "See All (${allUsers.size})",
                    style = MaterialTheme.typography.labelSmall.copy(color = AntiqueGold),
                    modifier = Modifier.clickable { onJumpToTab(1) }
                )
            }
        }

        if (sortedRecentUsers.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "No signed-in users recorded yet.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(sortedRecentUsers.take(8), key = { it.userId.ifBlank { it.id } }) { attendee ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = attendee.fullName,
                                style = MaterialTheme.typography.titleSmall.copy(color = TextWhite)
                            )
                            Text(
                                text = attendee.email,
                                style = MaterialTheme.typography.bodySmall.copy(color = TextLightGrey)
                            )
                            Text(
                                text = "${attendee.festPassId} • Last active: ${formatIstTimestamp(attendee.lastLoginAt ?: attendee.createdAt)}",
                                style = MaterialTheme.typography.labelSmall.copy(color = TextMuted)
                            )
                        }
                        Surface(
                            color = if (attendee.checkedIn) StatusCompleted else DarkBloodRed,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (attendee.checkedIn) "CHECKED IN" else attendee.role,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (attendee.checkedIn) VoidBlack else AntiqueGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.verticalGradient(listOf(accentColor, BorderDark)),
            width = 1.dp
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = TextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall.copy(
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(color = accentColor, fontSize = 10.sp)
            )
        }
    }
}

@Composable
private fun UsersMonitorTab(
    currentUser: CaduceusUser,
    allUsers: List<CaduceusUser>,
    repository: CaduceusRepository,
    filterStatus: String = "ALL",
    onFilterStatusChange: (String) -> Unit = {},
    highlightedStudentUid: String? = null,
    onClearHighlight: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val usersListState = rememberLazyListState()
    var searchQuery by remember { mutableStateOf("") }
    var editingUserDetails by remember { mutableStateOf<CaduceusUser?>(null) }
    var isUpdatingUserDetails by remember { mutableStateOf(false) }
    var editDetailsError by remember { mutableStateOf<String?>(null) }

    if (editingUserDetails != null) {
        AdminEditUserDetailsDialog(
            user = editingUserDetails!!,
            isSaving = isUpdatingUserDetails,
            errorMessage = editDetailsError,
            onDismiss = {
                if (!isUpdatingUserDetails) {
                    editingUserDetails = null
                    editDetailsError = null
                }
            },
            onSave = { fullName, collegeName, designation, batch, rollNumber, phone ->
                isUpdatingUserDetails = true
                editDetailsError = null
                scope.launch {
                    val result = repository.adminUpdateUserPersonalDetails(
                        targetUid = editingUserDetails!!.userId,
                        fullName = fullName,
                        collegeName = collegeName,
                        designation = designation,
                        batch = batch,
                        rollNumber = rollNumber,
                        phone = phone
                    )
                    isUpdatingUserDetails = false
                    if (result.isSuccess) {
                        Toast.makeText(context, "User details updated by Admin.", Toast.LENGTH_SHORT).show()
                        editingUserDetails = null
                    } else {
                        editDetailsError = result.exceptionOrNull()?.localizedMessage
                            ?: "Unable to update user details."
                    }
                }
            }
        )
    }

    val filteredList = remember(allUsers, searchQuery, filterStatus) {
        allUsers.filter { user ->
            val matchesQuery = searchQuery.isBlank() ||
                user.fullName.contains(searchQuery, ignoreCase = true) ||
                user.email.contains(searchQuery, ignoreCase = true) ||
                user.festPassId.contains(searchQuery, ignoreCase = true) ||
                user.collegeName.contains(searchQuery, ignoreCase = true) ||
                user.rollNumber.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (filterStatus) {
                "PENDING" -> user.approvalStatus == ApprovalStatus.PENDING.name
                "APPROVED" -> user.approvalStatus == ApprovalStatus.APPROVED.name
                "CHECKED IN" -> user.checkedIn
                "ADMINS" -> user.role != UserRole.STUDENT.name
                "REVOKED" -> user.approvalStatus == ApprovalStatus.REJECTED.name
                else -> true
            }
            matchesQuery && matchesFilter
        }.sortedByDescending { it.lastLoginAt?.seconds ?: it.createdAt?.seconds ?: 0L }
    }

    LaunchedEffect(highlightedStudentUid, filteredList) {
        if (!highlightedStudentUid.isNullOrBlank()) {
            val targetIdx = filteredList.indexOfFirst {
                it.userId == highlightedStudentUid || it.id == highlightedStudentUid
            }
            if (targetIdx >= 0) {
                usersListState.animateScrollToItem(targetIdx)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search name, email, college or Pass ID...") },
            modifier = Modifier.fillMaxWidth().testTag("admin_users_search"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AntiqueGold,
                unfocusedBorderColor = BorderDark,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("ALL", "PENDING", "APPROVED", "CHECKED IN", "ADMINS", "REVOKED")) { status ->
                val isSelected = filterStatus == status
                Button(
                    onClick = {
                        onFilterStatusChange(status)
                        if (status != "PENDING") onClearHighlight()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) PrimaryCrimson else SurfaceCard
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("admin_users_filter_${status.lowercase().replace(" ", "_")}")
                ) {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isSelected) TextWhite else TextLightGrey,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (filterStatus == "PENDING") {
                        "All pending student registrations have been reviewed."
                    } else {
                        "No matching attendees found."
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted)
                )
            }
        } else {
            LazyColumn(
                state = usersListState,
                modifier = Modifier.testTag("admin_users_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredList, key = { it.userId.ifBlank { it.id } }) { userItem ->
                    val targetUid = userItem.userId.ifBlank { userItem.id }
                    val isHighlighted = !highlightedStudentUid.isNullOrBlank() &&
                        (highlightedStudentUid == userItem.userId || highlightedStudentUid == userItem.id)
                    val isApproved = userItem.approvalStatus == ApprovalStatus.APPROVED.name
                    val isPending = userItem.approvalStatus == ApprovalStatus.PENDING.name
                    val isEventAdmin = userItem.role == UserRole.EVENT_ADMIN.name
                    val isSuperAdmin = userItem.role == UserRole.SUPER_ADMIN.name

                    val badgeBg = when {
                        isApproved -> StatusCompleted
                        isPending -> StatusStartingSoon
                        else -> PrimaryCrimson
                    }
                    val badgeLabel = when {
                        isApproved -> "APPROVED"
                        isPending -> "PENDING"
                        else -> "REJECTED"
                    }
                    val badgeTextColor = if (isApproved || isPending) VoidBlack else TextWhite

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_user_card_$targetUid"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isHighlighted) SurfaceCardElevated else SurfaceCard
                        ),
                        border = if (isHighlighted) {
                            CardDefaults.outlinedCardBorder().copy(
                                brush = Brush.horizontalGradient(listOf(AntiqueGold, PrimaryCrimson)),
                                width = 2.dp
                            )
                        } else null
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (isHighlighted) {
                                Text(
                                    text = "★ SELECTED FOR APPROVAL REVIEW",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = AntiqueGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = userItem.fullName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = TextWhite,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = badgeBg,
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.testTag("admin_user_status_$targetUid")
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = badgeTextColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${userItem.email} • ${userItem.role}",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextLightGrey)
                            )
                            val detailLine = listOfNotNull(
                                userItem.collegeName.takeIf { it.isNotBlank() },
                                userItem.designation.takeIf { it.isNotBlank() },
                                userItem.batch.takeIf { it.isNotBlank() }?.let { "Batch $it" },
                                userItem.rollNumber.takeIf { it.isNotBlank() }?.let { "Roll $it" },
                                userItem.phone.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            if (detailLine.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = detailLine,
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                                )
                            }
                            Text(
                                text = "Pass: ${userItem.festPassId} • Signed in: ${formatIstTimestamp(userItem.lastLoginAt ?: userItem.createdAt)}",
                                style = MaterialTheme.typography.labelSmall.copy(color = AntiqueGold)
                            )
                            if (userItem.checkedIn) {
                                Text(
                                    text = "✔ Gate Checked-In (${formatIstTimestamp(userItem.checkedInAt)})",
                                    style = MaterialTheme.typography.labelSmall.copy(color = StatusCompleted)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // One-click Approve / Reject row for Pending students
                            if (isPending && !isSuperAdmin) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                try {
                                                    repository.setUserApprovalStatus(targetUid, ApprovalStatus.APPROVED)
                                                    onClearHighlight()
                                                    Toast.makeText(
                                                        context,
                                                        "${userItem.fullName} approved & notified.",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_approve_user_$targetUid"),
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusCompleted),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Approve Student",
                                            tint = VoidBlack,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "APPROVE",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = VoidBlack,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            scope.launch {
                                                try {
                                                    repository.setUserApprovalStatus(targetUid, ApprovalStatus.REJECTED)
                                                    onClearHighlight()
                                                    Toast.makeText(
                                                        context,
                                                        "${userItem.fullName} registration rejected.",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_reject_user_$targetUid"),
                                        colors = ButtonDefaults.buttonColors(containerColor = DarkBloodRed),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Reject Student",
                                            tint = TextWhite,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "REJECT",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = TextWhite,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            repository.markUserCheckedIn(
                                                targetUid = targetUid,
                                                checkedIn = !userItem.checkedIn,
                                                adminEmail = currentUser.email
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (userItem.checkedIn) DarkObsidian else DarkBloodRed
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(4.dp)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = "Check-in", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (userItem.checkedIn) "UNCHECK" else "CHECK IN",
                                        style = MaterialTheme.typography.labelSmall.copy(color = TextWhite, fontSize = 10.sp)
                                    )
                                }

                                if (!isSuperAdmin && !isPending) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                try {
                                                    val next = if (isApproved) ApprovalStatus.REJECTED else ApprovalStatus.APPROVED
                                                    repository.setUserApprovalStatus(targetUid, next)
                                                    val msg = if (next == ApprovalStatus.APPROVED) {
                                                        "${userItem.fullName} approved & notified."
                                                    } else {
                                                        "${userItem.fullName} access revoked."
                                                    }
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_approve_user_$targetUid"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isApproved) DarkObsidian else PrimaryCrimson
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isApproved) Icons.Default.Close else Icons.Default.Check,
                                            contentDescription = if (isApproved) "Revoke User" else "Approve User",
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isApproved) "REVOKE" else "APPROVE",
                                            style = MaterialTheme.typography.labelSmall.copy(color = TextWhite, fontSize = 10.sp)
                                        )
                                    }
                                }

                                if (!isSuperAdmin && currentUser.role == UserRole.SUPER_ADMIN.name) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val nextRole = if (isEventAdmin) UserRole.STUDENT else UserRole.EVENT_ADMIN
                                                repository.setUserRole(targetUid, nextRole)
                                                Toast.makeText(
                                                    context,
                                                    "${userItem.fullName} set to ${nextRole.name}",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardElevated),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(4.dp)
                                    ) {
                                        Icon(Icons.Default.AdminPanelSettings, contentDescription = "Role", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isEventAdmin) "DEMOTE" else "MAKE ADMIN",
                                            style = MaterialTheme.typography.labelSmall.copy(color = AntiqueGold, fontSize = 9.sp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedButton(
                                onClick = {
                                    editDetailsError = null
                                    editingUserDetails = userItem
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("admin_edit_user_details_$targetUid"),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Locked User Details",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "ADMIN OVERRIDE • EDIT PERSONAL DETAILS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = AntiqueGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminEditUserDetailsDialog(
    user: CaduceusUser,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        collegeName: String,
        designation: String,
        batch: String,
        rollNumber: String,
        phone: String
    ) -> Unit
) {
    var fullName by remember(user.userId) { mutableStateOf(user.fullName) }
    var collegeName by remember(user.userId) { mutableStateOf(user.collegeName) }
    var designation by remember(user.userId) { mutableStateOf(user.designation) }
    var batch by remember(user.userId) { mutableStateOf(user.batch) }
    var rollNumber by remember(user.userId) { mutableStateOf(user.rollNumber.ifBlank { user.studentId }) }
    var phone by remember(user.userId) { mutableStateOf(user.phone) }
    var localError by remember { mutableStateOf<String?>(null) }

    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AntiqueGold,
        unfocusedBorderColor = BorderDark,
        focusedTextColor = TextWhite,
        unfocusedTextColor = TextWhite,
        focusedLabelColor = AntiqueGold,
        unfocusedLabelColor = TextMuted
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text(
                text = "ADMIN OVERRIDE • PERSONAL DETAILS",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = AntiqueGold,
                    fontWeight = FontWeight.Bold
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Only Admins can modify locked registration details for ${user.email}.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextLightGrey)
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name *") },
                    colors = colors,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_override_name_input")
                )
                OutlinedTextField(
                    value = collegeName,
                    onValueChange = { collegeName = it },
                    label = { Text("College Name *") },
                    colors = colors,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_override_college_input")
                )
                OutlinedTextField(
                    value = designation,
                    onValueChange = { designation = it },
                    label = { Text("Designation *") },
                    colors = colors,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_override_designation_input")
                )
                OutlinedTextField(
                    value = batch,
                    onValueChange = { batch = it },
                    label = { Text("Batch *") },
                    colors = colors,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_override_batch_input")
                )
                OutlinedTextField(
                    value = rollNumber,
                    onValueChange = { rollNumber = it },
                    label = { Text("Roll Number *") },
                    colors = colors,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_override_roll_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Contact Number") },
                    colors = colors,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_override_phone_input")
                )

                val displayError = localError ?: errorMessage
                if (!displayError.isNullOrBlank()) {
                    Text(
                        text = displayError,
                        style = MaterialTheme.typography.bodySmall.copy(color = PrimaryCrimson)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    localError = when {
                        fullName.isBlank() -> "Name cannot be blank."
                        collegeName.isBlank() -> "College Name cannot be blank."
                        designation.isBlank() -> "Designation cannot be blank."
                        batch.isBlank() -> "Batch cannot be blank."
                        rollNumber.isBlank() -> "Roll Number cannot be blank."
                        else -> null
                    }
                    if (localError == null) {
                        onSave(fullName, collegeName, designation, batch, rollNumber, phone)
                    }
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryCrimson),
                modifier = Modifier.testTag("admin_override_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = TextWhite, strokeWidth = 2.dp)
                } else {
                    Text("SAVE OVERRIDE", color = TextWhite)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("CANCEL", color = TextLightGrey)
            }
        }
    )
}

@Composable
private fun BroadcastComposerTab(
    repository: CaduceusRepository,
    events: List<CaduceusEvent>,
    notifications: List<CaduceusNotification>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("🎤 MOHAMMED IRFAN LIVE — 19TH DEC 2026") }
    var message by remember {
        mutableStateOf("Reminder: Bollywood Star Night featuring Mohammed Irfan is on 19th December 2026 at DMGMCH, Hatuara, Purulia. Keep your Digital Fest Pass ready!")
    }
    var targetVenue by remember { mutableStateOf("Deben Mahata Government Medical College And Hospital, Hatuara, Purulia - 723147") }
    var linkedEventId by remember { mutableStateOf(events.firstOrNull()?.id ?: "") }
    var isPinned by remember { mutableStateOf(true) }
    var isSending by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "SEND MOBILE & IN-APP NOTIFICATION",
            style = MaterialTheme.typography.titleMedium.copy(
                color = TextWhite,
                fontWeight = FontWeight.Bold
            )
        )
        Text(
            text = "Dispatches a real Android phone notification tray alert + urgent home banner to every signed-in attendee.",
            style = MaterialTheme.typography.bodySmall.copy(color = TextLightGrey)
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (events.isNotEmpty()) {
            Text(text = "Quick-Link Event:", style = MaterialTheme.typography.labelSmall.copy(color = AntiqueGold))
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                events.take(3).forEach { ev ->
                    Button(
                        onClick = {
                            linkedEventId = ev.id
                            title = "📢 ${ev.title}"
                            targetVenue = ev.venueName
                            message = "${ev.title} update at ${ev.venueName}. Check the Events tab for full details!"
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (linkedEventId == ev.id) DarkBloodRed else SurfaceCard
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(ev.title.take(18), style = MaterialTheme.typography.labelSmall.copy(color = TextWhite))
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        val textColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AntiqueGold,
            unfocusedBorderColor = BorderDark,
            focusedTextColor = TextWhite,
            unfocusedTextColor = TextWhite,
            focusedLabelColor = AntiqueGold,
            cursorColor = PrimaryCrimson
        )

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Notification Title") },
            modifier = Modifier.fillMaxWidth().testTag("broadcast_title"),
            colors = textColors
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            label = { Text("Event Announcement Message") },
            modifier = Modifier.fillMaxWidth().height(110.dp).testTag("broadcast_message"),
            colors = textColors,
            maxLines = 4
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = targetVenue,
            onValueChange = { targetVenue = it },
            label = { Text("Target Venue") },
            modifier = Modifier.fillMaxWidth().testTag("broadcast_venue"),
            colors = textColors
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pin as Urgent Home Banner",
                style = MaterialTheme.typography.bodySmall.copy(color = TextWhite)
            )
            Switch(
                checked = isPinned,
                onCheckedChange = { isPinned = it },
                colors = SwitchDefaults.colors(checkedThumbColor = AntiqueGold, checkedTrackColor = DarkBloodRed)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                if (title.isBlank() || message.isBlank()) return@Button
                isSending = true
                scope.launch {
                    try {
                        repository.broadcastNotification(
                            title = title.trim(),
                            message = message.trim(),
                            category = if (isPinned) "URGENT_CALLOUT" else "GENERAL",
                            targetVenue = targetVenue.trim(),
                            eventId = linkedEventId,
                            isPinned = isPinned
                        )
                        CaduceusNotificationHelper.showHeadsUpNotification(
                            context = context,
                            notificationId = (1000..9999).random(),
                            title = title.trim(),
                            message = message.trim(),
                            targetVenue = targetVenue.trim()
                        )
                        CaduceusAudioManager.playAlert(context)
                        Toast.makeText(context, "Mobile & in-app alert sent to all users!", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    } finally {
                        isSending = false
                    }
                }
            },
            enabled = !isSending,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("send_broadcast_button"),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryCrimson),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (isSending) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = TextWhite)
            } else {
                Icon(imageVector = Icons.Default.Campaign, contentDescription = "Send")
                Spacer(modifier = Modifier.width(8.dp))
                Text("DISPATCH NOTIFICATION TO EVERYONE", style = MaterialTheme.typography.labelLarge.copy(color = TextWhite))
            }
        }

        if (notifications.isNotEmpty()) {
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "SENT BROADCAST HISTORY (${notifications.size})",
                style = MaterialTheme.typography.titleSmall.copy(color = AntiqueGold)
            )
            Spacer(modifier = Modifier.height(8.dp))
            notifications.forEach { notif ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = notif.title,
                                style = MaterialTheme.typography.titleSmall.copy(color = TextWhite)
                            )
                            Text(
                                text = notif.message,
                                style = MaterialTheme.typography.bodySmall.copy(color = TextLightGrey),
                                maxLines = 2
                            )
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    repository.deleteNotification(notif.id)
                                }
                            }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Notification", tint = PrimaryCrimson)
                        }
                    }
                }
            }
        }
    }
}

private object EventFormDraftCache {
    var posterUrl: String = ""
}

@Composable
private fun EventManagerTab(
    events: List<CaduceusEvent>,
    repository: CaduceusRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showForm by rememberSaveable { mutableStateOf(false) }
    var editingEventId by rememberSaveable { mutableStateOf<String?>(null) }
    val editingEvent = remember(editingEventId, events) {
        editingEventId?.let { id -> events.firstOrNull { it.id == id } }
    }

    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Cultural") }
    var startTime by rememberSaveable { mutableStateOf("2026-12-18T17:00:00+05:30") }
    var endTime by rememberSaveable { mutableStateOf("2026-12-18T20:00:00+05:30") }
    var venueName by rememberSaveable {
        mutableStateOf("${CaduceusRepository.CAMPUS_VENUE_NAME}, ${CaduceusRepository.CAMPUS_VENUE_ADDRESS}")
    }
    var description by rememberSaveable { mutableStateOf("") }
    var registrationLink by rememberSaveable { mutableStateOf("") }
    var rules by rememberSaveable { mutableStateOf("") }
    var posterUrl by remember { mutableStateOf(EventFormDraftCache.posterUrl) }
    var isFeatured by rememberSaveable { mutableStateOf(true) }

    var isUploadingPoster by remember { mutableStateOf(false) }
    var posterError by remember { mutableStateOf<String?>(null) }
    var isSavingEvent by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    val updatePosterUrl: (String) -> Unit = { newValue ->
        posterUrl = newValue
        EventFormDraftCache.posterUrl = newValue
    }

    val populateForm: (CaduceusEvent?) -> Unit = { target ->
        editingEventId = target?.id
        title = target?.title ?: ""
        category = target?.category?.ifBlank { "Cultural" } ?: "Cultural"
        startTime = target?.startTime ?: "2026-12-18T17:00:00+05:30"
        endTime = target?.endTime ?: "2026-12-18T20:00:00+05:30"
        venueName = target?.venueName
            ?: "${CaduceusRepository.CAMPUS_VENUE_NAME}, ${CaduceusRepository.CAMPUS_VENUE_ADDRESS}"
        description = target?.description ?: ""
        registrationLink = target?.registrationLink ?: ""
        rules = target?.rules ?: ""
        updatePosterUrl(target?.posterUrl ?: "")
        isFeatured = target?.isFeatured ?: true
        posterError = null
        formError = null
        showForm = true
    }

    val handleSelectedPosterUri: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            isUploadingPoster = true
            posterError = null
            scope.launch {
                val encoded = EventPosterUtils.encodePosterUriToDataUrl(context, uri)
                isUploadingPoster = false
                encoded.onSuccess { dataUrl ->
                    updatePosterUrl(dataUrl)
                    Toast.makeText(context, "Poster attached successfully!", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    val message = err.localizedMessage ?: "Failed to process selected poster image."
                    posterError = message
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = handleSelectedPosterUri
    )

    val getContentFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = handleSelectedPosterUri
    )

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = handleSelectedPosterUri
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AntiqueGold,
        unfocusedBorderColor = BorderDark,
        focusedTextColor = TextWhite,
        unfocusedTextColor = TextWhite,
        focusedLabelColor = AntiqueGold,
        unfocusedLabelColor = TextMuted,
        cursorColor = PrimaryCrimson
    )

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MANAGE EVENTS (${events.size})",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextWhite,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Create, update, upload posters & delete fest events.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                    )
                }
                Button(
                    onClick = {
                        if (showForm && editingEvent == null) {
                            showForm = false
                        } else {
                            populateForm(null)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryCrimson),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_new_event_button")
                ) {
                    Icon(
                        imageVector = if (showForm && editingEvent == null) Icons.Default.Close else Icons.Default.Add,
                        contentDescription = if (showForm && editingEvent == null) "Close Event Form" else "Create New Event",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showForm && editingEvent == null) "CLOSE FORM" else "NEW EVENT",
                        style = MaterialTheme.typography.labelSmall.copy(color = TextWhite, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        if (showForm) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_event_form_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = Brush.verticalGradient(listOf(AntiqueGold, DarkBloodRed)),
                        width = 1.dp
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (editingEvent == null) "CREATE NEW EVENT" else "EDIT EVENT",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = AntiqueGold,
                                fontWeight = FontWeight.Bold
                            )
                        )

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it; formError = null },
                            label = { Text("Event Title *") },
                            colors = fieldColors,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_event_title_input")
                        )

                        OutlinedTextField(
                            value = category,
                            onValueChange = { category = it; formError = null },
                            label = { Text("Category / Tag *") },
                            colors = fieldColors,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_event_category_input")
                        )

                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it; formError = null },
                            label = { Text("Date & Time (e.g. 18 Dec 2026, 6:00 PM or IST ISO) *") },
                            colors = fieldColors,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_event_start_input")
                        )

                        OutlinedTextField(
                            value = endTime,
                            onValueChange = { endTime = it },
                            label = { Text("End Time (Optional)") },
                            colors = fieldColors,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_event_end_input")
                        )

                        OutlinedTextField(
                            value = venueName,
                            onValueChange = { venueName = it; formError = null },
                            label = { Text("Venue *") },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("admin_event_venue_input")
                        )

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it; formError = null },
                            label = { Text("Description *") },
                            colors = fieldColors,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("admin_event_description_input")
                        )

                        OutlinedTextField(
                            value = registrationLink,
                            onValueChange = { registrationLink = it },
                            label = { Text("Registration Link (Optional)") },
                            colors = fieldColors,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_event_reglink_input")
                        )

                        OutlinedTextField(
                            value = rules,
                            onValueChange = { rules = it },
                            label = { Text("Rules & Guidelines (Optional)") },
                            colors = fieldColors,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("admin_event_rules_input")
                        )

                        // Optional Poster Image Upload Section
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DarkObsidian),
                            shape = RoundedCornerShape(12.dp),
                            border = CardDefaults.outlinedCardBorder().copy(width = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "EVENT POSTER IMAGE (OPTIONAL)",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = AntiqueGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "Upload an optional poster image from your device. If omitted, the Events page will cleanly hide the poster section.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                                )

                                if (posterUrl.isNotBlank()) {
                                    EventPosterImage(
                                        posterUrl = posterUrl,
                                        contentDescription = "Selected Event Poster Preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(170.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, AntiqueGold, RoundedCornerShape(10.dp))
                                            .testTag("admin_event_poster_preview")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            posterError = null
                                            try {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            } catch (_: ActivityNotFoundException) {
                                                try {
                                                    getContentFallbackLauncher.launch("image/*")
                                                } catch (_: Exception) {
                                                    posterError = "No photo picker available on this device. Try Browse Files or paste an image URL."
                                                }
                                            } catch (e: Exception) {
                                                try {
                                                    getContentFallbackLauncher.launch("image/*")
                                                } catch (_: Exception) {
                                                    posterError = e.localizedMessage ?: "Unable to open photo picker."
                                                }
                                            }
                                        },
                                        enabled = !isUploadingPoster && !isSavingEvent,
                                        colors = ButtonDefaults.buttonColors(containerColor = DarkBloodRed),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("admin_upload_poster_button")
                                    ) {
                                        if (isUploadingPoster) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                color = TextWhite,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("PROCESSING...", style = MaterialTheme.typography.labelSmall.copy(color = TextWhite))
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.AddPhotoAlternate,
                                                contentDescription = "Pick Poster From Gallery",
                                                tint = AntiqueGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (posterUrl.isBlank()) "PICK POSTER" else "CHANGE POSTER",
                                                style = MaterialTheme.typography.labelSmall.copy(color = TextWhite)
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            posterError = null
                                            try {
                                                documentPickerLauncher.launch(arrayOf("image/*"))
                                            } catch (_: Exception) {
                                                try {
                                                    getContentFallbackLauncher.launch("image/*")
                                                } catch (err: Exception) {
                                                    posterError = err.localizedMessage ?: "Unable to open file browser."
                                                }
                                            }
                                        },
                                        enabled = !isUploadingPoster && !isSavingEvent,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("admin_browse_poster_files_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FolderOpen,
                                            contentDescription = "Browse Image Files",
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "FILES",
                                            style = MaterialTheme.typography.labelSmall.copy(color = AntiqueGold)
                                        )
                                    }
                                }

                                if (posterUrl.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            updatePosterUrl("")
                                            posterError = null
                                        },
                                        enabled = !isUploadingPoster && !isSavingEvent,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("admin_remove_poster_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Remove Poster",
                                            tint = PrimaryCrimson,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "REMOVE POSTER",
                                            style = MaterialTheme.typography.labelSmall.copy(color = PrimaryCrimson)
                                        )
                                    }
                                }

                                if (!posterUrl.startsWith("data:image", ignoreCase = true)) {
                                    OutlinedTextField(
                                        value = posterUrl,
                                        onValueChange = {
                                            updatePosterUrl(it)
                                            posterError = null
                                        },
                                        label = { Text("Or Paste Poster Image URL (Optional)") },
                                        colors = fieldColors,
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_event_poster_url_input")
                                    )
                                }

                                if (!posterError.isNullOrBlank()) {
                                    Text(
                                        text = posterError!!,
                                        style = MaterialTheme.typography.bodySmall.copy(color = PrimaryCrimson),
                                        modifier = Modifier.testTag("admin_event_poster_error")
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Featured Event", style = MaterialTheme.typography.bodySmall.copy(color = TextWhite))
                            Switch(
                                checked = isFeatured,
                                onCheckedChange = { isFeatured = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = AntiqueGold, checkedTrackColor = DarkBloodRed)
                            )
                        }

                        if (!formError.isNullOrBlank()) {
                            Text(
                                text = formError!!,
                                style = MaterialTheme.typography.bodySmall.copy(color = PrimaryCrimson),
                                modifier = Modifier.testTag("admin_event_form_error")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    showForm = false
                                    editingEventId = null
                                    updatePosterUrl("")
                                    formError = null
                                    posterError = null
                                },
                                enabled = !isSavingEvent,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("CANCEL", color = TextLightGrey)
                            }
                            Button(
                                onClick = {
                                    formError = when {
                                        title.isBlank() -> "Please enter an event title."
                                        category.isBlank() -> "Please enter a category or tag."
                                        startTime.isBlank() -> "Please enter the event date and time."
                                        venueName.isBlank() -> "Please enter the venue."
                                        description.isBlank() -> "Please enter an event description."
                                        else -> null
                                    }
                                    if (formError == null) {
                                        isSavingEvent = true
                                        val isCreatingNew = editingEvent == null
                                        val base = editingEvent ?: CaduceusEvent()
                                        val eventToSave = base.copy(
                                            title = title.trim(),
                                            category = category.trim(),
                                            startTime = startTime.trim(),
                                            endTime = endTime.trim(),
                                            venueName = venueName.trim(),
                                            description = description.trim(),
                                            registrationLink = registrationLink.trim(),
                                            rules = rules.trim(),
                                            posterUrl = posterUrl.trim(),
                                            isFeatured = isFeatured
                                        )
                                        scope.launch {
                                            try {
                                                repository.createOrUpdateEvent(
                                                    event = eventToSave,
                                                    notifyAllUsers = isCreatingNew
                                                )
                                                Toast.makeText(
                                                    context,
                                                    if (isCreatingNew) {
                                                        "Event published & notification sent to all attendees!"
                                                    } else {
                                                        "Event updated!"
                                                    },
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                showForm = false
                                                editingEventId = null
                                                updatePosterUrl("")
                                            } catch (e: Exception) {
                                                formError = e.localizedMessage ?: "Failed to save event. Please try again."
                                            } finally {
                                                isSavingEvent = false
                                            }
                                        }
                                    }
                                },
                                enabled = !isSavingEvent && !isUploadingPoster,
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryCrimson),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_save_event_button")
                            ) {
                                if (isSavingEvent) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = TextWhite,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = if (editingEvent == null) "SAVE EVENT" else "UPDATE EVENT",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = TextWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (events.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "No events scheduled yet. Tap NEW EVENT above to publish one.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextMuted),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(events, key = { it.id }) { event ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (event.posterUrl.isNotBlank()) {
                            EventPosterImage(
                                posterUrl = event.posterUrl,
                                contentDescription = "${event.title} Poster",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, BorderDark, RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = event.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = TextWhite,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            EventStatusBadge(status = event.status)
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${event.category} • ${event.venueName}",
                            style = MaterialTheme.typography.bodySmall.copy(color = AntiqueGold)
                        )
                        if (event.registrationLink.isNotBlank()) {
                            Text(
                                text = "Reg Link: ${event.registrationLink}",
                                style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
                                maxLines = 1
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    scope.launch { repository.updateEventStatus(event.id, EventStatus.LIVE_NOW) }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = DarkBloodRed),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(2.dp)
                            ) {
                                Text("LIVE NOW", fontSize = 9.sp, color = TextWhite)
                            }
                            Button(
                                onClick = {
                                    scope.launch { repository.updateEventStatus(event.id, EventStatus.STARTING_SOON) }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardElevated),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(2.dp)
                            ) {
                                Text("STARTING", fontSize = 9.sp, color = SolarGold)
                            }
                            Button(
                                onClick = {
                                    scope.launch { repository.updateEventStatus(event.id, EventStatus.COMPLETED) }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = DarkObsidian),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(2.dp)
                            ) {
                                Text("COMPLETE", fontSize = 9.sp, color = TextLightGrey)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    populateForm(event)
                                    scope.launch { listState.animateScrollToItem(0) }
                                },
                                modifier = Modifier.weight(1f).height(44.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = DarkObsidian),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Event", tint = AntiqueGold, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("EDIT", style = MaterialTheme.typography.labelSmall.copy(color = AntiqueGold))
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        try {
                                            repository.deleteEvent(event.id)
                                            if (editingEvent?.id == event.id) {
                                                showForm = false
                                                editingEventId = null
                                                updatePosterUrl("")
                                            }
                                            Toast.makeText(context, "Event deleted", Toast.LENGTH_SHORT).show()
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Delete failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).height(44.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = DarkObsidian),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Event", tint = PrimaryCrimson, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("DELETE", style = MaterialTheme.typography.labelSmall.copy(color = PrimaryCrimson))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FestSettingsTab(
    festSettings: FestSettings,
    repository: CaduceusRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var openingTimestamp by remember { mutableStateOf(festSettings.festOpeningTimestamp) }
    var tagline by remember { mutableStateOf(festSettings.tagline) }
    var officialEmail by remember { mutableStateOf(festSettings.officialEmail) }
    var instagramUrl by remember { mutableStateOf(festSettings.instagramUrl) }
    var youtubeUrl by remember { mutableStateOf(festSettings.youtubeUrl) }
    var isRegistrationOpen by remember { mutableStateOf(festSettings.isRegistrationOpen) }
    var isSaving by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "FESTIVAL MASTER CONFIGURATION",
            style = MaterialTheme.typography.titleMedium.copy(
                color = TextWhite,
                fontWeight = FontWeight.Bold
            )
        )

        val colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AntiqueGold,
            unfocusedBorderColor = BorderDark,
            focusedTextColor = TextWhite,
            unfocusedTextColor = TextWhite,
            cursorColor = PrimaryCrimson
        )

        OutlinedTextField(
            value = openingTimestamp,
            onValueChange = { openingTimestamp = it },
            label = { Text("Festival Opening Timestamp (IST)") },
            modifier = Modifier.fillMaxWidth(),
            colors = colors
        )
        OutlinedTextField(
            value = tagline,
            onValueChange = { tagline = it },
            label = { Text("Festival Tagline") },
            modifier = Modifier.fillMaxWidth(),
            colors = colors
        )
        OutlinedTextField(
            value = officialEmail,
            onValueChange = { officialEmail = it },
            label = { Text("Official Contact Email") },
            modifier = Modifier.fillMaxWidth(),
            colors = colors
        )
        OutlinedTextField(
            value = instagramUrl,
            onValueChange = { instagramUrl = it },
            label = { Text("Instagram URL") },
            modifier = Modifier.fillMaxWidth(),
            colors = colors
        )
        OutlinedTextField(
            value = youtubeUrl,
            onValueChange = { youtubeUrl = it },
            label = { Text("YouTube URL") },
            modifier = Modifier.fillMaxWidth(),
            colors = colors
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Fest Pass Registration Open",
                style = MaterialTheme.typography.bodyMedium.copy(color = TextWhite)
            )
            Switch(
                checked = isRegistrationOpen,
                onCheckedChange = { isRegistrationOpen = it },
                colors = SwitchDefaults.colors(checkedThumbColor = AntiqueGold, checkedTrackColor = DarkBloodRed)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Button(
            onClick = {
                isSaving = true
                scope.launch {
                    try {
                        repository.updateFestSettings(
                            festSettings.copy(
                                festOpeningTimestamp = openingTimestamp.trim(),
                                tagline = tagline.trim(),
                                officialEmail = officialEmail.trim(),
                                instagramUrl = instagramUrl.trim(),
                                youtubeUrl = youtubeUrl.trim(),
                                isRegistrationOpen = isRegistrationOpen
                            )
                        )
                        Toast.makeText(context, "Festival settings updated!", Toast.LENGTH_SHORT).show()
                    } finally {
                        isSaving = false
                    }
                }
            },
            enabled = !isSaving,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryCrimson),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text("SAVE CONFIGURATION", style = MaterialTheme.typography.labelMedium.copy(color = TextWhite))
        }
    }
}

private fun formatIstTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    return try {
        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        }
        sdf.format(timestamp.toDate())
    } catch (_: Exception) {
        "Recorded"
    }
}
