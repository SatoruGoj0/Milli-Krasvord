Add-Type -AssemblyName System.Drawing
$ErrorActionPreference = 'Stop'

$root = (Resolve-Path "$PSScriptRoot\..").Path
$androidRes = Join-Path $root 'android-native\app\src\main\res'

function New-RoundedRectPath([float]$x, [float]$y, [float]$w, [float]$h, [float]$r) {
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $d = $r * 2.0
    if ($d -gt $w) { $d = $w }
    if ($d -gt $h) { $d = $h }
    $path.AddArc($x, $y, $d, $d, 180, 90)
    $path.AddArc($x + $w - $d, $y, $d, $d, 270, 90)
    $path.AddArc($x + $w - $d, $y + $h - $d, $d, $d, 0, 90)
    $path.AddArc($x, $y + $h - $d, $d, $d, 90, 90)
    $path.CloseFigure()
    return $path
}

function Draw-SoxzanaMonogram([System.Drawing.Graphics]$g, [float]$size, [float]$emblemScale, [bool]$roundClip, [bool]$drawBg, [bool]$roundedBg) {
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit

    $g.Clear([System.Drawing.Color]::Transparent)

    if ($drawBg) {
        $bgRect = New-Object System.Drawing.RectangleF(0, 0, $size, $size)
        $bgBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
            $bgRect,
            [System.Drawing.ColorTranslator]::FromHtml('#131836'),
            [System.Drawing.ColorTranslator]::FromHtml('#1F2656'),
            45.0
        )
        if ($roundClip) {
            $cp = New-Object System.Drawing.Drawing2D.GraphicsPath
            $cp.AddEllipse(0, 0, $size, $size)
            $g.FillPath($bgBrush, $cp)
            $g.SetClip($cp)
            $cp.Dispose()
        } elseif ($roundedBg) {
            $p = New-RoundedRectPath 0 0 $size $size ($size * 0.24)
            $g.FillPath($bgBrush, $p)
            $g.SetClip($p)
            $p.Dispose()
        } else {
            $g.FillRectangle($bgBrush, $bgRect)
        }
        $bgBrush.Dispose()

        $glowPath = New-Object System.Drawing.Drawing2D.GraphicsPath
        $glowR = $size * 0.85
        $glowPath.AddEllipse((-$glowR * 0.35), (-$glowR * 0.35), ($glowR * 2), ($glowR * 2))
        $pgb = New-Object System.Drawing.Drawing2D.PathGradientBrush($glowPath)
        $pgb.CenterColor = [System.Drawing.Color]::FromArgb(42, 142, 98, 255)
        $pgb.SurroundColors = @([System.Drawing.Color]::FromArgb(0, 142, 98, 255))
        $g.FillPath($pgb, $glowPath)
        $pgb.Dispose(); $glowPath.Dispose()

        if ($roundedBg -or $roundClip) {
            $g.ResetClip()
        }
    }

    # Centered 2x2 editorial crossword tile grid
    $gridSpan = $size * $emblemScale
    $ox = ($size - $gridSpan) / 2.0
    $oy = ($size - $gridSpan) / 2.0
    $gap = $gridSpan * 0.088
    $tileSz = ($gridSpan - $gap) / 2.0
    $tileR = $tileSz * 0.22

    $x0 = $ox
    $y0 = $oy
    $x1 = $ox + $tileSz + $gap
    $y1 = $oy + $tileSz + $gap

    # Top-Left: Royal Violet tile ("S")
    $tlPath = New-RoundedRectPath $x0 $y0 $tileSz $tileSz $tileR
    $tlBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
        (New-Object System.Drawing.RectangleF($x0, $y0, $tileSz, $tileSz)),
        [System.Drawing.ColorTranslator]::FromHtml('#8E62FF'),
        [System.Drawing.ColorTranslator]::FromHtml('#5A47E2'),
        45.0
    )
    $g.FillPath($tlBrush, $tlPath)
    $tlRim = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(85, 255, 255, 255), [Math]::Max(1.0, $tileSz * 0.032))
    $g.DrawPath($tlRim, $tlPath)
    $tlRim.Dispose(); $tlBrush.Dispose(); $tlPath.Dispose()

    # Top-Right: Warm Porcelain White crossword clue tile (editorial micro-lines + small cyan indicator dot)
    $trPath = New-RoundedRectPath $x1 $y0 $tileSz $tileSz $tileR
    $trBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
        (New-Object System.Drawing.RectangleF($x1, $y0, $tileSz, $tileSz)),
        [System.Drawing.ColorTranslator]::FromHtml('#FCFDFF'),
        [System.Drawing.ColorTranslator]::FromHtml('#E8EDFF'),
        45.0
    )
    $g.FillPath($trBrush, $trPath)
    $trBrush.Dispose(); $trPath.Dispose()

    $linePen = New-Object System.Drawing.Pen([System.Drawing.ColorTranslator]::FromHtml('#5B67A8'), [Math]::Max(1.0, $tileSz * 0.075))
    $linePen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
    $linePen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
    $g.DrawLine($linePen, ($x1 + $tileSz * 0.25), ($y0 + $tileSz * 0.36), ($x1 + $tileSz * 0.75), ($y0 + $tileSz * 0.36))
    $g.DrawLine($linePen, ($x1 + $tileSz * 0.25), ($y0 + $tileSz * 0.56), ($x1 + $tileSz * 0.60), ($y0 + $tileSz * 0.56))
    $linePen.Dispose()

    $dotSz = $tileSz * 0.14
    $dotBrush = New-Object System.Drawing.SolidBrush([System.Drawing.ColorTranslator]::FromHtml('#13B4DA'))
    $g.FillEllipse($dotBrush, ($x1 + $tileSz * 0.66), ($y0 + $tileSz * 0.66), $dotSz, $dotSz)
    $dotBrush.Dispose()

    # Bottom-Left: Deep Velvet Slate crossword blocked tile (subtle triple diagonal hatch, NOT a slash)
    $blPath = New-RoundedRectPath $x0 $y1 $tileSz $tileSz $tileR
    $blBrush = New-Object System.Drawing.SolidBrush([System.Drawing.ColorTranslator]::FromHtml('#232B56'))
    $g.FillPath($blBrush, $blPath)
    $g.SetClip($blPath)
    $hatchPen = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(46, 173, 185, 255), [Math]::Max(1.0, $tileSz * 0.055))
    $hatchPen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
    $hatchPen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
    foreach ($offset in @(-0.34, 0.0, 0.34)) {
        $dx = $tileSz * $offset
        $g.DrawLine($hatchPen, ($x0 + $dx + $tileSz * 0.12), ($y1 + $tileSz * 0.92), ($x0 + $dx + $tileSz * 0.88), ($y1 + $tileSz * 0.12))
    }
    $hatchPen.Dispose()
    $g.ResetClip()
    $blRim = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(48, 173, 185, 255), [Math]::Max(0.9, $tileSz * 0.028))
    $g.DrawPath($blRim, $blPath)
    $blRim.Dispose(); $blBrush.Dispose(); $blPath.Dispose()

    # Bottom-Right: Caspian Turquoise-Cyan tile ("X")
    $brPath = New-RoundedRectPath $x1 $y1 $tileSz $tileSz $tileR
    $brBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
        (New-Object System.Drawing.RectangleF($x1, $y1, $tileSz, $tileSz)),
        [System.Drawing.ColorTranslator]::FromHtml('#2CD6EE'),
        [System.Drawing.ColorTranslator]::FromHtml('#0C9BC4'),
        45.0
    )
    $g.FillPath($brBrush, $brPath)
    $brRim = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(85, 255, 255, 255), [Math]::Max(1.0, $tileSz * 0.032))
    $g.DrawPath($brRim, $brPath)
    $brRim.Dispose(); $brBrush.Dispose(); $brPath.Dispose()

    # Refined editorial serif/sans geometric "S" and "X" monograms
    $fontStyle = [System.Drawing.FontStyle]::Bold
    $serifFont = New-Object System.Drawing.Font('Georgia', [float]($tileSz * 0.62), $fontStyle, [System.Drawing.GraphicsUnit]::Pixel)
    $sansFont  = New-Object System.Drawing.Font('Segoe UI', [float]($tileSz * 0.56), $fontStyle, [System.Drawing.GraphicsUnit]::Pixel)
    $sf = New-Object System.Drawing.StringFormat
    $sf.Alignment = [System.Drawing.StringAlignment]::Center
    $sf.LineAlignment = [System.Drawing.StringAlignment]::Center

    $whiteBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::White)
    $tlRect = New-Object System.Drawing.RectangleF($x0, ($y0 + $tileSz * 0.03), $tileSz, $tileSz)
    $brRect = New-Object System.Drawing.RectangleF($x1, ($y1 + $tileSz * 0.02), $tileSz, $tileSz)
    $g.DrawString('S', $serifFont, $whiteBrush, $tlRect, $sf)
    $g.DrawString('X', $sansFont, $whiteBrush, $brRect, $sf)

    $whiteBrush.Dispose(); $sf.Dispose(); $serifFont.Dispose(); $sansFont.Dispose()
}

$densities = @(
    @{ dir = 'mipmap-mdpi';    icon = 48;  fg = 108 },
    @{ dir = 'mipmap-hdpi';    icon = 72;  fg = 162 },
    @{ dir = 'mipmap-xhdpi';   icon = 96;  fg = 216 },
    @{ dir = 'mipmap-xxhdpi';  icon = 144; fg = 324 },
    @{ dir = 'mipmap-xxxhdpi'; icon = 192; fg = 432 }
)

foreach ($d in $densities) {
    $dir = Join-Path $androidRes $d.dir
    New-Item -ItemType Directory -Force -Path $dir | Out-Null

    foreach ($spec in @(
        @{ name = 'ic_launcher.png';            sz = $d.icon; sc = 0.72; rnd = $false; bg = $true;  rbg = $true  },
        @{ name = 'ic_launcher_round.png';      sz = $d.icon; sc = 0.66; rnd = $true;  bg = $true;  rbg = $false },
        @{ name = 'ic_launcher_foreground.png'; sz = $d.fg;   sc = 0.56; rnd = $false; bg = $false; rbg = $false }
    )) {
        $bmp = New-Object System.Drawing.Bitmap($spec.sz, $spec.sz, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
        $g = [System.Drawing.Graphics]::FromImage($bmp)
        Draw-SoxzanaMonogram $g $spec.sz $spec.sc $spec.rnd $spec.bg $spec.rbg
        $bmp.Save((Join-Path $dir $spec.name), [System.Drawing.Imaging.ImageFormat]::Png)
        $g.Dispose(); $bmp.Dispose()
    }
}

Write-Output 'Generated refined editorial 2x2 Crossword Tile Monogram (S+X) Android launcher icons.'
