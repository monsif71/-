package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.model.CertificateType
import com.example.ui.theme.TempleGold500
import com.example.util.CertificateUtils

private val CertificateNavyInk = Color(0xFF0A2444)
private val CertificatePaperBg = Color(0xFFFEFEFE)
private val SidebarNavyLeft = Color(0xFF011F3D)
private val SidebarNavyMid = Color(0xFF011D3A)
private val SidebarNavyRight = Color(0xFF013254)
private val SponsorBandPaperBg = Color(0xFFFFFDF9)
private val SponsorBandGoldStart = Color(0xFFB8862A)
private val SponsorBandGoldMid = Color(0xFFDAB256)
private val SponsorFlankGold = Color(0xFFD4AF37)

@Composable
fun OfficialCertificatePreview(
    recipientName: String,
    creditHours: Double,
    modifier: Modifier = Modifier,
    certificateType: CertificateType = CertificateType.PARTICIPATION
) {
    val context = LocalContext.current
    val trimmedSponsors = remember(context) {
        CertificateUtils.loadTrimmedSponsorLogos(context, maxSampleDim = 640).map { (spec, bmp) ->
            spec to bmp.asImageBitmap()
        }
    }

    val displayName = recipientName.trim().ifBlank {
        when (certificateType) {
            CertificateType.SPEAKER -> "Speaker Full Name"
            CertificateType.ORGANIZER -> "Organizer Full Name"
            CertificateType.PARTICIPATION -> "Participant Full Name"
        }
    }
    val creditLabel = CertificateUtils.formatCreditHoursLabel(creditHours, certificateType)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TempleGold500.copy(alpha = 0.55f)),
        shadowElevation = 4.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1240f / 815f)
        ) {
            val density = LocalDensity.current
            val heightPx = with(density) { maxHeight.toPx() }

            val isSpeakerCertificate = certificateType == CertificateType.SPEAKER
            val isOrganizerCertificate = certificateType == CertificateType.ORGANIZER
            Image(
                painter = painterResource(R.drawable.img_certificate_template_5th_idc),
                contentDescription = when (certificateType) {
                    CertificateType.SPEAKER -> "5th IDC Hurghada Certificate of Speaker for $displayName"
                    CertificateType.ORGANIZER -> "5th IDC Hurghada Organizer Certificate for $displayName"
                    CertificateType.PARTICIPATION -> "5th IDC Hurghada Certificate of Participation for $displayName"
                },
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            if (isSpeakerCertificate) {
                // Replace "Certificate of Participation" heading with "Certificate of Speaker"
                val headingWidth = maxWidth * 0.6008f
                val headingHeight = maxHeight * 0.0871f
                val headingFontSp = with(density) { (heightPx * 0.058f).toSp() }
                Box(
                    modifier = Modifier
                        .width(headingWidth)
                        .height(headingHeight)
                        .offset(
                            x = maxWidth * 0.3266f,
                            y = maxHeight * 0.2528f
                        )
                        .background(CertificatePaperBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Certificate of Speaker",
                        color = CertificateNavyInk,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = headingFontSp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Mask out the CREDIT HOURS gold-bordered box on the left navy sidebar
                val maskWidth = maxWidth * 0.1887f
                val maskHeight = maxHeight * 0.1153f
                Box(
                    modifier = Modifier
                        .width(maskWidth)
                        .height(maskHeight)
                        .offset(
                            x = maxWidth * 0.0637f,
                            y = maxHeight * 0.7141f
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(SidebarNavyLeft, SidebarNavyMid, SidebarNavyRight)
                            )
                        )
                )
            } else if (isOrganizerCertificate) {
                // Replace "has participated in the" with "organizer in the"
                val phraseWidth = maxWidth * 0.3162f
                val phraseHeight = maxHeight * 0.0466f
                val phraseFontSp = with(density) { (heightPx * 0.0245f).toSp() }
                Box(
                    modifier = Modifier
                        .width(phraseWidth)
                        .height(phraseHeight)
                        .offset(
                            x = maxWidth * 0.4677f,
                            y = maxHeight * 0.5031f
                        )
                        .background(CertificatePaperBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "organizer in the",
                        color = CertificateNavyInk,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = phraseFontSp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Full Name centered cleanly above the signature/name line (line at y = 0.486)
            val nameBoxWidth = maxWidth * 0.49f
            val nameBoxHeight = maxHeight * 0.064f
            val nameFontSp = with(density) {
                val base = heightPx * 0.041f
                val shrink = when {
                    displayName.length > 28 -> 0.72f
                    displayName.length > 22 -> 0.84f
                    displayName.length > 16 -> 0.92f
                    else -> 1f
                }
                (base * shrink).toSp()
            }
            Box(
                modifier = Modifier
                    .width(nameBoxWidth)
                    .height(nameBoxHeight)
                    .offset(
                        x = maxWidth * 0.6262f - nameBoxWidth / 2f,
                        y = maxHeight * 0.416f
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                Text(
                    text = displayName,
                    color = CertificateNavyInk,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = nameFontSp,
                    lineHeight = nameFontSp * 1.05f,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Optional Credit Hours centered inside the CREDIT HOURS white box (center x = 0.1585, y = 0.7767)
            if (creditLabel.isNotBlank()) {
                val creditBoxWidth = maxWidth * 0.165f
                val creditBoxHeight = maxHeight * 0.075f
                val creditFontSp = with(density) {
                    val ratio = if (creditLabel.length >= 8) 0.023f else 0.026f
                    (heightPx * ratio).toSp()
                }
                Box(
                    modifier = Modifier
                        .width(creditBoxWidth)
                        .height(creditBoxHeight)
                        .offset(
                            x = maxWidth * 0.1585f - creditBoxWidth / 2f,
                            y = maxHeight * 0.7767f - creditBoxHeight / 2f
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = creditLabel,
                        color = CertificateNavyInk,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = creditFontSp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Gold-framed bottom sponsor band with five auto-trimmed emblems
            val bandLeft = maxWidth * CertificateUtils.SPONSOR_BAND_LEFT_RATIO
            val bandTop = maxHeight * CertificateUtils.SPONSOR_BAND_TOP_RATIO
            val bandWidth = maxWidth * (CertificateUtils.SPONSOR_BAND_RIGHT_RATIO - CertificateUtils.SPONSOR_BAND_LEFT_RATIO)
            val bandHeight = maxHeight * (CertificateUtils.SPONSOR_BAND_BOTTOM_RATIO - CertificateUtils.SPONSOR_BAND_TOP_RATIO)
            val bandCorner = maxWidth * CertificateUtils.SPONSOR_BAND_CORNER_RADIUS_RATIO
            val bandCenterX = bandLeft + bandWidth / 2f
            val bandCenterY = bandTop + bandHeight / 2f

            Box(
                modifier = Modifier
                    .width(bandWidth)
                    .height(bandHeight)
                    .offset(x = bandLeft, y = bandTop)
                    .clip(RoundedCornerShape(bandCorner))
                    .background(SponsorBandPaperBg)
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(SponsorBandGoldStart, SponsorBandGoldMid, SponsorBandGoldStart)
                        ),
                        shape = RoundedCornerShape(bandCorner)
                    )
            )

            trimmedSponsors.forEach { (spec, imageBitmap) ->
                val diameterRatio = if (spec.isCenterMain) {
                    CertificateUtils.SPONSOR_CENTER_DIAMETER_RATIO
                } else {
                    CertificateUtils.SPONSOR_FLANK_DIAMETER_RATIO
                }
                val diameter = maxHeight * diameterRatio
                val radius = diameter / 2f
                val cx = bandCenterX + bandWidth * spec.xOffsetRatioFromBandCenter

                val diameterPx = with(density) { diameter.toPx() }
                val fittedPx = CertificateUtils.computeFittedLogoSize(
                    logoWidth = imageBitmap.width,
                    logoHeight = imageBitmap.height,
                    circleDiameter = diameterPx,
                    isCircularEmblem = spec.isCircularEmblem
                )
                val logoWidthDp = with(density) { fittedPx.width.toDp() }
                val logoHeightDp = with(density) { fittedPx.height.toDp() }

                Surface(
                    modifier = Modifier
                        .size(diameter)
                        .offset(x = cx - radius, y = bandCenterY - radius)
                        .zIndex(if (spec.isCenterMain) 2f else 1f),
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(
                        width = if (spec.isCenterMain) 1.5.dp else 1.dp,
                        color = if (spec.isCenterMain) SponsorBandGoldStart else SponsorFlankGold
                    ),
                    shadowElevation = if (spec.isCenterMain) 2.dp else 0.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = spec.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(width = logoWidthDp, height = logoHeightDp)
                        )
                    }
                }
            }
        }
    }
}
