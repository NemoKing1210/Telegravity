package io.github.telegravity.core.designsystem.component

import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import io.github.telegravity.core.designsystem.theme.GravityDimens

private val itemEnter = tween<Float>(GravityDimens.motionStandardMs)
private val itemExit = tween<Float>(GravityDimens.motionFastMs)
private val itemPlacement = tween<IntOffset>(GravityDimens.motionStandardMs)

/** Callers keep stable item keys so placement and focus follow the same item. */
fun LazyItemScope.gravityItemMotion(enabled: Boolean): Modifier =
    if (enabled) Modifier.animateItem(itemEnter, itemPlacement, itemExit) else Modifier

fun LazyGridItemScope.gravityItemMotion(enabled: Boolean): Modifier =
    if (enabled) Modifier.animateItem(itemEnter, itemPlacement, itemExit) else Modifier
