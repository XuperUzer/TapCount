package com.tap.counter

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import kotlin.math.abs

object SettingsKeys {
    val MULTI_TAP_ENABLED = booleanPreferencesKey("multi_tap_enabled") 
    val MULTIPLIER = intPreferencesKey("multiplier") 

    val SOUND = booleanPreferencesKey("sound")
    val VIBRATION = booleanPreferencesKey("vibration")
    val VOLUME_KEY = booleanPreferencesKey("volume_key")
    val SCREEN_AWAKE = booleanPreferencesKey("screen_awake")
    
    val THEME_MODE = intPreferencesKey("theme_mode") 
    val APP_PALETTE = stringPreferencesKey("app_palette") 
    val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
    
    val LOOP_MODE = booleanPreferencesKey("loop_mode")
    val LOOP_INTERVAL = intPreferencesKey("loop_interval")
    val CONTINUE_AFTER_LIMIT = booleanPreferencesKey("continue_after_limit")
    
    val TTS_LANGUAGE = stringPreferencesKey("tts_language")
}

private val SettingsBouncySpring = spring<Dp>(dampingRatio = 0.55f, stiffness = 800f)
private val SettingsColorTween = tween<Color>(300)

enum class ItemPosition { Top, Middle, Bottom, Single }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit, 
    onAboutNavigate: () -> Unit,
    settings: AppSettings, 
    dataStore: DataStore<Preferences>, 
    highlight: String = ""
) {
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    fun <T> editSetting(key: Preferences.Key<T>, value: T) {
        scope.launch { dataStore.edit { preferences -> preferences[key] = value } }
    }

    var showCustomLoopDialog by remember { mutableStateOf(false) }
    var showCustomMultiDialog by remember { mutableStateOf(false) }

    var multiTapY by remember { mutableFloatStateOf(0f) }
    var loopModeY by remember { mutableFloatStateOf(0f) }
    
    val multiTapBlink = remember { Animatable(Color.Transparent) }
    val loopModeBlink = remember { Animatable(Color.Transparent) }
    var hasBlinked by rememberSaveable { mutableStateOf(false) }
    val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)

    LaunchedEffect(highlight, multiTapY, loopModeY) {
        if (highlight.isNotEmpty() && !hasBlinked) {
            if (highlight == "multi_tap" && multiTapY > 0f) {
                delay(300)
                scrollState.animateScrollTo((multiTapY - 200f).coerceAtLeast(0f).toInt(), tween(500))
                repeat(3) {
                    multiTapBlink.animateTo(highlightColor, tween(200, easing = FastOutSlowInEasing))
                    multiTapBlink.animateTo(Color.Transparent, tween(200, easing = FastOutSlowInEasing))
                }
                hasBlinked = true 
            } else if (highlight == "loop_mode" && loopModeY > 0f) {
                delay(300)
                scrollState.animateScrollTo((loopModeY - 200f).coerceAtLeast(0f).toInt(), tween(500))
                repeat(3) {
                    loopModeBlink.animateTo(highlightColor, tween(200, easing = FastOutSlowInEasing))
                    loopModeBlink.animateTo(Color.Transparent, tween(200, easing = FastOutSlowInEasing))
                }
                hasBlinked = true 
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background, 
        contentWindowInsets = WindowInsets.systemBars,
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontFamily = TTRoundsFont, fontWeight = FontWeight.Black, fontSize = 20.sp) },
                navigationIcon = {
                    val backInteraction = remember { MutableInteractionSource() }
                    val isBackPressed by backInteraction.collectIsPressedAsState()
                    val backRadius by animateDpAsState(if (isBackPressed) 12.dp else 20.dp, SettingsBouncySpring, label = "")
                    val backBg by animateColorAsState(if (isBackPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer, SettingsColorTween, label = "")
                    val backTint by animateColorAsState(if (isBackPressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer, SettingsColorTween, label = "")

                    Box(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(40.dp)
                            .clip(RoundedCornerShape(backRadius.coerceAtLeast(0.dp)))
                            .background(backBg)
                            .clickable(interactionSource = backInteraction, indication = null, onClick = onBack), 
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack, 
                            contentDescription = "Back", 
                            tint = backTint, 
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.9f))
            )
        },
        modifier = Modifier.fillMaxSize() 
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(padding)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            SettingsCategoryTitle(title = "Appearance")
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
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size)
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
                        val palettes = listOf(Triple("Dynamic", "dynamic", dynamicPrimaryColor), Triple("Catppuccin", "catppuccin", Color(0xFFCBA6F7)), Triple("Ocean", "ocean", Color(0xFF005BBC)), Triple("Sunset", "sunset", Color(0xFFFF8A65)))
                        items(palettes) { palette -> 
                            ThemeMockupCard(name = palette.first, isSelected = settings.appPalette == palette.second, primaryColor = palette.third, onClick = { editSetting(SettingsKeys.APP_PALETTE, palette.second) })
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            SettingsItem(
                icon = Icons.Filled.DarkMode,
                title = "AMOLED Black",
                subtitle = "Use pure black background",
                position = ItemPosition.Bottom,
                onClick = { editSetting(SettingsKeys.AMOLED_BLACK, !settings.amoledBlack) },
                control = { DisplayOnlySwitch(checked = settings.amoledBlack) }
            )

            Spacer(modifier = Modifier.height(24.dp))

            SettingsCategoryTitle(title = "Counting Logic")
            SettingsItem(
                icon = Icons.Filled.Functions,
                title = "MULTI-TAP",
                subtitle = "Increase count by target value",
                position = ItemPosition.Top,
                modifier = Modifier.onGloballyPositioned { 
                    val yPos = it.positionInParent().y
                    if (abs(multiTapY - yPos) > 1f) multiTapY = yPos
                },
                highlightColor = multiTapBlink.value,
                onClick = { 
                    val newState = !settings.multiTapEnabled
                    editSetting(SettingsKeys.MULTI_TAP_ENABLED, newState)
                    if (newState) editSetting(SettingsKeys.LOOP_MODE, false) 
                },
                control = { DisplayOnlySwitch(checked = settings.multiTapEnabled) },
                expandedContent = {
                    AnimatedVisibility(visible = settings.multiTapEnabled) {
                        Column(modifier = Modifier.padding(bottom = 16.dp)) {
                            Text("Count per Tap", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp))
                            
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                                val multiOptions = (1..10).toList()
                                SingleChoiceSegmentedButtonRow {
                                    multiOptions.forEachIndexed { index, value ->
                                        val isSelected = settings.multiplier == value
                                        SegmentedButton(
                                            selected = isSelected,
                                            onClick = { editSetting(SettingsKeys.MULTIPLIER, value) },
                                            shape = SegmentedButtonDefaults.itemShape(index = index, count = multiOptions.size + 1)
                                        ) { 
                                            val scale by animateFloatAsState(if (isSelected) 1.1f else 1f, spring(0.7f, 400f), label = "")
                                            Text("${value}x", modifier = Modifier.scale(scale), fontFamily = TTRoundsFont, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) 
                                        }
                                    }
                                    val isCustom = !multiOptions.contains(settings.multiplier)
                                    SegmentedButton(
                                        selected = isCustom,
                                        onClick = { showCustomMultiDialog = true },
                                        shape = SegmentedButtonDefaults.itemShape(index = multiOptions.size, count = multiOptions.size + 1)
                                    ) { 
                                        val scale by animateFloatAsState(if (isCustom) 1.05f else 1f, spring(0.7f, 400f), label = "")
                                        Text(if (isCustom) "${settings.multiplier}x" else "+ Custom", modifier = Modifier.scale(scale), fontFamily = TTRoundsFont, fontWeight = if (isCustom) FontWeight.Bold else FontWeight.Medium) 
                                    }
                                }
                            }
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(3.dp))
            
            SettingsItem(
                icon = Icons.Filled.AllInclusive,
                title = "LOOP MODE",
                subtitle = "Reset at limit",
                position = ItemPosition.Bottom,
                modifier = Modifier.onGloballyPositioned { 
                    val yPos = it.positionInParent().y
                    if (abs(loopModeY - yPos) > 1f) loopModeY = yPos
                },
                highlightColor = loopModeBlink.value,
                onClick = { 
                    val newState = !settings.loopMode
                    editSetting(SettingsKeys.LOOP_MODE, newState)
                    if (newState) editSetting(SettingsKeys.MULTI_TAP_ENABLED, false) 
                },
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

                            Text("Limit Target", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp))
                            
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                                val intervals = listOf(10, 50, 100)
                                SingleChoiceSegmentedButtonRow {
                                    intervals.forEachIndexed { index, value ->
                                        val isSelected = settings.loopInterval == value
                                        SegmentedButton(
                                            selected = isSelected,
                                            onClick = { editSetting(SettingsKeys.LOOP_INTERVAL, value) },
                                            shape = SegmentedButtonDefaults.itemShape(index = index, count = intervals.size + 1)
                                        ) { 
                                            val scale by animateFloatAsState(if (isSelected) 1.05f else 1f, spring(0.7f, 400f), label = "")
                                            Text("$value Taps", modifier = Modifier.scale(scale), fontFamily = TTRoundsFont, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) 
                                        }
                                    }
                                    val isCustom = !intervals.contains(settings.loopInterval)
                                    SegmentedButton(
                                        selected = isCustom,
                                        onClick = { showCustomLoopDialog = true },
                                        shape = SegmentedButtonDefaults.itemShape(index = intervals.size, count = intervals.size + 1)
                                    ) { 
                                        val scale by animateFloatAsState(if (isCustom) 1.05f else 1f, spring(0.7f, 400f), label = "")
                                        Text(if (isCustom) "${settings.loopInterval} Taps" else "+ Custom", modifier = Modifier.scale(scale), fontFamily = TTRoundsFont, fontWeight = if (isCustom) FontWeight.Bold else FontWeight.Medium) 
                                    }
                                }
                            }
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            SettingsCategoryTitle(title = "Controls")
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
                            Text("Voice Language", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp))
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                                val languageOptions = listOf("en" to "English", "hi" to "Hindi", "es" to "Spanish", "fr" to "French", "de" to "German")
                                SingleChoiceSegmentedButtonRow {
                                    languageOptions.forEachIndexed { index, pair ->
                                        val isSelected = settings.ttsLanguage == pair.first
                                        SegmentedButton(
                                            selected = isSelected,
                                            onClick = { editSetting(SettingsKeys.TTS_LANGUAGE, pair.first) },
                                            shape = SegmentedButtonDefaults.itemShape(index = index, count = languageOptions.size)
                                        ) { 
                                            val scale by animateFloatAsState(if (isSelected) 1.05f else 1f, spring(0.7f, 400f), label = "")
                                            Text(pair.second, modifier = Modifier.scale(scale), fontFamily = TTRoundsFont, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) 
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            )
            Spacer(modifier = Modifier.height(3.dp))
            SettingsItem(
                icon = Icons.Rounded.Vibration, 
                title = "USE VIBRATION", 
                subtitle = "Haptic pulse on tap", 
                position = ItemPosition.Middle,
                onClick = { editSetting(SettingsKeys.VIBRATION, !settings.isVibrationEnabled) }, 
                control = { DisplayOnlySwitch(checked = settings.isVibrationEnabled) }
            )
            Spacer(modifier = Modifier.height(3.dp))
            SettingsItem(
                icon = Icons.Rounded.PhonelinkRing, 
                title = "VOLUME KEYS", 
                subtitle = "Count using hardware buttons", 
                position = ItemPosition.Bottom,
                onClick = { editSetting(SettingsKeys.VOLUME_KEY, !settings.volumeBtnEnabled) }, 
                control = { DisplayOnlySwitch(checked = settings.volumeBtnEnabled) }
            )

            Spacer(modifier = Modifier.height(24.dp))
            
            SettingsCategoryTitle(title = "Other")
            SettingsItem(
                icon = Icons.Filled.Lightbulb, 
                title = "SCREEN AWAKE", 
                subtitle = "Prevent display dimming", 
                position = ItemPosition.Top,
                onClick = { editSetting(SettingsKeys.SCREEN_AWAKE, !settings.isKeepScreenOn) }, 
                control = { DisplayOnlySwitch(checked = settings.isKeepScreenOn) }
            )
            Spacer(modifier = Modifier.height(3.dp))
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

        if (showCustomMultiDialog) {
            SleekMorphingDialog(
                title = "Custom Multiplier",
                icon = Icons.Rounded.Functions,
                maxLength = 3,
                onDismiss = { showCustomMultiDialog = false },
                onSave = { value -> val p = value.toIntOrNull(); if (p != null && p > 0) editSetting(SettingsKeys.MULTIPLIER, p); showCustomMultiDialog = false }
            )
        }

        if (showCustomLoopDialog) {
            SleekMorphingDialog(
                title = "Custom Limit",
                icon = Icons.Rounded.Loop,
                maxLength = 9,
                onDismiss = { showCustomLoopDialog = false },
                onSave = { value -> val p = value.toIntOrNull(); if (p != null && p > 0) editSetting(SettingsKeys.LOOP_INTERVAL, p); showCustomLoopDialog = false }
            )
        }
    }
}

@Composable
fun SettingsCustomBlock(position: ItemPosition, content: @Composable ColumnScope.() -> Unit) {
    val baseTop = if (position == ItemPosition.Top || position == ItemPosition.Single) 24.dp else 4.dp
    val baseBottom = if (position == ItemPosition.Bottom || position == ItemPosition.Single) 24.dp else 4.dp
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = baseTop, topEnd = baseTop, bottomStart = baseBottom, bottomEnd = baseBottom))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed = interactionSource.collectIsPressedAsState().value && onClick != null

    val baseTop = if (position == ItemPosition.Top || position == ItemPosition.Single) 24.dp else 4.dp
    val baseBottom = if (position == ItemPosition.Bottom || position == ItemPosition.Single) 24.dp else 4.dp

    val ts by animateDpAsState(if (isPressed) 16.dp else baseTop, SettingsBouncySpring, label = "")
    val te by animateDpAsState(if (isPressed) 16.dp else baseTop, SettingsBouncySpring, label = "")
    val bs by animateDpAsState(if (isPressed) 16.dp else baseBottom, SettingsBouncySpring, label = "")
    val be by animateDpAsState(if (isPressed) 16.dp else baseBottom, SettingsBouncySpring, label = "")

    val cardBg by animateColorAsState(
        if (isPressed) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), 
        SettingsColorTween, label = ""
    )

    val iconRadius by animateDpAsState(if (isPressed) 12.dp else 20.dp, SettingsBouncySpring, label = "")
    val iconBg by animateColorAsState(if (isPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), SettingsColorTween, label = "")
    val iconTint by animateColorAsState(if (isPressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary, SettingsColorTween, label = "")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ts.coerceAtLeast(0.dp), te.coerceAtLeast(0.dp), bs.coerceAtLeast(0.dp), be.coerceAtLeast(0.dp)))
            .background(highlightColor)
            .background(cardBg)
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed = interactionSource.collectIsPressedAsState().value

    val iconRadius by animateDpAsState(if (isPressed) 8.dp else 12.dp, SettingsBouncySpring, label = "")
    val iconBg by animateColorAsState(if (isPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), SettingsColorTween, label = "")
    val iconTint by animateColorAsState(if (isPressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary, SettingsColorTween, label = "")

    val rowRadius by animateDpAsState(if (isPressed) 20.dp else 8.dp, SettingsBouncySpring, label = "")
    val rowBg by animateColorAsState(if (isPressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else Color.Transparent, SettingsColorTween, label = "")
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
fun SleekMorphingDialog(title: String, icon: ImageVector, maxLength: Int, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var animateIn by remember { mutableStateOf(false) }
    var customValue by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    
    LaunchedEffect(Unit) { animateIn = true }
    
    val sleekSpring = spring<Float>(dampingRatio = 0.75f, stiffness = 700f)
    val sleekDpSpring = spring<Dp>(dampingRatio = 0.75f, stiffness = 700f)

    val scale by animateFloatAsState(if (animateIn) 1f else 0.3f, sleekSpring, label = "")
    val alpha by animateFloatAsState(if (animateIn) 1f else 0f, tween(200), label = "")
    val cornerRadius by animateDpAsState(if (animateIn) 28.dp else 100.dp, sleekDpSpring, label = "")

    fun closeDialog(action: () -> Unit) {
        scope.launch { animateIn = false; delay(200); action() }
    }

    Dialog(onDismissRequest = { closeDialog(onDismiss) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val safeRadius = cornerRadius.coerceAtLeast(0.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .scale(scale)
                .alpha(alpha)
                .imePadding()
                .clip(RoundedCornerShape(safeRadius))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(safeRadius))
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) { 
                Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Icon(icon, null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(title, fontFamily = TTRoundsFont, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(12.dp))
                
                OutlinedTextField(
                    value = customValue, 
                    onValueChange = { if (it.length <= maxLength && it.all { char -> char.isDigit() }) customValue = it }, 
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), 
                    label = { Text("Enter value") }, 
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(20.dp))
                
                Column(modifier = Modifier.fillMaxWidth()) {
                    MorphingDialogButton(text = "SAVE", isTop = true) { closeDialog { onSave(customValue) } }
                    Spacer(modifier = Modifier.height(4.dp))
                    MorphingDialogButton(text = "CANCEL", isTop = false) { closeDialog(onDismiss) }
                }
            }
        }
    }
}

@Composable
fun MorphingDialogButton(text: String, isTop: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val baseTopRadius = if (isTop) 20.dp else 4.dp
    val baseBottomRadius = if (isTop) 4.dp else 20.dp
    
    val ts by animateDpAsState(if (isPressed) 12.dp else baseTopRadius, SettingsBouncySpring, label = "")
    val te by animateDpAsState(if (isPressed) 12.dp else baseTopRadius, SettingsBouncySpring, label = "")
    val bs by animateDpAsState(if (isPressed) 12.dp else baseBottomRadius, SettingsBouncySpring, label = "")
    val be by animateDpAsState(if (isPressed) 12.dp else baseBottomRadius, SettingsBouncySpring, label = "")
    
    val bg by animateColorAsState(if (isPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer, SettingsColorTween, label = "")
    val txt by animateColorAsState(if (isPressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer, SettingsColorTween, label = "")
    
    val shape = RoundedCornerShape(
        topStart = ts.coerceAtLeast(0.dp), 
        topEnd = te.coerceAtLeast(0.dp), 
        bottomStart = bs.coerceAtLeast(0.dp), 
        bottomEnd = be.coerceAtLeast(0.dp)
    )
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), shape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontFamily = TTRoundsFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = txt)
    }
}

@Composable
fun ThemeMockupCard(name: String, isSelected: Boolean, primaryColor: Color, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val currentRadius by animateDpAsState(if (isPressed) 24.dp else 12.dp, SettingsBouncySpring, label = "")
    val shape = RoundedCornerShape(currentRadius.coerceAtLeast(0.dp))
    
    val defaultBg = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    val activeBg by animateColorAsState(if (isPressed) MaterialTheme.colorScheme.primaryContainer else defaultBg, SettingsColorTween, label = "")
    
    val borderColor by animateColorAsState(
        targetValue = when {
            isPressed -> MaterialTheme.colorScheme.primary
            isSelected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        },
        animationSpec = SettingsColorTween,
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
                Box(modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha=0.1f)))
                Row(modifier = Modifier.fillMaxWidth().height(24.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha=0.05f)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(primaryColor))
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha=0.3f)))
                }
                Box(modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha=0.1f)))
                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha=0.6f)))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(name, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun DisplayOnlySwitch(checked: Boolean) {
    val thumbOffset by animateDpAsState(targetValue = if (checked) 20.dp else 0.dp, animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f), label = "thumb")
    val trackColor by animateColorAsState(targetValue = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), animationSpec = tween(200), label = "track")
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
                Icon(if (checked) Icons.Filled.Check else Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            }
        }
    }
}

@Composable
fun SettingsCategoryTitle(title: String) {
    Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, fontFamily = TTRoundsFont, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
}
