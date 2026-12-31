package com.bond.md3elauncher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bond.md3elauncher.data.ThemeStyle
import androidx.compose.ui.unit.dp
import com.bond.md3elauncher.data.InstalledApp
import com.bond.md3elauncher.i18n.I18n
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Scanning and selection are temporary; only confirmation writes to the library. */
@Composable
internal fun AndroidGameDetectionAction(
    taggedApps: Set<String>,
    onScan: suspend () -> List<InstalledApp>,
    onAdd: (List<InstalledApp>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var scanning by remember { mutableStateOf(false) }
    var candidates by remember { mutableStateOf<List<InstalledApp>?>(null) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var failed by remember { mutableStateOf(false) }
    val currentTags by rememberUpdatedState(taggedApps)
    fun t(key: String) = I18n.t(context, key, key)

    val colors = MaterialTheme.colorScheme
    val miuix = LocalThemePreferences.current.style == ThemeStyle.MIUIX
    val shape = RoundedCornerShape(if (miuix) 20.dp else 12.dp)
    val foreground = if (miuix) colors.onPrimary else colors.primary
    Box(
        Modifier.size(launcherHeaderIconSize()).clip(shape)
            .styleSurface(shape, if (miuix) colors.primary else colors.primaryContainer)
            .border(1.dp, colors.primary.copy(alpha = 0.45f), shape)
            .semantics {
                contentDescription = t("android.detect.action")
                if (scanning) stateDescription = t("android.detect.scanning")
            }
            .clickable(enabled = !scanning, role = Role.Button) {
                scanning = true
                scope.launch {
                    try {
                        val apps = onScan().filter { it.isGame && "app:${it.packageName}" !in currentTags }
                        selected = apps.map { it.packageName }.toSet()
                        candidates = apps
                        failed = false
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        failed = true
                        candidates = emptyList()
                    } finally {
                        scanning = false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (scanning) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = foreground)
        } else {
            Icon(Icons.Rounded.ManageSearch, contentDescription = null,
                modifier = Modifier.size(if (miuix) 24.dp else 20.dp), tint = foreground)
        }
    }
    candidates?.let { apps ->
        AndroidGameDetectionDialog(
            apps = apps,
            selected = selected,
            failed = failed,
            onToggle = { packageName ->
                selected = if (packageName in selected) selected - packageName else selected + packageName
            },
            onSelectAll = { selected = apps.map { it.packageName }.toSet() },
            onSelectNone = { selected = emptySet() },
            onDismiss = { candidates = null },
            onConfirm = {
                onAdd(apps.filter { it.packageName in selected && "app:${it.packageName}" !in currentTags })
                candidates = null
            }
        )
    }
}

@Composable
private fun AndroidGameDetectionDialog(
    apps: List<InstalledApp>,
    selected: Set<String>,
    failed: Boolean,
    onToggle: (String) -> Unit,
    onSelectAll: () -> Unit,
    onSelectNone: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    fun t(key: String) = I18n.t(context, key, key)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(contentAlignment = Alignment.Center) {
            val compact = maxHeight < 400.dp
            // This content sheet is opaque so game names remain readable over launcher artwork.
            Surface(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(0.94f)
                    .heightIn(max = 540.dp).fillMaxHeight(if (compact) 0.94f else 0.88f),
                shape = RoundedCornerShape(28.dp), color = colors.surfaceContainerHigh,
                tonalElevation = 6.dp, shadowElevation = 16.dp,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = if (compact) 12.dp else 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(if (compact) 40.dp else 48.dp).background(colors.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center) {
                            Icon(if (failed) Icons.Rounded.ErrorOutline else Icons.Rounded.SportsEsports,
                                contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(26.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(t("android.detect.title"), style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(t("android.detect.subtitle"), style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
                    if (apps.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(t(if (failed) "android.detect.failed" else "android.detect.empty"),
                                color = colors.onSurfaceVariant, textAlign = TextAlign.Center,
                                maxLines = 4, overflow = TextOverflow.Ellipsis)
                        }
                    } else {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(I18n.t(context, "android.detect.count", "{selected} / {total}",
                                "selected" to selected.size, "total" to apps.size),
                                modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold, color = colors.primary,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            HubTextButton(onClick = onSelectAll, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(t("android.detect.all"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            HubTextButton(onClick = onSelectNone, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(t("android.detect.none"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        LazyColumn(Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(apps, key = { it.packageName }) { app ->
                                val checked = app.packageName in selected
                                val shape = RoundedCornerShape(16.dp)
                                Surface(
                                    shape = shape,
                                    color = if (checked) colors.primary.copy(alpha = 0.09f).compositeOver(colors.surface) else colors.surface,
                                    border = BorderStroke(1.dp, if (checked) colors.primary.copy(alpha = 0.5f) else colors.outlineVariant)
                                ) {
                                    Row(Modifier.fillMaxWidth().clip(shape).toggleable(checked, role = Role.Checkbox) {
                                        onToggle(app.packageName)
                                    }.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        AppIcon(app, if (compact) 36 else 44)
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(app.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Checkbox(checked = checked, onCheckedChange = null)
                                    }
                                }
                            }
                            item {
                                Text(t("android.detect.hint"), modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                                    maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (compact) 8.dp else 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (apps.isNotEmpty()) {
                            HubOutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                                Text(t("common.cancel"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        HubButton(onClick = if (apps.isEmpty()) onDismiss else onConfirm,
                            enabled = apps.isEmpty() || selected.isNotEmpty(), modifier = Modifier.weight(1f)) {
                            if (apps.isNotEmpty()) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(t(if (apps.isEmpty()) "common.done" else "android.detect.add"),
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
