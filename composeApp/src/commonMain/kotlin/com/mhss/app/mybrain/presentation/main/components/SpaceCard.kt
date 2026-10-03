package com.mhss.app.mybrain.presentation.main.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mhss.app.ui.Res
import com.mhss.app.ui.components.common.singleGradientBackground
import com.mhss.app.ui.notes_img
import com.mhss.app.ui.preview.BasePreview
import com.mhss.app.ui.theme.Blue
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import sv.lib.squircleshape.CornerSmoothing
import sv.lib.squircleshape.SquircleShape

@Composable
fun SpaceCard(
    title: String,
    image: DrawableResource,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = SquircleShape(40.dp, CornerSmoothing.Medium),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        )
    ) {
        Column(
            modifier = contentModifier
                .fillMaxWidth()
                .heightIn(min = 164.dp)
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Image(
                modifier = Modifier.size(48.dp),
                painter = painterResource(image),
                contentDescription = null
            )
            Spacer(Modifier.height(28.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview
@Composable
fun SpaceCardPreview() {
    BasePreview {
        Box(Modifier.size(175.dp)) {
            SpaceCard(
                title = "Notes",
                image = Res.drawable.notes_img,
                contentModifier = Modifier.singleGradientBackground(
                    gradientColor = Blue,
                    background = MaterialTheme.colorScheme.surfaceContainerLow,
                    backgroundAlpha = 0.5f,
                )
            )
        }
    }
}

@Preview
@Composable
fun SpaceCardPreviewDark() {
    BasePreview(darkTheme = true) {
        Box(Modifier.size(175.dp)) {
            SpaceCard(
                title = "Notes",
                image = Res.drawable.notes_img,
                contentModifier = Modifier.singleGradientBackground(
                    gradientColor = Blue,
                    background = MaterialTheme.colorScheme.surfaceContainerLow,
                    backgroundAlpha = 0.5f,
                )
            )
        }
    }
}