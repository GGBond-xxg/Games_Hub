package com.bond.md3elauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bond.md3elauncher.i18n.I18n

@Composable
internal fun HiddenSpaceAddAction(onManage: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    Box(Modifier.size(launcherHeaderIconSize()).clip(CircleShape)
        .styleSurface(CircleShape, colors.surfaceVariant.copy(alpha = 0.22f))
        .border(1.dp, colors.outline.copy(alpha = 0.70f), CircleShape)
        .semantics { contentDescription = I18n.t(context, "space.hidden.manage", "Manage hidden apps") }
        .clickable(role = Role.Button, onClick = onManage), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.Add, null, Modifier.size(22.dp), tint = colors.onSurface)
    }
}

@Composable
internal fun HiddenSpaceEmptyState(onManage: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)) {
        Box(Modifier.size(48.dp).background(colors.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.VisibilityOff, null, Modifier.size(26.dp), tint = colors.onSecondaryContainer)
        }
        Text(I18n.t(context, "space.hidden.empty.title", "Your hidden space is ready"),
            fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(I18n.t(context, "space.hidden.empty.body", "Choose Android apps to keep here. They disappear from the main space until you remove them here."),
            modifier = Modifier.widthIn(max = 480.dp), textAlign = TextAlign.Center, color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
        HubButton(onClick = onManage) {
            Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(I18n.t(context, "space.hidden.add_apps", "Add apps"), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
