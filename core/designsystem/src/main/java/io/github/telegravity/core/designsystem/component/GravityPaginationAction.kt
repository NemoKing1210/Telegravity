package io.github.telegravity.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityShapes
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.isGravityMotionEnabled

/** Paging keeps one stable focus target while an active request is in flight. */
@Composable
fun GravityPaginationAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    retry: Boolean = false,
    supportingText: String? = null
) {
    GravityCard(
        onClick = { if (!loading) onClick() },
        modifier = modifier,
        outline = GravityColors.AccentMuted
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(32.dp).background(GravityColors.SelectedSurface, GravityShapes.compact),
                contentAlignment = Alignment.Center
            ) {
                if (loading && isGravityMotionEnabled()) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = GravityColors.Accent, strokeWidth = 2.dp)
                } else {
                    Icon(
                        painter = painterResource(
                            when {
                                loading -> R.drawable.gravity_ic_clock
                                retry -> R.drawable.gravity_ic_retry
                                else -> R.drawable.gravity_ic_add
                            }
                        ),
                        contentDescription = null,
                        tint = GravityColors.Accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column {
                Text(label, style = MaterialTheme.typography.labelLarge, color = GravityColors.TextPrimary)
                supportingText?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = GravityColors.Warning)
                }
            }
        }
    }
}
