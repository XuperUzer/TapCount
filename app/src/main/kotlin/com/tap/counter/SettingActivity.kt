package com.tap.counter

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class ItemPosition { Top, Middle, Bottom, Single }

@Composable
private fun SectionLabel(text: String) { Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp)) }

fun cornerFor(position: ItemPosition): Pair<Dp, Dp> = Pair(
    if (position == ItemPosition.Top || position == ItemPosition.Single) 24.dp else 4.dp,
    if (position == ItemPosition.Bottom || position == ItemPosition.Single) 24.dp else 4.dp
)

private enum class SettingsRow {
    TopSpacer, AppearanceTitle, AppearanceBlock, AmoledSpacer, AmoledRow, GapAfterAppearance,
    CountingTitle, MultiTapRow, SpacerAfterMultiTap, LoopModeRow, GapAfterCounting, ControlsTitle,
    VoiceCountRow, SpacerAfterVoice, VibrationRow, SpacerAfterVibration, VolumeKeysRow,
    SpacerAfterVolume, OtherTitle, ScreenAwakeRow, SpacerAfterScreenAwake, AboutRow
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit, 
    onAboutNavigate: () -> Unit,
    settings: AppSettings, 
    dataStore: DataStore<Preferences>, 
    highlight: String = "",
    isPreviewing: Boolean = false,
    onPreviewVoice: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    fun <T> editSetting(key: Preferences.Key<T>, value: T) {
        scope.launch { dataStore.edit { preferences -> preferences[key] = value } }
    }

    fun setMultiTap(enabled: Boolean) {
        scope.launch {
            dataStore.edit { prefs ->
                prefs[SettingsKeys.MULTI_TAP_ENABLED] = enabled
                if (enabled) prefs[SettingsKeys.LOOP_MODE] = false
            }
        }
    }

    fun setLoopMode(enabled: Boolean) {
        scope.launch {
            dataStore.edit { prefs ->
                prefs[SettingsKeys.LOOP_MODE] = enabled
                if (enabled) prefs[SettingsKeys.MULTI_TAP_ENABLED] = false
            }
        }
    }

    var showCustomLoopDialog by remember { mutableStateOf(false) }
    var showCustomMultiDialog by remember { mutableStateOf(false) }

    val darkTheme = when (settings.themeMode) { 0 -> true; 1 -> false; else -> isSystemInDarkTheme() }

    val multiTapItemIndex = SettingsRow.MultiTapRow.ordinal
    val loopModeItemIndex = SettingsRow.LoopModeRow.ordinal

    val multiTapBlink = remember { Animatable(Color.Transparent) }
    val loopModeBlink = remember { Animatable(Color.Transparent) }
    var hasBlinked by rememberSaveable { mutableStateOf(false) }
    val highlightColor = MaterialTheme.colorScheme.primaryContainer

    LaunchedEffect(highlight) {
        if (highlight.isNotEmpty() && !hasBlinked) {
            val targetIndex: Int
            val blink: Animatable<Color, AnimationVector4D>
            when (highlight) {
                "multi_tap" -> { targetIndex = multiTapItemIndex; blink = multiTapBlink }
                "loop_mode" -> { targetIndex = loopModeItemIndex; blink = loopModeBlink }
                else -> return@LaunchedEffect
            }
            delay(420)
            listState.animateScrollToItem(targetIndex, scrollOffset = -200)
            repeat(3) {
                blink.animateTo(highlightColor, tween(200, easing = FastOutSlowInEasing))
                blink.animateTo(Color.Transparent, tween(200, easing = FastOutSlowInEasing))
            }
            hasBlinked = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background, 
        contentWindowInsets = WindowInsets.systemBars,
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontFamily = TTRoundsFont, fontWeight = FontWeight.Black, fontSize = 20.sp) },
                navigationIcon = {
                    BackIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        modifier = Modifier.fillMaxSize() 
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 24.dp
            )
        ) {
            item(key = SettingsRow.TopSpacer) {
                Spacer(modifier = Modifier.height(8.dp))
            }
            item(key = SettingsRow.AppearanceTitle) {
                SettingsCategoryTitle(title = "Appearance")
            }
            item(key = SettingsRow.AppearanceBlock) {
                SettingsCustomBlock(position = ItemPosition.Top) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Theme", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        val options = listOf("Dark" to 0, "Light" to 1, "System" to 2)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            options.forEachIndexed { index, pair ->
                                val isSelected = settings.themeMode == pair.second
                                SegmentedButton(
                                    selected = isSelected,
                                    onClick = { editSetting(SettingsKeys.THEME_MODE, pair.second) },
                                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        activeBorderColor = MaterialTheme.colorScheme.primary
                                    )
                                ) { 
                                    val scale by animateFloatAsState(if (isSelected) 1.05f else 1f, spring(0.7f, 400f), label = "")
                                    Text(pair.first, modifier = Modifier.scale(scale), fontFamily = TTRoundsFont, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) 
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                        Text("App Theme", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        val dynamicPrimaryColor = MaterialTheme.colorScheme.primary
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val palettes = listOf(
                                Triple("Dynamic", "dynamic", dynamicPrimaryColor),
                                Triple("Catppuccin", "catppuccin", if (darkTheme) CatppuccinDark.primary else CatppuccinLight.primary),
                                Triple("Ocean", "ocean", if (darkTheme) OceanDark.primary else OceanLight.primary),
                                Triple("Sunset", "sunset", if (darkTheme) SunsetDark.primary else SunsetLight.primary)
                            )
                            items(palettes) { palette -> 
                                ThemeMockupCard(name = palette.first, isSelected = settings.appPalette == palette.second, primaryColor = palette.third, onClick = { editSetting(SettingsKeys.APP_PALETTE, palette.second) })
                            }
                        }
                    }
                }
            }
            item(key = SettingsRow.AmoledSpacer) {
                Spacer(modifier = Modifier.height(3.dp))
            }
            item(key = SettingsRow.AmoledRow) {
                SettingsItem(
                    icon = Icons.Filled.DarkMode,
                    title = "AMOLED Black",
                    subtitle = "Use pure black background",
                    position = ItemPosition.Bottom,
                    onClick = { editSetting(SettingsKeys.AMOLED_BLACK, !settings.amoledBlack) },
                    control = { DisplayOnlySwitch(checked = settings.amoledBlack) }
                )
            }
            item(key = SettingsRow.GapAfterAppearance) {
                Spacer(modifier = Modifier.height(24.dp))
            }
            item(key = SettingsRow.CountingTitle) {
                SettingsCategoryTitle(title = "Counting Logic")
            }
            item(key = SettingsRow.MultiTapRow) {
                SettingsItem(
                    icon = Icons.Filled.Functions,
                    title = "MULTI-TAP",
                    subtitle = "Increase count by target value",
                    position = ItemPosition.Top,
                    highlightColor = multiTapBlink.value,
                    onClick = { setMultiTap(!settings.multiTapEnabled) },
                    control = { DisplayOnlySwitch(checked = settings.multiTapEnabled) },
                    expandedContent = {
                        AnimatedVisibility(visible = settings.multiTapEnabled) {
                            Column(modifier = Modifier.padding(bottom = 16.dp)) {
                                SectionLabel("Count per Tap")

                                val multiOptions = (1..10).toList()
                                val isCustomMulti = !multiOptions.contains(settings.multiplier)
                                SegmentedOptionsRow(
                                    options = multiOptions.map { "${it}x" },
                                    selectedIndex = multiOptions.indexOf(settings.multiplier),
                                    customLabel = if (isCustomMulti) "${settings.multiplier}x" else "Custom",
                                    customSelected = isCustomMulti,
                                    onSelect = { index -> editSetting(SettingsKeys.MULTIPLIER, multiOptions[index]) },
                                    onCustomClick = { showCustomMultiDialog = true }
                                )
                            }
                        }
                    }
                )
            }
            item(key = SettingsRow.SpacerAfterMultiTap) {
                Spacer(modifier = Modifier.height(3.dp))
            }
            item(key = SettingsRow.LoopModeRow) {
                SettingsItem(
                    icon = Icons.Filled.AllInclusive,
                    title = "LOOP MODE",
                    subtitle = "Reset at limit",
                    position = ItemPosition.Bottom,
                    highlightColor = loopModeBlink.value,
                    onClick = { setLoopMode(!settings.loopMode) },
                    control = { DisplayOnlySwitch(checked = settings.loopMode) },
                    expandedContent = {
                        AnimatedVisibility(visible = settings.loopMode) {
                            Column(modifier = Modifier.padding(bottom = 16.dp)) {
                                SubSettingsItem(
                                    icon = Icons.Rounded.FastForward,
                                    title = "KEEP COUNTING",
                                    subtitle = "Don't reset, just keep counting",
                                    onClick = { editSetting(SettingsKeys.CONTINUE_AFTER_LIMIT, !settings.continueAfterLimit) },
                                    control = { DisplayOnlySwitch(checked = settings.continueAfterLimit) }
                                )

                                SectionLabel("Limit Target")

                                val intervals = listOf(5, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100)
                                val isCustom = !intervals.contains(settings.loopInterval)
                                SegmentedOptionsRow(
                                    options = intervals.map { "$it" },
                                    selectedIndex = intervals.indexOf(settings.loopInterval),
                                    customLabel = if (isCustom) "${settings.loopInterval}" else "Custom",
                                    customSelected = isCustom,
                                    onSelect = { index -> editSetting(SettingsKeys.LOOP_INTERVAL, intervals[index]) },
                                    onCustomClick = { showCustomLoopDialog = true }
                                )
                            }
                        }
                    }
                )
            }
            item(key = SettingsRow.GapAfterCounting) {
                Spacer(modifier = Modifier.height(24.dp))
            }
            item(key = SettingsRow.ControlsTitle) {
                SettingsCategoryTitle(title = "Controls")
            }
            item(key = SettingsRow.VoiceCountRow) {
                SettingsItem(
                    icon = Icons.Rounded.RecordVoiceOver, 
                    title = "VOICE COUNT", 
                    subtitle = "Speak numbers aloud", 
                    position = ItemPosition.Top,
                    onClick = { editSetting(SettingsKeys.SOUND, !settings.isSoundEnabled) }, 
                    control = { DisplayOnlySwitch(checked = settings.isSoundEnabled) },
                    expandedContent = {
                        AnimatedVisibility(visible = settings.isSoundEnabled) {
                            Column(modifier = Modifier.padding(bottom = 16.dp)) {
                                SectionLabel("Voice Language")
                                val languageOptions = listOf("en" to "English", "hi" to "Hindi", "es" to "Spanish", "fr" to "French", "de" to "German")
                                SegmentedOptionsRow(
                                    options = languageOptions.map { it.second },
                                    selectedIndex = languageOptions.indexOfFirst { it.first == settings.ttsLanguage },
                                    onSelect = { index -> editSetting(SettingsKeys.TTS_LANGUAGE, languageOptions[index].first) }
                                )

                                Spacer(modifier = Modifier.height(12.dp))
                                val (previewInteraction, isPreviewPressed) = rememberPressState()
                                val previewRadius by animateDpAsState(if (isPreviewPressed) 14.dp else 24.dp, BouncySpring, label = "")
                                val previewScale by animateFloatAsState(if (isPreviewPressed) 0.96f else 1f, spring(dampingRatio = 0.55f, stiffness = 800f), label = "")
                                val previewBg by animateColorAsState(if (isPreviewPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer, ColorTween, label = "")
                                val previewContent by animateColorAsState(if (isPreviewPressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer, ColorTween, label = "")
                                val previewBorder by animateColorAsState(if (isPreviewPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, ColorTween, label = "")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .scale(previewScale)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(previewRadius.coerceAtLeast(0.dp)))
                                        .background(previewBg)
                                        .border(1.dp, previewBorder, RoundedCornerShape(previewRadius.coerceAtLeast(0.dp)))
                                        .clickable(interactionSource = previewInteraction, indication = LocalIndication.current, onClick = onPreviewVoice)
                                        .padding(horizontal = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    AnimatedContent(
                                        targetState = isPreviewing,
                                        transitionSpec = {
                                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.75f, animationSpec = tween(180))) togetherWith
                                                (fadeOut(tween(140)) + scaleOut(targetScale = 0.75f, animationSpec = tween(140)))
                                        },
                                        label = "previewIcon"
                                    ) { playing ->
                                        Icon(
                                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (playing) "Stop preview" else "Play preview",
                                            modifier = Modifier.size(22.dp),
                                            tint = previewContent
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Preview", fontSize = 14.sp, maxLines = 1, fontFamily = TTRoundsFont, fontWeight = FontWeight.Bold, color = previewContent)
                                }
                            }
                        }
                    }
                )
            }
            item(key = SettingsRow.SpacerAfterVoice) {
                Spacer(modifier = Modifier.height(3.dp))
            }
            item(key = SettingsRow.VibrationRow) {
                SettingsItem(
                    icon = Icons.Rounded.Vibration, 
                    title = "USE VIBRATION", 
                    subtitle = "Haptic pulse on tap", 
                    position = ItemPosition.Middle,
                    onClick = { editSetting(SettingsKeys.VIBRATION, !settings.isVibrationEnabled) }, 
                    control = { DisplayOnlySwitch(checked = settings.isVibrationEnabled) }
                )
            }
            item(key = SettingsRow.SpacerAfterVibration) {
                Spacer(modifier = Modifier.height(3.dp))
            }
            item(key = SettingsRow.VolumeKeysRow) {
                SettingsItem(
                    icon = Icons.Rounded.PhonelinkRing, 
                    title = "VOLUME KEYS", 
                    subtitle = "Count using hardware buttons", 
                    position = ItemPosition.Bottom,
                    onClick = { editSetting(SettingsKeys.VOLUME_KEY, !settings.volumeBtnEnabled) }, 
                    control = { DisplayOnlySwitch(checked = settings.volumeBtnEnabled) }
                )
            }
            item(key = SettingsRow.SpacerAfterVolume) {
                Spacer(modifier = Modifier.height(24.dp))
            }
            item(key = SettingsRow.OtherTitle) {
                SettingsCategoryTitle(title = "Other")
            }
            item(key = SettingsRow.ScreenAwakeRow) {
                SettingsItem(
                    icon = Icons.Filled.Lightbulb, 
                    title = "SCREEN AWAKE", 
                    subtitle = "Prevent display dimming", 
                    position = ItemPosition.Top,
                    onClick = { editSetting(SettingsKeys.SCREEN_AWAKE, !settings.isKeepScreenOn) }, 
                    control = { DisplayOnlySwitch(checked = settings.isKeepScreenOn) }
                )
            }
            item(key = SettingsRow.SpacerAfterScreenAwake) {
                Spacer(modifier = Modifier.height(3.dp))
            }
            item(key = SettingsRow.AboutRow) {
                SettingsItem(
                    icon = Icons.Rounded.Info, 
                    title = "ABOUT", 
                    subtitle = "Version, License & Developer Info", 
                    position = ItemPosition.Bottom,
                    onClick = onAboutNavigate,
                    control = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open About",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
        }

        if (showCustomMultiDialog) {
            CustomValueDialog(
                title = "Custom Multiplier",
                icon = Icons.Rounded.Functions,
                initialValue = settings.multiplier,
                maxLength = 9,
                unit = "x",
                onDismiss = { showCustomMultiDialog = false },
                onSave = { value -> editSetting(SettingsKeys.MULTIPLIER, value) }
            )
        }

        if (showCustomLoopDialog) {
            CustomValueDialog(
                title = "Custom Limit",
                icon = Icons.Rounded.Loop,
                initialValue = settings.loopInterval,
                maxLength = 9,
                unit = " taps",
                onDismiss = { showCustomLoopDialog = false },
                onSave = { value -> editSetting(SettingsKeys.LOOP_INTERVAL, value) }
            )
        }
    }
}

@Composable
fun SettingsCustomBlock(position: ItemPosition, content: @Composable ColumnScope.() -> Unit) {
    val (baseTop, baseBottom) = cornerFor(position)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = baseTop, topEnd = baseTop, bottomStart = baseBottom, bottomEnd = baseBottom))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        content()
    }
}

@Composable
fun SettingsItem(
    icon: ImageVector, 
    title: String, 
    subtitle: String, 
    position: ItemPosition = ItemPosition.Single,
    modifier: Modifier = Modifier, 
    highlightColor: Color = Color.Transparent,
    control: @Composable (() -> Unit)? = null, 
    onClick: (() -> Unit)? = null,
    expandedContent: @Composable (ColumnScope.() -> Unit)? = null
) {
    val (interactionSource, pressed) = rememberPressState()
    val isPressed = pressed && onClick != null

    val (baseTop, baseBottom) = cornerFor(position)

    val cornersAnim = animateCorners(
        if (isPressed) Corners(16f, 16f, 16f, 16f)
        else Corners(baseTop.value, baseTop.value, baseBottom.value, baseBottom.value)
    )
    val shape = cornersAnim.toShape()

    val cardBg by animateColorAsState(
        if (isPressed) lerp(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurface, 0.10f) else MaterialTheme.colorScheme.surfaceContainerHighest,
        ColorTween, label = ""
    )

    val iconRadius by animateDpAsState(if (isPressed) 12.dp else 20.dp, BouncySpring, label = "")
    val iconBg by animateColorAsState(if (isPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer, ColorTween, label = "")
    val iconTint by animateColorAsState(if (isPressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer, ColorTween, label = "")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardBg)
            .background(highlightColor)
            .then(if (onClick != null) Modifier.clickable(interactionSource = interactionSource, indication = null, onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(16.dp), 
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(iconRadius.coerceAtLeast(0.dp))).background(iconBg), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = iconTint)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Black, fontFamily = TTRoundsFont, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (control != null) { Box(modifier = Modifier.padding(start = 8.dp)) { control() } }
        }
        if (expandedContent != null) {
            expandedContent()
        }
    }
}

@Composable
fun SubSettingsItem(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit, control: @Composable () -> Unit) {
    val (interactionSource, isPressed) = rememberPressState()

    val iconRadius by animateDpAsState(if (isPressed) 8.dp else 12.dp, BouncySpring, label = "")
    val iconBg by animateColorAsState(if (isPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer, ColorTween, label = "")
    val iconTint by animateColorAsState(if (isPressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer, ColorTween, label = "")

    val rowRadius by animateDpAsState(if (isPressed) 20.dp else 8.dp, BouncySpring, label = "")
    val rowBg by animateColorAsState(if (isPressed) lerp(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurface, 0.10f) else Color.Transparent, ColorTween, label = "")
    val rowScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f, 
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 800f), 
        label = ""
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp) 
            .scale(rowScale)
            .clip(RoundedCornerShape(rowRadius.coerceAtLeast(0.dp)))
            .background(rowBg)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp), 
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(32.dp).clip(RoundedCornerShape(iconRadius.coerceAtLeast(0.dp))).background(iconBg), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = iconTint)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = TTRoundsFont, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(modifier = Modifier.padding(start = 8.dp)) { control() }
    }
}

@Composable
fun CustomValueDialog(
    title: String,
    icon: ImageVector,
    initialValue: Int,
    maxLength: Int,
    unit: String,
    minValue: Int = 1,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var field by remember(initialValue) {
        val seed = initialValue.toString()
        mutableStateOf(TextFieldValue(seed, selection = TextRange(0, seed.length)))
    }

    val isValid = field.text.toIntOrNull()?.let { it >= minValue } == true

    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    var afterExit by remember { mutableStateOf<(() -> Unit)?>(null) }

    val transition = updateTransition(visible, label = "customValueDialog")
    val scale by transition.animateFloat(
        transitionSpec = { spring(dampingRatio = 0.6f, stiffness = 480f) },
        label = "dialogScale"
    ) { shown -> if (shown) 1f else 0.86f }
    val fade by transition.animateFloat(
        transitionSpec = { tween(160) },
        label = "dialogFade"
    ) { shown -> if (shown) 1f else 0f }
    val lift by transition.animateDp(
        transitionSpec = { spring(dampingRatio = 0.75f, stiffness = 520f) },
        label = "dialogLift"
    ) { shown -> if (shown) 0.dp else 24.dp }

    LaunchedEffect(visible.isIdle, visible.currentState) {
        if (visible.isIdle && !visible.currentState) {
            afterExit?.invoke()
            afterExit = null
        }
    }

    fun close(after: () -> Unit) {
        afterExit = after
        visible.targetState = false
    }

    fun commit() {
        val parsed = field.text.toIntOrNull()
        if (parsed != null && parsed >= minValue) {
            close {
                onSave(parsed)
                onDismiss()
            }
        }
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        focusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = { close(onDismiss) },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 32.dp)
                .pointerInput(Unit) { detectTapGestures { close(onDismiss) } },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = fade
                        translationY = lift.toPx()
                    },
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedTextField(
                        value = field,
                        onValueChange = { typed ->
                            val digits = typed.text.filter { it.isDigit() }.take(maxLength)
                            field = typed.copy(text = digits, selection = TextRange(digits.length))
                        },
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                        label = { Text("Value") },
                        supportingText = {
                            Text(
                                if (field.text.isEmpty() || isValid) "Currently set to $initialValue$unit"
                                else "Enter a number of at least $minValue"
                            )
                        },
                        isError = field.text.isNotEmpty() && !isValid,
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { commit() })
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { close(onDismiss) }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = { commit() }, enabled = isValid) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeMockupCard(name: String, isSelected: Boolean, primaryColor: Color, onClick: () -> Unit) {
    val (interactionSource, isPressed) = rememberPressState()

    val currentRadius by animateDpAsState(if (isPressed) 24.dp else 12.dp, BouncySpring, label = "")
    val shape = RoundedCornerShape(currentRadius.coerceAtLeast(0.dp))

    val defaultBg = MaterialTheme.colorScheme.surfaceContainerLow
    val activeBg by animateColorAsState(if (isPressed) lerp(defaultBg, MaterialTheme.colorScheme.onSurface, 0.10f) else defaultBg, ColorTween, label = "")

    val borderColor by animateColorAsState(
        targetValue = when {
            isPressed -> MaterialTheme.colorScheme.primary
            isSelected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = ColorTween,
        label = ""
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(width = 70.dp, height = 110.dp)
                .clip(shape)
                .background(activeBg)
                .border(2.dp, borderColor, shape)
                .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
                .padding(8.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest))
                Row(modifier = Modifier.fillMaxWidth().height(24.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(primaryColor))
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant))
                }
                Box(modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest))
                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(name, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun DisplayOnlySwitch(checked: Boolean) {
    val thumbOffset by animateDpAsState(targetValue = if (checked) 20.dp else 0.dp, animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f), label = "thumb")
    val trackColor by animateColorAsState(targetValue = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest, animationSpec = tween(200), label = "track")
    val thumbColor by animateColorAsState(targetValue = if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.outline, animationSpec = tween(200), label = "thumb_c")
    val borderColor by animateColorAsState(targetValue = if (checked) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.outline, animationSpec = tween(200), label = "border")

    Box(
        modifier = Modifier
            .width(52.dp)
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(trackColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
    ) {
        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(4.dp)) {
            Box(modifier = Modifier.offset(x = thumbOffset).size(24.dp).clip(CircleShape).background(thumbColor), contentAlignment = Alignment.Center) {
                Icon(if (checked) Icons.Filled.Check else Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest)
            }
        }
    }
}

@Composable
fun SettingsCategoryTitle(title: String) {
    Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, fontFamily = TTRoundsFont, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
}

@Composable
private fun SegmentedOptionsRow(
    options: List<String>,
    selectedIndex: Int,
    modifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    customLabel: String? = null,
    customSelected: Boolean = false,
    onSelect: (Int) -> Unit,
    onCustomClick: () -> Unit = {}
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = remember { TextStyle(fontSize = 14.sp, fontFamily = TTRoundsFont, fontWeight = FontWeight.Bold) }

    val itemWidth = remember(options, density, labelStyle) {
        val widestPx = options.maxOfOrNull { label ->
            textMeasurer.measure(
                text = AnnotatedString(label),
                style = labelStyle,
                maxLines = 1
            ).size.width
        } ?: 0
        with(density) { widestPx.toDp() } + 52.dp
    }

    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.width(itemWidth * options.size)) {
            options.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                SegmentedButton(
                    selected = isSelected,
                    onClick = { onSelect(index) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        activeBorderColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = label,
                        maxLines = 1,
                        softWrap = false,
                        fontFamily = TTRoundsFont,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        if (customLabel != null) {
            CustomValueChip(text = customLabel, selected = customSelected, onClick = onCustomClick)
        }
    }
}

@Composable
private fun CustomValueChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(50)
    val chipBg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        ColorTween, label = ""
    )

    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(shape)
            .background(chipBg)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable(interactionSource = interactionSource, indication = LocalIndication.current, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selected) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 14.sp,
            maxLines = 1,
            softWrap = false,
            fontFamily = TTRoundsFont,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
