package com.mhss.app.ui.components.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mhss.app.ui.Res
import com.mhss.app.ui.ic_search
import com.mhss.app.ui.ic_settings_sliders
import com.mhss.app.ui.order_by
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquefiable
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CollectionSearchBar(
    label: String,
    filtersVisible: Boolean,
    isScrolling: Boolean,
    liquidState: LiquidState,
    onSearchClick: () -> Unit,
    onFiltersClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (topPadding: Dp) -> Unit
) {
    val barHeight = 64.dp
    Box(modifier = modifier.clipToBounds()) {
        Box(
            Modifier
                .matchParentSize()
                .liquefiable(liquidState)
        ) {
            content(barHeight)
        }
        AnimatedVisibility(
            visible = !isScrolling,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = slideInVertically { -it },
            exit = slideOutVertically { -it }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(barHeight).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onSearchClick,
                    modifier = Modifier
                        .weight(1f)
                        .dropShadow(MaterialTheme.shapes.extraLarge) {
                            alpha = 0.035f
                            spread = 7f
                            radius = 36f
                        }
                        .frostedGlass(
                            liquidState = liquidState,
                            shape = MaterialTheme.shapes.extraLarge,
                            tint = MaterialTheme.colorScheme.surface.copy(alpha = 0.25f),
                            edge = 0.03f
                        ),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(painterResource(Res.drawable.ic_search), null, Modifier.size(20.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                FilledTonalIconToggleButton(
                    checked = filtersVisible,
                    onCheckedChange = { onFiltersClick() },
                    modifier = Modifier
                        .size(48.dp)
                        .dropShadow(CircleShape) {
                            alpha = 0.035f
                            spread = 7f
                            radius = 36f
                        }
                        .frostedGlass(
                            liquidState = liquidState,
                            shape = CircleShape,
                            tint = if (filtersVisible) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.3f),
                            edge = 0.03f
                        ),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        checkedContainerColor = Color.Transparent,
                        checkedContentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        painterResource(Res.drawable.ic_settings_sliders),
                        stringResource(Res.string.order_by),
                        Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
