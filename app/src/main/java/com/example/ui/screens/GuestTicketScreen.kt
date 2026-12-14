package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.data.model.AttendeeProfile
import com.example.data.model.CertificateRecord
import com.example.data.model.CertificateType
import com.example.data.model.CheckinRecord
import com.example.data.model.UserRole
import com.example.ui.components.OfficialCertificatePreview
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NileNavy800
import com.example.ui.theme.NileNavy900
import com.example.ui.theme.TempleGold400
import com.example.ui.theme.TempleGold500
import com.example.ui.theme.TempleGold600
import com.example.ui.theme.WarmParchment
import com.example.util.CertificateUtils
import com.example.util.QrCodeUtils

@Composable
fun GuestTicketScreen(
    profile: AttendeeProfile?,
    myCertificate: CertificateRecord?,
    myCheckins: List<CheckinRecord>,
    isOrganizerAccount: Boolean = false,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCertificateDialog by remember { mutableStateOf(false) }
    var isDownloadingPng by remember { mutableStateOf(false) }
    var lastSavedPngPath by remember { mutableStateOf<String?>(null) }

    val resolvedIsOrganizer = isOrganizerAccount ||
        profile?.requestedRoleEnum == UserRole.ORGANIZER ||
        myCertificate?.certificateTypeEnum == CertificateType.ORGANIZER
    val effectiveCertificateType = if (resolvedIsOrganizer) {
        CertificateType.ORGANIZER
    } else {
        CertificateType.PARTICIPATION
    }

    val ticketCode = profile?.ticketCode?.ifBlank { "IDC5-0000" } ?: "IDC5-0000"
    val qrBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, ticketCode) {
        value = withContext(Dispatchers.Default) {
            QrCodeUtils.generateQrBitmap(ticketCode, 512)
        }
    }

    val totalLoggedHours = remember(myCheckins) {
        QrCodeUtils.roundHours(
            myCheckins.filter { it.isCheckedOut }.sumOf { it.durationHours.coerceAtLeast(0.0) }
        )
    }

    val calculatedCreditHours = remember(totalLoggedHours, resolvedIsOrganizer) {
        if (resolvedIsOrganizer) {
            CertificateUtils.ORGANIZER_FIXED_CREDIT_HOURS
        } else {
            QrCodeUtils.calculateCreditHours(totalLoggedHours)
        }
    }
    val effectiveCreditHours = if (resolvedIsOrganizer) {
        CertificateUtils.ORGANIZER_FIXED_CREDIT_HOURS
    } else {
        myCertificate?.creditHours ?: 0.0
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Personal IDC5-XXXX QR Pass Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = NileNavy900),
                border = BorderStroke(1.5.dp, TempleGold500)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_idc_emblem_1797074230962,
                            contentDescription = "5th IDC Qena Emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(1.dp, TempleGold400, CircleShape)
                        )
                        Text(
                            text = "OFFICIAL CONGRESS PASS",
                            style = MaterialTheme.typography.labelSmall,
                            color = TempleGold400
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = Color.White,
                        tonalElevation = 4.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(14.dp)
                                .size(210.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            qrBitmap?.let { bitmap ->
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Personal QR Code Pass $ticketCode",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("personal_qr_image")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TempleGold500.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, TempleGold400)
                    ) {
                        Text(
                            text = ticketCode,
                            style = MaterialTheme.typography.titleLarge,
                            color = TempleGold400,
                            modifier = Modifier
                                .padding(horizontal = 18.dp, vertical = 6.dp)
                                .testTag("ticket_code_text")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = profile?.fullName?.ifBlank { "Congress Delegate" } ?: "Congress Delegate",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = listOfNotNull(
                            profile?.specialty?.takeIf { it.isNotBlank() },
                            profile?.affiliation?.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 2. Official 5th IDC Hurghada Certificate of Participation Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = WarmParchment),
                border = BorderStroke(1.5.dp, TempleGold500.copy(alpha = 0.85f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            AsyncImage(
                                model = R.drawable.img_idc_emblem_1797074230962,
                                contentDescription = "5th IDC Hurghada Emblem",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, TempleGold500, CircleShape)
                            )
                            Column {
                                Text(
                                    text = if (resolvedIsOrganizer) "Organizer Certificate" else "Certificate of Participation",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NileNavy900,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (myCertificate != null) {
                                        val creditLabel = CertificateUtils.formatCreditHoursLabel(
                                            effectiveCreditHours,
                                            effectiveCertificateType
                                        )
                                        val creditSuffix = if (creditLabel.isNotBlank()) " • $creditLabel" else ""
                                        "Issued for ${myCertificate.recipientName}$creditSuffix"
                                    } else if (resolvedIsOrganizer) {
                                        "Fixed Credit: ${CertificateUtils.ORGANIZER_CREDIT_LABEL}"
                                    } else {
                                        "${QrCodeUtils.formatHoursNumber(totalLoggedHours)}h attended • Credit: ${QrCodeUtils.formatHoursNumber(calculatedCreditHours)} Hrs"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF8C6312),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (myCertificate != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = EmeraldContainer
                            ) {
                                Text(
                                    text = "Official",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (myCertificate != null) {
                        OfficialCertificatePreview(
                            recipientName = myCertificate.recipientName,
                            creditHours = effectiveCreditHours,
                            certificateType = effectiveCertificateType,
                            modifier = Modifier.testTag("guest_certificate_preview")
                        )

                        if (!lastSavedPngPath.isNullOrBlank()) {
                            Text(
                                text = "Saved PNG: $lastSavedPngPath",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF0F6B48)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (!isDownloadingPng) {
                                        isDownloadingPng = true
                                        scope.launch {
                                            CertificateUtils.saveCertificatePng(
                                                context = context,
                                                recipientName = myCertificate.recipientName,
                                                creditHours = effectiveCreditHours,
                                                certificateCode = myCertificate.certificateCode,
                                                certificateType = effectiveCertificateType
                                            ).onSuccess { result ->
                                                lastSavedPngPath = result.displayPath
                                                onShowMessage("Certificate PNG saved to ${result.displayPath}")
                                            }.onFailure { err ->
                                                onShowMessage(err.localizedMessage ?: "Failed to save PNG")
                                            }
                                            isDownloadingPng = false
                                        }
                                    }
                                },
                                enabled = !isDownloadingPng,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("download_certificate_png_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NileNavy800,
                                    contentColor = Color.White
                                )
                            ) {
                                if (isDownloadingPng) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isDownloadingPng) "Saving..." else "Download PNG")
                            }

                            OutlinedButton(
                                onClick = { showCertificateDialog = true },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("preview_certificate_button"),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NileNavy800),
                                border = BorderStroke(1.dp, NileNavy800.copy(alpha = 0.5f))
                            ) {
                                Icon(Icons.Default.WorkspacePremium, contentDescription = "View full certificate", modifier = Modifier.size(18.dp))
                            }

                            OutlinedButton(
                                onClick = {
                                    val summary = buildString {
                                        appendLine("5th International Dental Congress — Qena University (Hurghada, Egypt)")
                                        appendLine(
                                            if (resolvedIsOrganizer) {
                                                "Official Organizer Certificate"
                                            } else {
                                                "Official Certificate of Participation"
                                            }
                                        )
                                        appendLine(
                                            if (resolvedIsOrganizer) {
                                                "Organizer: ${myCertificate.recipientName}"
                                            } else {
                                                "Participant: ${myCertificate.recipientName}"
                                            }
                                        )
                                        appendLine("Certificate Code: ${myCertificate.certificateCode}")
                                        val creditLabel = CertificateUtils.formatCreditHoursLabel(
                                            effectiveCreditHours,
                                            effectiveCertificateType
                                        )
                                        if (creditLabel.isNotBlank()) {
                                            appendLine("Credit Hours: $creditLabel")
                                        }
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "5th IDC Hurghada Certificate (${myCertificate.certificateCode})")
                                        putExtra(Intent.EXTRA_TEXT, summary)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Certificate"))
                                },
                                modifier = Modifier.height(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NileNavy800),
                                border = BorderStroke(1.dp, NileNavy800.copy(alpha = 0.5f))
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share certificate", modifier = Modifier.size(18.dp))
                            }
                        }
                    } else {
                        Text(
                            text = "Certificate will release after Dean approval. Once approved, it will also appear in your My Certificate tab ready to view and download as PNG.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NileNavy800
                        )
                    }
                }
            }
        }

        // 3. Live Session Check-Ins Feed
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Session Check-Ins", style = MaterialTheme.typography.titleLarge)
                Surface(shape = RoundedCornerShape(50), color = EmeraldContainer) {
                    Text(
                        text = "${myCheckins.size} Verified",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSuccess,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (myCheckins.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No check-ins recorded yet",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Show your QR pass above to any hall organizer. Verified scans appear here live.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(myCheckins, key = { it.id }) { rec ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Checked in",
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rec.sessionTitle,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${rec.hall} • ${rec.methodEnum.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (rec.isCheckedOut) {
                                Text(
                                    text = "Checked out: ${QrCodeUtils.formatTimestamp(rec.checkedOutAt?.toDate())} • +${QrCodeUtils.formatHoursNumber(rec.durationHours)} hrs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess
                                )
                            } else {
                                Text(
                                    text = "Currently Checked In",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TempleGold600
                                )
                            }
                        }
                        Text(
                            text = QrCodeUtils.formatTimestamp(rec.checkedInAt?.toDate()),
                            style = MaterialTheme.typography.labelSmall,
                            color = TempleGold600
                        )
                    }
                }
            }
        }
    }

    if (showCertificateDialog && myCertificate != null) {
        Dialog(
            onDismissRequest = { showCertificateDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = WarmParchment),
                    border = BorderStroke(2.dp, TempleGold500)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OfficialCertificatePreview(
                            recipientName = myCertificate.recipientName,
                            creditHours = effectiveCreditHours,
                            certificateType = effectiveCertificateType
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (!isDownloadingPng) {
                                        isDownloadingPng = true
                                        scope.launch {
                                            CertificateUtils.saveCertificatePng(
                                                context = context,
                                                recipientName = myCertificate.recipientName,
                                                creditHours = effectiveCreditHours,
                                                certificateCode = myCertificate.certificateCode,
                                                certificateType = effectiveCertificateType
                                            ).onSuccess { result ->
                                                lastSavedPngPath = result.displayPath
                                                onShowMessage("Certificate PNG saved to ${result.displayPath}")
                                            }.onFailure { err ->
                                                onShowMessage(err.localizedMessage ?: "Failed to save PNG")
                                            }
                                            isDownloadingPng = false
                                        }
                                    }
                                },
                                enabled = !isDownloadingPng,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NileNavy800,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isDownloadingPng) "Saving PNG..." else "Download PNG")
                            }

                            OutlinedButton(
                                onClick = { showCertificateDialog = false },
                                modifier = Modifier.height(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NileNavy800),
                                border = BorderStroke(1.dp, NileNavy800.copy(alpha = 0.5f))
                            ) {
                                Text("Close")
                            }
                        }
                    }
                }
            }
        }
    }
}
