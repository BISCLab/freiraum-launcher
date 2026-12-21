package com.bisc.flauncher.ui.home.search

import com.bisc.flauncher.ui.stackElement
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.ui.home.dock.resolveElementColors
import com.bisc.flauncher.ui.theme.designGlow
import com.bisc.flauncher.ui.theme.noRippleClickable

/**
 * The search function's input field, near the top or on the keyboard ([atBottom]), drawn by the shared
 * [SearchBar] like every search field. The categories run down the rail beside the results (see
 * [SearchCategoryRail]).
 */
@Composable
fun SearchInputBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    autoOpen: Boolean,
    look: com.bisc.flauncher.data.model.SearchBarLook,
    modifier: Modifier = Modifier,
    /** The status bar or camera above a field on top; its bar reaches up behind it. */
    topInset: Dp = 0.dp,
    atBottom: Boolean = false,
    /** Below a field at the bottom, e.g. the navigation bar; its bar reaches down behind it. */
    bottomInsets: WindowInsets? = null
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var value by remember { mutableStateOf(TextFieldValue(query, TextRange(query.length))) }

    LaunchedEffect(query) {
        if (query != value.text) value = TextFieldValue(query, TextRange(query.length))
    }
    LaunchedEffect(Unit) {
        if (autoOpen) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
    val below = bottomInsets?.asPaddingValues()?.calculateBottomPadding() ?: 0.dp
    SearchBar(
        look = look,
        atBottom = atBottom,
        edgeSpace = if (atBottom) below + SearchBarDimens.BottomGap else topInset + SearchBarDimens.TopGap,
        modifier = modifier
    ) { content ->
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.text.isEmpty()) SearchFieldHint(placeholder, content)
            NoLearningKeyboard {
                BasicTextField(
                    value = value,
                    onValueChange = {
                        value = it
                        if (it.text != query) onQueryChange(it.text)
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = content),
                    cursorBrush = SolidColor(content),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
                )
            }
        }
        if (value.text.isNotEmpty()) {
            Icon(
                Icons.Filled.Close,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(20.dp).noRippleClickable { onQueryChange("") }
            )
        }
    }
}
