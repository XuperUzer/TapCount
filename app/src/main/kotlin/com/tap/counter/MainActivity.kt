package com.tap.counter

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.os.*
import android.view.KeyEvent
import android.view.View
import android.view.ViewTreeObserver
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val Context.dataStore by preferencesDataStore(name = "tap_settings")

const val APP_VERSION = "1.0.0"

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

class SettingsRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = intPreferencesKey("theme_mode")
        val APP_PALETTE = stringPreferencesKey("app_palette")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val TTS_LANGUAGE = stringPreferencesKey("tts_language")
        val MULTI_TAP = booleanPreferencesKey("multi_tap_enabled")
        val MULTIPLIER = intPreferencesKey("multiplier")
        val SOUND = booleanPreferencesKey("sound")
        val VIBRATION = booleanPreferencesKey("vibration")
        val LOOP_MODE = booleanPreferencesKey("loop_mode")
        val LOOP_INTERVAL = intPreferencesKey("loop_interval")
        val CONT_AFTER_LIMIT = booleanPreferencesKey("continue_after_limit")
        val SCREEN_AWAKE = booleanPreferencesKey("screen_awake")
        val VOLUME_KEY = booleanPreferencesKey("volume_key")
        val RAW_TAPS = intPreferencesKey("persistent_raw_taps")
        val IS_LOCKED = booleanPreferencesKey("persistent_is_locked")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE] ?: 2,
            appPalette = prefs[Keys.APP_PALETTE] ?: "dynamic",
            amoledBlack = prefs[Keys.AMOLED_BLACK] ?: false,
            ttsLanguage = prefs[Keys.TTS_LANGUAGE] ?: "en",
            multiTapEnabled = prefs[Keys.MULTI_TAP] ?: false,
            multiplier = prefs[Keys.MULTIPLIER] ?: 1,
            isSoundEnabled = prefs[Keys.SOUND] ?: true,
            isVibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            loopMode = prefs[Keys.LOOP_MODE] ?: false,
            loopInterval = prefs[Keys.LOOP_INTERVAL] ?: 10,
            continueAfterLimit = prefs[Keys.CONT_AFTER_LIMIT] ?: false,
            isKeepScreenOn = prefs[Keys.SCREEN_AWAKE] ?: true,
            volumeBtnEnabled = prefs[Keys.VOLUME_KEY] ?: false
        )
    }.distinctUntilChanged()

    suspend fun getInitialTaps() = context.dataStore.data.first()[Keys.RAW_TAPS] ?: 0
    suspend fun getInitialLock() = context.dataStore.data.first()[Keys.IS_LOCKED] ?: false
    suspend fun saveTaps(taps: Int) { context.dataStore.edit { it[Keys.RAW_TAPS] = taps } }
    suspend fun saveLock(isLocked: Boolean) { context.dataStore.edit { it[Keys.IS_LOCKED] = isLocked } }
}

data class TapUiState(
    val rawTaps: Int = 0,
    val displayCount: Int = 0,
    val loopCycles: Int = 0,
    val isLocked: Boolean = false,
    val isInitializing: Boolean = true,
    val settings: AppSettings = AppSettings()
)

@OptIn(FlowPreview::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val feedbackManager: HapticManager = HapticManagerImpl(application)

    private val _rawTaps = MutableStateFlow(0)
    private val _isLocked = MutableStateFlow(false)
    private val _isInitializing = MutableStateFlow(true)
    
    var hasPlayedEntryAnimation = false

    val uiState: StateFlow<TapUiState> = combine(_rawTaps, _isLocked, _isInitializing, settingsRepository.settingsFlow) { taps, locked, initializing, settings ->
        val display = calculateDisplay(taps, settings.multiTapEnabled, settings.multiplier, settings.loopMode, settings.loopInterval, settings.continueAfterLimit)
        val loopCycles = if (settings.loopMode && settings.loopInterval > 0) (taps * (if (settings.multiTapEnabled) settings.multiplier else 1)) / settings.loopInterval else 0
        TapUiState(taps, display, loopCycles, locked, initializing, settings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TapUiState())

    init {
        viewModelScope.launch {
            _rawTaps.value = settingsRepository.getInitialTaps()
            _isLocked.value = settingsRepository.getInitialLock()
            _isInitializing.value = false 

            _rawTaps
                .drop(1) 
                .debounce(500L) 
                .onEach { taps ->
                    withContext(NonCancellable + Dispatchers.IO) {
                        settingsRepository.saveTaps(taps)
                    }
                }
                .launchIn(this)
        }

        viewModelScope.launch {
            settingsRepository.settingsFlow
                .map { it.ttsLanguage }
                .distinctUntilChanged()
                .collect { langCode ->
                    feedbackManager.updateTtsLanguage(langCode)
                }
        }
    }

    fun increment() {
        if (!_isInitializing.value && !_isLocked.value) {
            _rawTaps.value += 1
            executeFeedback()
        }
    }

    fun decrement() {
        if (!_isInitializing.value && !_isLocked.value && _rawTaps.value > 0) {
            _rawTaps.value -= 1
            executeFeedback()
        }
    }

    fun reset() {
        if (!_isInitializing.value && !_isLocked.value) {
            _rawTaps.value = 0
        }
    }

    fun toggleLock() {
        if (!_isInitializing.value) {
            _isLocked.value = !_isLocked.value
            viewModelScope.launch(Dispatchers.IO) { settingsRepository.saveLock(_isLocked.value) }
        }
    }

    private fun executeFeedback() {
        val currentState = uiState.value
        val display = calculateDisplay(_rawTaps.value, currentState.settings.multiTapEnabled, currentState.settings.multiplier, currentState.settings.loopMode, currentState.settings.loopInterval, currentState.settings.continueAfterLimit)
        
        feedbackManager.executeFeedback(
            display = display,
            languageCode = currentState.settings.ttsLanguage,
            useSound = currentState.settings.isSoundEnabled,
            useVibration = currentState.settings.isVibrationEnabled
        )
    }

    override fun onCleared() {
        feedbackManager.shutdown()
        super.onCleared()
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun calculateDisplay(raw: Int, isMulti: Boolean, mult: Int, isLoop: Boolean, limit: Int, cont: Boolean): Int {
    val absTotal = raw * (if (isMulti) mult else 1)
    if (isLoop && !cont && limit > 0) {
        return if (absTotal == 0) 0 else ((absTotal - 1) % limit) + 1
    }
    return absTotal
}

object SafeNavigator {
    private var lastClickTime: Long = 0
    private const val DEBOUNCE_DELAY = 300L

    fun execute(action: () -> Unit) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastClickTime >= DEBOUNCE_DELAY) {
            lastClickTime = now
            action()
        }
    }
}

object AppTransitions {
    private const val SLIDE_FRACTION = 0.125f
    private const val EXIT_DURATION = 200

    private val enterSlideSpec = spring<IntOffset>(
        dampingRatio = 0.65f,
        stiffness = 400f
    )

    private val exitSlideSpec = tween<IntOffset>(EXIT_DURATION, easing = FastOutSlowInEasing)
    
    private val fadeInSpec = tween<Float>(220, easing = LinearEasing)
    private val fadeOutSpec = tween<Float>(100, easing = FastOutLinearInEasing)

    val enterFromRight: EnterTransition =
        slideInHorizontally(initialOffsetX = { (it * SLIDE_FRACTION).toInt() }, animationSpec = enterSlideSpec) +
        fadeIn(animationSpec = fadeInSpec)

    val exitToLeft: ExitTransition =
        slideOutHorizontally(targetOffsetX = { -(it * SLIDE_FRACTION).toInt() }, animationSpec = exitSlideSpec) +
        fadeOut(animationSpec = fadeOutSpec)

    val enterFromLeft: EnterTransition =
        slideInHorizontally(initialOffsetX = { -(it * SLIDE_FRACTION).toInt() }, animationSpec = enterSlideSpec) +
        fadeIn(animationSpec = fadeInSpec)

    val exitToRight: ExitTransition =
        slideOutHorizontally(targetOffsetX = { (it * SLIDE_FRACTION).toInt() }, animationSpec = exitSlideSpec) +
        fadeOut(animationSpec = fadeOutSpec)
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

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private var isMainScreenVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
              
        enableEdgeToEdge() 
        volumeControlStream = AudioManager.STREAM_MUSIC

        val content: View = findViewById(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    return if (viewModel.uiState.value.isInitializing) {
                        false 
                    } else {
                        content.viewTreeObserver.removeOnPreDrawListener(this)
                        true
                    }
                }
            }
        )

        setContent {
            val uiState by viewModel.uiState.collectAsState()

            TapCounterTheme(themeMode = uiState.settings.themeMode, appPalette = uiState.settings.appPalette, amoledBlack = uiState.settings.amoledBlack) {
                val navController = rememberNavController()
                
                DisposableEffect(navController) {
                    val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
                        isMainScreenVisible = destination.route == "main"
                    }
                    navController.addOnDestinationChangedListener(listener)
                    onDispose { navController.removeOnDestinationChangedListener(listener) }
                }
                
                Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    NavHost(
                        modifier = Modifier.fillMaxSize(),
                        navController = navController, 
                        startDestination = "main", 
                        enterTransition = { AppTransitions.enterFromRight },
                        exitTransition = { AppTransitions.exitToLeft },
                        popEnterTransition = { AppTransitions.enterFromLeft },
                        popExitTransition = { AppTransitions.exitToRight }
                    ) {
                        composable("main") {
                            MainScreen(
                                uiState = uiState, 
                                viewModel = viewModel, 
                                onSettingsNavigate = { highlight -> 
                                    SafeNavigator.execute {
                                        navController.navigate("settings?highlight=$highlight") 
                                    }
                                }
                            )
                        }
                        
                        composable(
                            route = "settings?highlight={highlight}", 
                            arguments = listOf(navArgument("highlight") { defaultValue = ""; type = NavType.StringType })
                        ) { backStackEntry ->
                            val highlight = backStackEntry.arguments?.getString("highlight") ?: ""
                            SettingsScreen(
                                onBack = { 
                                    SafeNavigator.execute { navController.popBackStack() }
                                }, 
                                onAboutNavigate = { 
                                    SafeNavigator.execute { navController.navigate("about") }
                                },
                                settings = uiState.settings, 
                                dataStore = applicationContext.dataStore, 
                                highlight = highlight
                            )
                        }
                        
                        composable("about") {
                            val context = LocalContext.current 
                            AboutScreen(
                                onBack = { 
                                    SafeNavigator.execute { navController.popBackStack() }
                                },
                                onGitHubClick = {
                                    SafeNavigator.execute {
                                        val intent = android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse("https://github.com/XuperUzer/TapCount")
                                        )
                                        context.startActivity(intent)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (isMainScreenVisible && viewModel.uiState.value.settings.volumeBtnEnabled && (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            if (event?.repeatCount == 0) {
                if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                    viewModel.increment()
                } else {
                    viewModel.decrement()
                }
            }
            return true 
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (isMainScreenVisible && viewModel.uiState.value.settings.volumeBtnEnabled && (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            return true 
        }
        return super.onKeyUp(keyCode, event)
    }
}

@Composable
fun MainScreen(uiState: TapUiState, viewModel: MainViewModel, onSettingsNavigate: (String) -> Unit) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val coroutineScope = rememberCoroutineScope()
    
    val entryAnimProgress = remember { Animatable(if (viewModel.hasPlayedEntryAnimation) 1f else 0f) }

    LaunchedEffect(uiState.settings.isKeepScreenOn) { view.keepScreenOn = uiState.settings.isKeepScreenOn }

    LaunchedEffect(Unit) {
        if (!viewModel.hasPlayedEntryAnimation) {
            entryAnimProgress.animateTo(1f, animationSpec = tween(500, easing = FastOutSlowInEasing))
            viewModel.hasPlayedEntryAnimation = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val scale = 0.9f + (0.1f * entryAnimProgress.value)
                scaleX = scale
                scaleY = scale
                alpha = entryAnimProgress.value
            }
            .pointerInput(Unit) {
                val touchSlop = viewConfiguration.touchSlop 

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val press = PressInteraction.Press(down.position)
                    coroutineScope.launch { interactionSource.emit(press) }

                    var isTapValid = true

                    do {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id }

                        if (change != null) {
                            if ((change.position - down.position).getDistance() > touchSlop) {
                                isTapValid = false 
                            }
                            if (change.isConsumed) {
                                isTapValid = false
                            }
                        }
                    } while (event.changes.any { it.pressed })

                    val releaseChange = currentEvent.changes.firstOrNull { it.id == down.id }

                    if (isTapValid && releaseChange != null && !releaseChange.isConsumed) {
                        viewModel.increment()
                        coroutineScope.launch { interactionSource.emit(PressInteraction.Release(press)) }
                    } else {
                        coroutineScope.launch { interactionSource.emit(PressInteraction.Cancel(press)) }
                    }
                }
            }
            .windowInsetsPadding(WindowInsets.systemBars), 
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
                    displayCount = uiState.displayCount,
                    rawTaps = uiState.rawTaps,
                    loopCycles = uiState.loopCycles,
                    isMultiTapEnabled = uiState.settings.multiTapEnabled,
                    multiplier = uiState.settings.multiplier,
                    isLoopMode = uiState.settings.loopMode,
                    loopInterval = uiState.settings.loopInterval,
                    interactionSource = interactionSource,
                    onPillClick = { type -> onSettingsNavigate(type) }
                )
            }
        }
        
        BottomControlPanel(isLocked = uiState.isLocked, onReset = { viewModel.reset() }, onToggleLock = { viewModel.toggleLock() }, onReverse = { viewModel.decrement() })
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AnimatedPillText(text: String, fontSize: TextUnit, color: Color = MaterialTheme.colorScheme.onSurface) {
    AnimatedContent(
        targetState = text, 
        transitionSpec = { 
            (fadeIn(tween(300)) + scaleIn(spring(dampingRatio = 0.6f, stiffness = 400f), initialScale = 0.85f)) togetherWith 
            (fadeOut(tween(300)) + scaleOut(spring(dampingRatio = 0.6f, stiffness = 400f), targetScale = 1.15f)) using SizeTransform(clip = false)
        },
        contentAlignment = Alignment.Center,
        label = "pillAnim"
    ) { textToDraw ->
        Text(textToDraw, fontFamily = TTRoundsFont, fontWeight = FontWeight.ExtraBold, fontSize = fontSize, color = color)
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
        
        val settingsInteraction = remember { MutableInteractionSource() }
        val isSettingsPressed by settingsInteraction.collectIsPressedAsState()
        val settingsRadius by animateDpAsState(if (isSettingsPressed) 24.dp else 16.dp, BouncySpring, label = "")
        val settingsBg by animateColorAsState(if (isSettingsPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer, tween(300), label = "")
        val settingsTint by animateColorAsState(if (isSettingsPressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer, tween(300), label = "")

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(settingsRadius))
                .background(settingsBg)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(0.3f), RoundedCornerShape(settingsRadius))
                .clickable(interactionSource = settingsInteraction, indication = null, onClick = onSettingsClick), 
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Settings, "Settings", modifier = Modifier.size(24.dp), tint = settingsTint)
        }
    }
}

@Composable
fun BottomControlPanel(isLocked: Boolean, onReset: () -> Unit, onToggleLock: () -> Unit, onReverse: () -> Unit) {
    val btns = listOf(Triple("ZERO", Icons.Filled.Refresh, onReset), Triple(if (isLocked) "LOCKED" else "LOCK", Icons.Filled.Lock, onToggleLock), Triple("UNDO", Icons.AutoMirrored.Filled.ArrowBack, onReverse))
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
fun MorphingTapIndicator(
    size: Dp, 
    displayCount: Int,
    rawTaps: Int,
    loopCycles: Int,
    isMultiTapEnabled: Boolean,
    multiplier: Int,
    isLoopMode: Boolean,
    loopInterval: Int,
    interactionSource: MutableInteractionSource, 
    onPillClick: (String) -> Unit
) {
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val shapeIndex = remember(displayCount) { 
        ((displayCount % MorphShapes.size) + MorphShapes.size) % MorphShapes.size 
    }
    val shape = MorphShapes[shapeIndex]
    val off = if (isPressed) 15f else 0f
    
    val density = androidx.compose.ui.platform.LocalDensity.current
    val (basePxRatio, maxSafeWidthPx) = remember(size, density) {
        val ratio = size.value / 350f
        val safeWidthPx = with(density) { (size * 0.90f).toPx() }
        Pair(ratio, safeWidthPx)
    }

    val textStyle = remember(basePxRatio) {
        TextStyle(
            fontSize = (150f * basePxRatio).sp, 
            fontWeight = FontWeight.Black, 
            fontFamily = TTRoundsFont,
            platformStyle = PlatformTextStyle(includeFontPadding = false), 
            textAlign = TextAlign.Center
        )
    }

    val pillPaddingY = remember(basePxRatio) { (36 * basePxRatio).dp }
    val pillPaddingXInner = remember(basePxRatio) { (16 * basePxRatio).dp }
    val pillPaddingYInner = remember(basePxRatio) { (6 * basePxRatio).dp }
    val pillIconBoxSize = remember(basePxRatio) { (28 * basePxRatio).dp }
    val pillIconSize = remember(basePxRatio) { (16 * basePxRatio).dp }
    val pillFontSize = remember(basePxRatio) { (16 * basePxRatio).sp }
    val pillSpacer = remember(basePxRatio) { (10 * basePxRatio).dp }
    val textVerticalPadding = remember(basePxRatio) { (16 * basePxRatio).dp }

    val ts by animateDpAsState(((shape[0] - off) * basePxRatio).coerceAtLeast(0f).dp, BouncySpring, label="ts")
    val te by animateDpAsState(((shape[1] - off) * basePxRatio).coerceAtLeast(0f).dp, BouncySpring, label="te")
    val be by animateDpAsState(((shape[2] - off) * basePxRatio).coerceAtLeast(0f).dp, BouncySpring, label="be")
    val bs by animateDpAsState(((shape[3] - off) * basePxRatio).coerceAtLeast(0f).dp, BouncySpring, label="bs")
    val dynShape = RoundedCornerShape(ts.coerceAtLeast(0.dp), te.coerceAtLeast(0.dp), be.coerceAtLeast(0.dp), bs.coerceAtLeast(0.dp))

    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()

    Box(
        modifier = Modifier.fillMaxSize().clip(dynShape).background(MaterialTheme.colorScheme.primaryContainer).border(1.dp, MaterialTheme.colorScheme.primary.copy(0.2f), dynShape),
        contentAlignment = Alignment.Center
    ) {
        val targetText = displayCount.toString()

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
            var blurValue by remember { mutableStateOf(16f) }
            var alphaValue by remember { mutableStateOf(0f) }

            LaunchedEffect(textToDraw) {
                blurValue = 16f
                alphaValue = 0f
                animate(16f, 0f, animationSpec = tween(350, easing = LinearOutSlowInEasing)) { value, _ -> 
                    blurValue = value 
                    alphaValue = 1f - (value / 16f)
                }
            }

            val textWidthPx = remember(textToDraw, textStyle) {
                textMeasurer.measure(
                    text = androidx.compose.ui.text.AnnotatedString(textToDraw),
                    style = textStyle,
                    maxLines = 1
                ).size.width
            }
            
            val targetScaleX = if (textWidthPx > maxSafeWidthPx && textWidthPx > 0) {
                maxSafeWidthPx / textWidthPx
            } else {
                1f
            }

            val animatedScaleX by animateFloatAsState(targetScaleX, SmoothFloatSpring, label="scaleX")

            Text(
                text = textToDraw, 
                style = textStyle,
                maxLines = 1, softWrap = false, color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .wrapContentWidth(unbounded = true, align = Alignment.CenterHorizontally)
                    .graphicsLayer {
                        scaleX = animatedScaleX
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.5f)
                    }
                    .then(
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                            Modifier.blur(radius = blurValue.dp.coerceAtLeast(0.dp), edgeTreatment = BlurredEdgeTreatment.Unbounded)
                        } else {
                            Modifier.alpha(alphaValue.coerceIn(0f, 1f))
                        }
                    )
                    .padding(vertical = textVerticalPadding) 
            )
        }
        
        val pillBgColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        val pillIconBoxColor = MaterialTheme.colorScheme.primaryContainer
        val pillIconTintColor = MaterialTheme.colorScheme.primary

        if (isMultiTapEnabled && multiplier > 1) {
            Box(modifier = Modifier.align(Alignment.TopCenter).padding(top = pillPaddingY).clip(CircleShape).background(pillBgColor)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = pillPaddingYInner, end = pillPaddingXInner, top = pillPaddingYInner, bottom = pillPaddingYInner)) {
                    Box(modifier = Modifier.size(pillIconBoxSize).clip(CircleShape).background(pillIconBoxColor), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(pillIconSize), tint = pillIconTintColor)
                    }
                    Spacer(Modifier.width(pillSpacer))
                    AnimatedPillText("$rawTaps", pillFontSize)
                }
            }
            
            val multiInteraction = remember { MutableInteractionSource() }
            val isMultiPressed by multiInteraction.collectIsPressedAsState()
            val multiRadius by animateDpAsState(if (isMultiPressed) 14.dp else 50.dp, BouncySpring, label = "")
            val multiIconRadius by animateDpAsState(if (isMultiPressed) 8.dp else 50.dp, BouncySpring, label = "")
            val multiBg by animateColorAsState(if (isMultiPressed) MaterialTheme.colorScheme.primary else pillBgColor, tween(300), label = "")
            val multiIconBg by animateColorAsState(if (isMultiPressed) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f) else pillIconBoxColor, tween(300), label = "")
            val multiTint by animateColorAsState(if (isMultiPressed) MaterialTheme.colorScheme.onPrimary else pillIconTintColor, tween(300), label = "")
            val multiText by animateColorAsState(if (isMultiPressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, tween(300), label = "")

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = pillPaddingY)
                    .clip(RoundedCornerShape(multiRadius))
                    .background(multiBg)
                    .clickable(interactionSource = multiInteraction, indication = null, onClick = { onPillClick("multi_tap") })
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = pillPaddingYInner, end = pillPaddingXInner, top = pillPaddingYInner, bottom = pillPaddingYInner)) {
                    Box(modifier = Modifier.size(pillIconBoxSize).clip(RoundedCornerShape(multiIconRadius)).background(multiIconBg), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(pillIconSize), tint = multiTint)
                    }
                    Spacer(Modifier.width(pillSpacer))
                    AnimatedPillText("$multiplier", pillFontSize, multiText)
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
            
            val loopInteraction = remember { MutableInteractionSource() }
            val isLoopPressed by loopInteraction.collectIsPressedAsState()
            val loopRadius by animateDpAsState(if (isLoopPressed) 14.dp else 50.dp, BouncySpring, label = "")
            val loopIconRadius by animateDpAsState(if (isLoopPressed) 8.dp else 50.dp, BouncySpring, label = "")
            val loopBg by animateColorAsState(if (isLoopPressed) MaterialTheme.colorScheme.primary else pillBgColor, tween(300), label = "")
            val loopIconBg by animateColorAsState(if (isLoopPressed) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f) else pillIconBoxColor, tween(300), label = "")
            val loopTint by animateColorAsState(if (isLoopPressed) MaterialTheme.colorScheme.onPrimary else pillIconTintColor, tween(300), label = "")
            val loopText by animateColorAsState(if (isLoopPressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, tween(300), label = "")

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = pillPaddingY)
                    .clip(RoundedCornerShape(loopRadius))
                    .background(loopBg)
                    .clickable(interactionSource = loopInteraction, indication = null, onClick = { onPillClick("loop_mode") })
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = pillPaddingYInner, end = pillPaddingXInner, top = pillPaddingYInner, bottom = pillPaddingYInner)) {
                    Box(modifier = Modifier.size(pillIconBoxSize).clip(RoundedCornerShape(loopIconRadius)).background(loopIconBg), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Loop, contentDescription = null, modifier = Modifier.size(pillIconSize), tint = loopTint)
                    }
                    Spacer(Modifier.width(pillSpacer))
                    AnimatedPillText("$loopInterval", pillFontSize, loopText)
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
