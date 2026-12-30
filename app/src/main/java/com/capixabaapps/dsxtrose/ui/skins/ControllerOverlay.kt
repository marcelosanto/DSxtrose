package com.capixabaapps.dsxtrose.ui.skins

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capixabaapps.dsxtrose.core.DsButton
import com.capixabaapps.dsxtrose.data.prefs.VirtualControlGroup
import com.capixabaapps.dsxtrose.data.prefs.VirtualControlTransform
import com.capixabaapps.dsxtrose.ui.theme.JetBrainsMonoFontFamily
import com.capixabaapps.dsxtrose.ui.theme.SpaceGroteskFontFamily

/**
 * Full Portrait Controller Deck rendered beneath the bottom Nintendo DS screen.
 * Applies custom per-group offsets, scales, visibility, and A/B + X/Y swap preferences.
 */
@Composable
fun PortraitControllerDeck(
    skin: ControllerSkin,
    opacity: Float,
    scale: Float,
    hapticsEnabled: Boolean,
    externalButtonMask: Int,
    onTouchMaskChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    transforms: Map<VirtualControlGroup, VirtualControlTransform> = emptyMap(),
    swapABXY: Boolean = false,
) {
    var dpadMask by remember { mutableIntStateOf(0) }
    var actionMask by remember { mutableIntStateOf(0) }
    var shoulderMask by remember { mutableIntStateOf(0) }
    var metaMask by remember { mutableIntStateOf(0) }

    fun push() = onTouchMaskChange(dpadMask or actionMask or shoulderMask or metaMask)
    fun tf(group: VirtualControlGroup) = transforms[group] ?: VirtualControlTransform()

    val combined = externalButtonMask or dpadMask or actionMask or shoulderMask or metaMask

    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(opacity)
            .background(if (skin.isGlass) Color.Transparent else skin.deckBackground)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.32f)
                .height(2.dp)
                .clip(CircleShape)
                .background(skin.deckAccentLine.copy(alpha = 0.55f)),
        )
        Spacer(Modifier.height(10.dp))

        // L and R shoulder buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val lTf = tf(VirtualControlGroup.L_SHOULDER)
            if (lTf.visible) {
                Box(modifier = Modifier.offset(x = lTf.offsetX.dp, y = lTf.offsetY.dp)) {
                    ShoulderKey(
                        label = "L",
                        pressed = (combined and DsButton.L) != 0,
                        skin = skin,
                        hapticsEnabled = hapticsEnabled,
                        scaleMultiplier = lTf.scale,
                        onStateChange = { down ->
                            shoulderMask = if (down) shoulderMask or DsButton.L else shoulderMask and DsButton.L.inv()
                            push()
                        },
                    )
                }
            } else Spacer(Modifier.width(86.dp))

            val rTf = tf(VirtualControlGroup.R_SHOULDER)
            if (rTf.visible) {
                Box(modifier = Modifier.offset(x = rTf.offsetX.dp, y = rTf.offsetY.dp)) {
                    ShoulderKey(
                        label = "R",
                        pressed = (combined and DsButton.R) != 0,
                        skin = skin,
                        hapticsEnabled = hapticsEnabled,
                        scaleMultiplier = rTf.scale,
                        onStateChange = { down ->
                            shoulderMask = if (down) shoulderMask or DsButton.R else shoulderMask and DsButton.R.inv()
                            push()
                        },
                    )
                }
            } else Spacer(Modifier.width(86.dp))
        }

        Spacer(Modifier.height(8.dp))

        val dpadTf = tf(VirtualControlGroup.DPAD)
        val abxyTf = tf(VirtualControlGroup.ABXY)
        val padSize = (132f * scale * dpadTf.scale).coerceIn(88f, 176f).dp
        val btnSize = (50f * scale * abxyTf.scale).coerceIn(36f, 64f).dp

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (dpadTf.visible) {
                Box(modifier = Modifier.offset(x = dpadTf.offsetX.dp, y = dpadTf.offsetY.dp)) {
                    DPadControl(
                        size = padSize,
                        skin = skin,
                        activeMask = combined,
                        hapticsEnabled = hapticsEnabled,
                        onMaskChange = { newMask ->
                            dpadMask = newMask
                            push()
                        },
                    )
                }
            } else Spacer(Modifier.size(padSize))

            if (abxyTf.visible) {
                Box(modifier = Modifier.offset(x = abxyTf.offsetX.dp, y = abxyTf.offsetY.dp)) {
                    ActionDiamondControl(
                        buttonSize = btnSize,
                        skin = skin,
                        activeMask = combined,
                        hapticsEnabled = hapticsEnabled,
                        swapABXY = swapABXY,
                        onButtonChange = { bit, down ->
                            actionMask = if (down) actionMask or bit else actionMask and bit.inv()
                            push()
                        },
                    )
                }
            } else Spacer(Modifier.size(btnSize * 2))
        }

        Spacer(Modifier.height(10.dp))

        // SELECT / START pill buttons
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val selectTf = tf(VirtualControlGroup.SELECT)
            if (selectTf.visible) {
                Box(modifier = Modifier.offset(x = selectTf.offsetX.dp, y = selectTf.offsetY.dp)) {
                    MetaPillKey(
                        label = "SELECT",
                        pressed = (combined and DsButton.SELECT) != 0,
                        skin = skin,
                        hapticsEnabled = hapticsEnabled,
                        onStateChange = { down ->
                            metaMask = if (down) metaMask or DsButton.SELECT else metaMask and DsButton.SELECT.inv()
                            push()
                        },
                    )
                }
            }

            val startTf = tf(VirtualControlGroup.START)
            if (startTf.visible) {
                Box(modifier = Modifier.offset(x = startTf.offsetX.dp, y = startTf.offsetY.dp)) {
                    MetaPillKey(
                        label = "START",
                        pressed = (combined and DsButton.START) != 0,
                        skin = skin,
                        hapticsEnabled = hapticsEnabled,
                        onStateChange = { down ->
                            metaMask = if (down) metaMask or DsButton.START else metaMask and DsButton.START.inv()
                            push()
                        },
                    )
                }
            }
        }
    }
}

/**
 * Landscape Left Side Grip (L + D-Pad + SELECT).
 */
@Composable
fun LandscapeLeftGrip(
    skin: ControllerSkin,
    opacity: Float,
    scale: Float,
    hapticsEnabled: Boolean,
    externalButtonMask: Int,
    onMaskChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    transforms: Map<VirtualControlGroup, VirtualControlTransform> = emptyMap(),
) {
    var dpadMask by remember { mutableIntStateOf(0) }
    var extraMask by remember { mutableIntStateOf(0) }
    fun push() = onMaskChange(dpadMask or extraMask)
    fun tf(group: VirtualControlGroup) = transforms[group] ?: VirtualControlTransform()
    val combined = externalButtonMask or dpadMask or extraMask
    val dpadTf = tf(VirtualControlGroup.DPAD)
    val lTf = tf(VirtualControlGroup.L_SHOULDER)
    val selTf = tf(VirtualControlGroup.SELECT)
    val padSize = (128f * scale * dpadTf.scale).coerceIn(92f, 160f).dp

    Column(
        modifier = modifier
            .alpha(opacity)
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        if (lTf.visible) {
            ShoulderKey(
                label = "L",
                pressed = (combined and DsButton.L) != 0,
                skin = skin,
                hapticsEnabled = hapticsEnabled,
                scaleMultiplier = lTf.scale,
                onStateChange = { down ->
                    extraMask = if (down) extraMask or DsButton.L else extraMask and DsButton.L.inv()
                    push()
                },
            )
        } else Spacer(Modifier.height(48.dp))

        if (dpadTf.visible) {
            DPadControl(
                size = padSize,
                skin = skin,
                activeMask = combined,
                hapticsEnabled = hapticsEnabled,
                onMaskChange = {
                    dpadMask = it
                    push()
                },
            )
        } else Spacer(Modifier.size(padSize))

        if (selTf.visible) {
            MetaPillKey(
                label = "SELECT",
                pressed = (combined and DsButton.SELECT) != 0,
                skin = skin,
                hapticsEnabled = hapticsEnabled,
                onStateChange = { down ->
                    extraMask = if (down) extraMask or DsButton.SELECT else extraMask and DsButton.SELECT.inv()
                    push()
                },
            )
        } else Spacer(Modifier.height(48.dp))
    }
}

/**
 * Landscape Right Side Grip (R + ABXY + START).
 */
@Composable
fun LandscapeRightGrip(
    skin: ControllerSkin,
    opacity: Float,
    scale: Float,
    hapticsEnabled: Boolean,
    externalButtonMask: Int,
    onMaskChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    transforms: Map<VirtualControlGroup, VirtualControlTransform> = emptyMap(),
    swapABXY: Boolean = false,
) {
    var abxyMask by remember { mutableIntStateOf(0) }
    var extraMask by remember { mutableIntStateOf(0) }
    fun push() = onMaskChange(abxyMask or extraMask)
    fun tf(group: VirtualControlGroup) = transforms[group] ?: VirtualControlTransform()
    val combined = externalButtonMask or abxyMask or extraMask
    val rTf = tf(VirtualControlGroup.R_SHOULDER)
    val abxyTf = tf(VirtualControlGroup.ABXY)
    val stTf = tf(VirtualControlGroup.START)
    val btnSize = (46f * scale * abxyTf.scale).coerceIn(36f, 58f).dp

    Column(
        modifier = modifier
            .alpha(opacity)
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        if (rTf.visible) {
            ShoulderKey(
                label = "R",
                pressed = (combined and DsButton.R) != 0,
                skin = skin,
                hapticsEnabled = hapticsEnabled,
                scaleMultiplier = rTf.scale,
                onStateChange = { down ->
                    extraMask = if (down) extraMask or DsButton.R else extraMask and DsButton.R.inv()
                    push()
                },
            )
        } else Spacer(Modifier.height(48.dp))

        if (abxyTf.visible) {
            ActionDiamondControl(
                buttonSize = btnSize,
                skin = skin,
                activeMask = combined,
                hapticsEnabled = hapticsEnabled,
                swapABXY = swapABXY,
                onButtonChange = { bit, down ->
                    abxyMask = if (down) abxyMask or bit else abxyMask and bit.inv()
                    push()
                },
            )
        } else Spacer(Modifier.size(btnSize * 2))

        if (stTf.visible) {
            MetaPillKey(
                label = "START",
                pressed = (combined and DsButton.START) != 0,
                skin = skin,
                hapticsEnabled = hapticsEnabled,
                onStateChange = { down ->
                    extraMask = if (down) extraMask or DsButton.START else extraMask and DsButton.START.inv()
                    push()
                },
            )
        } else Spacer(Modifier.height(48.dp))
    }
}

@Composable
fun DPadControl(
    size: Dp,
    skin: ControllerSkin,
    activeMask: Int,
    hapticsEnabled: Boolean,
    onMaskChange: (Int) -> Unit,
) {
    val view = LocalView.current
    var lastMask by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .size(size)
            .semantics { contentDescription = "Direcional D-Pad" }
            .pointerInput(skin.id, hapticsEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    fun updateFromOffset(pos: Offset) {
                        val cx = this@pointerInput.size.width / 2f
                        val cy = this@pointerInput.size.height / 2f
                        val dx = (pos.x - cx) / cx
                        val dy = (pos.y - cy) / cy
                        var m = 0
                        if (dx < -0.26f) m = m or DsButton.LEFT
                        if (dx > 0.26f) m = m or DsButton.RIGHT
                        if (dy < -0.26f) m = m or DsButton.UP
                        if (dy > 0.26f) m = m or DsButton.DOWN
                        if (m != lastMask) {
                            if (hapticsEnabled && m != 0) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            lastMask = m
                            onMaskChange(m)
                        }
                    }
                    updateFromOffset(down.position)
                    do {
                        val event = awaitPointerEvent()
                        val pointer = event.changes.firstOrNull { it.id == down.id }
                        if (pointer == null || !pointer.pressed) break
                        updateFromOffset(pointer.position)
                        pointer.consume()
                    } while (true)
                    lastMask = 0
                    onMaskChange(0)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val armThickness = size * 0.34f
        val armRadius = RoundedCornerShape(10.dp)

        Box(
            modifier = Modifier
                .width(armThickness)
                .height(size)
                .clip(armRadius)
                .background(skin.dpadFill)
                .border(1.5.dp, skin.dpadBorder, armRadius),
        )
        Box(
            modifier = Modifier
                .width(size)
                .height(armThickness)
                .clip(armRadius)
                .background(skin.dpadFill)
                .border(1.5.dp, skin.dpadBorder, armRadius),
        )
        Box(
            modifier = Modifier
                .size(armThickness * 0.68f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(skin.dpadBorder.copy(alpha = 0.7f), skin.dpadFill),
                    ),
                ),
        )
        Text(
            text = "▲",
            fontSize = 11.sp,
            color = if ((activeMask and DsButton.UP) != 0) skin.dpadPressed else skin.dpadLegend,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
        )
        Text(
            text = "▼",
            fontSize = 11.sp,
            color = if ((activeMask and DsButton.DOWN) != 0) skin.dpadPressed else skin.dpadLegend,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
        )
        Text(
            text = "◄",
            fontSize = 11.sp,
            color = if ((activeMask and DsButton.LEFT) != 0) skin.dpadPressed else skin.dpadLegend,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp),
        )
        Text(
            text = "►",
            fontSize = 11.sp,
            color = if ((activeMask and DsButton.RIGHT) != 0) skin.dpadPressed else skin.dpadLegend,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp),
        )
    }
}

@Composable
fun ActionDiamondControl(
    buttonSize: Dp,
    skin: ControllerSkin,
    activeMask: Int,
    hapticsEnabled: Boolean,
    swapABXY: Boolean = false,
    onButtonChange: (bit: Int, down: Boolean) -> Unit,
) {
    val topLabel = if (swapABXY) "Y" else "X"
    val topBit = if (swapABXY) DsButton.Y else DsButton.X
    val leftLabel = if (swapABXY) "X" else "Y"
    val leftBit = if (swapABXY) DsButton.X else DsButton.Y
    val rightLabel = if (swapABXY) "B" else "A"
    val rightBit = if (swapABXY) DsButton.B else DsButton.A
    val bottomLabel = if (swapABXY) "A" else "B"
    val bottomBit = if (swapABXY) DsButton.A else DsButton.B

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        RoundActionKey(topLabel, topBit, buttonSize, skin.buttonXFill, skin, (activeMask and topBit) != 0, hapticsEnabled, onButtonChange)
        Row(
            horizontalArrangement = Arrangement.spacedBy(buttonSize * 0.65f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundActionKey(leftLabel, leftBit, buttonSize, skin.buttonYFill, skin, (activeMask and leftBit) != 0, hapticsEnabled, onButtonChange)
            RoundActionKey(rightLabel, rightBit, buttonSize, skin.buttonAFill, skin, (activeMask and rightBit) != 0, hapticsEnabled, onButtonChange)
        }
        RoundActionKey(bottomLabel, bottomBit, buttonSize, skin.buttonBFill, skin, (activeMask and bottomBit) != 0, hapticsEnabled, onButtonChange)
    }
}

@Composable
private fun RoundActionKey(
    label: String,
    bit: Int,
    size: Dp,
    baseFill: Color,
    skin: ControllerSkin,
    pressed: Boolean,
    hapticsEnabled: Boolean,
    onButtonChange: (Int, Boolean) -> Unit,
) {
    val view = LocalView.current
    val fill = if (pressed) skin.buttonPressedFill else baseFill
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .border(
                width = if (pressed) 2.dp else 1.5.dp,
                color = if (pressed) skin.deckAccentLine else skin.dpadBorder,
                shape = CircleShape,
            )
            .semantics { contentDescription = "Botão $label" }
            .pointerInput(bit, hapticsEnabled) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (hapticsEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    }
                    onButtonChange(bit, true)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.none { it.pressed }) break
                    } while (true)
                    onButtonChange(bit, false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = if (pressed) Color(0xFF061018) else skin.buttonLegend,
        )
    }
}

@Composable
private fun ShoulderKey(
    label: String,
    pressed: Boolean,
    skin: ControllerSkin,
    hapticsEnabled: Boolean,
    scaleMultiplier: Float = 1.0f,
    onStateChange: (Boolean) -> Unit,
) {
    val view = LocalView.current
    val shape = RoundedCornerShape(14.dp)
    val widthDp = (86f * scaleMultiplier).coerceIn(64f, 120f).dp
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(widthDp)
            .height(48.dp)
            .clip(shape)
            .background(if (pressed) skin.buttonPressedFill else skin.shoulderFill)
            .border(1.5.dp, if (pressed) skin.deckAccentLine else skin.shoulderBorder, shape)
            .semantics { contentDescription = "Botão de ombro $label" }
            .pointerInput(label, hapticsEnabled) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (hapticsEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    }
                    onStateChange(true)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.none { it.pressed }) break
                    } while (true)
                    onStateChange(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = if (pressed) Color(0xFF061018) else skin.buttonLegend,
        )
    }
}

@Composable
private fun MetaPillKey(
    label: String,
    pressed: Boolean,
    skin: ControllerSkin,
    hapticsEnabled: Boolean,
    onStateChange: (Boolean) -> Unit,
) {
    val view = LocalView.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .padding(vertical = 8.dp)
            .clip(CircleShape)
            .background(if (pressed) skin.buttonPressedFill else skin.metaButtonFill)
            .border(1.dp, if (pressed) skin.deckAccentLine else skin.shoulderBorder, CircleShape)
            .semantics { contentDescription = "Botão $label" }
            .pointerInput(label, hapticsEnabled) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (hapticsEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    onStateChange(true)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.none { it.pressed }) break
                    } while (true)
                    onStateChange(false)
                }
            }
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            color = if (pressed) Color(0xFF061018) else skin.metaButtonLegend,
        )
    }
}
