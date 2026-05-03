/* * Copyright (c) 2026 Niraj Sharma (@XuperUzer). All rights reserved.
 * Licensed under the Apache License, Version 2.0.
 */
 package com.tap.counter

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.*
import android.speech.tts.TextToSpeech
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.core.view.WindowCompat
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Locale

val Context.dataStore by preferencesDataStore(name = "tap_settings")

// Constant for easy app version management across screens
const val APP_VERSION = "10.0.0" 

data class AppSettings(
    val themeMode: Int = 2,
    val appPalette: String = "dynamic",
    val amoledBlack: Boolean = false,
    val ttsLanguage: String = "en",
    val multiTapEnabled: Boolean = false,
    val multiplier: Int = 1,
    val isSoundEnabled: Boolean = true,
    val isVibrationEnabled: Boolean = true,
    val loopMode: Boolean = false,
    val loopInterval: Int = 10,
    val continueAfterLimit: Boolean = false,
    val isKeepScreenOn: Boolean = true,
    val volumeBtnEnabled: Boolean = false
)

val Context.appSettingsFlow: Flow<AppSettings>
    get() = dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[intPreferencesKey("theme_mode")] ?: 2,
            appPalette = prefs[stringPreferencesKey("app_palette")] ?: "dynamic",
            amoledBlack = prefs[booleanPreferencesKey("amoled_black")] ?: false,
            ttsLanguage = prefs[stringPreferencesKey("tts_language")] ?: "en",
            multiTapEnabled = prefs[booleanPreferencesKey("multi_tap_enabled")] ?: false,
            multiplier = prefs[intPreferencesKey("multiplier")] ?: 1,
            isSoundEnabled = prefs[booleanPreferencesKey("sound")] ?: true,
            isVibrationEnabled = prefs[booleanPreferencesKey("vibration")] ?: true,
            loopMode = prefs[booleanPreferencesKey("loop_mode")] ?: false,
            loopInterval = prefs[intPreferencesKey("loop_interval")] ?: 10,
            continueAfterLimit = prefs[booleanPreferencesKey("continue_after_limit")] ?: false,
            isKeepScreenOn = prefs[booleanPreferencesKey("screen_awake")] ?: true,
            volumeBtnEnabled = prefs[booleanPreferencesKey("volume_key")] ?: false
        )
    }

// FIX 5: Process Death Survival using SavedStateHandle
class MainViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    var rawTaps by mutableIntStateOf(savedStateHandle.get<Int>("raw_taps") ?: 0)
        private set
    var isLocked by mutableStateOf(savedStateHandle.get<Boolean>("is_locked") ?: false)
        private set

    fun increment() { 
        if (!isLocked) {
            rawTaps++
            savedStateHandle["raw_taps"] = rawTaps
        } 
    }
    fun decrement() { 
        if (!isLocked && rawTaps > 0) {
            rawTaps--
            savedStateHandle["raw_taps"] = rawTaps
        } 
    }
    fun reset() { 
        if (!isLocked) {
            rawTaps = 0
            savedStateHandle["raw_taps"] = rawTaps
        } 
    }
    fun toggleLock() { 
        isLocked = !isLocked
        savedStateHandle["is_locked"] = isLocked
    }
}

// FIX 2 Helper: Safe Context Unwrapping
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

val MorphShapes = arrayOf(
    floatArrayOf(160f, 160f, 160f, 160f), floatArrayOf(45f, 45f, 45f, 45f),
    floatArrayOf(20f, 160f, 20f, 160f), floatArrayOf(160f, 160f, 30f, 30f),
    floatArrayOf(30f, 30f, 160f, 160f), floatArrayOf(160f, 20f, 160f, 20f),
    floatArrayOf(75f, 20f, 75f, 20f), floatArrayOf(10f, 160f, 160f, 160f),
    floatArrayOf(160f, 45f, 45f, 45f), floatArrayOf(45f, 160f, 45f, 45f),
    floatArrayOf(80f, 80f, 80f, 80f), floatArrayOf(20f, 20f, 20f, 20f)
)
val TTRoundsFont = FontFamily(Font(R.font.tt_rounds, FontWeight.Bold))

val BouncySpring = spring<Dp>(dampingRatio = 0.55f, stiffness = 800f)
val SmoothFloatSpring = spring<Float>(dampingRatio = 0.6f, stiffness = 500f)
val SmoothDpSpring = spring<Dp>(dampingRatio = 0.6f, stiffness = 500f)

val CatppuccinDark = darkColorScheme(primary = Color(0xFFCBA6F7), background = Color(0xFF1E1E2E), surface = Color(0xFF181825), primaryContainer = Color(0xFF313244), onPrimaryContainer = Color(0xFFCBA6F7), secondaryContainer = Color(0xFF313244), onSecondaryContainer = Color(0xFFBAC2DE))
val CatppuccinLight = lightColorScheme(primary = Color(0xFF8839EF), background = Color(0xFFEFF1F5), surface = Color(0xFFE6E9EF), primaryContainer = Color(0xFFCCD0DA), onPrimaryContainer = Color(0xFF8839EF), secondaryContainer = Color(0xFFBCC0CC), onSecondaryContainer = Color(0xFF4C4F69))
val OceanDark = darkColorScheme(primary = Color(0xFF82B1FF), background = Color(0xFF0F172A), surface = Color(0xFF1E293B), primaryContainer = Color(0xFF334155), onPrimaryContainer = Color(0xFF82B1FF), secondaryContainer = Color(0xFF334155), onSecondaryContainer = Color(0xFFE2E8F0))
val OceanLight = lightColorScheme(primary = Color(0xFF005BBC), background = Color(0xFFF0F9FF), surface = Color(0xFFE0F2FE), primaryContainer = Color(0xFFBAE6FD), onPrimaryContainer = Color(0xFF005BBC), secondaryContainer = Color(0xFFBAE6FD), onSecondaryContainer = Color(0xFF0369A1))
val SunsetDark = darkColorScheme(primary = Color(0xFFFF8A65), background = Color(0xFF1F1A18), surface = Color(0xFF2B221E), primaryContainer = Color(0xFF4E2A1E), onPrimaryContainer = Color(0xFFFF8A65), secondaryContainer = Color(0xFF4E2A1E), onSecondaryContainer = Color(0xFFFFDBCF))
val SunsetLight = lightColorScheme(primary = Color(0xFFD84315), background = Color(0xFFFFF3F0), surface = Color(0xFFFFE0D6), primaryContainer = Color(0xFFFFAB91), onPrimaryContainer = Color(0xFFD84315), secondaryContainer = Color(0xFFFFAB91), onSecondaryContainer = Color(0xFF5E1B00))

@Composable
fun TapCounterTheme(themeMode: Int, appPalette: String, amoledBlack: Boolean, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val isSystemDark = isSystemInDarkTheme()
    val darkTheme = when(themeMode) { 0 -> true; 1 -> false; else -> isSystemDark }

    var colorScheme = when(appPalette) {
        "catppuccin" -> if (darkTheme) CatppuccinDark else CatppuccinLight
        "ocean" -> if (darkTheme) OceanDark else OceanLight
        "sunset" -> if (darkTheme) SunsetDark else SunsetLight
        else -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
            } else {
                if (darkTheme) darkColorScheme() else lightColorScheme()
            }
        }
    }
    
    if (darkTheme && amoledBlack) colorScheme = colorScheme.copy(background = Color.Black, surface = Color.Black)
    
    // FIX 2: Safely apply window insets
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(colorScheme = colorScheme, content = content)
}

@Composable
fun rememberTTS(context: Context, languageCode: String): TextToSpeech? {
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    val scope = rememberCoroutineScope()
    
    DisposableEffect(context, languageCode) {
        val instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                scope.launch(Dispatchers.IO) {
                    val locale = Locale.forLanguageTag(languageCode)
                    tts?.language = locale
                    
                    // NEW: TTS Optimization (Attributes & Warm-up)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        val audioAttributes = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                        tts?.setAudioAttributes(audioAttributes)
                        
                        // Speak an empty string to warm up the engine silently
                        tts?.speak("", TextToSpeech.QUEUE_FLUSH, null, "warmup")
                    }

                    try {
                        val voices = tts?.voices
                        if (voices != null) {
                            val bestLocalVoices = voices.asSequence()
                                .filter { it.locale.language == locale.language }
                                .filter { !it.name.contains("fallback", ignoreCase = true) }
                                .filter { !it.name.contains("network", ignoreCase = true) }
                                .filter { it.name.contains("local", ignoreCase = true) }
                                .sortedByDescending { it.quality } 
                                .toList()
                            if (bestLocalVoices.isNotEmpty()) { tts?.voice = bestLocalVoices.first() }
                        }
                    } catch (e: Exception) { e.printStackTrace() }
                    
                    tts?.setSpeechRate(1.1f) 
                    tts?.setPitch(1.0f) 
                }
            }
        }
        tts = instance
        onDispose { instance.shutdown() }
    }
    return tts
}

class MainActivity : ComponentActivity() {
    private var volumeBtnEnabled = false 
    val volumeEventFlow = MutableSharedFlow<Int>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge() 
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC

        lifecycleScope.launch {
            appSettingsFlow.collect { settings -> volumeBtnEnabled = settings.volumeBtnEnabled }
        }

        setContent {
            // FIX 1: Remember the flow to prevent massive memory/CPU leaks on recomposition
            val settingsFlow = remember { appSettingsFlow }
            val settings by settingsFlow.collectAsState(initial = AppSettings())

            TapCounterTheme(themeMode = settings.themeMode, appPalette = settings.appPalette, amoledBlack = settings.amoledBlack) {
                val navController = rememberNavController()
                
                Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    NavHost(
                        modifier = Modifier.fillMaxSize(),
                        navController = navController, 
                        startDestination = "main",
                        enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, animationSpec = tween(400, easing = FastOutSlowInEasing)) },
                        exitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, animationSpec = tween(400, easing = FastOutSlowInEasing)) },
                        popEnterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Right, animationSpec = tween(400, easing = FastOutSlowInEasing)) },
                        popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, animationSpec = tween(400, easing = FastOutSlowInEasing)) }
                    ) {
                        composable("main") {
                            MainScreen(onSettingsNavigate = { highlight -> navController.navigate("settings?highlight=$highlight") }, volumeEventFlow = volumeEventFlow)
                        }
                        composable(
                            route = "settings?highlight={highlight}", 
                            arguments = listOf(navArgument("highlight") { defaultValue = ""; type = NavType.StringType })
                        ) { backStackEntry ->
                            val highlight = backStackEntry.arguments?.getString("highlight") ?: ""
                            
                            // UPDATED: Now passing onAboutNavigate to SettingsScreen
                            SettingsScreen(
                                onBack = { navController.popBackStack() }, 
                                onAboutNavigate = { navController.navigate("about") }, // <-- Added routing logic
                                settings = settings, 
                                dataStore = dataStore, 
                                highlight = highlight
                            )
                        }
                        
                        // ADDED: New route for the AboutScreen
                        composable("about") {
                            AboutScreen(onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (volumeBtnEnabled && (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            if (event?.repeatCount == 0) {
                if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                    volumeEventFlow.tryEmit(1)
                } else {
                    volumeEventFlow.tryEmit(-1)
                }
            }
            return true 
        }
        return super.onKeyDown(keyCode, event)
    }

    // FIX 4: Complete the hardware key consumption to stop the system UI from popping up
    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (volumeBtnEnabled && (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            return true 
        }
        return super.onKeyUp(keyCode, event)
    }
}

// Helper function to keep math clean
fun calculateDisplay(raw: Int, isMulti: Boolean, mult: Int, isLoop: Boolean, limit: Int, cont: Boolean): Int {
    val absTotal = raw * (if (isMulti) mult else 1)
    if (isLoop && !cont && limit > 0) {
        // FIX 3: Proper Modulo math to ensure the target number is hit before rolling to 1
        return if (absTotal == 0) 0 else ((absTotal - 1) % limit) + 1
    }
    return absTotal
}

@Composable
fun MainScreen(
    onSettingsNavigate: (String) -> Unit, 
    volumeEventFlow: MutableSharedFlow<Int>,
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val view = LocalView.current
    val bgInteractionSource = remember { MutableInteractionSource() }
    
    val settingsFlow = remember { context.appSettingsFlow }
    val settings by settingsFlow.collectAsState(initial = AppSettings())
    val tts = rememberTTS(context, settings.ttsLanguage)
    
    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    LaunchedEffect(settings.isKeepScreenOn) { view.keepScreenOn = settings.isKeepScreenOn }

    val actualMultiplier = if (settings.multiTapEnabled) settings.multiplier else 1
    val absoluteTotalCount = viewModel.rawTaps * actualMultiplier
    
    val displayCount = calculateDisplay(viewModel.rawTaps, settings.multiTapEnabled, settings.multiplier, settings.loopMode, settings.loopInterval, settings.continueAfterLimit)
    val loopCycles = if (settings.loopMode && settings.loopInterval > 0) absoluteTotalCount / settings.loopInterval else 0

    val playVibration = {
        if (settings.isVibrationEnabled && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) { vibrator.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE)) } 
            else { @Suppress("DEPRECATION") vibrator.vibrate(30) }
        }
    }

    val handleTap = {
        if (!viewModel.isLocked) {
            viewModel.increment()
            val newDisplay = calculateDisplay(viewModel.rawTaps, settings.multiTapEnabled, settings.multiplier, settings.loopMode, settings.loopInterval, settings.continueAfterLimit)
            
            if (settings.isSoundEnabled) {
                val textToSpeak = if (settings.ttsLanguage == "hi" && newDisplay == 9) "नौ" else newDisplay.toString()
                tts?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, null)
            }
            playVibration()
        }
    }

    val handleReverse = {
        if (!viewModel.isLocked && viewModel.rawTaps > 0) {
            viewModel.decrement()
            val newDisplay = calculateDisplay(viewModel.rawTaps, settings.multiTapEnabled, settings.multiplier, settings.loopMode, settings.loopInterval, settings.continueAfterLimit)
            
            if (settings.isSoundEnabled) {
                val textToSpeak = if (settings.ttsLanguage == "hi" && newDisplay == 9) "नौ" else newDisplay.toString()
                tts?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, null)
            }
            playVibration()
        }
    }

    val currentHandleTap by rememberUpdatedState(handleTap)
    val currentHandleReverse by rememberUpdatedState(handleReverse)

    LaunchedEffect(Unit) {
        volumeEventFlow.collect { action ->
            if (action == 1) currentHandleTap()
            else if (action == -1) currentHandleReverse()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars) 
            .clickable(interactionSource = bgInteractionSource, indication = null, onClick = handleTap), 
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MainHeader(onSettingsClick = { onSettingsNavigate("") })
        
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val targetSize = minOf(maxWidth * 0.85f, maxHeight * 0.6f, 350.dp)

            Box(
                modifier = Modifier.size(targetSize),
                contentAlignment = Alignment.Center
            ) {
                MorphingTapIndicator(
                    size = targetSize,
                    count = displayCount,
                    rawTaps = viewModel.rawTaps, 
                    loopCycles = loopCycles,
                    isMultiTap = settings.multiTapEnabled, 
                    multiplier = settings.multiplier, 
                    isLoopMode = settings.loopMode, 
                    loopTarget = settings.loopInterval, 
                    onTap = handleTap,
                    onPillClick = { type -> onSettingsNavigate(type) }
                )
            }
        }
        
        BottomControlPanel(isLocked = viewModel.isLocked, onReset = { viewModel.reset() }, onToggleLock = { viewModel.toggleLock() }, onReverse = handleReverse)
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AnimatedPillText(text: String, fontSize: TextUnit) {
    AnimatedContent(
        targetState = text, 
        transitionSpec = { 
            (fadeIn(tween(300)) + scaleIn(spring(dampingRatio = 0.6f, stiffness = 400f), initialScale = 0.85f)) togetherWith 
            (fadeOut(tween(300)) + scaleOut(spring(dampingRatio = 0.6f, stiffness = 400f), targetScale = 1.15f)) using SizeTransform(clip = false)
        },
        contentAlignment = Alignment.Center,
        label = "pillAnim"
    ) { textToDraw ->
        Text(textToDraw, fontFamily = TTRoundsFont, fontWeight = FontWeight.ExtraBold, fontSize = fontSize, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun MainHeader(onSettingsClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 16.dp, bottom = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                Spacer(Modifier.width(8.dp))
                Text("Tap Counter", fontSize = 16.sp, fontWeight = FontWeight.Black, fontFamily = TTRoundsFont, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.secondaryContainer).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(0.3f), RoundedCornerShape(16.dp)).clickable(onClick = onSettingsClick), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Settings, "Settings", modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@Composable
fun BottomControlPanel(isLocked: Boolean, onReset: () -> Unit, onToggleLock: () -> Unit, onReverse: () -> Unit) {
    val btns = listOf(Triple("RESET", Icons.Filled.Refresh, onReset), Triple(if (isLocked) "LOCKED" else "LOCK", Icons.Filled.Lock, onToggleLock), Triple("REVERSE", Icons.AutoMirrored.Filled.ArrowBack, onReverse))
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
        btns.forEachIndexed { i, btn ->
            val active = i == 1 && isLocked
            val corners = when(i) {
                0 -> listOf(32.dp, 4.dp, 4.dp, 32.dp)
                1 -> if (active) listOf(32.dp, 32.dp, 32.dp, 32.dp) else listOf(4.dp, 4.dp, 4.dp, 4.dp)
                else -> listOf(4.dp, 32.dp, 32.dp, 4.dp)
            }
            ExpressiveActionButton(modifier = Modifier.weight(1f).padding(horizontal = 2.dp), text = btn.first, icon = btn.second, isActive = active, baseCorners = corners, onClick = btn.third)
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun MorphingTapIndicator(size: Dp, count: Int, rawTaps: Int, loopCycles: Int, isMultiTap: Boolean, multiplier: Int, isLoopMode: Boolean, loopTarget: Int, onTap: () -> Unit, onPillClick: (String) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val shapeIndex = ((count % MorphShapes.size) + MorphShapes.size) % MorphShapes.size
    val shape = MorphShapes[shapeIndex]
    val off = if (isPressed) 15f else 0f
    
    val basePxRatio = size.value / 350f 

    val ts by animateDpAsState(((shape[0] - off) * basePxRatio).coerceAtLeast(0f).dp, BouncySpring, label="ts")
    val te by animateDpAsState(((shape[1] - off) * basePxRatio).coerceAtLeast(0f).dp, BouncySpring, label="te")
    val be by animateDpAsState(((shape[2] - off) * basePxRatio).coerceAtLeast(0f).dp, BouncySpring, label="be")
    val bs by animateDpAsState(((shape[3] - off) * basePxRatio).coerceAtLeast(0f).dp, BouncySpring, label="bs")
    val dynShape = RoundedCornerShape(ts.coerceAtLeast(0.dp), te.coerceAtLeast(0.dp), be.coerceAtLeast(0.dp), bs.coerceAtLeast(0.dp))

    Box(
        modifier = Modifier.fillMaxSize().clip(dynShape).background(MaterialTheme.colorScheme.primaryContainer).border(1.dp, MaterialTheme.colorScheme.primary.copy(0.2f), dynShape).clickable(interactionSource, null, onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        val targetText = count.toString()

        AnimatedContent(
            targetState = targetText, 
            transitionSpec = { 
                (fadeIn(tween(300)) + scaleIn(spring(dampingRatio = 0.6f, stiffness = 400f), initialScale = 0.85f)) togetherWith 
                (fadeOut(tween(300)) + scaleOut(spring(dampingRatio = 0.6f, stiffness = 400f), targetScale = 1.15f)) using SizeTransform(clip = false)
            },
            contentAlignment = Alignment.Center,
            modifier = Modifier.align(Alignment.Center),
            label = "blurAnim"
        ) { textToDraw ->
            
            var blurValue by remember { mutableStateOf(16.dp) }
            LaunchedEffect(textToDraw) {
                blurValue = 16.dp 
                animate(16f, 0f, animationSpec = tween(350, easing = LinearOutSlowInEasing)) { value, _ -> blurValue = value.dp }
            }
            
            val baseFontSize = 120f * basePxRatio
            val digitCount = textToDraw.length
            val targetFontSize = when {
                digitCount <= 2 -> baseFontSize
                digitCount == 3 -> baseFontSize * 0.8f
                digitCount == 4 -> baseFontSize * 0.6f
                else -> baseFontSize * 0.45f
            }
            
            val targetHorizontalPadding = (36 * basePxRatio).dp
            val animatedFontSize by animateFloatAsState(targetFontSize, SmoothFloatSpring, label="fontSize")
            val animatedHPPadding by animateDpAsState(if (digitCount > 4) 0.dp else targetHorizontalPadding, SmoothDpSpring, label="padH")
            
            Text(text = textToDraw, 
                fontSize = animatedFontSize.sp, 
                maxLines = 1, softWrap = false, fontWeight = FontWeight.Black, fontFamily = TTRoundsFont, color = MaterialTheme.colorScheme.onPrimaryContainer,
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false), textAlign = TextAlign.Center),
                modifier = Modifier.blur(radius = blurValue.coerceAtLeast(0.dp), edgeTreatment = BlurredEdgeTreatment.Unbounded).padding(horizontal = animatedHPPadding, vertical = (16 * basePxRatio).dp) 
            )
        }
        
        val pillBgColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        val pillIconBoxColor = MaterialTheme.colorScheme.primaryContainer
        val pillIconTintColor = MaterialTheme.colorScheme.primary

        val pillPaddingY = (36 * basePxRatio).dp
        val pillPaddingXInner = (16 * basePxRatio).dp
        val pillPaddingYInner = (6 * basePxRatio).dp
        val pillIconBoxSize = (28 * basePxRatio).dp
        val pillIconSize = (16 * basePxRatio).dp
        val pillFontSize = (16 * basePxRatio).sp
        val pillSpacer = (10 * basePxRatio).dp

        if (isMultiTap && multiplier > 1) {
            Box(modifier = Modifier.align(Alignment.TopCenter).padding(top = pillPaddingY).clip(CircleShape).background(pillBgColor)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = pillPaddingYInner, end = pillPaddingXInner, top = pillPaddingYInner, bottom = pillPaddingYInner)) {
                    Box(modifier = Modifier.size(pillIconBoxSize).clip(CircleShape).background(pillIconBoxColor), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(pillIconSize), tint = pillIconTintColor)
                    }
                    Spacer(Modifier.width(pillSpacer))
                    AnimatedPillText("$rawTaps", pillFontSize)
                }
            }
            Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = pillPaddingY).clip(CircleShape).background(pillBgColor).clickable { onPillClick("multi_tap") }) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = pillPaddingYInner, end = pillPaddingXInner, top = pillPaddingYInner, bottom = pillPaddingYInner)) {
                    Box(modifier = Modifier.size(pillIconBoxSize).clip(CircleShape).background(pillIconBoxColor), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(pillIconSize), tint = pillIconTintColor)
                    }
                    Spacer(Modifier.width(pillSpacer))
                    AnimatedPillText("$multiplier", pillFontSize)
                }
            }
        } else if (isLoopMode) {
            Box(modifier = Modifier.align(Alignment.TopCenter).padding(top = pillPaddingY).clip(CircleShape).background(pillBgColor)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = pillPaddingYInner, end = pillPaddingXInner, top = pillPaddingYInner, bottom = pillPaddingYInner)) {
                    Box(modifier = Modifier.size(pillIconBoxSize).clip(CircleShape).background(pillIconBoxColor), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(pillIconSize), tint = pillIconTintColor)
                    }
                    Spacer(Modifier.width(pillSpacer))
                    AnimatedPillText("$loopCycles", pillFontSize)
                }
            }
            Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = pillPaddingY).clip(CircleShape).background(pillBgColor).clickable { onPillClick("loop_mode") }) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = pillPaddingYInner, end = pillPaddingXInner, top = pillPaddingYInner, bottom = pillPaddingYInner)) {
                    Box(modifier = Modifier.size(pillIconBoxSize).clip(CircleShape).background(pillIconBoxColor), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Loop, contentDescription = null, modifier = Modifier.size(pillIconSize), tint = pillIconTintColor)
                    }
                    Spacer(Modifier.width(pillSpacer))
                    AnimatedPillText("$loopTarget", pillFontSize)
                }
            }
        }
    }
}

@Composable
fun ExpressiveActionButton(modifier: Modifier, text: String, icon: ImageVector, isActive: Boolean, baseCorners: List<Dp>, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val active = isActive || interactionSource.collectIsPressedAsState().value
    val ts by animateDpAsState(if (active) 20.dp else baseCorners[0], BouncySpring, label="ts")
    val te by animateDpAsState(if (active) 20.dp else baseCorners[1], BouncySpring, label="te")
    val be by animateDpAsState(if (active) 20.dp else baseCorners[2], BouncySpring, label="be")
    val bs by animateDpAsState(if (active) 20.dp else baseCorners[3], BouncySpring, label="bs")
    val corners = RoundedCornerShape(ts.coerceAtLeast(0.dp), te.coerceAtLeast(0.dp), be.coerceAtLeast(0.dp), bs.coerceAtLeast(0.dp))
    val bg by animateColorAsState(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer, tween(300), label="bg")
    val txt by animateColorAsState(if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer, tween(300), label="txt")

    Box(modifier = modifier.height(60.dp).clip(corners).background(bg).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(0.3f), corners).clickable(interactionSource, null, onClick = onClick), contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, modifier = Modifier.size(22.dp).padding(end = 4.dp), tint = txt)
            Text(text, color = txt, fontWeight = FontWeight.ExtraBold, fontFamily = TTRoundsFont, fontSize = 13.sp, maxLines = 1)
        }
    }
}
