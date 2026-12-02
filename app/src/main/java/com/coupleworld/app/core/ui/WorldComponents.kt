package com.coupleworld.app.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.data.model.DiaryEntryUiState
import com.coupleworld.app.data.model.MainTab
import com.coupleworld.app.data.model.Mood
import kotlinx.coroutines.delay

@Composable
fun WorldCard(
    modifier: Modifier = Modifier,
    containerColor: Color = WorldColors.Cream,
    borderColor: Color = WorldColors.CardBorder,
    cornerRadius: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "cardPressScale",
    )
    val shape = RoundedCornerShape(cornerRadius)
    val ledgeColor = lerp(borderColor, Color(0xFF8F846E), 0.28f)

    Box(
        modifier = modifier
            .scale(scale)
            .clayShadow(
                color = Color(0xFF3A3528),
                cornerRadius = cornerRadius,
                blurRadius = if (pressed) 6.dp else 12.dp,
                offsetY = if (pressed) 2.dp else 5.dp,
                alpha = if (pressed) 0.06f else 0.10f,
            )
            .clip(shape)
            .background(ledgeColor)
            .padding(bottom = if (pressed) 1.5.dp else 3.dp)
            .clip(shape)
            .background(containerColor)
            .border(1.3.dp, borderColor, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                } else {
                    Modifier
                },
            ),
    ) {
        Column(content = content)
    }
}

@Composable
fun WorldTopBar(
    title: String,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = WorldColors.SageDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WorldColors.Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

@Composable
fun WorldBackTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WorldCircleIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "返回",
            onClick = onBack,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = WorldColors.SageDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = WorldColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

@Composable
fun WorldCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = WorldColors.SageDark,
    containerColor: Color = WorldColors.Cream,
    showDot: Boolean = false,
    glyph: WorldGlyph? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, label = "circleBtnScale")

    Box(
        modifier = Modifier
            .size(42.dp)
            .scale(scale)
            .clayShadow(
                color = Color(0xFF2B2D24),
                cornerRadius = 21.dp,
                blurRadius = 10.dp,
                offsetY = 3.dp,
                alpha = 0.08f,
            )
            .clip(CircleShape)
            .background(containerColor)
            .border(0.85.dp, WorldColors.CardBorder.copy(alpha = 0.85f), CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        if (glyph != null) {
            WorldDuotoneGlyph(glyph = glyph, tint = tint, size = 20.dp)
        } else {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        }
        if (showDot) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 9.dp, end = 9.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(WorldColors.Cream)
                    .padding(1.dp)
                    .clip(CircleShape)
                    .background(WorldColors.Pink),
            )
        }
    }
}

@Composable
fun WorldIconBadge(
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    glyph: WorldGlyph? = null,
) {
    val corner = size * 0.34f
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(containerColor)
            .border(1.2.dp, tint.copy(alpha = 0.24f), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (glyph != null) {
            WorldDuotoneGlyph(glyph = glyph, tint = tint, size = (iconSize * 1.25f).coerceAtMost(size * 0.72f))
        } else {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
fun WorldAvatar(
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    size: Dp = 44.dp,
    borderColor: Color = WorldColors.CardBorder,
    online: Boolean? = null,
) {
    Box(modifier = Modifier.size(size)) {
        Image(
            painter = painterResource(drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(1.5.dp, Color.White, CircleShape)
                .padding(1.5.dp)
                .clip(CircleShape)
                .border(1.dp, borderColor.copy(alpha = 0.55f), CircleShape),
        )
        if (online != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(WorldColors.Cream)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(if (online) WorldColors.Sage else WorldColors.Muted),
            )
        }
    }
}

@Composable
fun WorldSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = WorldColors.SageDark,
            fontWeight = FontWeight.Bold,
        )
        if (actionLabel != null && onAction != null) {
            Surface(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                color = WorldColors.SageLight,
                border = BorderStroke(0.75.dp, WorldColors.SageBorder),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = WorldColors.SageDark,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
    }
}

/**
 * Cozy storybook tactile matte button (Finch / Nintendo style) with a crisp
 * matte paper-step underside and zero glossy plastic sheen.
 */
@Composable
fun WorldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = WorldColors.Sage,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "primaryBtnScale",
    )
    val shape = RoundedCornerShape(18.dp)
    val faceColor = if (enabled) containerColor else WorldColors.SurfaceSoft
    val stepColor = if (enabled) lerp(containerColor, Color.Black, 0.24f) else WorldColors.CardBorder

    Box(
        modifier = modifier
            .height(54.dp)
            .scale(scale)
            .clayShadow(
                color = if (enabled) containerColor else Color(0xFF3A3528),
                cornerRadius = 18.dp,
                blurRadius = if (pressed) 6.dp else 12.dp,
                offsetY = if (pressed) 2.dp else 5.dp,
                alpha = if (enabled) 0.18f else 0.05f,
            )
            .clip(shape)
            .background(stepColor)
            .padding(bottom = if (enabled && pressed) 1.dp else 3.5.dp)
            .clip(shape)
            .background(faceColor)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) Color.White else WorldColors.Muted,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (enabled) Color.White else WorldColors.Muted,
            )
        }
    }
}

@Composable
fun WorldSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "secondaryBtnScale",
    )
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .height(54.dp)
            .scale(scale)
            .clip(shape)
            .background(Color(0xFFD7CEBC))
            .padding(bottom = if (enabled && pressed) 1.dp else 3.dp)
            .clip(shape)
            .background(WorldColors.Cream)
            .border(1.3.dp, WorldColors.CardBorder, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) WorldColors.SageDark else WorldColors.Muted,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) WorldColors.SageDark else WorldColors.Muted,
            )
        }
    }
}

@Composable
fun WorldSegmentedToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val outerShape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(WorldColors.SurfaceSoft)
            .border(0.75.dp, WorldColors.CardBorder.copy(alpha = 0.7f), outerShape)
            .padding(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEachIndexed { index, label ->
                val active = index == selectedIndex
                val innerShape = RoundedCornerShape(11.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .then(
                            if (active) {
                                Modifier
                                    .clayShadow(
                                        color = Color(0xFF2B2D24),
                                        cornerRadius = 11.dp,
                                        blurRadius = 6.dp,
                                        offsetY = 2.dp,
                                        alpha = 0.08f,
                                    )
                                    .clip(innerShape)
                                    .background(WorldColors.Cream)
                                    .border(0.75.dp, WorldColors.CardBorder.copy(alpha = 0.6f), innerShape)
                            } else {
                                Modifier.clip(innerShape)
                            },
                        )
                        .clickable { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) WorldColors.SageDark else WorldColors.Muted,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
fun <T> WorldFilterRow(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { item ->
            val active = item == selected
            val shape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .clip(shape)
                    .background(if (active) WorldColors.SageDark else WorldColors.Cream)
                    .border(
                        width = 0.85.dp,
                        color = if (active) WorldColors.SageDark else WorldColors.CardBorder,
                        shape = shape,
                    )
                    .clickable { onSelect(item) }
                    .padding(horizontal = 15.dp, vertical = 8.dp),
            ) {
                Text(
                    text = labelOf(item),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (active) Color.White else WorldColors.Muted,
                )
            }
        }
    }
}

/**
 * Clean matte linear progress bar — zero specular plastic highlights.
 */
@Composable
fun ClayProgressBar(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val r = size.height / 2f
        drawRoundRect(
            color = trackColor,
            cornerRadius = CornerRadius(r, r),
        )
        val fillW = (size.width * clamped).coerceAtLeast(size.height)
        if (clamped > 0f) {
            drawRoundRect(
                color = color,
                size = Size(fillW, size.height),
                cornerRadius = CornerRadius(r, r),
            )
        }
    }
}

@Composable
fun MoodSelector(
    selected: Mood,
    onSelect: (Mood) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Mood.entries.forEach { mood ->
            val active = mood == selected
            val scale by animateFloatAsState(
                targetValue = if (active) 1.03f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "moodScale",
            )
            val accent = moodAccentColor(mood)
            val tintBg = moodTintContainer(mood)
            val shape = RoundedCornerShape(16.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .scale(scale)
                    .then(
                        if (active) {
                            Modifier.clayShadow(
                                color = accent,
                                cornerRadius = 16.dp,
                                blurRadius = 10.dp,
                                offsetY = 4.dp,
                                alpha = 0.14f,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clip(shape)
                    .background(if (active) tintBg.copy(alpha = 0.72f) else WorldColors.SurfaceSoft.copy(alpha = 0.45f))
                    .border(
                        width = if (active) 1.4.dp else 0.75.dp,
                        color = if (active) accent.copy(alpha = 0.85f) else WorldColors.CardBorder.copy(alpha = 0.65f),
                        shape = shape,
                    )
                    .clickable { onSelect(mood) }
                    .semantics {
                        this.selected = active
                        this.role = Role.RadioButton
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MoodClayIcon(mood = mood, size = 34.dp)
                    Text(
                        text = mood.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) WorldColors.Ink else WorldColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun DiarySceneHero(modifier: Modifier = Modifier) {
    var tapped by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (tapped) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "diaryHeroScale",
    )
    LaunchedEffect(tapped) {
        if (tapped) {
            delay(180)
            tapped = false
        }
    }
    WorldCard(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .semantics { contentDescription = "翻一页" },
        containerColor = WorldColors.SageCard,
        borderColor = WorldColors.SageBorder,
        cornerRadius = 24.dp,
        onClick = { tapped = true },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(com.coupleworld.app.R.drawable.hero_diary),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Transparent, Color(0xFF1F261E).copy(alpha = 0.16f)),
                        ),
                    ),
            )
            WorldTagPill(
                text = "轻点翻一页",
                containerColor = WorldColors.Cream.copy(alpha = 0.94f),
                contentColor = WorldColors.SageDark,
                icon = Icons.Rounded.AutoAwesome,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, bottom = 12.dp),
            )
        }
    }
}

@Composable
fun DiaryEntryCard(
    entry: DiaryEntryUiState,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    WorldCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(moodTintContainer(entry.mood))
                    .border(0.75.dp, moodAccentColor(entry.mood).copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                MoodClayIcon(mood = entry.mood, size = 32.dp)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = entry.mood.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = WorldColors.Sage,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = entry.time,
                        style = MaterialTheme.typography.bodySmall,
                        color = WorldColors.Muted,
                    )
                }
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = WorldColors.Ink,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = entry.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WorldColors.Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                entry.mediaLabel?.let { media ->
                    val mediaIcon = if (media.contains("语音")) Icons.Rounded.Mic else Icons.Rounded.Photo
                    WorldTagPill(
                        text = media,
                        containerColor = WorldColors.PinkLight,
                        contentColor = WorldColors.PinkDark,
                        icon = mediaIcon,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun LoveBurst(
    burstKey: Int,
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(burstKey) {
        if (burstKey > 0) {
            visible = true
            delay(520)
            visible = false
        }
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn() + scaleIn(initialScale = 0.88f),
        exit = fadeOut() + scaleOut(targetScale = 0.94f),
    ) {
        Box(
            modifier = Modifier
                .clayShadow(
                    color = WorldColors.PinkDark,
                    cornerRadius = 24.dp,
                    blurRadius = 14.dp,
                    offsetY = 5.dp,
                    alpha = 0.22f,
                )
                .clip(RoundedCornerShape(50))
                .background(WorldColors.PinkDark)
                .padding(horizontal = 18.dp, vertical = 10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text(
                    text = "已把想念送给 TA",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun WorldEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") @DrawableRes spriteRes: Int? = null,
) {
    WorldCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = WorldColors.Cream,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WorldIconBadge(
                icon = icon,
                tint = WorldColors.Sage,
                containerColor = WorldColors.SageLight,
                size = 52.dp,
                iconSize = 24.dp,
            )
            Text(title, style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = WorldColors.Muted)
        }
    }
}

/**
 * Refined floating porcelain navigation dock with bespoke duotone icons
 * and subtle botanical pill indicator — zero plastic bevels.
 */
@Composable
fun WorldBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
) {
    val dockShape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clayShadow(
                    color = Color(0xFF3A3528),
                    cornerRadius = 26.dp,
                    blurRadius = 16.dp,
                    offsetY = 6.dp,
                    alpha = 0.14f,
                )
                .clip(dockShape)
                .background(Color(0xFFD5CCB8))
                .padding(bottom = 3.dp)
                .clip(dockShape)
                .background(WorldColors.Cream)
                .border(1.2.dp, WorldColors.CardBorder, dockShape)
                .padding(horizontal = 8.dp, vertical = 7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainTab.entries.forEach { tab ->
                    val active = tab == selected
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelect(tab) }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) WorldColors.SageLight else Color.Transparent)
                                .then(
                                    if (active) {
                                        Modifier.border(1.dp, WorldColors.SageBorder, RoundedCornerShape(50))
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(horizontal = 13.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            WorldNavIcon(
                                tab = tab,
                                active = active,
                                tint = if (active) WorldColors.Sage else WorldColors.Muted,
                                size = 23.dp,
                            )
                        }
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (active) WorldColors.SageDark else WorldColors.Muted,
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-bleed editorial artwork container with hairline inner frame and subtle vignette.
 * Intentionally omits pasted floating sticker sprites to preserve artwork elegance.
 */
@Composable
fun HeroBannerCard(
    @DrawableRes imageRes: Int,
    modifier: Modifier = Modifier,
    height: Dp = 208.dp,
    scrimColor: Color = Color(0xFF1F261E).copy(alpha = 0.22f),
    @Suppress("UNUSED_PARAMETER") @DrawableRes floatingSpriteRes: Int? = null,
    @Suppress("UNUSED_PARAMETER") spriteSize: Dp = 64.dp,
    onClick: (() -> Unit)? = null,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "heroPressScale",
    )
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .scale(scale)
            .clayShadow(
                color = Color(0xFF23291E),
                cornerRadius = 24.dp,
                blurRadius = 18.dp,
                offsetY = 8.dp,
                alpha = 0.14f,
            )
            .clip(shape)
            .background(WorldColors.SageCard)
            .border(0.85.dp, Color.White.copy(alpha = 0.65f), shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                } else {
                    Modifier
                },
            ),
    ) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Transparent, scrimColor),
                    ),
                ),
        )
        overlay()
    }
}

@Composable
fun WorldTagPill(
    text: String,
    containerColor: Color = WorldColors.SageLight,
    contentColor: Color = WorldColors.SageDark,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .border(0.75.dp, contentColor.copy(alpha = 0.12f), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(13.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Suppress("unused")
internal val WorldSparkleIcon: ImageVector = Icons.Rounded.AutoAwesome
