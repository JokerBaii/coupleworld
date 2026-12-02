package com.coupleworld.app.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timeline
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
import com.coupleworld.app.R
import com.coupleworld.app.data.model.DiaryEntryUiState
import com.coupleworld.app.data.model.MainTab
import com.coupleworld.app.data.model.Mood
import kotlinx.coroutines.delay

@Composable
fun WorldCard(
    modifier: Modifier = Modifier,
    containerColor: Color = WorldColors.Cream,
    borderColor: Color = WorldColors.CardBorder,
    cornerRadius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "cardPressScale",
    )
    val shape = RoundedCornerShape(cornerRadius)
    val topColor = lerp(containerColor, Color.White, 0.28f)
    val bottomColor = lerp(containerColor, Color(0xFFE7DCC6), 0.18f)

    Box(
        modifier = modifier
            .scale(scale)
            .clayShadow(
                color = Color(0xFF7A7059),
                cornerRadius = cornerRadius,
                blurRadius = if (pressed) 10.dp else 18.dp,
                offsetY = if (pressed) 4.dp else 9.dp,
                alpha = if (pressed) 0.12f else 0.16f,
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .clayBevelOverlay(cornerRadius = cornerRadius, rimShadowColor = borderColor)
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
            .padding(top = 6.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
            .padding(top = 6.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WorldCircleIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "返回",
            onClick = onBack,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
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
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, label = "circleBtnScale")
    val top = lerp(containerColor, Color.White, 0.65f)
    val bottom = lerp(containerColor, Color(0xFFDCD3BE), 0.35f)

    Box(
        modifier = Modifier
            .size(44.dp)
            .scale(scale)
            .clayShadow(
                color = lerp(tint, Color(0xFF7D745F), 0.6f),
                cornerRadius = 22.dp,
                blurRadius = 12.dp,
                offsetY = 5.dp,
                alpha = 0.22f,
            )
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .clayBevelOverlay(cornerRadius = 22.dp)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        if (showDot) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 9.dp, end = 9.dp)
                    .size(8.dp)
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
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
) {
    val corner = size * 0.34f
    val top = lerp(containerColor, Color.White, 0.55f)
    val bottom = lerp(containerColor, tint, 0.14f)
    Box(
        modifier = modifier
            .size(size)
            .clayShadow(
                color = tint,
                cornerRadius = corner,
                blurRadius = 10.dp,
                offsetY = 4.dp,
                alpha = 0.18f,
            )
            .clip(RoundedCornerShape(corner))
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .clayBevelOverlay(cornerRadius = corner, highlightAlpha = 0.78f, rimShadowColor = tint.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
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
    Box(
        modifier = Modifier
            .size(size)
            .clayShadow(
                color = Color(0xFF6E6552),
                cornerRadius = size / 2,
                blurRadius = 10.dp,
                offsetY = 4.dp,
                alpha = 0.20f,
            ),
    ) {
        Image(
            painter = painterResource(drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(2.dp, Color.White, CircleShape)
                .padding(1.5.dp)
                .clip(CircleShape)
                .border(1.2.dp, borderColor.copy(alpha = 0.7f), CircleShape),
        )
        if (online != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(Color.White)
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
            fontWeight = FontWeight.ExtraBold,
        )
        if (actionLabel != null && onAction != null) {
            Surface(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                color = WorldColors.SageLight.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.8f)),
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
 * Tactile 3D pushable clay button with physical bottom lip and glossy top bevel.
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
    val pressOffset by animateDpAsState(if (enabled && pressed) 3.dp else 0.dp, label = "primaryBtnOffset")
    val shape = RoundedCornerShape(18.dp)

    val faceTop = if (enabled) lerp(containerColor, Color.White, 0.16f) else WorldColors.CardBorder
    val faceBottom = if (enabled) lerp(containerColor, Color.Black, 0.08f) else Color(0xFFDDD6C6)
    val baseLip = if (enabled) lerp(containerColor, Color.Black, 0.28f) else Color(0xFFC8C0AE)

    Box(
        modifier = modifier
            .height(56.dp)
            .clayShadow(
                color = if (enabled) containerColor else Color(0xFF8C8472),
                cornerRadius = 18.dp,
                blurRadius = if (pressed) 8.dp else 16.dp,
                offsetY = if (pressed) 4.dp else 8.dp,
                alpha = if (enabled) 0.28f else 0.10f,
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        // 3D bottom base lip
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 4.dp)
                .clip(shape)
                .background(baseLip),
        )
        // Raised glossy button face
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 4.dp)
                .offset(y = pressOffset)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(faceTop, faceBottom)))
                .clayBevelOverlay(cornerRadius = 18.dp, highlightAlpha = 0.45f, rimShadowColor = baseLip),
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
                        modifier = Modifier.size(19.dp),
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
    val pressOffset by animateDpAsState(if (enabled && pressed) 2.5.dp else 0.dp, label = "secondaryBtnOffset")
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .height(54.dp)
            .clayShadow(
                color = Color(0xFF7D745F),
                cornerRadius = 18.dp,
                blurRadius = if (pressed) 6.dp else 14.dp,
                offsetY = if (pressed) 3.dp else 6.dp,
                alpha = 0.14f,
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 3.dp)
                .clip(shape)
                .background(Color(0xFFD9D0BC)),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 3.dp)
                .offset(y = pressOffset)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF6F1E5))))
                .clayBevelOverlay(cornerRadius = 18.dp, highlightAlpha = 0.9f),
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
}

@Composable
fun WorldSegmentedToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFE4DEC9), Color(0xFFECE7D8))))
            .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .padding(5.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEachIndexed { index, label ->
                val active = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .then(
                            if (active) {
                                Modifier
                                    .clayShadow(
                                        color = Color(0xFF7A7059),
                                        cornerRadius = 14.dp,
                                        blurRadius = 10.dp,
                                        offsetY = 4.dp,
                                        alpha = 0.16f,
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF8F4EA))))
                                    .clayBevelOverlay(cornerRadius = 14.dp)
                            } else {
                                Modifier.clip(RoundedCornerShape(14.dp))
                            },
                        )
                        .clickable { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) WorldColors.SageDark else WorldColors.Muted,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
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
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items.forEach { item ->
            val active = item == selected
            Box(
                modifier = Modifier
                    .clayShadow(
                        color = if (active) WorldColors.Sage else Color(0xFF7D745F),
                        cornerRadius = 20.dp,
                        blurRadius = if (active) 12.dp else 8.dp,
                        offsetY = if (active) 5.dp else 3.dp,
                        alpha = if (active) 0.28f else 0.12f,
                    )
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (active) {
                            Brush.verticalGradient(listOf(Color(0xFF7EA766), Color(0xFF5D8549)))
                        } else {
                            Brush.verticalGradient(listOf(Color.White, Color(0xFFF5F0E3)))
                        },
                    )
                    .clayBevelOverlay(
                        cornerRadius = 20.dp,
                        highlightAlpha = if (active) 0.45f else 0.85f,
                    )
                    .clickable { onSelect(item) }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
                Text(
                    text = labelOf(item),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) Color.White else WorldColors.Muted,
                )
            }
        }
    }
}

/**
 * Recessed 3D clay groove progress bar with glossy pill fill.
 */
@Composable
fun ClayProgressBar(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val r = size.height / 2f
        // Recessed groove track
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    lerp(trackColor, Color.Black, 0.08f),
                    trackColor,
                    Color.White.copy(alpha = 0.65f),
                ),
            ),
            cornerRadius = CornerRadius(r, r),
        )
        val fillW = (size.width * clamped).coerceAtLeast(size.height)
        if (clamped > 0f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lerp(color, Color.White, 0.25f),
                        color,
                        lerp(color, Color.Black, 0.12f),
                    ),
                ),
                size = Size(fillW, size.height),
                cornerRadius = CornerRadius(r, r),
            )
            // Specular highlight stripe
            drawRoundRect(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(size.height * 0.28f, size.height * 0.16f),
                size = Size((fillW - size.height * 0.56f).coerceAtLeast(0f), size.height * 0.24f),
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
                targetValue = if (active) 1.05f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "moodScale",
            )
            val accent = moodAccentColor(mood)
            val tintBg = moodTintContainer(mood)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .scale(scale)
                    .clayShadow(
                        color = if (active) accent else Color(0xFF7D745F),
                        cornerRadius = 18.dp,
                        blurRadius = if (active) 14.dp else 8.dp,
                        offsetY = if (active) 6.dp else 3.dp,
                        alpha = if (active) 0.28f else 0.10f,
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (active) {
                            Brush.verticalGradient(listOf(Color.White, tintBg))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFFFDFBF6), Color(0xFFF3EEE2)))
                        },
                    )
                    .border(
                        width = if (active) 1.8.dp else 1.dp,
                        color = if (active) accent else Color.White.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(18.dp),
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
                    MoodClayIcon(mood = mood, size = 36.dp)
                    Text(
                        text = mood.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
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
        targetValue = if (tapped) 0.96f else 1f,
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
        cornerRadius = 28.dp,
        onClick = { tapped = true },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.hero_diary),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, WorldColors.SageDark.copy(alpha = 0.22f)),
                            startY = 90f,
                        ),
                    ),
            )
            Image(
                painter = painterResource(R.drawable.sprite_diary_book),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 6.dp)
                    .size(72.dp),
            )
            WorldTagPill(
                text = "轻点翻一页",
                containerColor = WorldColors.Cream.copy(alpha = 0.92f),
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
                    .size(48.dp)
                    .clayShadow(
                        color = moodAccentColor(entry.mood),
                        cornerRadius = 16.dp,
                        blurRadius = 10.dp,
                        offsetY = 4.dp,
                        alpha = 0.22f,
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color.White, moodTintContainer(entry.mood))))
                    .clayBevelOverlay(cornerRadius = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                MoodClayIcon(mood = entry.mood, size = 34.dp)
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
                        fontWeight = FontWeight.Bold,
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
        enter = fadeIn() + scaleIn(initialScale = 0.85f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f),
    ) {
        Box(
            modifier = Modifier
                .clayShadow(
                    color = WorldColors.PinkDark,
                    cornerRadius = 24.dp,
                    blurRadius = 16.dp,
                    offsetY = 6.dp,
                    alpha = 0.35f,
                )
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(listOf(WorldColors.Pink, WorldColors.PinkDark)))
                .clayBevelOverlay(cornerRadius = 24.dp, highlightAlpha = 0.45f)
                .padding(horizontal = 20.dp, vertical = 11.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(
                    text = "已把想念送给 TA",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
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
    @DrawableRes spriteRes: Int? = null,
) {
    WorldCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = WorldColors.Cream,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (spriteRes != null) {
                Image(
                    painter = painterResource(spriteRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(76.dp),
                )
            } else {
                WorldIconBadge(
                    icon = icon,
                    tint = WorldColors.Sage,
                    containerColor = WorldColors.SageLight,
                    size = 54.dp,
                    iconSize = 26.dp,
                )
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = WorldColors.Muted)
        }
    }
}

/**
 * Floating 3D clay dock navigation bar with raised sage active pill.
 */
@Composable
fun WorldBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
) {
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
                    color = Color(0xFF6B634E),
                    cornerRadius = 28.dp,
                    blurRadius = 20.dp,
                    offsetY = 8.dp,
                    alpha = 0.18f,
                )
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFFFFEFB), Color(0xFFF4EFE3))))
                .clayBevelOverlay(cornerRadius = 28.dp, highlightAlpha = 0.92f)
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainTab.entries.forEach { tab ->
                    val active = tab == selected
                    val icon = when (tab) {
                        MainTab.HOME -> Icons.Rounded.Home
                        MainTab.FOOTPRINT -> Icons.Rounded.Timeline
                        MainTab.MAP -> Icons.Rounded.LocationOn
                        MainTab.DIARY -> Icons.AutoMirrored.Rounded.MenuBook
                        MainTab.SETTINGS -> Icons.Rounded.Settings
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelect(tab) }
                            .padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (active) {
                                        Modifier
                                            .clayShadow(
                                                color = WorldColors.Sage,
                                                cornerRadius = 16.dp,
                                                blurRadius = 10.dp,
                                                offsetY = 3.dp,
                                                alpha = 0.30f,
                                            )
                                            .clip(RoundedCornerShape(50))
                                            .background(Brush.verticalGradient(listOf(Color(0xFF7DA665), Color(0xFF5D8549))))
                                            .clayBevelOverlay(cornerRadius = 16.dp, highlightAlpha = 0.4f)
                                    } else {
                                        Modifier.clip(RoundedCornerShape(50))
                                    },
                                )
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) Color.White else WorldColors.Muted,
                                modifier = Modifier.size(20.dp),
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

@Composable
fun HeroBannerCard(
    @DrawableRes imageRes: Int,
    modifier: Modifier = Modifier,
    height: Dp = 204.dp,
    scrimColor: Color = WorldColors.SageDark.copy(alpha = 0.24f),
    @DrawableRes floatingSpriteRes: Int? = null,
    spriteSize: Dp = 64.dp,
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
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .scale(scale)
            .clayShadow(
                color = Color(0xFF6B785A),
                cornerRadius = 30.dp,
                blurRadius = 22.dp,
                offsetY = 10.dp,
                alpha = 0.25f,
            )
            .clip(shape)
            .background(WorldColors.SageCard)
            .border(3.dp, Color.White.copy(alpha = 0.92f), shape)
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
                        colors = listOf(Color.Transparent, scrimColor),
                        startY = 110f,
                    ),
                ),
        )
        if (floatingSpriteRes != null) {
            Image(
                painter = painterResource(floatingSpriteRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 10.dp)
                    .size(spriteSize),
            )
        }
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
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Brush.verticalGradient(listOf(lerp(containerColor, Color.White, 0.35f), containerColor)))
            .border(1.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(50))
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
