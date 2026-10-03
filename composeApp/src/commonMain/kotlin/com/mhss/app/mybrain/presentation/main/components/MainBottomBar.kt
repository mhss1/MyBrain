package com.mhss.app.mybrain.presentation.main.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.mhss.app.ui.components.common.frostedGlass
import com.mhss.app.ui.navigation.NavigationTestTags
import io.github.fletchmckee.liquid.LiquidState
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun MainBottomBar(
    navController: NavHostController,
    items: List<BottomNavItem>,
    liquidState: LiquidState,
) {
    Box(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        NavigationBar(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(72.dp)
                .frostedGlass(
                    liquidState = liquidState,
                    shape = CircleShape,
                    tint = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                )
                .clip(CircleShape),
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0.dp)
        ) {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            items.forEach {
                NavigationBarItem(
                    modifier = when (it) {
                        BottomNavItem.Dashboard -> Modifier.testTag(NavigationTestTags.NAVIGATE_DASHBOARD)
                        BottomNavItem.Spaces -> Modifier.testTag(NavigationTestTags.NAVIGATE_SPACES)
                        BottomNavItem.Settings -> Modifier
                    },
                    icon = { Icon(
                        if (currentDestination?.route == it.screen::class.qualifiedName)
                            painterResource(it.iconSelected)
                        else
                            painterResource(it.icon),
                        contentDescription = stringResource(it.title),
                    ) },
                    selected = currentDestination?.route == it.screen::class.qualifiedName,
                    onClick = {
                        navController.navigate(it.screen) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    label = {
                        Text(
                            text = stringResource(it.title),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    alwaysShowLabel = true
                )
            }
        }
    }
}
