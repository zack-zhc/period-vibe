package com.example.periodvibe.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import com.example.periodvibe.ui.history.HistoryDetailPlaceholder

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal object HistoryListDetailMetadata {

    val ListPane: Map<String, Any> =
        ListDetailSceneStrategy.listPane(
            detailPlaceholder = { HistoryDetailPlaceholder() }
        )

    val DetailPane: Map<String, Any> = ListDetailSceneStrategy.detailPane()
}
