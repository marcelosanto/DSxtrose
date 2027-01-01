package com.capixabaapps.dsxtrose.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.capixabaapps.dsxtrose.core.DsperateNativeEngine
import com.capixabaapps.dsxtrose.core.SaveStateFiles
import com.capixabaapps.dsxtrose.data.DsperateRepository
import com.capixabaapps.dsxtrose.data.db.CheatEntity
import com.capixabaapps.dsxtrose.data.db.saveKey
import com.capixabaapps.dsxtrose.data.db.SaveStateEntity
import com.capixabaapps.dsxtrose.data.prefs.EmulatorSettings
import com.capixabaapps.dsxtrose.data.prefs.ScreenFilterMode
import com.capixabaapps.dsxtrose.data.prefs.ScreenLayoutMode
import com.capixabaapps.dsxtrose.data.prefs.VirtualLayoutCodec
import com.capixabaapps.dsxtrose.ui.EmulatorSession
import com.capixabaapps.dsxtrose.ui.skins.ControllerSkin
import com.capixabaapps.dsxtrose.ui.skins.ControllerSkins
import com.capixabaapps.dsxtrose.ui.skins.LandscapeLeftGrip
import com.capixabaapps.dsxtrose.ui.skins.LandscapeRightGrip
import com.capixabaapps.dsxtrose.ui.skins.PortraitControllerDeck
import com.capixabaapps.dsxtrose.ui.theme.AmberAccent
import com.capixabaapps.dsxtrose.ui.theme.CyanPrimary
import com.capixabaapps.dsxtrose.ui.theme.EmeraldAccent
import com.capixabaapps.dsxtrose.ui.theme.JetBrainsMonoFontFamily
import androidx.compose.runtime.rememberUpdatedState
import com.capixabaapps.dsxtrose.core.PresentationGate
import com.capixabaapps.dsxtrose.core.visibleScreens
import com.capixabaapps.dsxtrose.core.VisibleScreens
import com.capixabaapps.dsxtrose.core.frameHud
import com.capixabaapps.dsxtrose.core.FrameClock
import com.capixabaapps.dsxtrose.core.FramePolicy
import com.capixabaapps.dsxtrose.core.SessionQueue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import com.capixabaapps.dsxtrose.core.effectiveSkip
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun EmulatorScreen(
    session: EmulatorSession,
    repository: DsperateRepository,
    settings: EmulatorSettings,
    activeSkin: ControllerSkin,
    cheats: List<CheatEntity>,
    saveStates: List<SaveStateEntity>,
    gamepadButtonMask: Int,
    hasConnectedGamepad: Boolean,
    onSelectSkin: (String) -> Unit,
    onLayoutChange: (ScreenLayoutMode) -> Unit,
    onSwapScreensChange: (Boolean) -> Unit,
    onToggleCheat: (CheatEntity) -> Unit,
    onAddCheat: (name: String, code: String) -> Unit,
    onNotify: (String) -> Unit,
    onExit: (elapsedSeconds: Long) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val rom = session.rom
    val saveKey = remember(rom) { rom.saveKey }
    val coreEngine = remember(session) { DsperateNativeEngine(context.applicationContext) }
    val queue = remember(session) {
        SessionQueue { android.util.Log.e("DSxtrose", "Erro de sessão", it) }
    }
    DisposableEffect(queue) {
        queue.start(coreEngine::close)
        onDispose { queue.close() }
    }
    var ready by remember(session) { mutableStateOf(false) }
    var skipFailedAutoSave by remember(session) { mutableStateOf(false) }
    var leaving by remember(session) { mutableStateOf(false) }
    var foreground by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var isPaused by remember { mutableStateOf(false) }
    var fastForward by remember { mutableStateOf(false) }
    var touchControlsMask by remember { mutableIntStateOf(0) }
    val frameTick = remember(session) { mutableLongStateOf(0L) }
    var fpsDisplay by remember(rom.id) { mutableStateOf("— FPS") }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var showAddCheatDialog by remember { mutableStateOf(false) }
    var currentLayout by remember(rom.id, settings.layoutMode) {
        mutableStateOf(
            rom.preferredLayout?.let { name -> ScreenLayoutMode.entries.find { it.name == name } }
                ?: settings.layoutMode,
        )
    }
    var swapScreens by remember(settings.swapScreens) { mutableStateOf(settings.swapScreens) }

    val visible = visibleScreens(currentLayout == ScreenLayoutMode.SINGLE_MAIN, swapScreens)
    val filter = if (settings.lightMode) ScreenFilterMode.PIXEL_SHARP else settings.screenFilter

    fun showToast(msg: String) {
        statusBanner = msg
        scope.launch {
            delay(2000)
            if (statusBanner == msg) statusBanner = null
        }
    }

    val notifications = remember(session) { Channel<Unit>(Channel.CONFLATED) }
    fun presentLatest() {
        if (coreEngine.publishScreens()) frameTick.longValue++
    }
    LaunchedEffect(queue) {
        for (signal in notifications) {
            androidx.compose.runtime.withFrameNanos { presentLatest() }
        }
    }
    fun publishFrame(mask: VisibleScreens = VisibleScreens.BOTH) {
        coreEngine.captureScreens(mask)
        notifications.trySend(Unit)
    }

    suspend fun save(slot: Int, auto: Boolean, layout: String) {
        val bytes = coreEngine.serializeState()
        coreEngine.captureScreens() // A miniatura sempre inclui os dois LCDs.
        // Sem outro produtor durante o save. Drena o último quadro antes da miniatura.
        withContext(Dispatchers.Main.immediate) { presentLatest() }
        val (file, thumb) = SaveStateFiles.writeState(
            context, saveKey, slot, bytes, coreEngine.topBitmap, coreEngine.bottomBitmap,
        )
        repository.saveStateMetadata(
            SaveStateEntity(
                gameCode = rom.gameCode, saveKey = saveKey, slot = slot,
                label = if (slot == 0) "Auto-Save" else "Slot $slot",
                statePath = file.absolutePath, thumbnailPath = thumb?.absolutePath,
                sizeBytes = file.length(), isAutoSave = auto || slot == 0,
                layoutMode = layout,
            ),
        )
    }

    suspend fun restore(slot: Int) {
        val entity = repository.getSaveState(saveKey, slot) ?: error("Slot $slot está vazio")
        val bytes = SaveStateFiles.readState(entity.statePath) ?: error("Estado indisponível")
        check(coreEngine.deserializeState(bytes)) { coreEngine.lastError ?: "Estado inválido" }
    }

    fun request(action: suspend () -> Unit, success: () -> Unit = {}) {
        val pending = queue.submit(action)
        scope.launch {
            try {
                pending.await()
                success()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                leaving = false
                showToast("Falha: ${e.message}")
            }
        }
    }

    fun performSaveState(slot: Int, isAuto: Boolean = false) {
        if (!ready || leaving) return
        val layout = currentLayout.shortLabel
        request({ save(slot, isAuto, layout) }) {
            if (!isAuto) showToast("Salvo no slot $slot")
        }
    }

    fun performLoadState(slot: Int) {
        if (!ready || leaving) return
        request({
            restore(slot)
            publishFrame()
        }) {
            isPaused = false
            showToast("Carregado: slot $slot")
        }
    }

    LaunchedEffect(queue) {
        try {
            val warning = queue.submit {
                check(coreEngine.loadRom(rom, null, settings.jitEnabled)) { coreEngine.lastError ?: "ROM inválida" }
                val failure = session.initialLoadSlot?.let { runCatching { restore(it) }.exceptionOrNull() }
                publishFrame()
                failure
            }.await()
            ready = true
            if (warning != null) showToast("Falha ao restaurar: ${warning.message}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onNotify("Erro ao carregar a ROM: ${e.message}")
            onExit(0)
        }
    }

    LaunchedEffect(queue, ready, cheats, settings.masterCheatsEnabled) {
        if (ready) queue.post { coreEngine.setCheats(cheats, settings.masterCheatsEnabled) }
    }

    LaunchedEffect(queue, ready, foreground, touchControlsMask, gamepadButtonMask) {
        val buttons = touchControlsMask or gamepadButtonMask
        if (ready && foreground) queue.post { coreEngine.setButtons(buttons) }
    }

    // Immersive fullscreen system bar handling
    DisposableEffect(Unit) {
        val activity = context as? Activity
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val pauseForBackground by rememberUpdatedState(newValue = {
        foreground = false
        touchControlsMask = 0
        if (!leaving) {
            val auto = ready && settings.autoSaveEnabled && rom.autoSaveEnabled
            val layout = currentLayout.shortLabel
            request({
                coreEngine.setTouch(false, 0, 0)
                coreEngine.setButtons(0)
                coreEngine.pause()
                if (auto) save(0, true, layout)
            })
        }
    })
    DisposableEffect(lifecycleOwner, queue) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> pauseForBackground()
                Lifecycle.Event.ON_RESUME -> foreground = true
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(queue, ready, settings.audioEnabled, settings.audioVolume) {
        if (ready) queue.post { coreEngine.configureAudio(settings.audioEnabled, settings.audioVolume) }
    }
    LaunchedEffect(queue, ready, visible) {
        if (ready) queue.post {
            coreEngine.setTouch(false, 0, 0)
            publishFrame(visible)
        }
    }
    val skipSetting = effectiveSkip(settings.frameSkip, rom.frameSkip)
    val running = ready && foreground && !isPaused && !leaving
    LaunchedEffect(queue, ready, isPaused) {
        if (ready && isPaused) request({ coreEngine.pause() })
    }
    LaunchedEffect(queue, running, settings.autoSaveEnabled, settings.autoSaveIntervalMinutes, rom.autoSaveEnabled) {
        if (running && settings.autoSaveEnabled && rom.autoSaveEnabled && settings.autoSaveIntervalMinutes > 0) {
            while (isActive) {
                delay(settings.autoSaveIntervalMinutes * 60_000L)
                performSaveState(0, true)
            }
        }
    }

    LaunchedEffect(queue, running, fastForward, settings.fastForwardMultiplier, skipSetting, settings.lightMode, visible) {
        if (!running) return@LaunchedEffect
        skipFailedAutoSave = false
        withContext(Dispatchers.Default) {
            var frames = 0
            var last = System.nanoTime()
            val clock = FrameClock(last)
            val steps = if (fastForward) settings.fastForwardMultiplier.coerceIn(1, 4) else 1
            val gate = PresentationGate(settings.lightMode)
            val policy = FramePolicy(skipSetting, steps)
            val profile = coreEngine.profile
            if (profile) queue.submit { coreEngine.beginProfile() }.await()
            val costs = if (profile) LongArray(300) else null
            var sample = 0
            var previous = coreEngine.publications.get()
            var hudStart = previous
            var windowStart = last
            while (isActive) {
                if (leaving || !foreground || isPaused) break
                val start = if (profile) System.nanoTime() else 0L
                queue.submit {
                    if (leaving || !foreground || isPaused) return@submit
                    var updated = false
                    repeat(steps) { index ->
                        val skip = policy.next(index, clock.late)
                        if (coreEngine.runFrame(skip, steps > 1)) updated = true
                    }
                    if (updated && gate.accept(System.nanoTime())) publishFrame(visible)
                }.await()
                frames += steps
                val now = System.nanoTime()
                if (costs != null) {
                    costs[sample++] = now - start
                    if (sample == costs.size) {
                        val total = coreEngine.publications.get()
                        val published = (total - previous).toInt()
                        previous = total
                        val metrics = queue.submit { coreEngine.metrics(sample * steps, published) }.await()
                        costs.sort()
                        val seconds = (now - windowStart) / 1e9
                        android.util.Log.d("DSxtrosePerf",
                            "rom=${rom.id} light=${settings.lightMode} nativeKB=${android.os.Debug.getNativeHeapAllocatedSize() / 1024} " +
                                "turbo=$steps skip=$skipSetting emuFPS=${(sample * steps / seconds).toInt()} " +
                                "publishedFPS=${(published / seconds).toInt()} p95BatchUs=${costs[284] / 1000} $metrics")
                        windowStart = now
                        sample = 0
                    }
                }
                if (now - last >= 1_000_000_000L) {
                    val total = coreEngine.publications.get()
                    fpsDisplay = frameHud(frames, total - hudStart, now - last)
                    hudStart = total
                    frames = 0
                    last = now
                }
                delay(clock.delayMillis(now))
            }
        }
    }

    BackHandler {
        if (!leaving) isPaused = !isPaused
    }

    val showTouchOverlay = !(settings.autoHideTouchOnGamepad && hasConnectedGamepad)
    val virtualTransforms = remember(settings.virtualLayoutRaw) {
        VirtualLayoutCodec.decode(settings.virtualLayoutRaw)
    }
    val activity = context as? Activity

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05080D))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val isLandscape = maxWidth > maxHeight

        val effectiveLayout = if (isLandscape && currentLayout == ScreenLayoutMode.VERTICAL) {
            ScreenLayoutMode.SIDE_BY_SIDE
        } else {
            currentLayout
        }

        val topDisplayBitmap = remember(coreEngine, swapScreens) {
            val swapped = swapScreens
            { coreEngine.bitmapForDraw(swapped) }
        }
        val bottomDisplayBitmap = remember(coreEngine, swapScreens) {
            val swapped = swapScreens
            { coreEngine.bitmapForDraw(!swapped) }
        }

        if (isLandscape) {
            // Landscape Dual-Screen Handheld Mode
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showTouchOverlay) {
                        LandscapeLeftGrip(
                            skin = activeSkin,
                            opacity = settings.controllerOpacity,
                            scale = settings.controllerScale,
                            hapticsEnabled = settings.hapticFeedback,
                            externalButtonMask = gamepadButtonMask,
                            onMaskChange = { left ->
                                val keepRight = touchControlsMask and (0x0F03 or (1 shl 3))
                                touchControlsMask = keepRight or left
                            },
                            modifier = Modifier
                                .width(156.dp)
                                .fillMaxHeight(),
                            transforms = virtualTransforms,
                        )
                    }

                    DualScreenViewport(
                        layout = effectiveLayout,
                        topBitmap = topDisplayBitmap,
                        bottomBitmap = bottomDisplayBitmap,
                        frameTick = frameTick,
                        filterMode = filter,
                        isTouchScreenOnBottom = !swapScreens,
                        onTouch = { down, x, y -> queue.post { coreEngine.setTouch(down, x, y) } },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                    )

                    if (showTouchOverlay) {
                        LandscapeRightGrip(
                            skin = activeSkin,
                            opacity = settings.controllerOpacity,
                            scale = settings.controllerScale,
                            hapticsEnabled = settings.hapticFeedback,
                            externalButtonMask = gamepadButtonMask,
                            onMaskChange = { right ->
                                val keepLeft = touchControlsMask and (0x02F0 or (1 shl 2))
                                touchControlsMask = keepLeft or right
                            },
                            modifier = Modifier
                                .width(156.dp)
                                .fillMaxHeight(),
                            transforms = virtualTransforms,
                            swapABXY = settings.virtualSwapABXY,
                        )
                    }
                }

                // Compact top floating HUD bar for landscape
                EmulatorTopStrip(
                    fps = fpsDisplay,
                    showFps = settings.showFps,
                    fastForward = fastForward,
                    hasGamepad = hasConnectedGamepad,
                    onToggleFastForward = { fastForward = !fastForward },
                    onSwapScreens = {
                        swapScreens = !swapScreens
                        onSwapScreensChange(swapScreens)
                    },
                    onRotate = {
                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    },
                    onQuickSave = { performSaveState(slot = 1) },
                    onQuickLoad = { performLoadState(slot = 1) },
                    onOpenMenu = { isPaused = true },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 4.dp),
                )
            }
        } else {
            // Portrait Stacked Handheld Mode
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                // Screens section
                DualScreenViewport(
                    layout = effectiveLayout,
                    topBitmap = topDisplayBitmap,
                    bottomBitmap = bottomDisplayBitmap,
                    frameTick = frameTick,
                    filterMode = filter,
                    isTouchScreenOnBottom = !swapScreens,
                    onTouch = { down, x, y -> queue.post { coreEngine.setTouch(down, x, y) } },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )

                // Slim Hinge Utility Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A0F17))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = { isPaused = true },
                            modifier = Modifier.testTag("emulator_menu_button"),
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = "Abrir menu do emulador", tint = CyanPrimary)
                        }
                        IconButton(onClick = { performSaveState(slot = 1) }) {
                            Icon(Icons.Default.Save, contentDescription = "Salvamento rápido slot 1", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = { performLoadState(slot = 1) }) {
                            Icon(Icons.Default.Restore, contentDescription = "Carregamento rápido slot 1", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (hasConnectedGamepad) {
                            Icon(
                                Icons.Default.BluetoothConnected,
                                contentDescription = "Controle Bluetooth ativo",
                                tint = EmeraldAccent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        if (settings.showFps) {
                            Text(
                                text = fpsDisplay,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (fastForward) AmberAccent else EmeraldAccent,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = { fastForward = !fastForward }) {
                            Icon(
                                Icons.Default.FastForward,
                                contentDescription = "Avanço rápido",
                                tint = if (fastForward) AmberAccent else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(onClick = {
                            swapScreens = !swapScreens
                            onSwapScreensChange(swapScreens)
                        }) {
                            Icon(Icons.Default.SwapVert, contentDescription = "Inverter telas", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = {
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                        }) {
                            Icon(Icons.Default.ScreenRotation, contentDescription = "Alternar modo paisagem", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                // Bottom Portrait Controller Deck
                if (showTouchOverlay) {
                    PortraitControllerDeck(
                        skin = activeSkin,
                        opacity = settings.controllerOpacity,
                        scale = settings.controllerScale,
                        hapticsEnabled = settings.hapticFeedback,
                        externalButtonMask = gamepadButtonMask,
                        onTouchMaskChange = { touchControlsMask = it },
                        transforms = virtualTransforms,
                        swapABXY = settings.virtualSwapABXY,
                    )
                }
            }
        }

        // Transient status toast badge
        AnimatedVisibility(
            visible = statusBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 52.dp),
        ) {
            Surface(
                color = Color(0xE6101824),
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.6f)),
            ) {
                Text(
                    text = statusBanner.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = CyanPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        // In-Game Pause Menu Overlay
        AnimatedVisibility(
            visible = isPaused,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            PauseMenuOverlay(
                jitStatus = coreEngine.jitStatus,
                romTitle = rom.title,
                gameCode = rom.gameCode,
                saveStates = saveStates,
                cheats = cheats,
                activeSkin = activeSkin,
                currentLayout = currentLayout,
                swapScreens = swapScreens,
                onResume = { if (!leaving) isPaused = false },
                onSaveSlot = { slot -> performSaveState(slot) },
                onLoadSlot = { slot -> performLoadState(slot) },
                onToggleCheat = onToggleCheat,
                onOpenAddCheat = { showAddCheatDialog = true },
                onSelectSkin = onSelectSkin,
                onSelectLayout = { mode ->
                    currentLayout = mode
                    onLayoutChange(mode)
                },
                onToggleSwap = {
                    swapScreens = !swapScreens
                    onSwapScreensChange(swapScreens)
                },
                onResetRom = {
                    if (ready && !leaving) request({
                        coreEngine.reset()
                        publishFrame()
                        coreEngine.setCheats(cheats, settings.masterCheatsEnabled)
                    }) {
                        isPaused = false
                        showToast("ROM reiniciada")
                    }
                },
                onExit = {
                    if (!leaving) {
                        leaving = true
                        val auto = ready && settings.autoSaveEnabled && rom.autoSaveEnabled
                        val layout = currentLayout.shortLabel
                        request({
                            coreEngine.pause()
                            if (auto && !skipFailedAutoSave) {
                                try {
                                    save(0, true, layout)
                                } catch (e: Exception) {
                                    withContext(Dispatchers.Main.immediate) { skipFailedAutoSave = true }
                                    throw IllegalStateException(
                                        "Bateria salva. Toque em Sair novamente para sair sem atualizar o estado.", e,
                                    )
                                }
                            }
                            coreEngine.close()
                        }) {
                            val elapsed = ((System.currentTimeMillis() - session.sessionStartedAt) / 1000L).coerceAtLeast(1L)
                            onExit(elapsed)
                        }
                    }
                },
            )
        }
    }

    if (showAddCheatDialog) {
        AddCheatDialog(
            gameCode = rom.gameCode,
            onDismiss = { showAddCheatDialog = false },
            onConfirm = { name, code ->
                onAddCheat(name, code)
                showAddCheatDialog = false
                onNotify("Cheat aplicado.")
            },
        )
    }
}

@Composable
private fun EmulatorTopStrip(
    fps: String,
    showFps: Boolean,
    fastForward: Boolean,
    hasGamepad: Boolean,
    onToggleFastForward: () -> Unit,
    onSwapScreens: () -> Unit,
    onRotate: () -> Unit,
    onQuickSave: () -> Unit,
    onQuickLoad: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color(0xBB0A0F17),
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x55273446)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onOpenMenu) {
                Icon(Icons.Default.Pause, contentDescription = "Pausar emulador", tint = CyanPrimary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onQuickSave) {
                Icon(Icons.Default.Save, contentDescription = "Salvamento rápido", tint = Color.White, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onQuickLoad) {
                Icon(Icons.Default.Restore, contentDescription = "Carregamento rápido", tint = Color.White, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onToggleFastForward) {
                Icon(Icons.Default.FastForward, contentDescription = "Avanço rápido", tint = if (fastForward) AmberAccent else Color.White, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onSwapScreens) {
                Icon(Icons.Default.SwapVert, contentDescription = "Inverter telas", tint = Color.White, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onRotate) {
                Icon(Icons.Default.ScreenRotation, contentDescription = "Alternar modo retrato", tint = Color.White, modifier = Modifier.size(18.dp))
            }
            if (showFps) {
                Text(
                    text = fps,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasGamepad) EmeraldAccent else CyanPrimary,
                    modifier = Modifier.padding(end = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun DualScreenViewport(
    layout: ScreenLayoutMode,
    topBitmap: () -> Bitmap?,
    bottomBitmap: () -> Bitmap?,
    frameTick: LongState,
    filterMode: ScreenFilterMode,
    isTouchScreenOnBottom: Boolean,
    onTouch: (pressed: Boolean, x: Int, y: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (layout) {
        ScreenLayoutMode.VERTICAL -> {
            Column(
                modifier = modifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                DsScreenCanvas(
                    bitmap = topBitmap,
                    frameTick = frameTick,
                    filterMode = filterMode,
                    isInteractiveTouch = !isTouchScreenOnBottom,
                    onTouch = onTouch,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(4f / 3f, matchHeightConstraintsFirst = true),
                )
                DsScreenCanvas(
                    bitmap = bottomBitmap,
                    frameTick = frameTick,
                    filterMode = filterMode,
                    isInteractiveTouch = isTouchScreenOnBottom,
                    onTouch = onTouch,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(4f / 3f, matchHeightConstraintsFirst = true),
                )
            }
        }

        ScreenLayoutMode.SIDE_BY_SIDE -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                DsScreenCanvas(
                    bitmap = topBitmap,
                    frameTick = frameTick,
                    filterMode = filterMode,
                    isInteractiveTouch = !isTouchScreenOnBottom,
                    onTouch = onTouch,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(4f / 3f),
                )
                DsScreenCanvas(
                    bitmap = bottomBitmap,
                    frameTick = frameTick,
                    filterMode = filterMode,
                    isInteractiveTouch = isTouchScreenOnBottom,
                    onTouch = onTouch,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(4f / 3f),
                )
            }
        }

        ScreenLayoutMode.HYBRID_TOP -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DsScreenCanvas(
                    bitmap = topBitmap,
                    frameTick = frameTick,
                    filterMode = filterMode,
                    isInteractiveTouch = !isTouchScreenOnBottom,
                    onTouch = onTouch,
                    modifier = Modifier
                        .weight(1.7f)
                        .aspectRatio(4f / 3f),
                )
                DsScreenCanvas(
                    bitmap = bottomBitmap,
                    frameTick = frameTick,
                    filterMode = filterMode,
                    isInteractiveTouch = isTouchScreenOnBottom,
                    onTouch = onTouch,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(4f / 3f),
                )
            }
        }

        ScreenLayoutMode.HYBRID_BOTTOM -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DsScreenCanvas(
                    bitmap = topBitmap,
                    frameTick = frameTick,
                    filterMode = filterMode,
                    isInteractiveTouch = !isTouchScreenOnBottom,
                    onTouch = onTouch,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(4f / 3f),
                )
                DsScreenCanvas(
                    bitmap = bottomBitmap,
                    frameTick = frameTick,
                    filterMode = filterMode,
                    isInteractiveTouch = isTouchScreenOnBottom,
                    onTouch = onTouch,
                    modifier = Modifier
                        .weight(1.7f)
                        .aspectRatio(4f / 3f),
                )
            }
        }

        ScreenLayoutMode.SINGLE_MAIN -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                DsScreenCanvas(
                    bitmap = topBitmap,
                    frameTick = frameTick,
                    filterMode = filterMode,
                    isInteractiveTouch = !isTouchScreenOnBottom,
                    onTouch = onTouch,
                    modifier = Modifier
                        .fillMaxSize()
                        .aspectRatio(4f / 3f),
                )
            }
        }
    }
}

@Composable
private fun DsScreenCanvas(
    bitmap: () -> Bitmap?,
    frameTick: LongState,
    filterMode: ScreenFilterMode,
    isInteractiveTouch: Boolean,
    onTouch: (pressed: Boolean, x: Int, y: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black)
            .border(1.dp, Color(0xFF1F2A38), RoundedCornerShape(8.dp))
            .semantics {
                contentDescription = if (isInteractiveTouch) "Tela sensível ao toque Nintendo DS" else "Tela superior Nintendo DS"
            }
            .then(
                if (isInteractiveTouch) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            fun dispatch(pos: Offset, pressed: Boolean) {
                                val nx = ((pos.x / size.width.coerceAtLeast(1)) * 255f).toInt().coerceIn(0, 255)
                                val ny = ((pos.y / size.height.coerceAtLeast(1)) * 191f).toInt().coerceIn(0, 191)
                                onTouch(pressed, nx, ny)
                            }
                            dispatch(down.position, true)
                            do {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id }
                                if (ch == null || !ch.pressed) break
                                dispatch(ch.position, true)
                                ch.consume()
                            } while (true)
                            onTouch(false, 0, 0)
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        Spacer(
            modifier = Modifier.fillMaxSize().drawWithCache {
                val dest = android.graphics.Rect(0, 0, size.width.toInt(), size.height.toInt())
                val paint = Paint().apply {
                    isFilterBitmap = filterMode == ScreenFilterMode.BILINEAR
                    isDither = true
                }
                // A grade só depende das dimensões da tela. Desenhe todas as linhas de uma vez.
                val lines = if (filterMode == ScreenFilterMode.LCD_GRID) {
                    val step = (size.height / 96f).coerceAtLeast(2f)
                    val count = kotlin.math.ceil(size.height / step).toInt()
                    val width = size.width
                    FloatArray(count * 4).apply {
                        for (i in 0 until count) {
                            this[i * 4 + 1] = i * step
                            this[i * 4 + 2] = width
                            this[i * 4 + 3] = i * step
                        }
                    }
                } else null
                val linePaint = lines?.let {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0x38000000
                        strokeWidth = 1f
                    }
                }
                onDrawBehind {
                    // Observe o quadro somente no desenho, sem recompor controles e menus.
                    @Suppress("UNUSED_EXPRESSION")
                    frameTick.longValue
                    drawIntoCanvas { canvas ->
                        val native = canvas.nativeCanvas
                        bitmap()?.let { native.drawBitmap(it, null, dest, paint) }
                        if (lines != null && linePaint != null) native.drawLines(lines, linePaint)
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PauseMenuOverlay(
    jitStatus: String,
    romTitle: String,
    gameCode: String,
    saveStates: List<SaveStateEntity>,
    cheats: List<CheatEntity>,
    activeSkin: ControllerSkin,
    currentLayout: ScreenLayoutMode,
    swapScreens: Boolean,
    onResume: () -> Unit,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onToggleCheat: (CheatEntity) -> Unit,
    onOpenAddCheat: () -> Unit,
    onSelectSkin: (String) -> Unit,
    onSelectLayout: (ScreenLayoutMode) -> Unit,
    onToggleSwap: () -> Unit,
    onResetRom: () -> Unit,
    onExit: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD906090F))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(romTitle, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                        Text("PAUSADO • $gameCode • $jitStatus", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                    }
                    Button(
                        onClick = onResume,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = Color(0xFF001C24)),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Voltar")
                    }
                }

                Spacer(Modifier.height(12.dp))
                SecondaryTabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("States") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Cheats") })
                    Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Tela/Skin") })
                }

                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (tab) {
                        0 -> {
                            (0..5).forEach { slot ->
                                val state = saveStates.find { it.slot == slot }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 64.dp, height = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF080C12)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (state?.thumbnailPath != null && File(state.thumbnailPath).exists()) {
                                            AsyncImage(
                                                model = File(state.thumbnailPath),
                                                contentDescription = "Miniatura slot $slot",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.matchParentSize(),
                                            )
                                        } else {
                                            Text(
                                                text = if (slot == 0) "AUTO" else "S$slot",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (slot == 0) AmberAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(if (slot == 0) "Auto-Save" else "Slot $slot", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = if (state != null) formatShortDate(state.updatedAt) else "Vazio",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onSaveSlot(slot) },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text("Salvar")
                                    }
                                    if (state != null) {
                                        Spacer(Modifier.width(6.dp))
                                        Button(
                                            onClick = { onLoadSlot(slot) },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Text("Abrir")
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            OutlinedButton(
                                onClick = onOpenAddCheat,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Adicionar código Action Replay")
                            }
                            if (cheats.isEmpty()) {
                                Text(
                                    text = "Nenhum cheat para $gameCode.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            } else {
                                cheats.forEach { cheat ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(cheat.name, style = MaterialTheme.typography.titleSmall, color = if (cheat.enabled) EmeraldAccent else MaterialTheme.colorScheme.onSurface)
                                            Text(cheat.code.lines().firstOrNull().orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(checked = cheat.enabled, onCheckedChange = { onToggleCheat(cheat) })
                                    }
                                }
                            }
                        }

                        2 -> {
                            Text("Layout das telas", style = MaterialTheme.typography.titleSmall)
                            ScreenLayoutMode.entries.forEach { mode ->
                                val selected = currentLayout == mode
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                                        .clickable { onSelectLayout(mode) }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(mode.label, style = MaterialTheme.typography.bodyMedium, color = if (selected) CyanPrimary else MaterialTheme.colorScheme.onSurface)
                                    if (selected) Text("ATIVO", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Inverter telas (Top ↔ Bottom)", style = MaterialTheme.typography.titleSmall)
                                Switch(checked = swapScreens, onCheckedChange = { onToggleSwap() })
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            Text("Skin de controle ativa", style = MaterialTheme.typography.titleSmall)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ControllerSkins.builtIn, key = { it.id }) { skin ->
                                    val selected = activeSkin.id == skin.id
                                    Surface(
                                        onClick = { onSelectSkin(skin.id) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) CyanPrimary else MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                            Text(skin.name, style = MaterialTheme.typography.labelLarge, color = if (selected) CyanPrimary else MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onResetRom,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reiniciar")
                    }
                    Button(
                        onClick = onExit,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sair")
                    }
                }
            }
        }
    }
}
