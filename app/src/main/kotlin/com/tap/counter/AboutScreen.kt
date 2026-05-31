package com.tap.counter

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val AboutBouncySpring = spring<Dp>(dampingRatio = 0.55f, stiffness = 800f)
private val AboutColorTween = tween<Color>(300)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onGitHubClick: () -> Unit
) {
    val scrollState = rememberScrollState()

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
    val primaryColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "ABOUT", 
                        fontFamily = TTRoundsFont,
                        fontWeight = FontWeight.Black, 
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    ) 
                },
                navigationIcon = {
                    val backInteraction = remember { MutableInteractionSource() }
                    val isBackPressed by backInteraction.collectIsPressedAsState()
                    val backRadius by animateDpAsState(if (isBackPressed) 12.dp else 20.dp, AboutBouncySpring, label = "backRadius")
                    val backBg by animateColorAsState(if (isBackPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer, AboutColorTween, label = "backBg")
                    val backTint by animateColorAsState(if (isBackPressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer, AboutColorTween, label = "backTint")

                    Box(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(40.dp)
                            .clip(RoundedCornerShape(backRadius))
                            .background(backBg)
                            .clickable(interactionSource = backInteraction, indication = null, onClick = onBack), 
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack, 
                            contentDescription = "Navigate Back", 
                            tint = backTint, 
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.9f)
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(LocalConfiguration.current.screenHeightDp.dp * 0.1f))

            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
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
                            drawPath(path = badgePath, color = primaryColor)
                        }
                )

                val dpInteraction = remember { MutableInteractionSource() }
                val isDpPressed by dpInteraction.collectIsPressedAsState()
                val dpRadius by animateDpAsState(if (isDpPressed) 20.dp else 44.dp, AboutBouncySpring, label = "dpRadius")
                
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(dpRadius))
                        .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(dpRadius))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(interactionSource = dpInteraction, indication = null, onClick = {}),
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

            Spacer(Modifier.height(18.dp))

            val nameInteraction = remember { MutableInteractionSource() }
            val isNamePressed by nameInteraction.collectIsPressedAsState()
            val nameRadius by animateDpAsState(if (isNamePressed) 8.dp else 16.dp, AboutBouncySpring, label = "nameRadius")
            val nameBg by animateColorAsState(if (isNamePressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, AboutColorTween, label = "nameBg")
            val nameTint by animateColorAsState(if (isNamePressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, AboutColorTween, label = "nameTint")

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(nameRadius))
                    .background(nameBg)
                    .clickable(interactionSource = nameInteraction, indication = null, onClick = {})
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "NIRAJ SHARMA",
                    fontFamily = TTRoundsFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = nameTint
                )
            }

            Spacer(Modifier.height(28.dp))

            val appInteraction = remember { MutableInteractionSource() }
            val isAppPressed by appInteraction.collectIsPressedAsState()
            val appRadius by animateDpAsState(if (isAppPressed) 14.dp else 28.dp, AboutBouncySpring, label = "appRadius")
            val appBg by animateColorAsState(if (isAppPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, AboutColorTween, label = "appBg")
            val appTint by animateColorAsState(if (isAppPressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, AboutColorTween, label = "appTint")
            val appInnerRadius by animateDpAsState(if (isAppPressed) 8.dp else 20.dp, AboutBouncySpring, label = "appInnerRadius")

            Box(
                modifier = Modifier
                    .wrapContentWidth()
                    .wrapContentHeight()
                    .clip(RoundedCornerShape(appRadius))
                    .background(appBg)
                    .clickable(interactionSource = appInteraction, indication = null, onClick = {})
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(appInnerRadius))
                            .background(if (isAppPressed) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.TouchApp, 
                            contentDescription = null, 
                            modifier = Modifier.size(24.dp), 
                            tint = if (isAppPressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "TAP COUNTER",
                        fontFamily = TTRoundsFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        color = appTint
                    )
                    Spacer(Modifier.width(8.dp)) 
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AboutActionPill(
                    icon = Icons.Filled.Info, 
                    title = "v$APP_VERSION", 
                    subtitle = "Current version",
                    bgColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.weight(1f)
                )
                
                AboutActionPill(
                    icon = Icons.Filled.VerifiedUser, 
                    title = "Apache 2.0",
                    subtitle = "License",
                    bgColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(18.dp))

            AboutActionPill(
                icon = Icons.Filled.Code,
                title = "GitHub/@XuperUzer",
                subtitle = "GitHub Repository",
                bgColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                isProminent = true,
                modifier = Modifier.fillMaxWidth(),
                onClick = onGitHubClick 
            )
            
            Spacer(Modifier.height(32.dp)) 
        }
    }
}

@Composable
fun AboutActionPill(
    title: String,
    subtitle: String,
    bgColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector,
    isProminent: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val iconBoxSize = if (isProminent) 48.dp else 36.dp
    val titleFontSize = if (isProminent) 16.sp else 14.sp
    val spacerWidth = if (isProminent) 18.dp else 12.dp

    val baseRadius = 32.dp
    val pressedRadius = 14.dp
    val currentRadius by animateDpAsState(if (isPressed) pressedRadius else baseRadius, AboutBouncySpring, label = "pillRadius")
    
    val baseIconRadius = iconBoxSize / 2
    val pressedIconRadius = 10.dp
    val currentIconRadius by animateDpAsState(if (isPressed) pressedIconRadius else baseIconRadius, AboutBouncySpring, label = "pillIconRadius")

    val actualBg by animateColorAsState(if (isPressed) contentColor else bgColor, AboutColorTween, label = "pillBg")
    val actualContentColor by animateColorAsState(if (isPressed) bgColor else contentColor, AboutColorTween, label = "pillContentColor")

    Box(
        modifier = modifier
            .heightIn(min = 65.dp) 
            .wrapContentHeight()
            .clip(RoundedCornerShape(currentRadius))
            .background(actualBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick ?: {} 
            )
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(iconBoxSize)
                    .clip(RoundedCornerShape(currentIconRadius))
                    .then(if (isProminent) Modifier else Modifier.background(actualContentColor.copy(alpha = 0.15f))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon, 
                    contentDescription = null, 
                    modifier = Modifier.size(24.dp), 
                    tint = actualContentColor.copy(alpha = 0.9f)
                )
            }
            Spacer(Modifier.width(spacerWidth))
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = title,
                    fontFamily = TTRoundsFont,
                    fontWeight = FontWeight.Black,
                    fontSize = titleFontSize, 
                    color = actualContentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontFamily = TTRoundsFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = actualContentColor.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
