package com.example.pocketv8.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.pocketv8.R

/**
 * First-launch full-screen safety notice. Shown until the user taps "I Understand",
 * which the caller persists via [com.example.pocketv8.data.SafetyRepository].
 * Cannot be dismissed otherwise (no back/outside dismiss).
 */
@Composable
fun SafetyNoticeDialog(onUnderstand: () -> Unit) {
    Dialog(
        onDismissRequest = { /* require explicit acknowledgment */ },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    stringResource(R.string.safety_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(24.dp))
                Text(
                    stringResource(R.string.safety_message),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(32.dp))
                Button(
                    onClick = onUnderstand,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.safety_understand))
                }
            }
        }
    }
}
