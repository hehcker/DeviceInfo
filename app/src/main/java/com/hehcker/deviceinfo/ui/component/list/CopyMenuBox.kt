package com.hehcker.deviceinfo.ui.component.list

import android.content.ClipData
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun CopyMenuBox(
    label: String,
    value: String,
    enabled: Boolean = true,
    content: @Composable (isMenuOpen: Boolean, onLongClick: (() -> Unit)?) -> Unit,
) {
    val density = LocalDensity.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var showMenu by remember { mutableStateOf(false) }
    var pressOffsetX by remember { mutableFloatStateOf(0f) }

    fun copy(text: String) {
        scope.launch { clipboard.setClipEntry(ClipData.newPlainText(label, text).toClipEntry()) }
        showMenu = false
    }

    Box(
        modifier = Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressOffsetX = down.position.x
            }
        }
    ) {
        content(showMenu, if (enabled) ({ showMenu = true }) else null)

        if (enabled) {
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                offset = DpOffset(x = with(density) { pressOffsetX.toDp() }, y = 0.dp)
            ) {
                DropdownMenuItem(text = { Text("Copy") }, onClick = { copy("$label: $value") })
                DropdownMenuItem(text = { Text("Copy value") }, onClick = { copy(value) })
            }
        }
    }
}
