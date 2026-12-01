package com.bond.md3elauncher.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bond.md3elauncher.data.ThemeStyle
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.*
import top.yukonga.miuix.kmp.symbol.Symbol

/** Keep callers' labels, sizes and tint; only the selected design system changes. */
@Composable
internal fun HubIcon(imageVector: ImageVector, contentDescription: String?, modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current) {
    val symbol = if (LocalThemePreferences.current.style == ThemeStyle.MIUIX) when (imageVector.name.substringAfterLast('.')) {
        "ArrowBack" -> MiuixIcons.Symbol.Back
        "Search" -> MiuixIcons.Symbol.Search
        "Edit" -> MiuixIcons.Symbol.Edit
        "Close" -> MiuixIcons.Symbol.Close1
        "GridView", "Apps" -> MiuixIcons.Symbol.GridView
        "ViewList" -> MiuixIcons.Symbol.ListView
        "Star" -> MiuixIcons.Symbol.FavoritesFill
        "StarBorder" -> MiuixIcons.Symbol.Favorites
        // Upstream has no outlined GameConsole: retain the distinct unmarked state.
        "SportsEsports" -> if (imageVector.name.startsWith("Outlined.")) null else MiuixIcons.Symbol.GameConsole
        "FolderOpen" -> MiuixIcons.Symbol.Folder
        "PhotoLibrary" -> MiuixIcons.Symbol.Photos
        "Restore" -> MiuixIcons.Symbol.Reset
        "AddCircle" -> MiuixIcons.Symbol.AddCircle
        "CheckCircle" -> MiuixIcons.Symbol.Ok
        else -> null
    } else null
    if (symbol != null) Symbol(symbol = symbol, contentDescription = contentDescription, modifier = modifier, tint = tint)
    else androidx.compose.material3.Icon(imageVector, contentDescription, modifier, tint)
}

@Composable
internal fun HubLinearProgressIndicator(modifier: Modifier = Modifier) {
    if (LocalThemePreferences.current.style == ThemeStyle.MIUIX)
        top.yukonga.miuix.kmp.basic.LinearProgressIndicator(modifier = modifier)
    else androidx.compose.material3.LinearProgressIndicator(modifier = modifier)
}

@Composable
internal fun HubLinearProgressIndicator(progress: () -> Float, modifier: Modifier = Modifier) {
    if (LocalThemePreferences.current.style == ThemeStyle.MIUIX)
        top.yukonga.miuix.kmp.basic.LinearProgressIndicator(progress = progress, modifier = modifier)
    else androidx.compose.material3.LinearProgressIndicator(progress = progress, modifier = modifier)
}

@Composable
internal fun HubCircularProgressIndicator(modifier: Modifier = Modifier, strokeWidth: Dp = 4.dp) {
    if (LocalThemePreferences.current.style == ThemeStyle.MIUIX)
        top.yukonga.miuix.kmp.basic.CircularProgressIndicator(modifier = modifier, strokeWidth = strokeWidth)
    else androidx.compose.material3.CircularProgressIndicator(modifier = modifier, strokeWidth = strokeWidth)
}
