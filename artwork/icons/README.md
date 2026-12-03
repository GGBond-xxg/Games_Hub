# GameHub icon artwork

The current icon is a circular gaming orb with a broad curved X cutout:
red above, yellow left, green below and blue right, with soft color gradients.
The original broad curved panel edges and generous X exits are retained without
sharpening the corners. The X crossing sits above the circle's midpoint, making
the top panel shallower and the bottom panel taller.
Normal launcher icons have a white background in both light and dark mode.

- `gamehub-foreground.png`: original transparent imagegen master.
- `gamehub-white.png`: 1024px circular white-background export.
- `gamehub-monochrome.png`: matching alpha-based monochrome export.
- `gamehub-m3-preview.png`: example themed colors; Android launchers choose the actual colors.
- `gamehub-m3-dark-preview.png`: corresponding dark themed-icon preview.
- `gamehub-glass-foreground.png`: transparent glass alternate master, retained as a spare.
- `gamehub-glass-light.png` / `gamehub-glass-dark.png`: circular glass alternate exports, not packaged into the app.

The monochrome version preserves the source alpha, including the X cutout,
with fully opaque colored panels instead of faded luminance-based coverage.
The distinctive gaming silhouette stays legible in a single color. It is consumed by the
existing adaptive icon's `monochrome` layer on launchers supporting themed icons.
This does not introduce an in-app theme-dependent desktop icon switch.

Regenerate density resources and previews on Windows:

```powershell
./scripts/export_launcher_icons.ps1 -IncludeGlass
```

The script preserves the source masters. Adaptive layers are 108dp with 54dp
foreground artwork, inside the 66dp safe circle. Legacy API 24/25 icons have a
circular white tile and retain the existing inset. The system launcher controls
the outer mask of adaptive icons; the foreground is always circular.
The mark occupies 75% of the visible circular tile, leaving 12.5% on each side.
The in-app previous-category button uses separate transparent `ic_gamehub_brand` drawable
exports without the launcher background or adaptive padding. M3 tints the matching
monochrome foreground; other themes use the four-color foreground.
The mark replaces the left L1 button and invokes its existing previous-category
callback. Favorites remains a separate circular star tab with its own selected
accessibility state. Physical controller mappings are unchanged.
The in-app mark has 6.25% internal padding on each side (35dp artwork in the
40dp MIUIX button; 29.75dp in the 34dp M3/Glass button). Press feedback is clipped to a
circle around the existing hit area; there is no persistent background tile.
MIUIX tabs retain native glass materials and tab sizing through `GlassTabRowDefaults`;
the label-only stock row is replaced with a slot-capable row to host the circular star.

Validation: `clean assembleDebug assembleDebugAndroidTest` and the final incremental
build passed; all 640 translation keys remain synchronized. Pixel checks confirm
54dp foreground bounds, matching color/monochrome alpha, and transparent in-app
artwork. `BrandNavigationTest` covers three styles at 640dp/1100dp landscape widths,
light/dark colors, favorites selection and shoulder navigation. The initial install
returned `INSTALL_FAILED_USER_RESTRICTED`, but the ADB retry succeeded. This error
does not establish that the user rejected the installation. Verification on the
connected Xiaomi 15 passed: `OK (3 tests)` (navigation plus two icon tests).
Navigation cases share one activity to avoid repeated background launches being
blocked by the device. These tests used a separate temporary package, which was removed.
After the user requested an in-place update, `assembleRelease` passed and the ARM64
release APK was installed with `adb install -r`. Its certificate matched the installed
app; version 1.3.7 / 137 and existing app data were retained. The updated app opened
successfully with the updated branding.

Generated with the built-in imagegen tool. Final design prompt:

> A premium Xbox-like spherical gaming emblem for GameHub, with a broad curved
> X-shaped transparent cutout dividing the circle into four generous spherical
> panels with the original relaxed curved edges and softly finished corners.
> Keep generous wide X gaps at the diagonal exits, without needle-like points
> or slit-like tapered gaps. Raise the X crossing to about 38% of the circle
> height while preserving the outer circle.
> Red top, yellow left, green bottom and blue right with soft gradients.
> Bold simple geometry that remains legible in one flat color at 24 pixels.
> Clean Google-family styling and restrained spherical shading. No controller
> buttons, plus, play symbol, text, background tile, outlines or cast shadows.
> Large centered perfectly circular foreground on transparent square canvas.

Glass variant prompt:

> Preserve the exact circular orb, raised broad curved X cutout, softly finished
> corners, color layout and soft gradients. Do not sharpen or taper the tips.
> Add a subtle polished glass highlight at upper left and a fine refracted rim,
> with restrained optical depth. No extra cutouts, play symbol, thick extrusion,
> tile, surrounding shadow or text. Keep the exterior and X cutout transparent.

For design reviews, show only `preview.png`, the combined normal, light/dark M3,
and light/dark glass contact sheet. Do not display individual generated masters.
