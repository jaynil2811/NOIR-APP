package com.noir.habittracker.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.ui.theme.NoirTheme
import com.noir.habittracker.ui.theme.NoirFont

@Composable
fun DailyNoteDialog(
    title: String,
    subtitle: String,
    initialNote: String,
    accentColor: Color = NoirTheme.palette.accent,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = NoirTheme.palette
    var text by remember(initialNote) { mutableStateOf(initialNote) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = title,
        content = {
            Text(
                text = subtitle,
                color = palette.textSecondary,
                fontFamily = NoirFont,
                fontSize = 12.5.sp
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 280) text = it },
                placeholder = { Text("How did it go today? Any reflection...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = accentColor,
                    focusedContainerColor = palette.glassSurface,
                    unfocusedContainerColor = palette.glassSurface
                )
            )
        },
        actions = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary, fontFamily = NoirFont)
            }
            Spacer(Modifier.width(6.dp))
            TextButton(onClick = { onSave(text.trim()) }) {
                Text(
                    "Save Note",
                    color = accentColor,
                    fontFamily = NoirFont,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}
