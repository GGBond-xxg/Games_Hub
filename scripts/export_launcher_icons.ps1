param([switch]$IncludeGlass)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$projectRoot = Split-Path $PSScriptRoot -Parent
$art = Join-Path $projectRoot 'artwork/icons'
$res = Join-Path $projectRoot 'app/src/main/res'
$foregroundDp = 54.0
$tileFill = $foregroundDp / 72

# Mechanical Android density export; the original imagegen artwork stays untouched.
function Get-ArtBounds([System.Drawing.Bitmap]$Bitmap) {
    $left = $Bitmap.Width; $top = $Bitmap.Height; $right = 0; $bottom = 0
    for ($y = 0; $y -lt $Bitmap.Height; $y++) {
        for ($x = 0; $x -lt $Bitmap.Width; $x++) {
            if ($Bitmap.GetPixel($x, $y).A -gt 32) {
                $left = [Math]::Min($left, $x); $top = [Math]::Min($top, $y)
                $right = [Math]::Max($right, $x); $bottom = [Math]::Max($bottom, $y)
            }
        }
    }
    if ($left -ge $right) { throw 'Empty icon artwork' }
    return [System.Drawing.RectangleF]::new($left, $top, $right - $left + 1, $bottom - $top + 1)
}

function Export-Icon($Source, $Bounds, [int]$Size, [double]$Fill, [string]$Path, [string]$Background = '') {
    $bitmap = [System.Drawing.Bitmap]::new($Size, $Size)
    $g = [System.Drawing.Graphics]::FromImage($bitmap)
    $g.SmoothingMode = 'AntiAlias'
    $g.InterpolationMode = 'HighQualityBicubic'
    $g.PixelOffsetMode = 'HighQuality'
    if ($Background) {
        $brush = [System.Drawing.SolidBrush]::new([System.Drawing.ColorTranslator]::FromHtml($Background))
        $g.FillEllipse($brush, 0, 0, $Size, $Size)
        $brush.Dispose()
    }
    $side = [single]($Size * $Fill)
    $offset = [single](($Size - $side) / 2)
    $dest = [System.Drawing.RectangleF]::new($offset, $offset, $side, $side)
    $g.DrawImage($Source, $dest, $Bounds, [System.Drawing.GraphicsUnit]::Pixel)
    $g.Dispose()
    $bitmap.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
    $bitmap.Dispose()
}

$source = [System.Drawing.Bitmap]::new((Join-Path $art 'gamehub-foreground.png'))
$bounds = Get-ArtBounds $source
# Android monochrome uses alpha as coverage. Keep the curved X cutout and
# full foreground opacity so wallpaper colors do not wash out the emblem.
$mono = [System.Drawing.Bitmap]::new($source.Width, $source.Height)
for ($y = 0; $y -lt $source.Height; $y++) {
    for ($x = 0; $x -lt $source.Width; $x++) {
        $pixel = $source.GetPixel($x, $y)
        $mono.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($pixel.A, 0, 0, 0))
    }
}
foreach ($density in @(@('mdpi', 1), @('hdpi', 1.5), @('xhdpi', 2), @('xxhdpi', 3), @('xxxhdpi', 4))) {
    $name = $density[0]; $scale = $density[1]
    # 54dp artwork leaves more breathing room within the 72dp visible adaptive tile.
    Export-Icon $source $bounds (108 * $scale) ($foregroundDp / 108) (Join-Path $res "mipmap-$name/ic_launcher_foreground.png")
    Export-Icon $mono $bounds (108 * $scale) ($foregroundDp / 108) (Join-Path $res "mipmap-$name/ic_launcher_monochrome.png")
    Export-Icon $source $bounds (48 * $scale) $tileFill (Join-Path $res "drawable-$name/ic_launcher_legacy_art.png") '#FFFFFF'
}
Export-Icon $source $bounds 1024 $tileFill (Join-Path $art 'gamehub-white.png') '#FFFFFF'
Export-Icon $mono $bounds 1024 $tileFill (Join-Path $art 'gamehub-monochrome.png')
# Separate tightly framed, transparent artwork for the in-app brand tab (no launcher tile).
Export-Icon $source $bounds 144 0.96 (Join-Path $res 'drawable-nodpi/ic_gamehub_brand.png')
Export-Icon $mono $bounds 144 0.96 (Join-Path $res 'drawable-nodpi/ic_gamehub_brand_monochrome.png')

# A representative theme preview. Actual Android themed-icon colors come from the launcher.
$theme = [System.Drawing.Bitmap]::new($mono.Width, $mono.Height)
for ($y = 0; $y -lt $mono.Height; $y++) {
    for ($x = 0; $x -lt $mono.Width; $x++) {
        $theme.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($mono.GetPixel($x, $y).A, 11, 67, 150))
    }
}
Export-Icon $theme $bounds 1024 $tileFill (Join-Path $art 'gamehub-m3-preview.png') '#D3E3FD'
for ($y = 0; $y -lt $mono.Height; $y++) {
    for ($x = 0; $x -lt $mono.Width; $x++) {
        $theme.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($mono.GetPixel($x, $y).A, 168, 199, 250))
    }
}
Export-Icon $theme $bounds 1024 $tileFill (Join-Path $art 'gamehub-m3-dark-preview.png') '#213047'
$theme.Dispose(); $mono.Dispose(); $source.Dispose()

if ($IncludeGlass) {
    $glass = [System.Drawing.Bitmap]::new((Join-Path $art 'gamehub-glass-foreground.png'))
    $glassBounds = Get-ArtBounds $glass
    Export-Icon $glass $glassBounds 1024 $tileFill (Join-Path $art 'gamehub-glass-light.png') '#FFFFFF'
    Export-Icon $glass $glassBounds 1024 $tileFill (Join-Path $art 'gamehub-glass-dark.png') '#202630'
    $glass.Dispose()
}

    $tiles = @(@('gamehub-white.png', 'Normal'), @('gamehub-m3-preview.png', 'M3 / light'), @('gamehub-m3-dark-preview.png', 'M3 / dark'))
    if ($IncludeGlass) {
        $tiles += @(@('gamehub-glass-light.png', 'Glass / light'), @('gamehub-glass-dark.png', 'Glass / dark'))
    }
    $sheet = [System.Drawing.Bitmap]::new((280 * $tiles.Count), 380)
    $g = [System.Drawing.Graphics]::FromImage($sheet)
    $g.Clear([System.Drawing.ColorTranslator]::FromHtml('#EDF1F7'))
    $g.InterpolationMode = 'HighQualityBicubic'
    $g.PixelOffsetMode = 'HighQuality'
    $font = [System.Drawing.Font]::new('Segoe UI', 15)
    $brush = [System.Drawing.SolidBrush]::new([System.Drawing.ColorTranslator]::FromHtml('#35435B'))
    for ($i = 0; $i -lt $tiles.Count; $i++) {
        $tile = [System.Drawing.Bitmap]::new((Join-Path $art $tiles[$i][0]))
        $x = 30 + 280 * $i
        $g.DrawString($tiles[$i][1], $font, $brush, $x, 18)
        $g.DrawImage($tile, $x, 60, 220, 220)
        $g.DrawImage($tile, $x + 40, 305, 48, 48)
        $g.DrawImage($tile, $x + 120, 315, 28, 28)
        $tile.Dispose()
    }
    $g.Dispose(); $font.Dispose(); $brush.Dispose()
    $sheet.Save((Join-Path $art 'preview.png'), [System.Drawing.Imaging.ImageFormat]::Png)
    $sheet.Dispose()
Write-Output 'Exported five Android densities, a circular white icon, and matching monochrome artwork.'
