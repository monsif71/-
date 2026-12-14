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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ConferenceSession
import com.example.data.model.SessionStatus
import com.example.data.model.SessionType
import com.example.ui.components.SessionStatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ClinicalTeal100
import com.example.ui.theme.ClinicalTeal600
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.NileNavy100
import com.example.ui.theme.NileNavy800
import com.example.ui.theme.TempleGold500
import com.example.ui.theme.TempleGold600

@Composable
fun GuestProgramScreen(
    sessions: List<ConferenceSession>,
    agendaIds: Set<String>,
    selectedDay: String,
    selectedTrack: String,
    selectedType: String,
    searchQuery: String,
    onSelectDay: (String) -> Unit,
    onSelectTrack: (String) -> Unit,
    onSelectType: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleAgenda: (sessionId: String, currentlySaved: Boolean) -> Unit
) {
    val days = listOf("All Days", "Day 1", "Day 2")
    val tracks = remember(sessions) {
        listOf("All Tracks") + sessions.map { it.track }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val typeTabs = listOf(
        "ALL" to "All",
        "LECTURE" to "Lectures",
        "WORKSHOP" to "Workshops",
        "AGENDA" to "My Agenda"
    )

    val filtered = remember(sessions, agendaIds, selectedDay, selectedTrack, selectedType, searchQuery) {
        val q = searchQuery.trim().lowercase()
        sessions.filter { session ->
            val matchType = when (selectedType) {
                "LECTURE" -> session.sessionTypeEnum == SessionType.LECTURE
                "WORKSHOP" -> session.sessionTypeEnum == SessionType.WORKSHOP
                "AGENDA" -> session.id in agendaIds
                else -> true
            }
            val matchDay = selectedDay == "All Days" || session.day == selectedDay
            val matchTrack = selectedTrack == "All Tracks" || session.track == selectedTrack
            val matchQuery = q.isEmpty() ||
                session.title.lowercase().contains(q) ||
                session.speakerName.lowercase().contains(q) ||
                session.hall.lowercase().contains(q) ||
                session.track.lowercase().contains(q)
            matchType && matchDay && matchTrack && matchQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search lectures, workshops, speakers, halls...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("program_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(typeTabs) { (key, label) ->
                        FilterChip(
                            selected = selectedType == key,
                            onClick = { onSelectType(key) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = com.example.ui.theme.TempleGold400,
                                selectedLabelColor = com.example.ui.theme.NileNavy900
                            ),
                            modifier = Modifier.testTag("filter_type_${key.lowercase()}")
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(days) { day ->
                        FilterChip(
                            selected = selectedDay == day,
                            onClick = { onSelectDay(day) },
                            label = { Text(day) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TempleGold500,
                                selectedLabelColor = com.example.ui.theme.NileNavy900
                            )
                        )
                    }
                }

                if (tracks.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tracks) { track ->
                            FilterChip(
                                selected = selectedTrack == track,
                                onClick = { onSelectTrack(track) },
                                label = { Text(track) }
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.BookmarkBorder,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (selectedType == "AGENDA") "No saved sessions yet" else "No matching sessions found",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (selectedType == "AGENDA") {
                        "Tap the bookmark icon on any lecture or workshop to add it to My Agenda."
                    } else {
                        "Try adjusting your day, track, or search query."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { session ->
                    val isSaved = session.id in agendaIds
                    SessionProgramCard(
                        session = session,
                        isSaved = isSaved,
                        onToggleAgenda = { onToggleAgenda(session.id, isSaved) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionProgramCard(
    session: ConferenceSession,
    isSaved: Boolean,
    onToggleAgenda: () -> Unit
) {
    val isWorkshop = session.sessionTypeEnum == SessionType.WORKSHOP
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isWorkshop) ClinicalTeal100 else NileNavy100
                    ) {
                        Text(
                            text = if (isWorkshop) "WORKSHOP" else "LECTURE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isWorkshop) ClinicalTeal600 else Color(0xFF93C5FD),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    SessionStatusPill(session.sessionStatusEnum)
                }

                IconButton(
                    onClick = onToggleAgenda,
                    modifier = Modifier.testTag("agenda_toggle_${session.id}")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = if (isSaved) "Remove from My Agenda" else "Save to My Agenda",
                        tint = if (isSaved) TempleGold600 else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = session.title,
                style = MaterialTheme.typography.titleMedium
            )

            if (session.description.isNotBlank()) {
                Text(
                    text = session.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = TempleGold600
                )
                Text(
                    text = "${session.speakerName} • ${session.track}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${session.day} • ${session.startTime}–${session.endTime}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = session.hall,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (session.statusNote.isNotBlank()) {
                val noteBg = if (session.sessionStatusEnum == SessionStatus.DELAYED ||
                    session.sessionStatusEnum == SessionStatus.ROOM_CHANGED
                ) CrimsonContainer.copy(alpha = 0.6f) else AmberContainer.copy(alpha = 0.6f)
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = noteBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Live Update: ${session.statusNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberWarning,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Text(
                text = "${session.cmeHours} CME Credit Hours",
                style = MaterialTheme.typography.labelSmall,
                color = ClinicalTeal600
            )
        }
    }
}
