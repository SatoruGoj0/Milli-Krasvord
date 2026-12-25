Add-Type -AssemblyName System.Drawing
$ErrorActionPreference = 'Stop'

$root = (Resolve-Path "$PSScriptRoot\..").Path
$androidRes = Join-Path $root 'android-native\app\src\main\res'

function Draw-RoundedRectPath([float]$x, [float]$y, [float]$w, [float]$h, [float]$r) {
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $d = $r * 2
    if ($d -gt $w) { $d = $w }
    if ($d -gt $h) { $d = $h }
    $path.AddArc($x, $y, $d, $d, 180, 90)
    $path.AddArc($x + $w - $d, $y, $d, $d, 270, 90)
    $path.AddArc($x + $w - $d, $y + $h - $d, $d, $d, 0, 90)
    $path.AddArc($x, $y + $h - $d, $d, $d, 90, 90)
    $path.CloseFigure()
    return $path
}

function Draw-NeonCrest([System.Drawing.Graphics]$g, [float]$size, [float]$scale, [bool]$roundClip, [bool]$roundedBg) {
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic

    if ($roundClip) {
        $g.Clear([System.Drawing.Color]::Transparent)
        $cp = New-Object System.Drawing.Drawing2D.GraphicsPath
        $cp.AddEllipse(0, 0, $size, $size)
        $g.SetClip($cp)
        $cp.Dispose()
    } else {
        $g.Clear([System.Drawing.ColorTranslator]::FromHtml('#171A43'))
    }

    $bgRect = New-Object System.Drawing.RectangleF(0, 0, $size, $size)
    $bgBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
        $bgRect,
        [System.Drawing.ColorTranslator]::FromHtml('#6436C3'),
        [System.Drawing.ColorTranslator]::FromHtml('#0E1330'),
        45.0
    )
    if ($roundedBg -and -not $roundClip) {
        $g.Clear([System.Drawing.Color]::Transparent)
        $p = Draw-RoundedRectPath 0 0 $size $size ($size * 0.22)
        $g.FillPath($bgBrush, $p)
        $p.Dispose()
    } else {
        $g.FillRectangle($bgBrush, $bgRect)
    }
    $bgBrush.Dispose()

    $cx = $size / 2.0
    $cy = $size / 2.0
    $r = $size * 0.34 * $scale

    # Soft cyan-violet halo circle
    $haloR = $r * 1.4
    $haloPath = New-Object System.Drawing.Drawing2D.GraphicsPath
    $haloPath.AddEllipse(($cx - $haloR), ($cy - $haloR), ($haloR * 2), ($haloR * 2))
    $pgb = New-Object System.Drawing.Drawing2D.PathGradientBrush($haloPath)
    $pgb.CenterColor = [System.Drawing.Color]::FromArgb(145, 101, 232, 255)
    $pgb.SurroundColors = @([System.Drawing.Color]::FromArgb(0, 101, 232, 255))
    $g.FillPath($pgb, $haloPath)
    $pgb.Dispose(); $haloPath.Dispose()

    # Sphere medallion
    $spherePath = New-Object System.Drawing.Drawing2D.GraphicsPath
    $spherePath.AddEllipse(($cx - $r), ($cy - $r), ($r * 2), ($r * 2))
    $sBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
        (New-Object System.Drawing.RectangleF(($cx - $r), ($cy - $r), ($r * 2), ($r * 2))),
        [System.Drawing.ColorTranslator]::FromHtml('#B49DFF'),
        [System.Drawing.ColorTranslator]::FromHtml('#13B9E4'),
        55.0
    )
    $g.FillPath($sBrush, $spherePath)
    $sBrush.Dispose()

    $rimPen = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(200, 235, 225, 255), [Math]::Max(1.0, $size * 0.018))
    $g.DrawPath($rimPen, $spherePath)
    $rimPen.Dispose(); $spherePath.Dispose()

    # Geometric diamond emblem inside
    $d = $r * 0.62
    $pts = @(
        (New-Object System.Drawing.PointF($cx, ($cy - $d))),
        (New-Object System.Drawing.PointF(($cx + $d), $cy)),
        (New-Object System.Drawing.PointF($cx, ($cy + $d))),
        (New-Object System.Drawing.PointF(($cx - $d), $cy))
    )
    $wPen = New-Object System.Drawing.Pen([System.Drawing.Color]::White, [Math]::Max(1.2, $size * 0.032))
    $wPen.LineJoin = [System.Drawing.Drawing2D.LineJoin]::Round
    $wPen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
    $wPen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
    $g.DrawPolygon($wPen, $pts)
    $g.DrawLine($wPen, $cx, ($cy - $d), $cx, ($cy + $d))
    $g.DrawLine($wPen, ($cx - $d), $cy, ($cx + $d), $cy)
    $wPen.Dispose()

    # Center diamond dot
    $cd = $r * 0.22
    $cPts = @(
        (New-Object System.Drawing.PointF($cx, ($cy - $cd))),
        (New-Object System.Drawing.PointF(($cx + $cd), $cy)),
        (New-Object System.Drawing.PointF($cx, ($cy + $cd))),
        (New-Object System.Drawing.PointF(($cx - $cd), $cy))
    )
    $whiteBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::White)
    $g.FillPolygon($whiteBrush, $cPts)
    $whiteBrush.Dispose()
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
        @{ name = 'ic_launcher.png'; sz = $d.icon; sc = 1.0; rnd = $false; bg = $true },
        @{ name = 'ic_launcher_round.png'; sz = $d.icon; sc = 1.0; rnd = $true; bg = $false },
        @{ name = 'ic_launcher_foreground.png'; sz = $d.fg; sc = 0.72; rnd = $false; bg = $false }
    )) {
        $bmp = New-Object System.Drawing.Bitmap($spec.sz, $spec.sz, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
        $g = [System.Drawing.Graphics]::FromImage($bmp)
        Draw-NeonCrest $g $spec.sz $spec.sc $spec.rnd $spec.bg
        $bmp.Save((Join-Path $dir $spec.name), [System.Drawing.Imaging.ImageFormat]::Png)
        $g.Dispose(); $bmp.Dispose()
    }
}

Write-Output 'Generated Neon Violet-Cyan Diamond Crest Android launcher icons.'
