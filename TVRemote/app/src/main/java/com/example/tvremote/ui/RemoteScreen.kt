package com.example.tvremote.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tvremote.RemoteUiState
import com.example.tvremote.net.TvProtocol
import kotlin.math.abs

/**
 * The remote, shown when a TV is connected. Every key goes through [press], which adds
 * haptic feedback and a click sound when those settings are on.
 */
@Composable
fun RemoteScreen(
    state: RemoteUiState,
    onKey: (Int) -> Unit,
    onVoice: () -> Unit,
    onDisconnect: () -> Unit
) {
    val p = LocalPalette.current
    val haptic = LocalHapticFeedback.current
    val sound = remember { KeySound() }
    DisposableEffect(sound) { onDispose { sound.release() } }
    var showKeypad by remember { mutableStateOf(false) }

    val press: (Int) -> Unit = { code ->
        if (state.settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (state.settings.sounds) sound.play()
        onKey(code)
    }
    val tvName = state.connectedName ?: "TV"

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar: power, connected TV, mute
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RaisedKey(Modifier.size(56.dp), CircleShape, "Power", { press(TvProtocol.KEY_POWER) }) {
                    KeyLabel("⏻", 22, p.power)
                }
                Row(
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                        .height(52.dp)
                        .shadow(3.dp, RoundedCornerShape(50))
                        .clip(RoundedCornerShape(50))
                        .background(p.card)
                        .padding(horizontal = 16.dp)
                        .semantics(mergeDescendants = true) { contentDescription = "Connected to $tvName" },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(p.online))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        tvName,
                        color = p.ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                RaisedKey(Modifier.size(56.dp), CircleShape, "Mute", { press(TvProtocol.KEY_MUTE) }) {
                    KeyLabel("🔇", 18)
                }
            }

            TextButton(onClick = onDisconnect) { Text("Disconnect", color = p.muted) }

            // Touchpad
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .shadow(3.dp, RoundedCornerShape(28.dp))
                    .clip(RoundedCornerShape(28.dp))
                    .background(p.card)
            ) {
                TouchPad(press)
            }
            Text("Swipe to move · tap to select", color = p.muted, fontSize = 13.sp)

            // Keypad, opened or hidden
            OutlinedButton(onClick = { showKeypad = !showKeypad }) {
                Text(if (showKeypad) "Hide keypad" else "Show keypad")
            }
            if (showKeypad) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .shadow(3.dp, RoundedCornerShape(28.dp))
                        .clip(RoundedCornerShape(28.dp))
                        .background(p.card)
                ) {
                    NumberPad(press)
                }
            }

            // Directional navigation and OK
            DPad(press)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RaisedKey(Modifier.weight(1f).height(56.dp), RoundedCornerShape(50), "Back", { press(TvProtocol.KEY_BACK) }) {
                    KeyLabel("↶  Back", 16)
                }
                RaisedKey(Modifier.weight(1f).height(56.dp), RoundedCornerShape(50), "Home", { press(TvProtocol.KEY_HOME) }) {
                    KeyLabel("⌂  Home", 16)
                }
            }

            // Play and transport
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TransportKey("⏮", "Previous") { press(TvProtocol.KEY_MEDIA_PREVIOUS) }
                TransportKey("⏪", "Rewind") { press(TvProtocol.KEY_MEDIA_REWIND) }
                TransportKey("⏯", "Play or pause") { press(TvProtocol.KEY_MEDIA_PLAY_PAUSE) }
                TransportKey("⏩", "Fast forward") { press(TvProtocol.KEY_MEDIA_FAST_FORWARD) }
                TransportKey("⏭", "Next") { press(TvProtocol.KEY_MEDIA_NEXT) }
            }

            // Volume, voice, channel
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Rocker(
                    label = "VOL",
                    upLabel = "+",
                    downLabel = "−",
                    upDescription = "Volume up",
                    downDescription = "Volume down",
                    onUp = { press(TvProtocol.KEY_VOLUME_UP) },
                    onDown = { press(TvProtocol.KEY_VOLUME_DOWN) }
                )
                RaisedKey(Modifier.size(76.dp), CircleShape, "Voice control", onVoice) {
                    KeyLabel("🎙", 26, p.accent)
                }
                Rocker(
                    label = "CH",
                    upLabel = "∧",
                    downLabel = "∨",
                    upDescription = "Channel up",
                    downDescription = "Channel down",
                    onUp = { press(TvProtocol.KEY_CHANNEL_UP) },
                    onDown = { press(TvProtocol.KEY_CHANNEL_DOWN) }
                )
            }
        }
    }
}

/** Swipe to move focus, tap to press OK. Arrows on the right edge scroll up and down. */
@Composable
private fun TouchPad(press: (Int) -> Unit) {
    val p = LocalPalette.current
    val swipeThreshold = with(LocalDensity.current) { 36.dp.toPx() }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val cols = 12
            val rows = 9
            val stepX = size.width / (cols + 1)
            val stepY = size.height / (rows + 1)
            for (c in 1..cols) {
                for (r in 1..rows) {
                    drawCircle(
                        color = p.muted.copy(alpha = 0.3f),
                        radius = 2.dp.toPx(),
                        center = Offset(c * stepX, r * stepY)
                    )
                }
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .semantics(mergeDescendants = true) {
                    contentDescription = "Touchpad. Swipe to move, tap to select."
                }
                .pointerInput(Unit) {
                    var accX = 0f
                    var accY = 0f
                    detectDragGestures(
                        onDragStart = { accX = 0f; accY = 0f },
                        onDrag = { change, drag ->
                            change.consume()
                            accX += drag.x
                            accY += drag.y
                            if (abs(accX) > swipeThreshold) {
                                press(if (accX > 0) TvProtocol.KEY_DPAD_RIGHT else TvProtocol.KEY_DPAD_LEFT)
                                accX = 0f
                            }
                            if (abs(accY) > swipeThreshold) {
                                press(if (accY > 0) TvProtocol.KEY_DPAD_DOWN else TvProtocol.KEY_DPAD_UP)
                                accY = 0f
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { press(TvProtocol.KEY_DPAD_CENTER) })
                }
        )

        Column(
            Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "∧",
                color = p.muted,
                fontSize = 18.sp,
                modifier = Modifier
                    .semantics { contentDescription = "Scroll up" }
                    .clickable { press(TvProtocol.KEY_DPAD_UP) }
                    .padding(12.dp)
            )
            Spacer(Modifier.height(120.dp))
            Text(
                "∨",
                color = p.muted,
                fontSize = 18.sp,
                modifier = Modifier
                    .semantics { contentDescription = "Scroll down" }
                    .clickable { press(TvProtocol.KEY_DPAD_DOWN) }
                    .padding(12.dp)
            )
        }
    }
}

/** Digits, comma and backspace. */
@Composable
private fun NumberPad(press: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceEvenly) {
        listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { row ->
            Row(
                Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { digit ->
                    NumKey(digit.toString(), "Digit $digit") { press(TvProtocol.KEY_0 + digit) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumKey(",", "Comma") { press(TvProtocol.KEY_COMMA) }
            NumKey("0", "Digit 0") { press(TvProtocol.KEY_0) }
            NumKey("⌫", "Backspace") { press(TvProtocol.KEY_DEL) }
        }
    }
}

@Composable
private fun RowScope.NumKey(label: String, description: String, onClick: () -> Unit) {
    RaisedKey(Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(50), description, onClick) {
        KeyLabel(label, 20)
    }
}

/** Up, down, left, right and OK. */
@Composable
private fun DPad(press: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NavKey("▲", "Up") { press(TvProtocol.KEY_DPAD_UP) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NavKey("◀", "Left") { press(TvProtocol.KEY_DPAD_LEFT) }
            RaisedKey(Modifier.size(84.dp), CircleShape, "Select, OK", { press(TvProtocol.KEY_DPAD_CENTER) }) {
                KeyLabel("OK", 18, LocalPalette.current.accent)
            }
            NavKey("▶", "Right") { press(TvProtocol.KEY_DPAD_RIGHT) }
        }
        NavKey("▼", "Down") { press(TvProtocol.KEY_DPAD_DOWN) }
    }
}

@Composable
private fun NavKey(label: String, description: String, onClick: () -> Unit) {
    RaisedKey(Modifier.size(64.dp), CircleShape, description, onClick) {
        KeyLabel(label, 18)
    }
}

@Composable
private fun RowScope.TransportKey(label: String, description: String, onClick: () -> Unit) {
    RaisedKey(Modifier.weight(1f).height(52.dp), RoundedCornerShape(50), description, onClick) {
        KeyLabel(label, 16)
    }
}

/** Tall pill with a label in the middle and a button at each end. Used for volume and channel. */
@Composable
private fun Rocker(
    label: String,
    upLabel: String,
    downLabel: String,
    upDescription: String,
    downDescription: String,
    onUp: () -> Unit,
    onDown: () -> Unit
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(39.dp)
    Column(
        Modifier
            .width(78.dp)
            .height(190.dp)
            .shadow(3.dp, shape)
            .clip(shape)
            .background(p.card),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .semantics { contentDescription = upDescription }
                .clickable(onClick = onUp),
            contentAlignment = Alignment.Center
        ) {
            KeyLabel(upLabel, 24)
        }
        Text(label, color = p.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .semantics { contentDescription = downDescription }
                .clickable(onClick = onDown),
            contentAlignment = Alignment.Center
        ) {
            KeyLabel(downLabel, 24)
        }
    }
}
