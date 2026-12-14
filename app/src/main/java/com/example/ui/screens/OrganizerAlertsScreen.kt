package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.NileNavy800
import com.example.ui.theme.TempleGold600
import com.example.util.QrCodeUtils

@Composable
fun OrganizerAlertsScreen(
    announcements: List<Announcement>,
    defaultCategory: String = "HALL_ALERT",
    headingTitle: String = "Broadcast Hall Alert",
    onSendBroadcast: (title: String, message: String, category: String, hall: String, urgent: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var hall by remember { mutableStateOf("Main Auditorium") }
    var category by remember(defaultCategory) { mutableStateOf(defaultCategory) }
    var urgent by remember { mutableStateOf(false) }

    val categories = listOf(
        "HALL_ALERT" to "Hall Alert",
        "SCHEDULE" to "Schedule",
        "HIGHLIGHT" to "Highlight",
        "GENERAL" to "General"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = TempleGold600)
                        Text(headingTitle, style = MaterialTheme.typography.titleLarge)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { (key, label) ->
                            FilterChip(
                                selected = category == key,
                                onClick = { category = key },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Alert Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("broadcast_title_input")
                    )

                    OutlinedTextField(
                        value = hall,
                        onValueChange = { hall = it },
                        label = { Text("Target Hall / Lab") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Announcement Message") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("broadcast_message_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Mark as Urgent Alert", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Highlights banner in crimson for all guests",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = urgent,
                            onCheckedChange = { urgent = it },
                            modifier = Modifier.testTag("broadcast_urgent_switch")
                        )
                    }

                    Button(
                        onClick = {
                            if (title.trim().length >= 2 && message.trim().length >= 2) {
                                onSendBroadcast(title, message, category, hall, urgent)
                                title = ""
                                message = ""
                                urgent = false
                            }
                        },
                        enabled = title.trim().length >= 2 && message.trim().length >= 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("send_broadcast_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = com.example.ui.theme.TempleGold500,
                            contentColor = com.example.ui.theme.NileNavy900
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Broadcast Now")
                    }
                }
            }
        }

        item {
            Text("Live Broadcast History (${announcements.size})", style = MaterialTheme.typography.titleMedium)
        }

        items(announcements, key = { it.id }) { ann ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = if (ann.urgent) CrimsonContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (ann.urgent) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = "Urgent",
                                    tint = CrimsonAlert,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = ann.categoryEnum.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ann.urgent) CrimsonAlert else TempleGold600
                            )
                        }
                        Text(
                            text = QrCodeUtils.formatTimestamp(ann.createdAt?.toDate()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(ann.title, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(ann.message, style = MaterialTheme.typography.bodySmall)
                    if (ann.hall.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${ann.hall} • ${ann.authorName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
