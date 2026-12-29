package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.WhatsAppIcon
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.FizzoBlue
import com.example.ui.theme.LocalExtraFizzoColors
import kotlinx.coroutines.launch

@Composable
fun AppTourScreen(
    onFinishTour: () -> Unit,
    onSkipTour: () -> Unit,
    modifier: Modifier = Modifier,
    isModalOrReplay: Boolean = false
) {
    val totalSteps = 6
    val pagerState = rememberPagerState(pageCount = { totalSteps })
    val coroutineScope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val extraColors = LocalExtraFizzoColors.current

    val progress by animateFloatAsState(
        targetValue = (pagerState.currentPage + 1f) / totalSteps,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "tour_progress_anim"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extraColors.border.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(FizzoBlue.copy(alpha = 0.12f))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CenterFocusStrong,
                                contentDescription = null,
                                tint = FizzoBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = strings.appTourTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = extraColors.textPrimary
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = FizzoBlue.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = String.format(strings.stepIndicator, pagerState.currentPage + 1, totalSteps),
                                style = MaterialTheme.typography.labelSmall,
                                color = FizzoBlue,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (isModalOrReplay) {
                        IconButton(
                            onClick = onSkipTour,
                            modifier = Modifier.size(36.dp).testTag("tour_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.cancel,
                                tint = extraColors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        TextButton(
                            onClick = onSkipTour,
                            modifier = Modifier.testTag("tour_skip_btn")
                        ) {
                            Text(
                                text = strings.skipTour,
                                style = MaterialTheme.typography.labelLarge,
                                color = extraColors.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Smooth Linear Progress Bar
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = FizzoBlue,
                    trackColor = extraColors.border.copy(alpha = 0.5f)
                )
            }
        }

        // Pager Content (6 Interactive Steps)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("tour_pager")
        ) { page ->
            when (page) {
                0 -> TourStepNavigationHub()
                1 -> TourStepLiveScanner()
                2 -> TourStepGallery()
                3 -> TourStepStudio()
                4 -> TourStepHistory()
                5 -> TourStepShortcuts()
            }
        }

        // Bottom Bar with Dots & Controls
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extraColors.border.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Page Indicator Dots
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    repeat(totalSteps) { index ->
                        val isSelected = pagerState.currentPage == index
                        val width by animateFloatAsState(
                            targetValue = if (isSelected) 20f else 6f,
                            animationSpec = tween(250),
                            label = "dot_width"
                        )
                        val color by animateColorAsState(
                            targetValue = if (isSelected) FizzoBlue else extraColors.border,
                            animationSpec = tween(250),
                            label = "dot_color"
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(6.dp)
                                .width(width.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(color)
                                .clickable {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(index)
                                    }
                                }
                        )
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, extraColors.border),
                            modifier = Modifier
                                .weight(0.8f)
                                .height(48.dp)
                                .testTag("tour_prev_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.prevStep,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    if (pagerState.currentPage < totalSteps - 1) {
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FizzoBlue),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("tour_next_btn")
                        ) {
                            Text(
                                text = strings.nextStep,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        Button(
                            onClick = onFinishTour,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FizzoBlue),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("tour_finish_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RocketLaunch,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.finishTour,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------------------
// STEP 1: Navigation Hub
// -----------------------------------------------------------------------------------------
@Composable
private fun TourStepNavigationHub() {
    val strings = LocalAppStrings.current
    val extraColors = LocalExtraFizzoColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = strings.tourStep1Title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = extraColors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = strings.tourStep1Subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = extraColors.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(18.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HubItemCard(
                icon = Icons.Filled.Home,
                title = strings.tourStep1HomeBadge,
                description = strings.tourStep1HomeDesc,
                color = FizzoBlue
            )
            HubItemCard(
                icon = Icons.Filled.AddCircleOutline,
                title = strings.tourStep1CreateBadge,
                description = strings.tourStep1CreateDesc,
                color = Color(0xFF10B981)
            )
            HubItemCard(
                icon = Icons.Filled.History,
                title = strings.tourStep1HistoryBadge,
                description = strings.tourStep1HistoryDesc,
                color = Color(0xFF8B5CF6)
            )
            HubItemCard(
                icon = Icons.Filled.Settings,
                title = strings.tourStep1SettingsBadge,
                description = strings.tourStep1SettingsDesc,
                color = Color(0xFFF59E0B)
            )
        }
    }
}

// -----------------------------------------------------------------------------------------
// STEP 2: Live Camera Scanner
// -----------------------------------------------------------------------------------------
@Composable
private fun TourStepLiveScanner() {
    val strings = LocalAppStrings.current
    val extraColors = LocalExtraFizzoColors.current

    val infiniteTransition = rememberInfiniteTransition(label = "laser_tour_anim")
    val laserOffset by infiniteTransition.animateFloat(
        initialValue = -45f,
        targetValue = 45f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_y"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Visual Illustration Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = extraColors.cardBackground,
            border = BorderStroke(1.dp, extraColors.border),
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(FizzoBlue.copy(alpha = 0.15f), Color(0xFF8B5CF6).copy(alpha = 0.15f))
                            )
                        )
                        .border(2.dp, FizzoBlue.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCode,
                        contentDescription = null,
                        tint = extraColors.textPrimary.copy(alpha = 0.8f),
                        modifier = Modifier.size(60.dp)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(3.dp)
                            .offset(y = laserOffset.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, Color(0xFFEF4444), Color.Transparent)
                                )
                            )
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TourPillBadge(icon = Icons.Filled.FlashOn, label = strings.tourTorch)
                    TourPillBadge(icon = Icons.Filled.ZoomIn, label = strings.tourZoom)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = strings.tourStep2Title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = extraColors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = strings.tourStep2Subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = extraColors.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SimpleFeatureRow(
                icon = Icons.Outlined.CenterFocusStrong,
                text = strings.tourStep2Feature1,
                color = FizzoBlue
            )
            SimpleFeatureRow(
                icon = Icons.Filled.FlashOn,
                text = strings.tourStep2Feature2,
                color = Color(0xFFF59E0B)
            )
            SimpleFeatureRow(
                icon = Icons.Filled.ZoomIn,
                text = strings.tourStep2Feature3,
                color = Color(0xFF8B5CF6)
            )
        }
    }
}

// -----------------------------------------------------------------------------------------
// STEP 3: Gallery Photo Scanner
// -----------------------------------------------------------------------------------------
@Composable
private fun TourStepGallery() {
    val strings = LocalAppStrings.current
    val extraColors = LocalExtraFizzoColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = extraColors.cardBackground,
            border = BorderStroke(1.dp, extraColors.border),
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF8B5CF6).copy(alpha = 0.15f))
                        .border(1.5.dp, Color(0xFF8B5CF6).copy(alpha = 0.35f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = null,
                        tint = Color(0xFF8B5CF6),
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TourPillBadge(icon = Icons.Filled.Image, label = strings.tourPhotos)
                    TourPillBadge(icon = Icons.Filled.QrCode, label = strings.tourETickets)
                    TourPillBadge(icon = Icons.Filled.CheckCircle, label = strings.tourReceipts)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = strings.tourStep3Title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = extraColors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = strings.tourStep3Subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = extraColors.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SimpleFeatureRow(
                icon = Icons.Filled.Image,
                text = strings.tourStep3Feature1,
                color = Color(0xFF8B5CF6)
            )
            SimpleFeatureRow(
                icon = Icons.Filled.CheckCircle,
                text = strings.tourStep3Feature2,
                color = Color(0xFF10B981)
            )
            SimpleFeatureRow(
                icon = Icons.Outlined.CenterFocusStrong,
                text = strings.tourStep3Feature3,
                color = FizzoBlue
            )
        }
    }
}

// -----------------------------------------------------------------------------------------
// STEP 4: Custom QR Studio
// -----------------------------------------------------------------------------------------
@Composable
private fun TourStepStudio() {
    val strings = LocalAppStrings.current
    val extraColors = LocalExtraFizzoColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = extraColors.cardBackground,
            border = BorderStroke(1.dp, extraColors.border),
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryIconBubble(icon = Icons.Filled.LocationOn, color = Color(0xFFEF4444), label = strings.tourMaps)
                    CategoryBubbleWhatsApp(color = Color(0xFF22C55E), label = strings.tourWhatsApp)
                    CategoryIconBubble(icon = Icons.Filled.QrCode, color = FizzoBlue, label = strings.tourLinks)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TourPillBadge(icon = Icons.Filled.QrCode, label = strings.tourHd4kExport)
                    TourPillBadge(icon = Icons.Filled.CheckCircle, label = strings.tourColorsLogo)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = strings.tourStep4Title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = extraColors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = strings.tourStep4Subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = extraColors.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SimpleFeatureRow(
                icon = Icons.Filled.LocationOn,
                text = strings.tourStep4Cat1,
                color = Color(0xFFEF4444)
            )
            SimpleFeatureRow(
                icon = Icons.Filled.CheckCircle,
                text = strings.tourStep4Cat2,
                color = Color(0xFF22C55E)
            )
            SimpleFeatureRow(
                icon = Icons.Filled.QrCode,
                text = strings.tourStep4Cat3,
                color = FizzoBlue
            )
            SimpleFeatureRow(
                icon = Icons.Filled.CheckCircle,
                text = strings.tourStep4Cat4,
                color = Color(0xFF8B5CF6)
            )
        }
    }
}

// -----------------------------------------------------------------------------------------
// STEP 5: Searchable History & CSV
// -----------------------------------------------------------------------------------------
@Composable
private fun TourStepHistory() {
    val strings = LocalAppStrings.current
    val extraColors = LocalExtraFizzoColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = extraColors.cardBackground,
            border = BorderStroke(1.dp, extraColors.border),
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = extraColors.border.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = FizzoBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Search all scans & logs...",
                            style = MaterialTheme.typography.bodySmall,
                            color = extraColors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TourPillBadge(icon = Icons.Filled.TableChart, label = strings.tourCsvExport)
                    TourPillBadge(icon = Icons.Filled.History, label = strings.tourHistoryLogs)
                    TourPillBadge(icon = Icons.Filled.CheckCircle, label = strings.tourOneTapCopy)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = strings.tourStep5Title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = extraColors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = strings.tourStep5Subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = extraColors.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SimpleFeatureRow(
                icon = Icons.Filled.Search,
                text = strings.tourStep5Feature1,
                color = FizzoBlue
            )
            SimpleFeatureRow(
                icon = Icons.Filled.CheckCircle,
                text = strings.tourStep5Feature2,
                color = Color(0xFF10B981)
            )
            SimpleFeatureRow(
                icon = Icons.Filled.TableChart,
                text = strings.tourStep5Feature3,
                color = Color(0xFF8B5CF6)
            )
        }
    }
}

// -----------------------------------------------------------------------------------------
// STEP 6: Navigation Tips & Shortcuts
// -----------------------------------------------------------------------------------------
@Composable
private fun TourStepShortcuts() {
    val strings = LocalAppStrings.current
    val extraColors = LocalExtraFizzoColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = extraColors.cardBackground,
            border = BorderStroke(1.dp, extraColors.border),
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(FizzoBlue.copy(alpha = 0.14f))
                        .border(1.5.dp, FizzoBlue.copy(alpha = 0.35f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Navigation,
                        contentDescription = null,
                        tint = FizzoBlue,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TourPillBadge(icon = Icons.Filled.TouchApp, label = strings.tour1TapActions)
                    TourPillBadge(icon = Icons.AutoMirrored.Filled.ArrowBack, label = strings.tourSmartBack)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = strings.tourStep6Title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = extraColors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = strings.tourStep6Subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = extraColors.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SimpleFeatureRow(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                text = strings.tourStep6Tip1,
                color = FizzoBlue
            )
            SimpleFeatureRow(
                icon = Icons.Filled.TouchApp,
                text = strings.tourStep6Tip2,
                color = Color(0xFF10B981)
            )
            SimpleFeatureRow(
                icon = Icons.Filled.Settings,
                text = strings.tourStep6Tip3,
                color = Color(0xFFF59E0B)
            )
        }
    }
}

// -----------------------------------------------------------------------------------------
// Helper Micro-Components
// -----------------------------------------------------------------------------------------

@Composable
private fun HubItemCard(
    icon: ImageVector,
    title: String,
    description: String,
    color: Color
) {
    val extraColors = LocalExtraFizzoColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = extraColors.cardBackground,
        border = BorderStroke(1.dp, extraColors.border.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.14f))
                    .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = extraColors.textPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = extraColors.textSecondary,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun SimpleFeatureRow(
    icon: ImageVector,
    text: String,
    color: Color
) {
    val extraColors = LocalExtraFizzoColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = extraColors.cardBackground,
        border = BorderStroke(1.dp, extraColors.border.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(15.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = extraColors.textPrimary
            )
        }
    }
}

@Composable
private fun TourPillBadge(
    icon: ImageVector,
    label: String
) {
    val extraColors = LocalExtraFizzoColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = extraColors.cardBackground,
        border = BorderStroke(1.dp, extraColors.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = FizzoBlue,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = extraColors.textPrimary
            )
        }
    }
}

@Composable
private fun CategoryIconBubble(
    icon: ImageVector,
    color: Color,
    label: String
) {
    val extraColors = LocalExtraFizzoColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.14f))
                .border(1.dp, color.copy(alpha = 0.3f), CircleShape)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = extraColors.textSecondary
        )
    }
}

@Composable
private fun CategoryBubbleWhatsApp(
    color: Color,
    label: String
) {
    val extraColors = LocalExtraFizzoColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.14f))
                .border(1.dp, color.copy(alpha = 0.3f), CircleShape)
        ) {
            WhatsAppIcon(
                tint = color,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = extraColors.textSecondary
        )
    }
}
