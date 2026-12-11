package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PinGateLayout(
    horizontal: Boolean,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false,
    head: @Composable (horizontal: Boolean) -> Unit,
    keyboard: @Composable () -> Unit
) {
    if (horizontal) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) { head(true) }
                keyboard()
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (fillHeight) Arrangement.Center else Arrangement.Top
        ) {
            head(false)
            Spacer(modifier = Modifier.height(16.dp))
            keyboard()
        }
    }
}
