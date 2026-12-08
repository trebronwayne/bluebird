package io.github.norbertweb.bluebird.wordprocessor

import androidx.compose.runtime.Composable
import io.github.norbertweb.bluebird.notebook.NotebookApp

/**
 * Word Impress entry point.
 *
 * The screen was redesigned into the Windows 11-style Notebook (see the `notebook` package: notes,
 * document library, PDF reader, file notes, document editor). This function keeps its old name and
 * signature so the window manager and every "open with Word Impress" path keep working unchanged.
 * The document engine in this package (WordDocument, wdoc IO, SimpleDocumentEditor) is still used
 * by the Notebook's document editor.
 */
@Composable
fun PhoneScreen(isDark: Boolean, initialPath: String = "") {
    NotebookApp(isDark = isDark, initialPath = initialPath)
}
