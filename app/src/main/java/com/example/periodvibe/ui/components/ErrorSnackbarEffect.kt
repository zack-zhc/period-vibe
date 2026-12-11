package com.example.periodvibe.ui.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource

@Composable
fun ErrorSnackbarEffect(
    errorMessageRes: Int?,
    snackbarHostState: SnackbarHostState,
    onConsumed: () -> Unit
) {
    val messageText = errorMessageRes?.let { stringResource(it) }
    LaunchedEffect(messageText) {
        messageText?.let { message ->
            snackbarHostState.showSnackbar(message)
            onConsumed()
        }
    }
}
