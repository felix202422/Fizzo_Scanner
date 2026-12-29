package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.service.FloatingScannerManager
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.FizzoBlue
import com.example.ui.theme.LocalExtraFizzoColors
import com.example.ui.theme.StatusSuccess

@Composable
fun rememberHoverScannerController(): HoverScannerController {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasOverlayPermission by remember {
        mutableStateOf(FloatingScannerManager.hasOverlayPermission(context))
    }
    var showSetupDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = FloatingScannerManager.hasOverlayPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val startOrbNow: () -> Unit = {
        FloatingScannerManager.startHoverOrbOnly(context)
        showSetupDialog = false
        Toast.makeText(context, strings.hoverScannerStartedToast, Toast.LENGTH_LONG).show()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        // Launch floating orb regardless of notification denial so Hover Scanner still works
        startOrbNow()
    }

    val launchOrbWithOverlay: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startOrbNow()
        }
    }

    if (showSetupDialog) {
        HoverScannerSetupDialog(
            hasOverlayPermission = hasOverlayPermission,
            onRequestOverlayPermission = {
                context.startActivity(FloatingScannerManager.createOverlayPermissionIntent(context))
            },
            onLaunchProjection = {
                if (FloatingScannerManager.hasOverlayPermission(context)) {
                    launchOrbWithOverlay()
                } else {
                    context.startActivity(FloatingScannerManager.createOverlayPermissionIntent(context))
                }
            },
            onDismiss = { showSetupDialog = false }
        )
    }

    return remember(hasOverlayPermission) {
        HoverScannerController(
            onToggleRequested = { isCurrentlyRunning ->
                if (isCurrentlyRunning) {
                    FloatingScannerManager.stopHoverScanner(context)
                    Toast.makeText(context, strings.hoverScannerStoppedToast, Toast.LENGTH_SHORT).show()
                } else {
                    hasOverlayPermission = FloatingScannerManager.hasOverlayPermission(context)
                    if (hasOverlayPermission) {
                        launchOrbWithOverlay()
                    } else {
                        showSetupDialog = true
                    }
                }
            }
        )
    }
}

class HoverScannerController(
    val onToggleRequested: (isCurrentlyRunning: Boolean) -> Unit
)

@Composable
fun HoverScannerSetupDialog(
    hasOverlayPermission: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onLaunchProjection: () -> Unit,
    onDismiss: () -> Unit
) {
    val extraColors = LocalExtraFizzoColors.current
    val strings = LocalAppStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = extraColors.cardBackground,
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(FizzoBlue.copy(alpha = 0.14f))
                    .border(1.5.dp, FizzoBlue.copy(alpha = 0.4f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = null,
                    tint = FizzoBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = strings.hoverScannerSetupTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = extraColors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.hoverScannerSetupSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = extraColors.textSecondary
                )

                // Step 1: Display Over Other Apps
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (hasOverlayPermission) {
                        StatusSuccess.copy(alpha = 0.08f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (hasOverlayPermission) StatusSuccess.copy(alpha = 0.35f) else extraColors.border
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Layers,
                                    contentDescription = null,
                                    tint = if (hasOverlayPermission) StatusSuccess else FizzoBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.hoverStepOverlayTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = extraColors.textPrimary
                                )
                            }
                            if (hasOverlayPermission) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = strings.hoverStepGranted,
                                    tint = StatusSuccess,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.hoverStepOverlayDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = extraColors.textSecondary
                        )
                        if (!hasOverlayPermission) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onRequestOverlayPermission,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, FizzoBlue),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FizzoBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hover_allow_overlay_button")
                            ) {
                                Text(strings.hoverStepAllowOverlay, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onLaunchProjection,
                enabled = hasOverlayPermission,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FizzoBlue,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("hover_launch_orb_button")
            ) {
                Text(strings.hoverStepLaunchNow, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = extraColors.textSecondary)
            }
        }
    )
}
