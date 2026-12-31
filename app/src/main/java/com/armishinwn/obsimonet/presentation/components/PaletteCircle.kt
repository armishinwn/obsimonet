package com.armishinwn.obsimonet.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.armishinwn.obsimonet.engine.PALETTE_TONES
import palettes.TonalPalette

@Composable
fun TonalPaletteStrips(
    palettes: List<Pair<String, TonalPalette>>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        palettes.forEach { (label, palette) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(26.dp),
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp)),
                ) {
                    PALETTE_TONES.forEach { tone ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .background(Color(palette.tone(tone).toLong() or 0xFF000000L))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LabeledPaletteCircle(
    topColor: Color,
    bottomLeftColor: Color,
    bottomRightColor: Color,
    label: String = "",
    isSelected: Boolean = false,
    circleSize: Dp = 52.dp,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .width(62.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(onClick?.let { Modifier.combinedClickable(onClick = it) } ?: Modifier)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PaletteCircle(
            topColor = topColor,
            bottomLeftColor = bottomLeftColor,
            bottomRightColor = bottomRightColor,
            circleSize = circleSize,
            isSelected = isSelected,
        )
        if (label.isNotEmpty()) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SimpleColorCircle(
    argb: Int,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(argb))
            .then(if (onClick != null) Modifier.combinedClickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f)),
            )
            Icon(
                modifier = Modifier.size(size * 0.5f),
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = Color.White,
            )
        }
    }
}

@Composable
fun PaletteCircle(
    topColor: Color,
    bottomLeftColor: Color,
    bottomRightColor: Color,
    modifier: Modifier = Modifier,
    circleSize: Dp = 52.dp,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val dividerColor = MaterialTheme.colorScheme.surface
    Box(
        modifier = modifier
            .size(circleSize)
            .clip(CircleShape)
            .animateContentSize()
            .then(
                if (onClick != null || onLongClick != null) {
                    Modifier.combinedClickable(onClick = onClick ?: {}, onLongClick = onLongClick)
                } else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArc(color = topColor, startAngle = 180f, sweepAngle = 180f, useCenter = true)
            drawArc(color = bottomLeftColor, startAngle = 90f, sweepAngle = 90f, useCenter = true)
            drawArc(color = bottomRightColor, startAngle = 0f, sweepAngle = 90f, useCenter = true)
            val r = size.minDimension / 2f
            val strokeWidth = 2.dp.toPx()
            drawLine(dividerColor, center, Offset(center.x + r, center.y), strokeWidth)
            drawLine(dividerColor, center, Offset(center.x, center.y + r), strokeWidth)
            drawLine(dividerColor, center, Offset(center.x - r, center.y), strokeWidth)
        }
        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f)),
            )
            Icon(
                modifier = Modifier.size(circleSize * 0.48f),
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = Color.White,
            )
        }
    }
}
