package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QrCode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.FizzoBlue
import com.example.ui.theme.LocalExtraFizzoColors

enum class FizzoDestination(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", Icons.Filled.Home, Icons.Outlined.Home),
    CREATE("create", Icons.Filled.QrCode, Icons.Outlined.QrCode),
    HISTORY("history", Icons.Filled.History, Icons.Outlined.History),
    SETTINGS("settings", Icons.Filled.Settings, Icons.Outlined.Settings);

    fun getTitle(strings: AppStrings): String = when (this) {
        HOME -> strings.navHome
        CREATE -> strings.navCreate
        HISTORY -> strings.navHistory
        SETTINGS -> strings.navSettings
    }
}

@Composable
fun FizzoBottomBar(
    currentRoute: String,
    onNavigateToDestination: (FizzoDestination) -> Unit
) {
    val extraColors = LocalExtraFizzoColors.current
    val strings = LocalAppStrings.current

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extraColors.border.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        NavigationBar(
            windowInsets = WindowInsets.navigationBars,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp
        ) {
            FizzoDestination.entries.forEach { destination ->
                val isSelected = currentRoute == destination.route
                val label = destination.getTitle(strings)
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onNavigateToDestination(destination) },
                    icon = {
                        Icon(
                            imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                            contentDescription = label,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = FizzoBlue,
                        selectedTextColor = FizzoBlue,
                        indicatorColor = FizzoBlue.copy(alpha = 0.18f),
                        unselectedIconColor = extraColors.textSecondary,
                        unselectedTextColor = extraColors.textSecondary
                    ),
                    modifier = Modifier.testTag("nav_${destination.route}")
                )
            }
        }
    }
}
