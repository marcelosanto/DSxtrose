package com.capixabaapps.dsxtrose.ui.skins

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capixabaapps.dsxtrose.data.prefs.VirtualControlGroup
import com.capixabaapps.dsxtrose.data.prefs.VirtualControlTransform
import com.capixabaapps.dsxtrose.ui.theme.CyanPrimary
import com.capixabaapps.dsxtrose.ui.theme.JetBrainsMonoFontFamily
import com.capixabaapps.dsxtrose.ui.theme.SpaceGroteskFontFamily
import kotlin.math.roundToInt

/**
 * Interactive drag-and-drop canvas for remapping & positioning virtual on-screen gamepad buttons.
 */
@Composable
fun VirtualGamepadEditorCanvas(
    skin: ControllerSkin,
    transforms: Map<VirtualControlGroup, VirtualControlTransform>,
    selectedGroup: VirtualControlGroup,
    snapToGrid: Boolean,
    swapABXY: Boolean,
    onSelectGroup: (VirtualControlGroup) -> Unit,
    onUpdateTransform: (VirtualControlGroup, VirtualControlTransform) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF070B11))
            .border(1.dp, Color(0xFF233043), RoundedCornerShape(18.dp)),
    ) {
        // Alignment grid overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepPx = with(density) { 20.dp.toPx() }
            val gridColor = Color(0xFF1A2433)
            var x = stepPx
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += stepPx
            }
            var y = stepPx
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += stepPx
            }
            // Center vertical hinge guide
            drawLine(
                color = CyanPrimary.copy(alpha = 0.25f),
                start = Offset(size.width / 2f, 0f),
                end = Offset(size.width / 2f, size.height),
                strokeWidth = 1.5f,
            )
        }

        fun tf(group: VirtualControlGroup) = transforms[group] ?: VirtualControlTransform()

        // L shoulder (top-left)
        DraggableControlNode(
            group = VirtualControlGroup.L_SHOULDER,
            transform = tf(VirtualControlGroup.L_SHOULDER),
            isSelected = selectedGroup == VirtualControlGroup.L_SHOULDER,
            snapToGrid = snapToGrid,
            onSelect = { onSelectGroup(VirtualControlGroup.L_SHOULDER) },
            onTransformChange = { onUpdateTransform(VirtualControlGroup.L_SHOULDER, it) },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 16.dp),
        ) { t ->
            Box(
                modifier = Modifier
                    .width((78f * t.scale).coerceIn(58f, 112f).dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(skin.shoulderFill)
                    .border(1.5.dp, skin.shoulderBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("L", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, color = skin.buttonLegend)
            }
        }

        // R shoulder (top-right)
        DraggableControlNode(
            group = VirtualControlGroup.R_SHOULDER,
            transform = tf(VirtualControlGroup.R_SHOULDER),
            isSelected = selectedGroup == VirtualControlGroup.R_SHOULDER,
            snapToGrid = snapToGrid,
            onSelect = { onSelectGroup(VirtualControlGroup.R_SHOULDER) },
            onTransformChange = { onUpdateTransform(VirtualControlGroup.R_SHOULDER, it) },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 16.dp, top = 16.dp),
        ) { t ->
            Box(
                modifier = Modifier
                    .width((78f * t.scale).coerceIn(58f, 112f).dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(skin.shoulderFill)
                    .border(1.5.dp, skin.shoulderBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("R", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, color = skin.buttonLegend)
            }
        }

        // D-Pad (center-left)
        DraggableControlNode(
            group = VirtualControlGroup.DPAD,
            transform = tf(VirtualControlGroup.DPAD),
            isSelected = selectedGroup == VirtualControlGroup.DPAD,
            snapToGrid = snapToGrid,
            onSelect = { onSelectGroup(VirtualControlGroup.DPAD) },
            onTransformChange = { onUpdateTransform(VirtualControlGroup.DPAD, it) },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 18.dp, top = 10.dp),
        ) { t ->
            val s = (104f * t.scale).coerceIn(74f, 134f).dp
            val arm = s * 0.34f
            Box(modifier = Modifier.size(s), contentAlignment = Alignment.Center) {
                Box(Modifier.width(arm).height(s).clip(RoundedCornerShape(8.dp)).background(skin.dpadFill).border(1.5.dp, skin.dpadBorder, RoundedCornerShape(8.dp)))
                Box(Modifier.width(s).height(arm).clip(RoundedCornerShape(8.dp)).background(skin.dpadFill).border(1.5.dp, skin.dpadBorder, RoundedCornerShape(8.dp)))
                Text("D-PAD", fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = skin.dpadLegend)
            }
        }

        // ABXY Diamond (center-right)
        DraggableControlNode(
            group = VirtualControlGroup.ABXY,
            transform = tf(VirtualControlGroup.ABXY),
            isSelected = selectedGroup == VirtualControlGroup.ABXY,
            snapToGrid = snapToGrid,
            onSelect = { onSelectGroup(VirtualControlGroup.ABXY) },
            onTransformChange = { onUpdateTransform(VirtualControlGroup.ABXY, it) },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 18.dp, top = 10.dp),
        ) { t ->
            val bs = (34f * t.scale).coerceIn(24f, 44f).dp
            val topL = if (swapABXY) "Y" else "X"
            val leftL = if (swapABXY) "X" else "Y"
            val rightL = if (swapABXY) "B" else "A"
            val botL = if (swapABXY) "A" else "B"
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MiniFaceBadge(topL, bs, skin.buttonXFill, skin.dpadBorder, skin.buttonLegend)
                Row(horizontalArrangement = Arrangement.spacedBy(bs * 0.6f)) {
                    MiniFaceBadge(leftL, bs, skin.buttonYFill, skin.dpadBorder, skin.buttonLegend)
                    MiniFaceBadge(rightL, bs, skin.buttonAFill, skin.dpadBorder, skin.buttonLegend)
                }
                MiniFaceBadge(botL, bs, skin.buttonBFill, skin.dpadBorder, skin.buttonLegend)
            }
        }

        // SELECT (bottom-center-left)
        DraggableControlNode(
            group = VirtualControlGroup.SELECT,
            transform = tf(VirtualControlGroup.SELECT),
            isSelected = selectedGroup == VirtualControlGroup.SELECT,
            snapToGrid = snapToGrid,
            onSelect = { onSelectGroup(VirtualControlGroup.SELECT) },
            onTransformChange = { onUpdateTransform(VirtualControlGroup.SELECT, it) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(end = 86.dp, bottom = 14.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(skin.metaButtonFill)
                    .border(1.dp, skin.shoulderBorder, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("SELECT", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = skin.metaButtonLegend)
            }
        }

        // START (bottom-center-right)
        DraggableControlNode(
            group = VirtualControlGroup.START,
            transform = tf(VirtualControlGroup.START),
            isSelected = selectedGroup == VirtualControlGroup.START,
            snapToGrid = snapToGrid,
            onSelect = { onSelectGroup(VirtualControlGroup.START) },
            onTransformChange = { onUpdateTransform(VirtualControlGroup.START, it) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 86.dp, bottom = 14.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(skin.metaButtonFill)
                    .border(1.dp, skin.shoulderBorder, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text("START", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = skin.metaButtonLegend)
            }
        }

        // Hint badge
        Text(
            text = "Arraste qualquer botão para reposicionar",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            color = Color(0xFF7B8CA3),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp),
        )
    }
}

@Composable
private fun DraggableControlNode(
    group: VirtualControlGroup,
    transform: VirtualControlTransform,
    isSelected: Boolean,
    snapToGrid: Boolean,
    onSelect: () -> Unit,
    onTransformChange: (VirtualControlTransform) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (VirtualControlTransform) -> Unit,
) {
    val density = LocalDensity.current
    var liveX by remember(group, transform.offsetX) { mutableFloatStateOf(transform.offsetX) }
    var liveY by remember(group, transform.offsetY) { mutableFloatStateOf(transform.offsetY) }

    Box(
        modifier = modifier
            .offset {
                with(density) {
                    IntOffset(liveX.dp.roundToPx(), liveY.dp.roundToPx())
                }
            }
            .alpha(if (transform.visible) 1f else 0.35f)
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (isSelected) {
                    Modifier
                        .border(2.dp, CyanPrimary, RoundedCornerShape(14.dp))
                        .background(CyanPrimary.copy(alpha = 0.08f))
                } else {
                    Modifier
                },
            )
            .clickable { onSelect() }
            .pointerInput(group, snapToGrid, transform.scale, transform.visible) {
                detectDragGestures(
                    onDragStart = { onSelect() },
                    onDragEnd = {
                        val finalX = if (snapToGrid) (liveX / 8f).roundToInt() * 8f else liveX
                        val finalY = if (snapToGrid) (liveY / 8f).roundToInt() * 8f else liveY
                        liveX = finalX.coerceIn(-120f, 120f)
                        liveY = finalY.coerceIn(-90f, 90f)
                        onTransformChange(
                            transform.copy(offsetX = liveX, offsetY = liveY),
                        )
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val dxDp = with(density) { dragAmount.x.toDp().value }
                        val dyDp = with(density) { dragAmount.y.toDp().value }
                        liveX = (liveX + dxDp).coerceIn(-120f, 120f)
                        liveY = (liveY + dyDp).coerceIn(-90f, 90f)
                    },
                )
            }
            .padding(4.dp),
    ) {
        content(transform)
    }
}

@Composable
private fun MiniFaceBadge(
    label: String,
    size: androidx.compose.ui.unit.Dp,
    fill: Color,
    border: Color,
    legend: Color,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .border(1.dp, border, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = legend,
        )
    }
}
