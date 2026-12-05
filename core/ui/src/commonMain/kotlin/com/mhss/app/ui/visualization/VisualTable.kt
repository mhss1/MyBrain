package com.mhss.app.ui.visualization

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mhss.app.visualization.VisualComponent

@Composable
internal fun VisualTable(component: VisualComponent, modifier: Modifier) {
    val stripeColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(VisualSpacing)) {
        VisualHeading(component.text)
        VisualTile(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                TableRow(
                    cells = component.labels,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                component.rows.forEachIndexed { index, row ->
                    TableRow(
                        cells = row,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = if (index % 2 == 0) Modifier.background(stripeColor) else Modifier
                    )
                }
            }
        }
    }
}

@Composable
private fun TableRow(
    cells: List<String>,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified
) {
    Row(modifier) {
        cells.forEach { cell ->
            Text(
                text = cell,
                modifier = Modifier
                    .width(TABLE_CELL_WIDTH.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                style = style,
                color = color
            )
        }
    }
}

private const val TABLE_CELL_WIDTH = 132
