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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

val Context.dataStore by preferencesDataStore(name = "tap_settings")

const val APP_VERSION = "1.0.0"

private const val TTS_LOAD_SETTLE_MS = 600L
private val PREVIEW_NUMBERS = listOf(1L, 2L, 3L, 4L, 5L)
private const val LANGUAGE_SWITCH_SETTLE_MS = 220L
private const val PREVIEW_TIMEOUT_MS = 10_000L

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

object SettingsKeys {
    val THEME_MODE = intPreferencesKey("theme_mode")
    val APP_PALETTE = stringPreferencesKey("app_palette")
    val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
    val TTS_LANGUAGE = stringPreferencesKey("tts_language")
    val MULTI_TAP_ENABLED = booleanPreferencesKey("multi_tap_enabled")
    val MULTIPLIER = intPreferencesKey("multiplier")
    val SOUND = booleanPreferencesKey("sound")
    val VIBRATION = booleanPreferencesKey("vibration")
    val LOOP_MODE = booleanPreferencesKey("loop_mode")
    val LOOP_INTERVAL = intPreferencesKey("loop_interval")
    val CONTINUE_AFTER_LIMIT = booleanPreferencesKey("continue_after_limit")
    val SCREEN_AWAKE = booleanPreferencesKey("screen_awake")
    val VOLUME_KEY = booleanPreferencesKey("volume_key")
    val RAW_TAPS = intPreferencesKey("persistent_raw_taps")
    val IS_LOCKED = booleanPreferencesKey("persistent_is_locked")
}

private val DefaultSettings = AppSettings()

class SettingsRepository(private val context: Context) {
    private fun Preferences.toSettings(): AppSettings = AppSettings(
        themeMode = this[SettingsKeys.THEME_MODE] ?: DefaultSettings.themeMode,
        appPalette = this[SettingsKeys.APP_PALETTE] ?: DefaultSettings.appPalette,
        amoledBlack = this[SettingsKeys.AMOLED_BLACK] ?: DefaultSettings.amoledBlack,
        ttsLanguage = this[SettingsKeys.TTS_LANGUAGE] ?: DefaultSettings.ttsLanguage,
        multiTapEnabled = this[SettingsKeys.MULTI_TAP_ENABLED] ?: DefaultSettings.multiTapEnabled,
        multiplier = this[SettingsKeys.MULTIPLIER] ?: DefaultSettings.multiplier,
        isSoundEnabled = this[SettingsKeys.SOUND] ?: DefaultSettings.isSoundEnabled,
        isVibrationEnabled = this[SettingsKeys.VIBRATION] ?: DefaultSettings.isVibrationEnabled,
        loopMode = this[SettingsKeys.LOOP_MODE] ?: DefaultSettings.loopMode,
        loopInterval = this[SettingsKeys.LOOP_INTERVAL] ?: DefaultSettings.loopInterval,
        continueAfterLimit = this[SettingsKeys.CONTINUE_AFTER_LIMIT] ?: DefaultSettings.continueAfterLimit,
        isKeepScreenOn = this[SettingsKeys.SCREEN_AWAKE] ?: DefaultSettings.isKeepScreenOn,
        volumeBtnEnabled = this[SettingsKeys.VOLUME_KEY] ?: DefaultSettings.volumeBtnEnabled
    )

    private val prefsFlow: Flow<Preferences> = context.dataStore.data
        .catch { cause ->
            if (cause is IOException) emit(emptyPreferences()) else throw cause
        }

    val persistedFlow: Flow<PersistedState> = prefsFlow
        .map { prefs ->
            PersistedState(
                settings = prefs.toSettings(),
                taps = prefs[SettingsKeys.RAW_TAPS] ?: 0,
                isLocked = prefs[SettingsKeys.IS_LOCKED] ?: false
            )
        }
        .distinctUntilChanged()

    suspend fun saveTaps(taps: Int) { context.dataStore.edit { it[SettingsKeys.RAW_TAPS] = taps } }
    suspend fun saveLock(isLocked: Boolean) { context.dataStore.edit { it[SettingsKeys.IS_LOCKED] = isLocked } }
}

data class PersistedState(
    val settings: AppSettings,
    val taps: Int,
    val isLocked: Boolean
)

data class TapUiState(
    val rawTaps: Int = 0,
    val displayCount: Long = 0L,
    val loopCycles: Long = 0L,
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

    private val _settings = MutableStateFlow(AppSettings())

    private val _isPreviewing = MutableStateFlow(false)
    val isPreviewing: StateFlow<Boolean> = _isPreviewing.asStateFlow()
    private var previewJob: Job? = null
    private var speechSettleJob: Job? = null
    private var lastSpokenLanguage: String? = null
    @Volatile private var savedTaps = 0

    var hasPlayedEntryAnimation = false
    var hasWarmedUpSettings = false

    val uiState: StateFlow<TapUiState> = combine(_rawTaps, _isLocked, _isInitializing, _settings) { taps, locked, initializing, settings ->
        val display = calculateDisplay(taps, settings.multiTapEnabled, settings.multiplier, settings.loopMode, settings.loopInterval, settings.continueAfterLimit)
        val loopCycles = if (settings.loopMode && settings.loopInterval > 0) (taps.toLong() * (if (settings.multiTapEnabled) settings.multiplier else 1).toLong()) / settings.loopInterval else 0L
        TapUiState(taps, display, loopCycles, locked, initializing, settings)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TapUiState())

    init {
        viewModelScope.launch {
            settingsRepository.persistedFlow.collect { persisted ->
                _settings.value = persisted.settings
                if (_isInitializing.value) {
                    _rawTaps.value = persisted.taps
                    _isLocked.value = persisted.isLocked
                    _isInitializing.value = false
                }
            }
        }

        viewModelScope.launch {
            _rawTaps
                .drop(1) 
                .debounce(500L) 
                .onEach { taps ->
                    withContext(NonCancellable + Dispatchers.IO) {
                        settingsRepository.saveTaps(taps)
                    }
                    savedTaps = taps
                }
                .launchIn(this)
        }

        viewModelScope.launch {
            _settings
                .map { it.ttsLanguage }
                .distinctUntilChanged()
                .collect { langCode ->
                    feedbackManager.updateTtsLanguage(langCode)
                }
        }
    }

    fun increment() {
        if (!_isInitializing.value && !_isLocked.value) {
            if (_rawTaps.value < Int.MAX_VALUE) _rawTaps.value += 1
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
        val settings = _settings.value
        val display = calculateDisplay(_rawTaps.value, settings.multiTapEnabled, settings.multiplier, settings.loopMode, settings.loopInterval, settings.continueAfterLimit)
        val languageCode = settings.ttsLanguage

        if (lastSpokenLanguage == languageCode) {
            speechSettleJob?.cancel()
            speechSettleJob = null
            speak(display, settings)
            return
        }

        lastSpokenLanguage = languageCode
        feedbackManager.updateTtsLanguage(languageCode)
        speechSettleJob?.cancel()
        speechSettleJob = viewModelScope.launch {
            delay(LANGUAGE_SWITCH_SETTLE_MS)
            speechSettleJob = null
            speak(display, settings)
        }
    }

    private fun speak(display: Long, settings: AppSettings) {
        try {
            feedbackManager.executeFeedback(
                display = display,
                languageCode = settings.ttsLanguage,
                useSound = settings.isSoundEnabled,
                useVibration = settings.isVibrationEnabled
            )
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (t: Throwable) {
            lastSpokenLanguage = null
        }
    }

    fun previewVoice() {
        if (_isPreviewing.value) {
            previewJob?.cancel()
            previewJob = null
            _isPreviewing.value = false
            feedbackManager.stopSpeaking()
            return
        }

        val languageCode = _settings.value.ttsLanguage
        previewJob = viewModelScope.launch {
            _isPreviewing.value = true
            try {
                feedbackManager.updateTtsLanguage(languageCode)
                delay(TTS_LOAD_SETTLE_MS)
                lastSpokenLanguage = languageCode
                withTimeoutOrNull(PREVIEW_TIMEOUT_MS) {
                    awaitSequence(PREVIEW_NUMBERS, languageCode)
                }
            } catch (cancel: CancellationException) {
                feedbackManager.stopSpeaking()
                throw cancel
            } catch (t: Throwable) {
                lastSpokenLanguage = null
            } finally {
                _isPreviewing.value = false
                previewJob = null
            }
        }
    }

    private suspend fun awaitSequence(numbers: List<Long>, languageCode: String) {
        suspendCancellableCoroutine<Unit> { continuation ->
            feedbackManager.speakSequence(numbers, languageCode) {
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }

    override fun onCleared() {
        previewJob?.cancel()
        previewJob = null
        speechSettleJob?.cancel()
        speechSettleJob = null
        val taps = _rawTaps.value
        if (taps != savedTaps) {
            savedTaps = taps
            kotlinx.coroutines.runBlocking(Dispatchers.IO) { settingsRepository.saveTaps(taps) }
        }
        feedbackManager.shutdown()
        super.onCleared()
    }

    fun flushTaps() {
        val taps = _rawTaps.value
        if (taps == savedTaps) return
        savedTaps = taps
        viewModelScope.launch(NonCancellable + Dispatchers.IO) { settingsRepository.saveTaps(taps) }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun calculateDisplay(raw: Int, isMulti: Boolean, mult: Int, isLoop: Boolean, limit: Int, cont: Boolean): Long {
    val absTotal = raw.toLong() * (if (isMulti) mult.toLong() else 1L)
    if (isLoop && !cont && limit > 0) {
        return if (absTotal == 0L) 0L else ((absTotal - 1L) % limit.toLong()) + 1L
    }
    return absTotal
}

object SafeNavigator {
    private const val EXTERNAL_GUARD_MS = 500L
    private var lastExternalKey: String? = null
    private var lastExternalTime: Long = 0L

    private fun baseRoute(route: String?): String = route?.substringBefore('?') ?: ""

    private fun isSettled(navController: NavController): Boolean {
        val entry = navController.currentBackStackEntry ?: return false
        return entry.lifecycle.currentState == Lifecycle.State.RESUMED
    }

    fun navigate(navController: NavController, route: String) {
        if (baseRoute(navController.currentDestination?.route) == baseRoute(route)) return
        if (!isSettled(navController)) return
        navController.navigate(route) { launchSingleTop = true }
    }

    fun back(navController: NavController) {
        if (navController.previousBackStackEntry == null) return
        if (!isSettled(navController)) return
        navController.popBackStack()
    }

    fun throttleExternal(key: String, action: () -> Unit) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (key == lastExternalKey && now - lastExternalTime < EXTERNAL_GUARD_MS) return
        lastExternalKey = key
        lastExternalTime = now
        action()
    }
}

object ScreenTransitions {
    private const val SLIDE_FRACTION = 0.125f

    private val enterSlideSpec = spring<IntOffset>(dampingRatio = 0.72f, stiffness = 650f)
    private val exitSlideSpec = tween<IntOffset>(170, easing = FastOutSlowInEasing)
    private val fadeInSpec = tween<Float>(200, easing = LinearEasing)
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
    floatArrayOf(175f, 175f, 175f, 175f), floatArrayOf(45f, 45f, 45f, 45f),
    floatArrayOf(20f, 175f, 20f, 175f), floatArrayOf(175f, 175f, 30f, 30f),
    floatArrayOf(30f, 30f, 175f, 175f), floatArrayOf(175f, 20f, 175f, 20f),
    floatArrayOf(75f, 20f, 75f, 20f), floatArrayOf(10f, 175f, 175f, 175f),
    floatArrayOf(175f, 45f, 45f, 45f), floatArrayOf(45f, 175f, 45f, 45f),
    floatArrayOf(80f, 80f, 80f, 80f), floatArrayOf(20f, 20f, 20f, 20f)
)
val TTRoundsFont = FontFamily(Font(R.font.tt_rounds, FontWeight.Bold))

val BouncySpring = spring<Dp>(dampingRatio = 0.55f, stiffness = 800f)
val BouncyFloatSpring = spring<Float>(dampingRatio = 0.55f, stiffness = 800f)
val SmoothFloatSpring = spring<Float>(dampingRatio = 0.6f, stiffness = 500f)
val ColorTween = tween<Color>(300)

data class Corners(val topStart: Float, val topEnd: Float, val bottomEnd: Float, val bottomStart: Float)

private val CornersConverter = TwoWayConverter<Corners, AnimationVector4D>(
    convertToVector = { AnimationVector4D(it.topStart, it.topEnd, it.bottomEnd, it.bottomStart) },
    convertFromVector = { Corners(it.v1, it.v2, it.v3, it.v4) }
)

private val BouncyCornersSpring = spring<Corners>(dampingRatio = 0.55f, stiffness = 800f)

@Composable
fun animateCorners(target: Corners): Corners =
    animateValueAsState(target, CornersConverter, animationSpec = BouncyCornersSpring).value

fun Corners.toShape(): RoundedCornerShape = RoundedCornerShape(topStart.coerceAtLeast(0f).dp, topEnd.coerceAtLeast(0f).dp, bottomEnd.coerceAtLeast(0f).dp, bottomStart.coerceAtLeast(0f).dp)

@Composable
fun rememberPressState(): Pair<MutableInteractionSource, Boolean> {
    val interaction = remember { MutableInteractionSource() }
    return interaction to interaction.collectIsPressedAsState().value
}

private val PillTextTransition: AnimatedContentTransitionScope<String>.() -> ContentTransform = {
    (fadeIn(tween(300)) + scaleIn(spring(dampingRatio = 0.6f, stiffness = 400f), initialScale = 0.85f)) togetherWith (fadeOut(tween(300)) + scaleOut(spring(dampingRatio = 0.6f, stiffness = 400f), targetScale = 1.15f)) using SizeTransform(clip = false)
}

val CatppuccinDark = darkColorScheme(
    primary = Color(0xFFCBA6F7),
    onPrimary = Color(0xFF180B28),
    primaryContainer = Color(0xFF553779),
    onPrimaryContainer = Color(0xFFF4ECFF),
    secondary = Color(0xFFCDB8E5),
    onSecondary = Color(0xFF191122),
    secondaryContainer = Color(0xFF4C3B62),
    onSecondaryContainer = Color(0xFFF4ECFF),
    tertiary = Color(0xFFF7A6D2),
    onTertiary = Color(0xFF280B1B),
    tertiaryContainer = Color(0xFF693451),
    onTertiaryContainer = Color(0xFFFFE9F5),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF1E1E2E),
    onBackground = Color(0xFFE2E2E9),
    surface = Color(0xFF1E1E2E),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF40404F),
    onSurfaceVariant = Color(0xFFC0C0CE),
    outline = Color(0xFF8F8FA3),
    outlineVariant = Color(0xFF454554),
    surfaceContainerLowest = Color(0xFF17171D),
    surfaceContainerLow = Color(0xFF272731),
    surfaceContainer = Color(0xFF292935),
    surfaceContainerHigh = Color(0xFF2D2D3A),
    surfaceContainerHighest = Color(0xFF333341),
    inverseSurface = Color(0xFFE3E3E8),
    inverseOnSurface = Color(0xFF272735),
    inversePrimary = Color(0xFF6B1DC9),
    scrim = Color(0xFF000000),
)

val CatppuccinLight = lightColorScheme(
    primary = Color(0xFF8839EF),
    onPrimary = Color(0xFFFCFCFD),
    primaryContainer = Color(0xFFD0ACFD),
    onPrimaryContainer = Color(0xFF3E2261),
    secondary = Color(0xFF8D62C6),
    onSecondary = Color(0xFF050307),
    secondaryContainer = Color(0xFFD3BCF0),
    onSecondaryContainer = Color(0xFF4D326F),
    tertiary = Color(0xFFEF39A0),
    onTertiary = Color(0xFF290A1C),
    tertiaryContainer = Color(0xFFF2AAD3),
    onTertiaryContainer = Color(0xFF4F203A),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFEFF1F5),
    onBackground = Color(0xFF14181F),
    surface = Color(0xFFEFF1F5),
    onSurface = Color(0xFF14181F),
    surfaceVariant = Color(0xFFE2E4E9),
    onSurfaceVariant = Color(0xFF454E5E),
    outline = Color(0xFF737B8C),
    outlineVariant = Color(0xFFC7CAD1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFE4EDFD),
    surfaceContainer = Color(0xFFDEE7F7),
    surfaceContainerHigh = Color(0xFFD7DFEE),
    surfaceContainerHighest = Color(0xFFCFD6E5),
    inverseSurface = Color(0xFF272C35),
    inverseOnSurface = Color(0xFFE9EAED),
    inversePrimary = Color(0xFFCCAEF4),
    scrim = Color(0xFF000000),
)

val OceanDark = darkColorScheme(
    primary = Color(0xFF82B1FF),
    onPrimary = Color(0xFF08152B),
    primaryContainer = Color(0xFF30466A),
    onPrimaryContainer = Color(0xFFE6F0FF),
    secondary = Color(0xFF9EB8E3),
    onSecondary = Color(0xFF101723),
    secondaryContainer = Color(0xFF364359),
    onSecondaryContainer = Color(0xFFE6F0FF),
    tertiary = Color(0xFFD082FF),
    onTertiary = Color(0xFF1E082B),
    tertiaryContainer = Color(0xFF5A376E),
    onTertiaryContainer = Color(0xFFF7EBFF),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFE2E4E9),
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFE2E4E9),
    surfaceVariant = Color(0xFF40444F),
    onSurfaceVariant = Color(0xFFC0C4CE),
    outline = Color(0xFF8F95A3),
    outlineVariant = Color(0xFF454954),
    surfaceContainerLowest = Color(0xFF0F1114),
    surfaceContainerLow = Color(0xFF1B1E23),
    surfaceContainer = Color(0xFF1E2126),
    surfaceContainerHigh = Color(0xFF21242A),
    surfaceContainerHighest = Color(0xFF252930),
    inverseSurface = Color(0xFFE3E4E8),
    inverseOnSurface = Color(0xFF272B35),
    inversePrimary = Color(0xFF0B59DA),
    scrim = Color(0xFF000000),
)

val OceanLight = lightColorScheme(
    primary = Color(0xFF005BBC),
    onPrimary = Color(0xFFFCFCFD),
    primaryContainer = Color(0xFF9CC0E5),
    onPrimaryContainer = Color(0xFF1A324B),
    secondary = Color(0xFF2A5C92),
    onSecondary = Color(0xFFFCFCFD),
    secondaryContainer = Color(0xFFB0C8E2),
    onSecondaryContainer = Color(0xFF29415B),
    tertiary = Color(0xFF6100BC),
    onTertiary = Color(0xFFFCFCFD),
    tertiaryContainer = Color(0xFFD6B0FB),
    onTertiaryContainer = Color(0xFF3F2459),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF0F9FF),
    onBackground = Color(0xFF141B1F),
    surface = Color(0xFFF0F9FF),
    onSurface = Color(0xFF141B1F),
    surfaceVariant = Color(0xFFE2E6E9),
    onSurfaceVariant = Color(0xFF45545E),
    outline = Color(0xFF73828C),
    outlineVariant = Color(0xFFC7CDD1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFE0EFF8),
    surfaceContainer = Color(0xFFDAE8F2),
    surfaceContainerHigh = Color(0xFFD2E1EA),
    surfaceContainerHighest = Color(0xFFCAD8E0),
    inverseSurface = Color(0xFF272F35),
    inverseOnSurface = Color(0xFFE9EBED),
    inversePrimary = Color(0xFFA8D0FA),
    scrim = Color(0xFF000000),
)

val SunsetDark = darkColorScheme(
    primary = Color(0xFFFF8A65),
    onPrimary = Color(0xFF2B1008),
    primaryContainer = Color(0xFF643B2D),
    onPrimaryContainer = Color(0xFFFFEBE4),
    secondary = Color(0xFFDC9C88),
    onSecondary = Color(0xFF231410),
    secondaryContainer = Color(0xFF573C34),
    onSecondaryContainer = Color(0xFFFFEBE4),
    tertiary = Color(0xFFFF65DA),
    onTertiary = Color(0xFF2B0823),
    tertiaryContainer = Color(0xFF67335B),
    onTertiaryContainer = Color(0xFFFFE9FA),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF1F1A18),
    onBackground = Color(0xFFE9E4E2),
    surface = Color(0xFF1F1A18),
    onSurface = Color(0xFFE9E4E2),
    surfaceVariant = Color(0xFF4F4440),
    onSurfaceVariant = Color(0xFFCEC4C0),
    outline = Color(0xFFA3958F),
    outlineVariant = Color(0xFF544945),
    surfaceContainerLowest = Color(0xFF161312),
    surfaceContainerLow = Color(0xFF27211E),
    surfaceContainer = Color(0xFF2A2421),
    surfaceContainerHigh = Color(0xFF2E2724),
    surfaceContainerHighest = Color(0xFF342C29),
    inverseSurface = Color(0xFFE8E4E3),
    inverseOnSurface = Color(0xFF352B27),
    inversePrimary = Color(0xFFDA3D0B),
    scrim = Color(0xFF000000),
)

val SunsetLight = lightColorScheme(
    primary = Color(0xFFCA3F14),
    onPrimary = Color(0xFFFDFCFC),
    primaryContainer = Color(0xFFE7AF9D),
    onPrimaryContainer = Color(0xFF4C261B),
    secondary = Color(0xFFA1543D),
    onSecondary = Color(0xFFFDFCFC),
    secondaryContainer = Color(0xFFE4BDB1),
    onSecondaryContainer = Color(0xFF5C362A),
    tertiary = Color(0xFFCA149F),
    onTertiary = Color(0xFFFDFCFD),
    tertiaryContainer = Color(0xFFF1A8DF),
    onTertiaryContainer = Color(0xFF4E1F43),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFFFF3F0),
    onBackground = Color(0xFF1F1614),
    surface = Color(0xFFFFF3F0),
    onSurface = Color(0xFF1F1614),
    surfaceVariant = Color(0xFFE9E4E2),
    onSurfaceVariant = Color(0xFF5E4A45),
    outline = Color(0xFF8C7873),
    outlineVariant = Color(0xFFD1C9C7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFDE8E3),
    surfaceContainer = Color(0xFFF5E2DD),
    surfaceContainerHigh = Color(0xFFEDDAD6),
    surfaceContainerHighest = Color(0xFFE4D2CE),
    inverseSurface = Color(0xFF352A27),
    inverseOnSurface = Color(0xFFEDE9E9),
    inversePrimary = Color(0xFFF3BFAF),
    scrim = Color(0xFF000000),
)

fun toneAt(hue: Float, saturation: Float, targetLuminance: Float): Color {
    fun tone(s: Float, v: Float) = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, s, v)))
    if (tone(saturation, 1f).luminance() > targetLuminance) {
        var low = 0f
        var high = 1f
        repeat(18) {
            val mid = (low + high) / 2f
            if (tone(saturation, mid).luminance() > targetLuminance) high = mid else low = mid
        }
        return tone(saturation, high)
    }
    var low = 0f
    var high = saturation
    repeat(18) {
        val mid = (low + high) / 2f
        if (tone(mid, 1f).luminance() < targetLuminance) high = mid else low = mid
    }
    return tone(low, 1f)
}

fun hueOf(color: Color): Float {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    return hsv[0]
}

private fun buildColorScheme(ctx: Context, darkTheme: Boolean, appPalette: String, amoledBlack: Boolean): ColorScheme {
    val isDynamicPalette = appPalette != "catppuccin" && appPalette != "ocean" && appPalette != "sunset"

    var colorScheme = when (appPalette) {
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

    if (isDynamicPalette && !darkTheme) {
        val primaryHue = hueOf(colorScheme.primary)
        val secondaryHue = hueOf(colorScheme.secondary)
        val tertiaryHue = hueOf(colorScheme.tertiary)
        colorScheme = colorScheme.copy(
            primaryContainer = toneAt(primaryHue, 0.32f, 0.50f),
            onPrimaryContainer = toneAt(primaryHue, 0.60f, 0.03f),
            secondaryContainer = toneAt(secondaryHue, 0.22f, 0.56f),
            onSecondaryContainer = toneAt(secondaryHue, 0.55f, 0.05f),
            tertiaryContainer = toneAt(tertiaryHue, 0.30f, 0.52f),
            onTertiaryContainer = toneAt(tertiaryHue, 0.60f, 0.03f)
        )
    }

    if (darkTheme && amoledBlack) colorScheme = colorScheme.copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0B0B0B),
        surfaceContainer = Color(0xFF121212),
        surfaceContainerHigh = Color(0xFF1B1B1B),
        surfaceContainerHighest = Color(0xFF262626)
    )

    return colorScheme
}

@Composable
fun TapCounterTheme(themeMode: Int, appPalette: String, amoledBlack: Boolean, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val isSystemDark = isSystemInDarkTheme()
    val darkTheme = when(themeMode) { 0 -> true; 1 -> false; else -> isSystemDark }

    val colorScheme = remember(ctx, darkTheme, appPalette, amoledBlack) {
        buildColorScheme(ctx, darkTheme, appPalette, amoledBlack)
    }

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
            val isPreviewing by viewModel.isPreviewing.collectAsState()

            TapCounterTheme(themeMode = uiState.settings.themeMode, appPalette = uiState.settings.appPalette, amoledBlack = uiState.settings.amoledBlack) {
                val navController = rememberNavController()

                DisposableEffect(navController) {
                    val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
                        isMainScreenVisible = destination.route == "main"
                    }
                    navController.addOnDestinationChangedListener(listener)
                    onDispose { navController.removeOnDestinationChangedListener(listener) }
                }

                var warmUpSettings by remember { mutableStateOf(!viewModel.hasWarmedUpSettings) }
                LaunchedEffect(Unit) {
                    if (warmUpSettings) {
                        withFrameNanos { }
                        withFrameNanos { }
                        warmUpSettings = false
                        viewModel.hasWarmedUpSettings = true
                    }
                }

                Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    if (warmUpSettings) {
                        Box(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0f }) {
                            SettingsScreen(
                                onBack = {},
                                onAboutNavigate = {},
                                settings = uiState.settings,
                                dataStore = applicationContext.dataStore,
                                highlight = ""
                            )
                        }
                    }
                    NavHost(
                        modifier = Modifier.fillMaxSize(),
                        navController = navController, 
                        startDestination = "main", 
                        enterTransition = { ScreenTransitions.enterFromRight },
                        exitTransition = { ScreenTransitions.exitToLeft },
                        popEnterTransition = { ScreenTransitions.enterFromLeft },
                        popExitTransition = { ScreenTransitions.exitToRight }
                    ) {
                        composable("main") {
                            MainScreen(
                                uiState = uiState, 
                                viewModel = viewModel, 
                                onSettingsNavigate = { highlight -> 
                                    SafeNavigator.navigate(navController, "settings?highlight=$highlight")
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
                                    SafeNavigator.back(navController)
                                }, 
                                onAboutNavigate = { 
                                    SafeNavigator.navigate(navController, "about")
                                },
                                settings = uiState.settings, 
                                dataStore = applicationContext.dataStore, 
                                highlight = highlight,
                                isPreviewing = isPreviewing,
                                onPreviewVoice = { viewModel.previewVoice() }
                            )
                        }

                        composable("about") {
                            val context = LocalContext.current 
                            AboutScreen(
                                onBack = { 
                                    SafeNavigator.back(navController)
                                },
                                onGitHubClick = {
                                    SafeNavigator.throttleExternal("github") {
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

    override fun onStop() {
        super.onStop()
        viewModel.flushTaps()
    }
}

@Composable
fun MainScreen(uiState: TapUiState, viewModel: MainViewModel, onSettingsNavigate: (String) -> Unit) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }

    val entryAnimProgress = remember { Animatable(if (viewModel.hasPlayedEntryAnimation) 1f else 0f) }

    val onSettingsClick = remember(onSettingsNavigate) { { onSettingsNavigate("") } }
    val onPillClick = remember(onSettingsNavigate) { { type: String -> onSettingsNavigate(type) } }
    val onReset = remember(viewModel) { { viewModel.reset() } }
    val onToggleLock = remember(viewModel) { { viewModel.toggleLock() } }
    val onReverse = remember(viewModel) { { viewModel.decrement() } }

    LaunchedEffect(uiState.settings.isKeepScreenOn) { view.keepScreenOn = uiState.settings.isKeepScreenOn }

    LaunchedEffect(Unit) {
        if (!viewModel.hasPlayedEntryAnimation) {
            withFrameNanos { }
            withFrameNanos { }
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
                    interactionSource.tryEmit(press)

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
                        interactionSource.tryEmit(PressInteraction.Release(press))
                    } else {
                        interactionSource.tryEmit(PressInteraction.Cancel(press))
                    }
                }
            }
            .windowInsetsPadding(WindowInsets.systemBars), 
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MainHeader(onSettingsClick = onSettingsClick)

        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp, vertical = 8.dp),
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
                    onPillClick = onPillClick
                )
            }
        }

        BottomControlPanel(isLocked = uiState.isLocked, onReset = onReset, onToggleLock = onToggleLock, onReverse = onReverse)
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AnimatedPillText(text: String, fontSize: TextUnit, color: Color = MaterialTheme.colorScheme.onSurface) {
    AnimatedContent(
        targetState = text, 
        transitionSpec = PillTextTransition,
        contentAlignment = Alignment.Center,
        label = "pillAnim"
    ) { textToDraw ->
        Text(textToDraw, fontFamily = TTRoundsFont, fontWeight = FontWeight.ExtraBold, fontSize = fontSize, color = color)
    }
}

@Composable
fun BackIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    val (interaction, pressed) = rememberPressState()
    val radius by animateDpAsState(if (pressed) 12.dp else 20.dp, BouncySpring, label = "backRadius")
    val bg by animateColorAsState(if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer, ColorTween, label = "backBg")
    val tint by animateColorAsState(if (pressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer, ColorTween, label = "backTint")

    Box(
        modifier = Modifier
            .padding(start = 8.dp, end = 8.dp)
            .size(40.dp)
            .clip(RoundedCornerShape(radius.coerceAtLeast(0.dp)))
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun CounterPill(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    iconOffsetY: Dp = 0.dp,
    iconBoxSize: Dp,
    iconSize: Dp,
    fontSize: TextUnit,
    spacer: Dp,
    padStart: Dp,
    padEnd: Dp,
    padVertical: Dp,
    bgColor: Color,
    iconBoxColor: Color,
    iconTint: Color
) {
    Box(modifier = modifier.clip(CircleShape).background(bgColor)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = padStart, end = padEnd, top = padVertical, bottom = padVertical)) {
            Box(modifier = Modifier.size(iconBoxSize).clip(CircleShape).background(iconBoxColor), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(iconSize).offset(y = iconOffsetY), tint = iconTint)
            }
            Spacer(Modifier.width(spacer))
            AnimatedPillText(text, fontSize)
        }
    }
}

@Composable
private fun ModePill(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    iconBoxSize: Dp,
    iconSize: Dp,
    fontSize: TextUnit,
    spacer: Dp,
    padStart: Dp,
    padEnd: Dp,
    padVertical: Dp,
    bgColor: Color,
    iconBoxColor: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    val (interaction, pressed) = rememberPressState()
    val radius by animateDpAsState(if (pressed) 14.dp else 50.dp, spring(dampingRatio = 0.85f, stiffness = 320f), label = "modePillRadius")
    val iconRadius by animateDpAsState(if (pressed) 8.dp else 50.dp, spring(dampingRatio = 0.85f, stiffness = 320f), label = "modePillIconRadius")
    val bg by animateColorAsState(if (pressed) MaterialTheme.colorScheme.primary else bgColor, tween(400, easing = FastOutSlowInEasing), label = "modePillBg")
    val iconBg by animateColorAsState(if (pressed) MaterialTheme.colorScheme.onPrimary else iconBoxColor, tween(400, easing = FastOutSlowInEasing), label = "modePillIconBg")
    val iconTintAnim by animateColorAsState(if (pressed) MaterialTheme.colorScheme.primary else iconTint, tween(400, easing = FastOutSlowInEasing), label = "modePillIconTint")
    val textColor by animateColorAsState(if (pressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, tween(400, easing = FastOutSlowInEasing), label = "modePillText")

    Box(modifier = modifier.clip(RoundedCornerShape(radius)).background(bg).clickable(interactionSource = interaction, indication = null, onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = padStart, end = padEnd, top = padVertical, bottom = padVertical)) {
            Box(modifier = Modifier.size(iconBoxSize).clip(RoundedCornerShape(iconRadius)).background(iconBg), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(iconSize), tint = iconTintAnim)
            }
            Spacer(Modifier.width(spacer))
            AnimatedPillText(text, fontSize, textColor)
        }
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

        val (settingsInteraction, isSettingsPressed) = rememberPressState()
        val settingsRadius by animateDpAsState(if (isSettingsPressed) 24.dp else 16.dp, BouncySpring, label = "")
        val settingsBg by animateColorAsState(if (isSettingsPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer, tween(300), label = "")
        val settingsTint by animateColorAsState(if (isSettingsPressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer, tween(300), label = "")

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(settingsRadius))
                .background(settingsBg)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(settingsRadius))
                .clickable(interactionSource = settingsInteraction, indication = LocalIndication.current, onClick = onSettingsClick), 
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Settings, "Settings", modifier = Modifier.size(24.dp), tint = settingsTint)
        }
    }
}

@Composable
fun BottomControlPanel(isLocked: Boolean, onReset: () -> Unit, onToggleLock: () -> Unit, onReverse: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
        ExpressiveActionButton(modifier = Modifier.weight(1f).padding(horizontal = 2.dp), text = "ZERO", icon = Icons.Filled.Refresh, isActive = false, baseCorners = CornerLeft, onClick = onReset)
        ExpressiveActionButton(modifier = Modifier.weight(1f).padding(horizontal = 2.dp), text = if (isLocked) "LOCKED" else "LOCK", icon = Icons.Filled.Lock, isActive = isLocked, baseCorners = if (isLocked) CornerFull else CornerSmall, onClick = onToggleLock)
        ExpressiveActionButton(modifier = Modifier.weight(1f).padding(horizontal = 2.dp), text = "UNDO", icon = Icons.AutoMirrored.Filled.ArrowBack, isActive = false, baseCorners = CornerRight, onClick = onReverse)
    }
}

private val CornerLeft = listOf(32.dp, 4.dp, 4.dp, 32.dp)
private val CornerFull = listOf(32.dp, 32.dp, 32.dp, 32.dp)
private val CornerSmall = listOf(4.dp, 4.dp, 4.dp, 4.dp)
private val CornerRight = listOf(4.dp, 32.dp, 32.dp, 4.dp)

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun MorphingTapIndicator(
    size: Dp, 
    displayCount: Long,
    rawTaps: Int,
    loopCycles: Long,
    isMultiTapEnabled: Boolean,
    multiplier: Int,
    isLoopMode: Boolean,
    loopInterval: Int,
    interactionSource: MutableInteractionSource, 
    onPillClick: (String) -> Unit
) {
    val isPressed by interactionSource.collectIsPressedAsState()

    val shapeIndex = remember(displayCount) {
        (((displayCount % MorphShapes.size) + MorphShapes.size) % MorphShapes.size).toInt()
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

    val cornersAnim = animateCorners(
        Corners(
            (shape[0] - off) * basePxRatio,
            (shape[1] - off) * basePxRatio,
            (shape[2] - off) * basePxRatio,
            (shape[3] - off) * basePxRatio
        )
    )
    val dynShape = cornersAnim.toShape()

    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()

    Box(
        modifier = Modifier.fillMaxSize().clip(dynShape).background(MaterialTheme.colorScheme.primaryContainer).border(1.dp, MaterialTheme.colorScheme.outlineVariant, dynShape),
        contentAlignment = Alignment.Center
    ) {
        val targetText = displayCount.toString()

        AnimatedContent(
            targetState = targetText, 
            transitionSpec = PillTextTransition,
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
                        if (blurValue > 0.05f) {
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                Modifier.blur(radius = blurValue.dp.coerceAtLeast(0.dp), edgeTreatment = BlurredEdgeTreatment.Unbounded)
                            } else {
                                Modifier.alpha(alphaValue.coerceIn(0f, 1f))
                            }
                        } else {
                            Modifier
                        }
                    )
                    .padding(vertical = textVerticalPadding) 
            )
        }

        val pillBgColor = MaterialTheme.colorScheme.surfaceContainerHigh
        val pillIconBoxColor = MaterialTheme.colorScheme.primary
        val pillIconTintColor = MaterialTheme.colorScheme.onPrimary

        if (isMultiTapEnabled && multiplier > 1) {
            CounterPill(
                icon = Icons.Filled.TouchApp, text = "$rawTaps",
                modifier = Modifier.align(Alignment.TopCenter).padding(top = pillPaddingY),
                iconOffsetY = (-1).dp,
                iconBoxSize = pillIconBoxSize, iconSize = pillIconSize, fontSize = pillFontSize, spacer = pillSpacer,
                padStart = pillPaddingYInner, padEnd = pillPaddingXInner, padVertical = pillPaddingYInner,
                bgColor = pillBgColor, iconBoxColor = pillIconBoxColor, iconTint = pillIconTintColor
            )
            ModePill(
                icon = Icons.Filled.Close, text = "$multiplier",
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = pillPaddingY),
                iconBoxSize = pillIconBoxSize, iconSize = pillIconSize, fontSize = pillFontSize, spacer = pillSpacer,
                padStart = pillPaddingYInner, padEnd = pillPaddingXInner, padVertical = pillPaddingYInner,
                bgColor = pillBgColor, iconBoxColor = pillIconBoxColor, iconTint = pillIconTintColor,
                onClick = { onPillClick("multi_tap") }
            )
        } else if (isLoopMode) {
            CounterPill(
                icon = Icons.Filled.CheckCircle, text = "$loopCycles",
                modifier = Modifier.align(Alignment.TopCenter).padding(top = pillPaddingY),
                iconBoxSize = pillIconBoxSize, iconSize = pillIconSize, fontSize = pillFontSize, spacer = pillSpacer,
                padStart = pillPaddingYInner, padEnd = pillPaddingXInner, padVertical = pillPaddingYInner,
                bgColor = pillBgColor, iconBoxColor = pillIconBoxColor, iconTint = pillIconTintColor
            )
            ModePill(
                icon = Icons.Filled.Loop, text = "$loopInterval",
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = pillPaddingY),
                iconBoxSize = pillIconBoxSize, iconSize = pillIconSize, fontSize = pillFontSize, spacer = pillSpacer,
                padStart = pillPaddingYInner, padEnd = pillPaddingXInner, padVertical = pillPaddingYInner,
                bgColor = pillBgColor, iconBoxColor = pillIconBoxColor, iconTint = pillIconTintColor,
                onClick = { onPillClick("loop_mode") }
            )
        }
    }
}

@Composable
fun ExpressiveActionButton(modifier: Modifier, text: String, icon: ImageVector, isActive: Boolean, baseCorners: List<Dp>, onClick: () -> Unit) {
    val (interactionSource, isPressed) = rememberPressState()
    val active = isActive || isPressed
    val cornersAnim = animateCorners(
        if (active) Corners(20f, 20f, 20f, 20f)
        else Corners(baseCorners[0].value, baseCorners[1].value, baseCorners[2].value, baseCorners[3].value)
    )
    val corners = cornersAnim.toShape()
    val bg by animateColorAsState(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer, tween(300), label="bg")
    val txt by animateColorAsState(if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer, tween(300), label="txt")

    Box(modifier = modifier.height(60.dp).clip(corners).background(bg).border(1.dp, MaterialTheme.colorScheme.outlineVariant, corners).clickable(interactionSource, null, onClick = onClick), contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, modifier = Modifier.size(22.dp).padding(end = 4.dp), tint = txt)
            Text(text, color = txt, fontWeight = FontWeight.ExtraBold, fontFamily = TTRoundsFont, fontSize = 13.sp, maxLines = 1)
        }
    }
}
