package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppInfo
import com.example.model.IconPackEntry
import com.example.model.IconPackInfo
import com.example.ui.theme.LocalGlassTokens

@Composable
fun IconPickerDialog(
    app: AppInfo,
    iconPacks: List<IconPackInfo>,
    loadPackEntries: suspend (String) -> List<IconPackEntry>,
    loadPreview: suspend (String, String) -> ImageBitmap?,
    onSelectIcon: (packPkg: String, drawableName: String) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalGlassTokens.current
    var selectedPackPkg by remember(iconPacks, app.customIconPackPkg) {
        mutableStateOf(
            app.customIconPackPkg?.takeIf { pkg -> iconPacks.any { it.packageName == pkg } }
                ?: iconPacks.firstOrNull()?.packageName
        )
    }
    var search by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<List<IconPackEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(selectedPackPkg) {
        val pkg = selectedPackPkg ?: run {
            entries = emptyList()
            return@LaunchedEffect
        }
        isLoading = true
        entries = loadPackEntries(pkg)
        isLoading = false
    }

    val filtered = remember(entries, search) {
        val q = search.trim()
        if (q.isEmpty()) entries
        else entries.filter { it.label.contains(q, ignoreCase = true) || it.drawableName.contains(q, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${stringResource(R.string.icon_picker_title)} • ${app.displayLabel}") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (iconPacks.isEmpty()) {
                    Text(
                        text = stringResource(R.string.icon_pack_none_installed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        iconPacks.forEach { pack ->
                            FilterChip(
                                selected = pack.packageName == selectedPackPkg,
                                onClick = { selectedPackPkg = pack.packageName },
                                label = { Text(pack.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.icon_picker_search_hint)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("icon_picker_search_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    if (isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    } else if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.icon_picker_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        val activePkg = selectedPackPkg ?: return@Column
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            contentPadding = PaddingValues(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp)
                        ) {
                            items(filtered.take(240), key = { it.drawableName }) { entry ->
                                var preview by remember(activePkg, entry.drawableName) {
                                    mutableStateOf<ImageBitmap?>(null)
                                }
                                LaunchedEffect(activePkg, entry.drawableName) {
                                    preview = loadPreview(activePkg, entry.drawableName)
                                }
                                val isCurrent = app.customIconPackPkg == activePkg &&
                                    app.customIconName == entry.drawableName
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .border(
                                            width = if (isCurrent) 2.dp else 1.dp,
                                            color = if (isCurrent) MaterialTheme.colorScheme.primary else glass.glassBorder,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSelectIcon(activePkg, entry.drawableName) }
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val bmp = preview
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = entry.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!app.customIconName.isNullOrBlank()) {
                TextButton(
                    onClick = onResetDefault,
                    modifier = Modifier.testTag("icon_picker_reset_button")
                ) {
                    Text(stringResource(R.string.icon_picker_reset))
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_close))
                }
            }
        },
        dismissButton = {
            if (!app.customIconName.isNullOrBlank()) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    )
}
