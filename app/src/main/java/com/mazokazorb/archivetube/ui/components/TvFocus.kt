package com.mazokazorb.archivetube.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mazokazorb.archivetube.ui.theme.AppColors

fun Modifier.tvFocusHighlight(
    shape: Shape = RoundedCornerShape(12.dp),
    focusedBg: Color? = null,
    focusedBorder: Color? = null,
    borderWidth: Dp = 2.5.dp,
    scaleFactor: Float = 1.05f
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) scaleFactor else 1f,
        label = "tv_focus_scale"
    )
    val bgColor = if (isFocused) (focusedBg ?: AppColors.AccentBlue.copy(alpha = 0.25f)) else Color.Transparent
    val borderCol = focusedBorder ?: AppColors.AccentBlue

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .background(bgColor, shape)
        .then(
            if (isFocused) Modifier.border(borderWidth, borderCol, shape)
            else Modifier
        )
        .onFocusChanged { isFocused = it.isFocused }
}

@Composable
fun TvIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    baseBg: Color = Color.Transparent,
    focusedBg: Color? = null,
    focusedBorder: Color? = null,
    content: @Composable () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.1f else 1f,
        label = "tv_icon_scale"
    )
    val activeBg = focusedBg ?: AppColors.AccentBlue.copy(alpha = 0.35f)
    val activeBorder = focusedBorder ?: Color.White

    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(if (isFocused) activeBg else baseBg, shape)
            .then(
                if (isFocused) Modifier.border(2.5.dp, activeBorder, shape)
                else Modifier
            )
            .onFocusChanged { isFocused = it.isFocused },
        content = content
    )
}
