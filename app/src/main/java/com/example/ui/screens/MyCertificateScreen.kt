package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.data.model.AttendeeProfile
import com.example.data.model.CertificateRecord
import com.example.data.model.CertificateType
import com.example.data.model.CheckinRecord
import com.example.data.model.UserRole
import com.example.ui.components.OfficialCertificatePreview
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NileNavy800
import com.example.ui.theme.NileNavy900
import com.example.ui.theme.TempleGold400
import com.example.ui.theme.TempleGold500
import com.example.ui.theme.WarmParchment
import com.example.util.CertificateUtils
import com.example.util.QrCodeUtils
import kotlinx.coroutines.launch

@Composable
fun MyCertificateScreen(
    profile: AttendeeProfile?,
    myCertificate: CertificateRecord?,
    myCheckins: List<CheckinRecord> = emptyList(),
    isOrganizerAccount: Boolean = false,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showFullscreenDialog by remember { mutableStateOf(false) }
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

    val totalAttendedHours = remember(myCheckins) {
        QrCodeUtils.roundHours(
            myCheckins.filter { it.isCheckedOut }.sumOf { it.durationHours.coerceAtLeast(0.0) }
        )
    }
    val calculatedCreditHours = remember(totalAttendedHours, resolvedIsOrganizer) {
        if (resolvedIsOrganizer) {
            CertificateUtils.ORGANIZER_FIXED_CREDIT_HOURS
        } else {
            QrCodeUtils.calculateCreditHours(totalAttendedHours)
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            if (myCertificate == null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("my_certificate_pending_card"),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, TempleGold500.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_idc_emblem_1797074230962,
                            contentDescription = "5th IDC Hurghada Emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .border(2.dp, TempleGold400, CircleShape)
                        )

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AmberContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HourglassTop,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Awaiting Release",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberWarning,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = "Certificate will release after Dean approval",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("my_certificate_pending_message")
                        )

                        Text(
                            text = if (resolvedIsOrganizer) {
                                "Once the Conference Dean sends your official 5th IDC Hurghada Organizer Certificate, it will appear here with your full name, fixed 24 Hours credit, and a PNG download button."
                            } else {
                                "Once the Conference Dean sends your official 5th IDC Hurghada Certificate of Participation, it will appear here with your full name and a PNG download button."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        if (profile != null && profile.fullName.isNotBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = NileNavy800,
                                border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Certificate Name on File",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TempleGold400
                                    )
                                    Text(
                                        text = profile.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                    if (profile.ticketCode.isNotBlank()) {
                                        Text(
                                            text = profile.ticketCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.72f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (resolvedIsOrganizer) {
                                            "Organizer Certificate • Fixed Credit: ${CertificateUtils.ORGANIZER_CREDIT_LABEL}"
                                        } else {
                                            "Attended: ${QrCodeUtils.formatHoursNumber(totalAttendedHours)} hrs • Credit: ${QrCodeUtils.formatHoursNumber(calculatedCreditHours)} Hrs"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TempleGold400,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("my_certificate_projected_credit_hours")
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("my_certificate_released_card"),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = WarmParchment),
                    border = BorderStroke(1.5.dp, TempleGold500.copy(alpha = 0.9f))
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
                                        text = if (resolvedIsOrganizer) "Organizer Certificate" else "Official Certificate",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NileNavy900,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = myCertificate.recipientName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF8C6312),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (resolvedIsOrganizer || effectiveCreditHours > 0.0 || totalAttendedHours > 0.0) {
                                        val creditText = if (resolvedIsOrganizer) {
                                            "Credit Hours: ${CertificateUtils.ORGANIZER_CREDIT_LABEL}"
                                        } else if (effectiveCreditHours > 0.0) {
                                            "Credit Hours: ${CertificateUtils.formatCreditHoursLabel(effectiveCreditHours)}"
                                        } else {
                                            "Credit Hours: ${QrCodeUtils.formatHoursNumber(calculatedCreditHours)} Hrs"
                                        }
                                        val attendedPart = if (!resolvedIsOrganizer && totalAttendedHours > 0.0) {
                                            " (${QrCodeUtils.formatHoursNumber(totalAttendedHours)}h attended)"
                                        } else ""
                                        Text(
                                            text = "$creditText$attendedPart",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NileNavy800,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = EmeraldContainer
                            ) {
                                Text(
                                    text = "Released",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        OfficialCertificatePreview(
                            recipientName = myCertificate.recipientName,
                            creditHours = effectiveCreditHours,
                            certificateType = effectiveCertificateType,
                            modifier = Modifier.testTag("my_certificate_official_preview")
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
                                    .testTag("my_certificate_download_png_button"),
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
                                onClick = { showFullscreenDialog = true },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("my_certificate_fullscreen_button"),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NileNavy800),
                                border = BorderStroke(1.dp, NileNavy800.copy(alpha = 0.5f))
                            ) {
                                Icon(Icons.Default.WorkspacePremium, contentDescription = "View fullscreen", modifier = Modifier.size(18.dp))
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
                    }
                }
            }
        }
    }

    if (showFullscreenDialog && myCertificate != null) {
        Dialog(
            onDismissRequest = { showFullscreenDialog = false },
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
                                onClick = { showFullscreenDialog = false },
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
