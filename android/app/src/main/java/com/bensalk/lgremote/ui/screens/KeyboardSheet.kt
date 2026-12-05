package com.bensalk.lgremote.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bensalk.lgremote.tv.TvManager
import com.bensalk.lgremote.ui.components.RemoteKey
import com.bensalk.lgremote.ui.theme.Lg
import kotlinx.coroutines.delay

/**
 * Type with the phone's own keyboard. Every letter goes to the TV as you type,
 * like the keyboard in LG ThinQ.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyboardSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var text by remember { mutableStateOf("") }
    val voice = rememberVoiceTyping()

    LaunchedEffect(Unit) {
        delay(250)
        focus.requestFocus()
        keyboard?.show()
    }

    fun onTyped(new: String) {
        val old = text
        when {
            new.startsWith(old) -> TvManager.insertText(new.substring(old.length))
            old.startsWith(new) -> TvManager.deleteChars(old.length - new.length)
            else -> {
                // Edited in the middle: replace everything on the TV.
                TvManager.deleteChars(old.length)
                TvManager.insertText(new)
            }
        }
        text = new
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Lg.Surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            Text("Type on the TV", color = Lg.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                "Select a search box on the TV first. Letters appear on the TV as you type.",
                color = Lg.Dim,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { onTyped(it) },
                placeholder = { Text("Type here…") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Search,
                ),
                keyboardActions = KeyboardActions(onAny = {
                    TvManager.sendEnter()
                    text = ""
                }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SheetKey("Voice", Modifier.weight(1f), onClick = voice) {
                    Icon(Icons.Filled.Mic, null, tint = Lg.Accent, modifier = Modifier.size(20.dp))
                }
                SheetKey("Delete", Modifier.weight(1f), repeat = true, onClick = {
                    TvManager.deleteChars(1)
                    if (text.isNotEmpty()) text = text.dropLast(1)
                }) {
                    Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = Lg.Text, modifier = Modifier.size(20.dp))
                }
                SheetKey("Clear", Modifier.weight(1f), onClick = {
                    TvManager.deleteChars(maxOf(text.length, 60))
                    text = ""
                }) {
                    Icon(Icons.Filled.ClearAll, null, tint = Lg.Text, modifier = Modifier.size(20.dp))
                }
                SheetKey("Enter", Modifier.weight(1f), color = Lg.Red, onClick = {
                    TvManager.sendEnter()
                    text = ""
                }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardReturn, null, tint = Lg.Text, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun SheetKey(
    label: String,
    modifier: Modifier,
    color: androidx.compose.ui.graphics.Color = Lg.Key,
    repeat: Boolean = false,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    RemoteKey(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        label = label,
        shape = RoundedCornerShape(14.dp),
        color = color,
        repeat = repeat,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            icon()
            Spacer(Modifier.width(6.dp))
            Text(label, color = Lg.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}
