package com.guhh.joyfin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

@Composable
fun CinemaSearchField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    password: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val requester = remember { FocusRequester() }
    val shape = RoundedCornerShape(5.dp)
    BasicTextField(
        value,
        onChange,
        modifier
            .focusRequester(requester)
            .onFocusChanged {
                focused = it.isFocused
                if (!it.isFocused) editing = false
            }
            .semantics { contentDescription = label }
            .onPreviewKeyEvent { event ->
                if (event.key == Key.DirectionCenter) {
                    if (event.type == KeyEventType.KeyUp) {
                        requester.requestFocus()
                        editing = true
                        keyboard?.show()
                    }
                    return@onPreviewKeyEvent true
                }
                if ((event.key == Key.Back || event.key == Key.Escape) && editing) {
                    if (event.type == KeyEventType.KeyUp) {
                        editing = false
                        keyboard?.hide()
                    }
                    return@onPreviewKeyEvent true
                }
                if (event.key == Key.DirectionUp || event.key == Key.DirectionDown) {
                    if (event.type == KeyEventType.KeyDown) {
                        keyboard?.hide()
                        editing = false
                        focusManager.moveFocus(
                            if (event.key == Key.DirectionUp) FocusDirection.Up
                            else FocusDirection.Down
                        )
                    }
                    return@onPreviewKeyEvent true
                }
                val submitKey = event.key == Key.Enter || event.key == Key.NumPadEnter
                if (submitKey && event.type == KeyEventType.KeyUp) onSubmit()
                submitKey
            },
        singleLine = true,
        visualTransformation =
            if (password) androidx.compose.ui.text.input.PasswordVisualTransformation()
            else androidx.compose.ui.text.input.VisualTransformation.None,
        textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        cursorBrush = SolidColor(Color.White),
        decorationBox = { input ->
            Box(
                Modifier.background(Color(0x10FFFFFF), shape)
                    .border(
                        if (focused) 1.5.dp else .5.dp,
                        if (focused) Color.White else Color(0x36FFFFFF),
                        shape,
                    )
                    .padding(horizontal = 10.dp, vertical = 9.dp)
            ) {
                if (value.isEmpty()) Text(label, fontSize = 12.sp, color = CinemaMuted)
                input()
            }
        },
    )
}
