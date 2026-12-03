package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.EnquiryMessage
import com.example.model.UserNotification
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalIkotGlassTokens
import com.example.ui.theme.MonochromeBadge

@Composable
fun MessagesScreen(
    currentUserId: String,
    enquiries: List<EnquiryMessage>,
    notifications: List<UserNotification>,
    onReplyToEnquiry: (enquiryId: String, reply: String, appointmentStatus: String) -> Unit,
    onUpdateAppointmentStatus: (enquiryId: String, status: String) -> Unit,
    onMarkNotificationRead: (String) -> Unit
) {
    val tokens = LocalIkotGlassTokens.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var replyingTo by remember { mutableStateOf<EnquiryMessage?>(null) }

    val unreadNotifs = notifications.count { !it.read }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier.widthIn(max = 1040.dp).fillMaxWidth()
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Enquiries & Viewings (${enquiries.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Notifications ($unreadNotifs)") }
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (enquiries.isEmpty()) {
                    item {
                        LiquidGlassCard(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.MailOutline, contentDescription = null, modifier = Modifier.size(40.dp))
                                Text("No enquiries yet", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "When you request a viewing or contact an owner in Ikot Abasi, your thread and appointment status appear here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(enquiries, key = { it.id }) { enq ->
                        val isOwner = enq.ownerId == currentUserId
                        LiquidGlassCard(modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MonochromeBadge(
                                        text = enq.enquiryType.uppercase(),
                                        inverted = true
                                    )
                                    MonochromeBadge(
                                        text = "Appointment: ${enq.appointmentStatus}",
                                        icon = Icons.Filled.CalendarMonth
                                    )
                                }

                                Text(text = enq.listingTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "From ${enq.senderName}: ${enq.message}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (enq.preferredDate.isNotBlank()) {
                                    Text(
                                        text = "Requested slot: ${enq.preferredDate} • ${enq.preferredWindow}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }

                                if (enq.ownerReply.isNotBlank()) {
                                    LiquidGlassCard(contentPadding = PaddingValues(10.dp)) {
                                        Text(
                                            text = "Owner Response: ${enq.ownerReply}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (isOwner) {
                                        Button(onClick = { replyingTo = enq }) {
                                            Text("Reply / Confirm")
                                        }
                                    } else if (enq.appointmentStatus == "requested" || enq.appointmentStatus == "confirmed") {
                                        OutlinedButton(
                                            onClick = { onUpdateAppointmentStatus(enq.id, "cancelled") },
                                            border = BorderStroke(1.dp, tokens.hairline)
                                        ) {
                                            Text("Cancel Viewing")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (notifications.isEmpty()) {
                    item {
                        LiquidGlassCard(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(40.dp))
                                Text("You're all caught up", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Listing approvals, viewing confirmations, and moderation updates appear here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(notifications, key = { it.id }) { notif ->
                        LiquidGlassCard(
                            modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
                            elevated = !notif.read,
                            onClick = { if (!notif.read) onMarkNotificationRead(notif.id) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MonochromeBadge(text = notif.category.uppercase(), inverted = !notif.read)
                                        if (notif.read) {
                                            MonochromeBadge(text = "READ", icon = Icons.Filled.CheckCircle)
                                        }
                                    }
                                    Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = notif.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!notif.read) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Tap to read", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    replyingTo?.let { enq ->
        var reply by remember(enq.id) { mutableStateOf(enq.ownerReply.ifBlank { "Confirmed. We look forward to hosting your inspection." }) }
        var apptStatus by remember(enq.id) { mutableStateOf("confirmed") }
        AlertDialog(
            onDismissRequest = { replyingTo = null },
            title = { Text("Respond to Enquiry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reply,
                        onValueChange = { reply = it },
                        label = { Text("Response message") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("confirmed", "rescheduled", "completed", "cancelled").forEach { status ->
                            OutlinedButton(
                                onClick = { apptStatus = status },
                                border = BorderStroke(
                                    1.dp,
                                    if (apptStatus == status) MaterialTheme.colorScheme.primary else tokens.hairline
                                )
                            ) {
                                Text(status.replaceFirstChar { it.uppercase() })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReplyToEnquiry(enq.id, reply, apptStatus)
                        replyingTo = null
                    },
                    enabled = reply.isNotBlank()
                ) { Text("Send") }
            },
            dismissButton = {
                TextButton(onClick = { replyingTo = null }) { Text("Cancel") }
            }
        )
    }
}
