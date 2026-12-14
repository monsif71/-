package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.AttendeeProfile
import com.example.data.model.CertificateRecord
import com.example.data.model.CheckinRecord
import com.example.data.model.ConferenceSession
import com.example.data.model.FrontPageSlide
import com.example.data.model.GuestFrontPageConfig
import com.example.data.model.Partner
import com.example.data.model.PartnerTier
import com.example.data.model.SessionType
import com.example.data.model.Speaker
import kotlinx.coroutines.launch
import com.example.ui.components.GuestFrontPageBanner
import com.example.ui.components.PartnerTierBadge
import com.example.ui.components.SessionStatusPill
import com.example.ui.components.SpeakerAvatar
import com.example.ui.theme.ClinicalTeal100
import com.example.ui.theme.ClinicalTeal600
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NileNavy100
import com.example.ui.theme.NileNavy800
import com.example.ui.theme.NileNavy900
import com.example.ui.theme.TempleGold400
import com.example.ui.theme.TempleGold500
import com.example.ui.theme.TempleGold600

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestHomeScreen(
    profile: AttendeeProfile?,
    frontPageConfig: GuestFrontPageConfig?,
    frontPageSlides: List<FrontPageSlide>,
    myCertificate: CertificateRecord? = null,
    sessions: List<ConferenceSession>,
    speakers: List<Speaker>,
    partners: List<Partner>,
    announcements: List<Announcement>,
    agendaIds: Set<String>,
    myCheckins: List<CheckinRecord>,
    onNavigateProgram: (typeFilter: String) -> Unit,
    onNavigateTicket: () -> Unit,
    onNavigateCertificate: () -> Unit = onNavigateTicket,
    onToggleAgenda: (sessionId: String, currentlySaved: Boolean) -> Unit
) {
    var selectedSpeaker by remember { mutableStateOf<Speaker?>(null) }

    val workshops = remember(sessions) {
        sessions.filter { it.sessionTypeEnum == SessionType.WORKSHOP }
    }
    val groupedPartners = remember(partners) {
        PartnerTier.entries.map { tier -> tier to partners.filter { it.tierEnum == tier } }
            .filter { it.second.isNotEmpty() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Live Dean-Published Multi-Slide Guest Front Page + Hero Announcement Carousel
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val welcomeName = profile?.fullName?.ifBlank { "Delegate" } ?: "Delegate"
                if (frontPageSlides.isNotEmpty()) {
                    GuestFrontPageSlidesCarousel(
                        slides = frontPageSlides,
                        welcomeName = welcomeName
                    )
                } else {
                    GuestFrontPageBanner(
                        backgroundImageUrl = frontPageConfig?.backgroundImageUrl.orEmpty(),
                        boldHeadline = frontPageConfig?.boldHeadline?.ifBlank {
                            GuestFrontPageConfig.DEFAULT_BOLD_HEADLINE
                        } ?: GuestFrontPageConfig.DEFAULT_BOLD_HEADLINE,
                        normalWords = frontPageConfig?.normalWords
                            ?: GuestFrontPageConfig.DEFAULT_NORMAL_WORDS,
                        welcomeName = welcomeName,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .testTag("guest_front_page_banner")
                    )
                }

                HeroAnnouncementCarousel(announcements = announcements)
            }
        }

        // 2. Digital Pass & Certificate Highlight Banner
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                DigitalPassHighlightBanner(
                    ticketCode = profile?.ticketCode ?: "IDC5-PASS",
                    verifiedCheckinsCount = myCheckins.size,
                    hasIssuedCertificate = myCertificate != null,
                    onClick = {
                        if (myCertificate != null) onNavigateCertificate() else onNavigateTicket()
                    }
                )
            }
        }

        // 3. Quick-Action Stats Strip (balanced two-column Lectures & Hands-on row)
        item {
            val lectureCount = remember(sessions) {
                sessions.count { it.sessionTypeEnum == SessionType.LECTURE }
            }
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Quick Access",
                    style = MaterialTheme.typography.titleLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoActionCard(
                        title = "Lectures",
                        subtitle = "$lectureCount lectures",
                        icon = Icons.Default.School,
                        accentBg = NileNavy100,
                        accentFg = Color(0xFF93C5FD),
                        onClick = { onNavigateProgram("LECTURE") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bento_scientific_program")
                    )
                    BentoActionCard(
                        title = "Hands-on",
                        subtitle = "${workshops.size} workshops",
                        icon = Icons.Default.Construction,
                        accentBg = ClinicalTeal100,
                        accentFg = ClinicalTeal600,
                        onClick = { onNavigateProgram("WORKSHOP") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bento_workshops")
                    )
                }
            }
        }

        // 4. Upcoming Courses (Hands-on Workshops)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Upcoming Courses", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "View all",
                        style = MaterialTheme.typography.labelLarge,
                        color = TempleGold600,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onNavigateProgram("WORKSHOP") }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                if (workshops.isEmpty()) {
                    Text(
                        text = "Clinical workshops will appear here once published by the Conference Dean.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(workshops, key = { it.id }) { ws ->
                            val isSaved = ws.id in agendaIds
                            Card(
                                modifier = Modifier.width(276.dp),
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SessionStatusPill(ws.sessionStatusEnum)
                                        IconButton(
                                            onClick = { onToggleAgenda(ws.id, isSaved) },
                                            modifier = Modifier.testTag("save_course_${ws.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                contentDescription = if (isSaved) "Remove from agenda" else "Save to agenda",
                                                tint = if (isSaved) TempleGold600 else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = ws.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = ws.speakerName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${ws.day} • ${ws.startTime} • ${ws.hall}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "${ws.cmeHours} CME hrs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ClinicalTeal600
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Speakers Horizontal Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Distinguished Speakers",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                if (speakers.isEmpty()) {
                    Text(
                        text = "Keynote speakers will appear here once published.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(speakers, key = { it.id }) { speaker ->
                            Card(
                                modifier = Modifier
                                    .width(190.dp)
                                    .clickable { selectedSpeaker = speaker }
                                    .testTag("speaker_card_${speaker.id}"),
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    SpeakerAvatar(
                                        name = speaker.name,
                                        photoUrl = speaker.photoUrl,
                                        size = 64.dp,
                                        borderWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = speaker.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = speaker.specialty,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TempleGold600,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${speaker.affiliation} • ${speaker.country}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Partners & Sponsors Tiered Grid (DIAMOND, PLATINUM, GOLD)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Partners & Sponsors", style = MaterialTheme.typography.titleLarge)

                if (groupedPartners.isEmpty()) {
                    Text(
                        text = "Official Diamond, Platinum, and Gold sponsors will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    groupedPartners.forEach { (tier, list) ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PartnerTierBadge(tier)
                            list.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { partner ->
                                        Card(
                                            modifier = Modifier.weight(1f),
                                            shape = MaterialTheme.shapes.medium,
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = partner.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = partner.category,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (partner.boothNumber.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = partner.boothNumber,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedSpeaker?.let { speaker ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedSpeaker = null },
            sheetState = sheetState,
            containerColor = DarkSurface,
            contentColor = Color(0xFFF8FAFC)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SpeakerAvatar(
                            name = speaker.name,
                            photoUrl = speaker.photoUrl,
                            size = 64.dp,
                            borderWidth = 2.dp
                        )
                        Column {
                            Text(speaker.name, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "${speaker.title} • ${speaker.affiliation} (${speaker.country})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TempleGold600
                            )
                        }
                    }
                    IconButton(onClick = { selectedSpeaker = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = NileNavy100) {
                    Text(
                        text = speaker.specialty,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF93C5FD),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Text(text = speaker.bio, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun GuestFrontPageSlidesCarousel(
    slides: List<FrontPageSlide>,
    welcomeName: String
) {
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val pagerScope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("guest_front_page_carousel")
        ) { page ->
            val slide = slides[page]
            GuestFrontPageBanner(
                backgroundImageUrl = slide.slideImageUrl,
                boldHeadline = slide.boldHeadline,
                normalWords = slide.normalWords,
                welcomeName = welcomeName,
                modifier = Modifier.testTag("guest_front_page_slide_$page")
            )
        }

        if (slides.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val target = (pagerState.currentPage - 1).coerceAtLeast(0)
                        pagerScope.launch { pagerState.animateScrollToPage(target) }
                    },
                    enabled = pagerState.currentPage > 0,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("slide_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous slide",
                        tint = if (pagerState.currentPage > 0) TempleGold400 else Color.White.copy(alpha = 0.28f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(slides.size) { index ->
                            val active = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(if (active) 20.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) TempleGold400 else Color.White.copy(alpha = 0.35f)
                                    )
                                    .clickable {
                                        pagerScope.launch { pagerState.animateScrollToPage(index) }
                                    }
                                    .testTag("slide_indicator_$index")
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = NileNavy800
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${slides.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TempleGold400,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        val target = (pagerState.currentPage + 1).coerceAtMost(slides.lastIndex)
                        pagerScope.launch { pagerState.animateScrollToPage(target) }
                    },
                    enabled = pagerState.currentPage < slides.lastIndex,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("slide_next_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next slide",
                        tint = if (pagerState.currentPage < slides.lastIndex) TempleGold400 else Color.White.copy(alpha = 0.28f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroAnnouncementCarousel(announcements: List<Announcement>) {
    val slides = remember(announcements) {
        if (announcements.isEmpty()) {
            listOf(
                Triple(
                    "5th IDC Qena Scientific Congress",
                    "Explore 2 days of international implantology, endodontics, and digital dentistry.",
                    R.drawable.img_hero_congress_1797074231439
                ),
                Triple(
                    "Hands-on Clinical Workshops",
                    "Reserve your spot in microscope endodontics & guided surgery labs.",
                    R.drawable.img_hero_workshop_1797074232511
                )
            )
        } else {
            announcements.take(4).mapIndexed { index, ann ->
                val img = if (index % 2 == 0) R.drawable.img_hero_congress_1797074231439
                else R.drawable.img_hero_workshop_1797074232511
                Triple(ann.title, ann.message, img)
            }
        }
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp
        ) { page ->
            val (title, body, imageRes) = slides[page]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                AsyncImage(
                    model = imageRes,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    NileNavy900.copy(alpha = 0.25f),
                                    NileNavy900.copy(alpha = 0.90f)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = TempleGold500.copy(alpha = 0.45f),
                            shape = MaterialTheme.shapes.large
                        )
                        .padding(16.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_idc_emblem_1797074230962,
                        contentDescription = "5th IDC Circular Emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, TempleGold400, CircleShape)
                    )
                    Column(modifier = Modifier.align(Alignment.BottomStart)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(slides.size) { index ->
                val active = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(6.dp)
                        .width(if (active) 18.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (active) TempleGold400 else Color.White.copy(alpha = 0.35f))
                )
            }
        }
    }
}

@Composable
private fun DigitalPassHighlightBanner(
    ticketCode: String,
    verifiedCheckinsCount: Int,
    hasIssuedCertificate: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("digital_pass_banner"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = NileNavy800),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (hasIssuedCertificate) EmeraldSuccess.copy(alpha = 0.75f) else TempleGold500.copy(alpha = 0.65f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (hasIssuedCertificate) EmeraldContainer else TempleGold500.copy(alpha = 0.2f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (hasIssuedCertificate) Icons.Default.WorkspacePremium else Icons.Default.QrCode2,
                        contentDescription = "QR Pass & Certificate",
                        tint = if (hasIssuedCertificate) EmeraldSuccess else TempleGold400,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column {
                    Text(
                        text = if (hasIssuedCertificate) "Certificate Ready • Digital Pass" else "Digital Pass & Certificate",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = if (hasIssuedCertificate) {
                            "$ticketCode • View & download PNG"
                        } else {
                            "$ticketCode • $verifiedCheckinsCount verified check-ins"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasIssuedCertificate) EmeraldSuccess else TempleGold400
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (hasIssuedCertificate) EmeraldSuccess else TempleGold500
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = NileNavy900,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (hasIssuedCertificate) "View Cert" else "Open Pass",
                        style = MaterialTheme.typography.labelMedium,
                        color = NileNavy900,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentBg: Color,
    accentFg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentFg,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
