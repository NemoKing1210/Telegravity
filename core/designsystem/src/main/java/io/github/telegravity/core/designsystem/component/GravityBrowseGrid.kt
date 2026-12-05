package io.github.telegravity.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravityLayout
import kotlin.math.floor

/** A leading-aligned grid whose columns follow its measured pane width. */
@Composable
fun GravityBrowseGrid(
    state: LazyGridState,
    modifier: Modifier = Modifier,
    maxColumns: Int = GravityLayout.MAX_GRID_COLUMNS,
    fullWidthRows: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(GravityDimens.cardGutter),
    content: LazyGridScope.(columns: Int) -> Unit
) {
    val widthCap = if (fullWidthRows) Dp.Infinity else GravityLayout.MAX_GRID_WIDTH_DP.dp
    BoxWithConstraints(Modifier.widthIn(max = widthCap)) {
        val fontScale = LocalDensity.current.fontScale
        val columns = GravityLayout.mediaColumns(floor(maxWidth.value).toInt(), fontScale).coerceAtMost(maxColumns)
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = state,
            modifier = modifier,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(GravityDimens.cardGutter),
            verticalArrangement = verticalArrangement
        ) {
            content(columns)
        }
    }
}
