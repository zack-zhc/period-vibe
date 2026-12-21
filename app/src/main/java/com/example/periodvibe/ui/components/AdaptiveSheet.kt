package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.periodvibe.ui.theme.BottomSheetTopShape
import kotlinx.coroutines.launch

private val BottomSheetMaxWidth = 640.dp
private val BottomSheetWideMargin = 56.dp
private val BottomSheetTopMargin = 72.dp

@OptIn(ExperimentalMaterial3Api::class)
class AdaptiveSheetContentScope internal constructor(
    private val sheetState: SheetState?,
    private val scope: kotlinx.coroutines.CoroutineScope
) {
    fun dismissAfterAnimation(after: () -> Unit) {
        if (sheetState == null) {
            after()
            return
        }
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) after()
        }
    }
}

@Composable
fun bottomSheetSpecMaxWidth(): Dp {
    val windowWidth = LocalConfiguration.current.screenWidthDp.dp
    return if (windowWidth > BottomSheetMaxWidth) {
        minOf(BottomSheetMaxWidth, windowWidth - BottomSheetWideMargin * 2)
    } else {
        windowWidth
    }
}

@Composable
fun sheetTopGap(
    metrics: AppFormFactorMetrics = LocalAppFormFactorMetrics.current,
    fullScreen: Boolean = false
): Dp = when {
    metrics.isCompactHeight || fullScreen ->
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    LocalConfiguration.current.screenWidthDp.dp > BottomSheetMaxWidth -> BottomSheetWideMargin
    else -> BottomSheetTopMargin
}

@Composable
fun sheetContentWindowInsets(): WindowInsets =
    WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    metrics: AppFormFactorMetrics = LocalAppFormFactorMetrics.current,
    sheetMaxWidthOverride: Dp? = null,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    ),
    phoneHeightFraction: Float? = null,
    contentHandlesScrolling: Boolean = false,
    content: @Composable (AdaptiveSheetContentScope) -> Unit
) {
    if (metrics.useCenteredFormSheet) {
        CenteredFormSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            scrollable = !contentHandlesScrolling
        ) {
            content(AdaptiveSheetContentScope(sheetState = null, scope = rememberCoroutineScope()))
        }
        return
    }

    val scope = rememberCoroutineScope()
    val docked = metrics.factor == AppFormFactor.Portrait || metrics.isCompactHeight
    val fixedHeightFraction =
        if (docked) phoneHeightFraction?.coerceIn(0f, 1f) else null
    val fullScreen = phoneHeightFraction != null
    val topGap = sheetTopGap(metrics, fullScreen = fullScreen)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier.padding(top = topGap),
        sheetState = sheetState,
        sheetMaxWidth = sheetMaxWidthOverride ?: bottomSheetSpecMaxWidth(),
        shape = BottomSheetTopShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentWindowInsets = { sheetContentWindowInsets() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (fixedHeightFraction != null) {
                        Modifier.fillMaxHeight(fixedHeightFraction)
                    } else {
                        Modifier
                    }
                )
        ) {
            content(AdaptiveSheetContentScope(sheetState = sheetState, scope = scope))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CenteredFormSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean,
    content: @Composable () -> Unit
) {
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .heightIn(max = 640.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = if (scrollable) {
                        Modifier.verticalScroll(rememberScrollState())
                    } else {
                        Modifier
                    },
                    verticalArrangement = Arrangement.Top
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun SheetCloseButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = contentDescription
        )
    }
}
