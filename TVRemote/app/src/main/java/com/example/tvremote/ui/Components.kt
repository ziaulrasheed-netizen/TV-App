package com.example.tvremote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.tvremote.voice.VoiceAction
import com.example.tvremote.voice.VoiceState
import kotlinx.coroutines.delay

/** A soft, raised button in the design's style. `description` is read aloud by screen readers. */
@Composable
fun RaisedKey(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(50),
    description: String? = null,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val p = LocalPalette.current
    val semantics = if (description != null) {
        Modifier.semantics(mergeDescendants = true) { contentDescription = description }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .then(semantics)
            .shadow(3.dp, shape)
            .clip(shape)
            .background(p.card)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun KeyLabel(text: String, size: Int = 18, color: Color? = null) {
    Text(
        text,
        color = color ?: LocalPalette.current.ink,
        fontSize = size.sp,
        fontWeight = FontWeight.Medium
    )
}

/** Asks for the 6-character code shown on the TV. */
@Composable
fun PinDialog(onSubmit: (String) -> Unit, onCancel: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Enter the code on your TV") },
        text = {
            Column {
                Text("Your TV is showing a code. Type it here to pair this phone.")
                OutlinedTextField(
                    value = pin,
                    onValueChange = { new -> pin = new.filter { it.isLetterOrDigit() }.take(6).uppercase() },
                    singleLine = true,
                    label = { Text("6-character code") }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(pin) }, enabled = pin.length == 6) { Text("Pair") }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text("Cancel") }
        }
    )
}

/** The voice dialog: listening, processing, confirm what was heard, result, or error. */
@Composable
fun VoiceDialog(
    state: VoiceState,
    onSend: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit
) {
    val p = LocalPalette.current

    // Close by itself shortly after a successful command.
    LaunchedEffect(state) {
        if (state is VoiceState.Done) {
            delay(1800)
            onCancel()
        }
    }

    Dialog(onDismissRequest = onCancel) {
        Column(
            Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(p.card)
                .padding(24.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (state) {
                VoiceState.Hidden -> Unit
                VoiceState.Listening -> {
                    Text("Listening… speak now", color = p.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    CircularProgressIndicator()
                    OutlinedButton(onClick = onCancel) { Text("Cancel") }
                }
                VoiceState.Processing -> {
                    Text("Processing…", color = p.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    CircularProgressIndicator()
                    OutlinedButton(onClick = onCancel) { Text("Cancel") }
                }
                is VoiceState.Confirm -> {
                    Text("I heard", color = p.muted, fontSize = 14.sp)
                    Text("“${state.heard}”", color = p.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Will do: ${describe(state.action)}", color = p.muted, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onCancel) { Text("Cancel") }
                        Button(onClick = onSend) { Text("Send") }
                    }
                }
                is VoiceState.Done -> {
                    Text(state.message, color = p.ink, fontSize = 16.sp)
                    OutlinedButton(onClick = onCancel) { Text("Close") }
                }
                is VoiceState.Problem -> {
                    Text(state.message, color = p.ink, fontSize = 16.sp)
                    state.heard?.let { Text("I heard “$it”", color = p.muted, fontSize = 14.sp) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onCancel) { Text("Close") }
                        Button(onClick = onRetry) { Text("Try again") }
                    }
                }
            }
        }
    }
}

private fun describe(action: VoiceAction): String = when (action) {
    is VoiceAction.Key -> action.label
    is VoiceAction.Launch -> "Open ${action.label}"
    is VoiceAction.Search -> "Open search on the TV for “${action.query}”"
}
