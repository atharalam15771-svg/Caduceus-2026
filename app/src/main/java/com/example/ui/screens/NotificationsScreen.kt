package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CaduceusNotification
import com.example.data.model.UserNotification
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BorderDark
import com.example.ui.theme.DarkBloodRed
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.PrimaryCrimson
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextLightGrey
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.VoidBlack

@Composable
fun NotificationsScreen(
    notifications: List<CaduceusNotification>,
    onSelectNotification: (CaduceusNotification) -> Unit,
    userNotifications: List<UserNotification> = emptyList(),
    showApprovedFallback: Boolean = false,
    onMarkUserNotificationsRead: () -> Unit = {}
) {
    LaunchedEffect(userNotifications) {
        if (userNotifications.any { !it.read }) {
            onMarkUserNotificationsRead()
        }
    }

    val displayedPersonalNotifs = remember(userNotifications, showApprovedFallback) {
        if (userNotifications.any { it.category == "ACCOUNT_APPROVED" }) {
            userNotifications
        } else if (showApprovedFallback) {
            listOf(
                UserNotification(
                    id = "registration_approved",
                    title = "Registration Approved",
                    message = "Your registration has been approved! You now have full access to the app.",
                    category = "ACCOUNT_APPROVED",
                    read = true,
                    bannerDismissed = false
                )
            ) + userNotifications
        } else {
            userNotifications
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .padding(top = 16.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = "COMMUNICATION DISPATCH",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = MaterialTheme.typography.displaySmall.fontFamily,
                    color = TextWhite,
                    letterSpacing = 1.sp
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Account approval alerts, festival announcements, venue changes and starting-soon alerts.",
                style = MaterialTheme.typography.bodySmall.copy(color = TextLightGrey)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (notifications.isEmpty() && displayedPersonalNotifs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No broadcast notifications at this moment.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (displayedPersonalNotifs.isNotEmpty()) {
                    item {
                        Text(
                            text = "ACCOUNT & REGISTRATION UPDATES",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = AntiqueGold,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        )
                    }
                    items(
                        displayedPersonalNotifs,
                        key = { "personal_${it.id.ifBlank { it.title }}" }
                    ) { uNotif ->
                        UserNotificationCard(notification = uNotif)
                    }
                }

                if (notifications.isNotEmpty()) {
                    if (displayedPersonalNotifs.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "FESTIVAL BROADCASTS",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = AntiqueGold,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            )
                        }
                    }
                    items(notifications) { notif ->
                        NotificationCard(
                            notification = notif,
                            onClick = { onSelectNotification(notif) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserNotificationCard(notification: UserNotification) {
    val isApproval = notification.category == "ACCOUNT_APPROVED"
    val tag = if (isApproval) "notification_account_approved_card" else "notification_user_${notification.id}"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(
                if (isApproval) listOf(StatusCompleted, AntiqueGold) else listOf(AntiqueGold, BorderDark)
            ),
            width = 1.5.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isApproval) StatusCompleted.copy(alpha = 0.16f) else DarkObsidian)
                    .border(1.dp, if (isApproval) StatusCompleted else AntiqueGold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isApproval) Icons.Default.VerifiedUser else Icons.Default.Info,
                    contentDescription = notification.title,
                    tint = if (isApproval) StatusCompleted else AntiqueGold,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notification.title.ifBlank { "Account Update" },
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = TextWhite,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = if (isApproval) StatusCompleted.copy(alpha = 0.2f) else DarkBloodRed,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = if (isApproval) "APPROVED" else "NOTICE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isApproval) StatusCompleted else AntiqueGold,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = notification.message,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = TextLightGrey,
                        lineHeight = 20.sp
                    )
                )
            }
        }
    }
}

@Composable
fun NotificationCard(
    notification: CaduceusNotification,
    onClick: () -> Unit
) {
    val isUrgent = notification.isPinned ||
        notification.category == "URGENT_CALLOUT" ||
        notification.category == "NEW_EVENT"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isUrgent) DarkBloodRed.copy(alpha = 0.85f) else SurfaceCard
        ),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(
                if (isUrgent) listOf(PrimaryCrimson, AntiqueGold) else listOf(BorderDark, BorderDark)
            ),
            width = if (isUrgent) 1.5.dp else 1.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isUrgent) PrimaryCrimson else DarkObsidian)
                    .border(1.dp, if (isUrgent) AntiqueGold else BorderDark, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (notification.category) {
                        "VENUE_CHANGE" -> Icons.Default.Warning
                        "URGENT_CALLOUT" -> Icons.Default.Campaign
                        "NEW_EVENT" -> Icons.Default.Event
                        else -> Icons.Default.Info
                    },
                    contentDescription = "Alert",
                    tint = if (isUrgent) TextWhite else AntiqueGold,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = TextWhite,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (isUrgent) {
                        Surface(
                            color = PrimaryCrimson,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "HIGH PRIORITY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = TextWhite,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = notification.message,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = TextLightGrey,
                        lineHeight = 20.sp
                    )
                )

                if (notification.targetVenue.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Venue",
                            tint = AntiqueGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Target Venue: ${notification.targetVenue}",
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
