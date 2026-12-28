package com.tap.counter

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private val AboutBadgeSize = 120.dp
private val AboutDomeRadius = 72.dp
private val AboutFilletRadius = 14.dp
private val AboutSheetCorner = 38.dp

private data class AboutRowPalette(
    val card: Color,
    val cardPressed: Color,
    val chip: Color,
    val content: Color,
    val contentPressed: Color,
    val icon: Color
)

private fun aboutPalette(hue: Float, dark: Boolean): AboutRowPalette =
    if (dark) {
        AboutRowPalette(
            toneAt(hue, 0.55f, 0.085f),
            toneAt(hue, 0.70f, 0.17f),
            toneAt(hue, 0.65f, 0.20f),
            toneAt(hue, 0.20f, 0.78f),
            toneAt(hue, 0.12f, 0.90f),
            toneAt(hue, 0.25f, 0.80f)
        )
    } else {
        AboutRowPalette(
            toneAt(hue, 0.22f, 0.68f),
            toneAt(hue, 0.60f, 0.10f),
            toneAt(hue, 0.34f, 0.48f),
            toneAt(hue, 0.60f, 0.03f),
            toneAt(hue, 0.08f, 0.94f),
            toneAt(hue, 0.65f, 0.03f)
        )
    }

private fun aboutPalettes(colors: ColorScheme, dark: Boolean): List<AboutRowPalette> {
    val primaryHue = hueOf(colors.primary)
    return List(4) { aboutPalette((primaryHue + it * 45f) % 360f, dark) }
}

private fun DrawScope.drawGlow(phase: Float, colors: List<Color>, alpha: Float) {
    val turn = phase * 2f * PI.toFloat()
    val radius = maxOf(size.width, size.height) * 0.5f
    colors.forEachIndexed { index, color ->
        val angle = turn + index * (2f * PI.toFloat() / colors.size)
        val center = Offset(
            x = size.width * (0.5f + 0.34f * cos(angle)),
            y = size.height * (0.45f + 0.30f * sin(angle * 2f + index))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }
}

private data class AboutAccent(val tint: Color, val on: Color)

private fun aboutAccents(palettes: List<AboutRowPalette>): List<AboutAccent> =
    palettes.map { AboutAccent(it.card, it.content) }

private fun shiftAccent(from: AboutAccent, to: AboutAccent, fraction: Float): Color {
    val a = FloatArray(3)
    val b = FloatArray(3)
    android.graphics.Color.colorToHSV(from.tint.toArgb(), a)
    android.graphics.Color.colorToHSV(to.tint.toArgb(), b)
    var delta = b[0] - a[0]
    if (delta > 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    val hue = (a[0] + delta * fraction + 360f) % 360f
    val saturation = a[1] + (b[1] - a[1]) * fraction
    val brightness = a[2] + (b[2] - a[2]) * fraction
    return Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness)))
}

private class AboutChipShape(
    private val lobes: Int,
    private val depth: Float,
    private val morph: Float
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val radius = minOf(size.width, size.height) / 2f
        val scallop = depth * (1f - morph)
        val squareness = 2.0 + (6.0 * morph)
        val step = 0.04
        var angle = 0.0
        var isFirst = true

        while (angle <= 2 * PI) {
            val c = cos(angle)
            val s = sin(angle)
            val box = 1.0 / (abs(c).pow(squareness) + abs(s).pow(squareness)).pow(1.0 / squareness)
            val r = (radius * (1.0 - scallop + scallop * sin(lobes * angle)) * box).toFloat()
            val px = centerX + r * c.toFloat()
            val py = centerY + r * s.toFloat()
            if (isFirst) {
                path.moveTo(px, py)
                isFirst = false
            } else {
                path.lineTo(px, py)
            }
            angle += step
        }
        path.close()
        return Outline.Generic(path)
    }
}

private class AboutSheetShape(
    private val domeRadius: Dp,
    private val filletRadius: Dp,
    private val cornerRadius: Dp
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        with(density) {
            val dome = domeRadius.toPx()
            val fillet = filletRadius.toPx()
            val corner = cornerRadius.toPx()
            val width = size.width
            val height = size.height
            val centerX = width / 2f
            val reach = sqrt(dome * dome + 2f * dome * fillet)
            val tilt = atan2(fillet, reach)
            val tiltDegrees = tilt * 180f / PI.toFloat()
            val path = Path().apply {
                moveTo(corner, dome)
                lineTo(centerX - reach, dome)
                arcTo(Rect(centerX - reach - fillet, dome - 2f * fillet, centerX - reach + fillet, dome), 90f, tiltDegrees - 90f, false)
                arcTo(Rect(centerX - dome, 0f, centerX + dome, dome * 2f), 180f + tiltDegrees, 180f - 2f * tiltDegrees, false)
                arcTo(Rect(centerX + reach - fillet, dome - 2f * fillet, centerX + reach + fillet, dome), 180f - tiltDegrees, tiltDegrees - 90f, false)
                lineTo(width - corner, dome)
                arcTo(Rect(width - corner * 2, dome, width, dome + corner * 2), 270f, 90f, false)
                lineTo(width, height - corner)
                arcTo(Rect(width - corner * 2, height - corner * 2, width, height), 0f, 90f, false)
                lineTo(corner, height)
                arcTo(Rect(0f, height - corner * 2, corner * 2, height), 90f, 90f, false)
                lineTo(0f, dome + corner)
                arcTo(Rect(0f, dome, corner * 2, dome + corner * 2), 180f, 90f, false)
                close()
            }
            return Outline.Generic(path)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onGitHubClick: () -> Unit
) {
    val scrollState = rememberScrollState()
    val colors = MaterialTheme.colorScheme

    val infiniteTransition = rememberInfiniteTransition(label = "BadgePulse")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseProgress"
    )
    val glow by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(18000, easing = LinearEasing)),
        label = "GlowPhase"
    )

    var currentRotation by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastTime = withFrameNanos { it }
        while (true) {
            val currentTime = withFrameNanos { it }
            val deltaMs = (currentTime - lastTime) / 1_000_000f
            lastTime = currentTime

            val speedMultiplier = sin(progress * PI).toFloat()
            val speed = 0.03f + (1.5f * speedMultiplier)

            currentRotation += speed * deltaMs
        }
    }

    val badgePath = remember { Path() }
    val isDark = colors.surface.luminance() < 0.5f
    val palettes = remember(colors, isDark) { aboutPalettes(colors, isDark) }
    val accents = remember(palettes) { aboutAccents(palettes) }
    val glowColors = remember(palettes) { palettes.map { it.chip } }
    val glowAlpha = if (isDark) 0.30f else 0.36f
    val accentIndex = remember { mutableIntStateOf(0) }
    val accentShift = remember { Animatable(0f) }
    val accentShiftStep = remember { derivedStateOf { (accentShift.value * 24f).toInt() } }

    LaunchedEffect(accents) {
        while (true) {
            accentShift.animateTo(1f, tween(9000, easing = LinearEasing))
            accentIndex.intValue = (accentIndex.intValue + 1) % accents.size
            accentShift.snapTo(0f)
            delay(5000)
        }
    }

    Scaffold(
        containerColor = colors.background,
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "ABOUT",
                        fontFamily = TTRoundsFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        color = colors.onBackground
                    )
                },
                navigationIcon = {
                    BackIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Navigate Back",
                        onClick = onBack
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = colors.background.copy(alpha = 0.9f)
                )
            )
        }
    ) { paddingValues ->
        val sheetColor = colors.surfaceContainerLow
        val sheetShape = remember { AboutSheetShape(domeRadius = AboutDomeRadius, filletRadius = AboutFilletRadius, cornerRadius = AboutSheetCorner) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(LocalConfiguration.current.screenHeightDp.dp * 0.05f))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(sheetShape)
                    .background(sheetColor)
                    .drawBehind { drawGlow(glow, glowColors, glowAlpha) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = AboutDomeRadius + AboutBadgeSize / 2 + 14.dp,
                            bottom = 22.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AboutNamePill(
                        accents = accents,
                        palettes = palettes,
                        index = { accentIndex.intValue },
                        shift = { accentShiftStep.value / 24f }
                    )

                    Spacer(Modifier.height(34.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        AboutRow(
                            icon = Icons.Rounded.TouchApp,
                            title = "Tap Counter",
                            supporting = "Fast & simple tap counter",
                            palette = palettes[0],
                            lobes = 10,
                            depth = 0.10f,
                            isFirst = true,
                            titleSize = 18.sp
                        )
                        AboutRow(
                            icon = Icons.Rounded.Info,
                            title = "Version",
                            supporting = "Current version",
                            palette = palettes[1],
                            trailingText = "v$APP_VERSION",
                            lobes = 8,
                            depth = 0.14f
                        )
                        AboutRow(
                            icon = Icons.Rounded.Policy,
                            title = "License",
                            supporting = "Apache 2.0",
                            palette = palettes[2],
                            lobes = 12,
                            depth = 0.09f
                        )
                        AboutRow(
                            icon = Icons.Rounded.Code,
                            title = "GitHub Repository",
                            supporting = "GitHub/@XuperUzer",
                            palette = palettes[3],
                            trailingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            lobes = 9,
                            depth = 0.13f,
                            isLast = true,
                            onClick = onGitHubClick
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = AboutDomeRadius - AboutBadgeSize / 2)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(AboutBadgeSize)
                                .graphicsLayer {
                                    scaleX = 0.9f + (0.20f * progress)
                                    scaleY = 0.9f + (0.20f * progress)
                                    rotationZ = currentRotation
                                }
                                .drawBehind {
                                    badgePath.rewind()
                                    val depth = 0.02f + (0.10f * progress)
                                    val petals = 15
                                    val centerX = size.width / 2f
                                    val centerY = size.height / 2f
                                    val radius = minOf(size.width, size.height) / 2f
                                    val step = 0.05
                                    var angle = 0.0
                                    val maxAngle = 2 * PI
                                    var isFirst = true

                                    while (angle <= maxAngle) {
                                        val r = radius * (1.0 - depth + depth * sin(petals * angle))
                                        val px = (centerX + r * cos(angle)).toFloat()
                                        val py = (centerY + r * sin(angle)).toFloat()

                                        if (isFirst) {
                                            badgePath.moveTo(px, py)
                                            isFirst = false
                                        } else {
                                            badgePath.lineTo(px, py)
                                        }
                                        angle += step
                                    }
                                    badgePath.close()
                                    val current = accentIndex.intValue % accents.size
                                    val nextAccent = (current + 1) % accents.size
                                    drawPath(path = badgePath, color = shiftAccent(accents[current], accents[nextAccent], accentShift.value))
                                }
                        )

                        val (dpInteraction, isDpPressed) = rememberPressState()
                        val dpRadius by animateDpAsState(if (isDpPressed) 20.dp else 44.dp, BouncySpring, label = "dpRadius")

                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(dpRadius))
                                .background(colors.surfaceVariant)
                                .clickable(interactionSource = dpInteraction, indication = null, onClick = {})
                                .drawWithContent {
                                    drawContent()
                                    val current = accentIndex.intValue % accents.size
                                    val nextAccent = (current + 1) % accents.size
                                    drawRoundRect(
                                        color = lerp(palettes[current].content, palettes[nextAccent].content, accentShift.value),
                                        cornerRadius = CornerRadius(dpRadius.toPx()),
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.dev_dp),
                                contentDescription = "Developer Profile",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(dpRadius))
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AboutRow(
    icon: ImageVector,
    title: String,
    supporting: String,
    palette: AboutRowPalette,
    lobes: Int,
    depth: Float,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
    trailingIcon: ImageVector? = null,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    titleSize: TextUnit = 16.sp,
    onClick: (() -> Unit)? = null
) {
    val (interactionSource, isPressed) = rememberPressState()

    val morph by animateFloatAsState(if (isPressed) 1f else 0f, BouncyFloatSpring, label = "rowMorph")
    val cardColor by animateColorAsState(if (isPressed) palette.cardPressed else palette.card, ColorTween, label = "cardColor")
    val contentColor by animateColorAsState(if (isPressed) palette.contentPressed else palette.content, ColorTween, label = "contentColor")
    val iconColor by animateColorAsState(if (isPressed) palette.cardPressed else palette.icon, ColorTween, label = "iconColor")
    val chipColor by animateColorAsState(if (isPressed) palette.contentPressed else palette.chip, ColorTween, label = "chipColor")

    val (baseTop, baseBottom) = cornerFor(if (isFirst && isLast) ItemPosition.Single else if (isFirst) ItemPosition.Top else if (isLast) ItemPosition.Bottom else ItemPosition.Middle)
    val topCorner = baseTop + ((16.dp - baseTop) * morph)
    val bottomCorner = baseBottom + ((16.dp - baseBottom) * morph)
    val rowShape = RoundedCornerShape(topStart = topCorner, topEnd = topCorner, bottomStart = bottomCorner, bottomEnd = bottomCorner)
    val chipShape = remember(lobes, depth, morph) { AboutChipShape(lobes = lobes, depth = depth, morph = morph) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(cardColor)
            .clickable(interactionSource = interactionSource, indication = null) { onClick?.invoke() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(chipShape)
                .background(chipColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = TTRoundsFont,
                fontWeight = FontWeight.Black,
                fontSize = titleSize,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = supporting,
                fontFamily = TTRoundsFont,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = contentColor.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingText != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = trailingText,
                fontFamily = TTRoundsFont,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
        if (trailingIcon != null) {
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun AboutNamePill(
    accents: List<AboutAccent>,
    palettes: List<AboutRowPalette>,
    index: () -> Int,
    shift: () -> Float
) {
    val (interactionSource, isPressed) = rememberPressState()
    val radius by animateDpAsState(if (isPressed) 8.dp else 16.dp, BouncySpring, label = "nameRadius")

    val current = index() % accents.size
    val next = (current + 1) % accents.size
    val progress = shift()
    val bg = if (isPressed) palettes[current].cardPressed else shiftAccent(accents[current], accents[next], progress)
    val fg = if (isPressed) palettes[current].contentPressed else lerp(accents[current].on, accents[next].on, progress)

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(radius))
            .background(bg)
            .clickable(interactionSource = interactionSource, indication = null, onClick = {})
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "NIRAJ SHARMA",
                fontFamily = TTRoundsFont,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                letterSpacing = 0.6.sp,
                color = fg
            )
        }
    }
}
