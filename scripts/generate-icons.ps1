Add-Type -AssemblyName System.Drawing

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot\..").Path
$publicIcons = Join-Path $root 'public\icons'
New-Item -ItemType Directory -Force -Path $publicIcons | Out-Null

function Draw-RoundedRect([System.Drawing.Graphics]$g, [System.Drawing.Brush]$brush, [float]$x, [float]$y, [float]$w, [float]$h, [float]$r) {
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $d = $r * 2
    if ($d -gt $w) { $d = $w }
    if ($d -gt $h) { $d = $h }
    $path.AddArc($x, $y, $d, $d, 180, 90)
    $path.AddArc($x + $w - $d, $y, $d, $d, 270, 90)
    $path.AddArc($x + $w - $d, $y + $h - $d, $d, $d, 0, 90)
    $path.AddArc($x, $y + $h - $d, $d, $d, 90, 90)
    $path.CloseFigure()
    $g.FillPath($brush, $path)
    $path.Dispose()
}

function Draw-SoxzanaGlyph([System.Drawing.Graphics]$g, [float]$ox, [float]$oy, [float]$size, [bool]$roundedOuter) {
    $navy = [System.Drawing.ColorTranslator]::FromHtml('#101D32')
    $border = [System.Drawing.ColorTranslator]::FromHtml('#263348')
    $clue = [System.Drawing.ColorTranslator]::FromHtml('#D9DCE0')
    $yellow = [System.Drawing.ColorTranslator]::FromHtml('#FFD000')
    $cream = [System.Drawing.ColorTranslator]::FromHtml('#FAF8F3')
    $softYellow = [System.Drawing.ColorTranslator]::FromHtml('#FFF0B8')

    $bNavy = New-Object System.Drawing.SolidBrush($navy)
    $bBorder = New-Object System.Drawing.SolidBrush($border)
    $bClue = New-Object System.Drawing.SolidBrush($clue)
    $bYellow = New-Object System.Drawing.SolidBrush($yellow)
    $bCream = New-Object System.Drawing.SolidBrush($cream)
    $bSoft = New-Object System.Drawing.SolidBrush($softYellow)

    $s = $size / 512.0
    if ($roundedOuter) {
        Draw-RoundedRect $g $bNavy $ox $oy $size $size (108 * $s)
    } else {
        $g.FillRectangle($bNavy, $ox, $oy, $size, $size)
    }

    Draw-RoundedRect $g $bBorder ($ox + 64 * $s) ($oy + 64 * $s) (384 * $s) (384 * $s) (28 * $s)
    Draw-RoundedRect $g $bClue ($ox + 76 * $s) ($oy + 76 * $s) (174 * $s) (174 * $s) (14 * $s)
    Draw-RoundedRect $g $bYellow ($ox + 262 * $s) ($oy + 76 * $s) (174 * $s) (174 * $s) (14 * $s)
    Draw-RoundedRect $g $bCream ($ox + 76 * $s) ($oy + 262 * $s) (174 * $s) (174 * $s) (14 * $s)
    Draw-RoundedRect $g $bSoft ($ox + 262 * $s) ($oy + 262 * $s) (174 * $s) (174 * $s) (14 * $s)

    # Arrows inside top-left clue cell
    $pen = New-Object System.Drawing.Pen($navy, [Math]::Max(1.2, 11 * $s))
    $pen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
    $pen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
    $pen.LineJoin = [System.Drawing.Drawing2D.LineJoin]::Round
    # Right arrow
    $g.DrawLine($pen, ($ox + 178 * $s), ($oy + 163 * $s), ($ox + 236 * $s), ($oy + 163 * $s))
    $g.DrawLine($pen, ($ox + 220 * $s), ($oy + 148 * $s), ($ox + 237 * $s), ($oy + 163 * $s))
    $g.DrawLine($pen, ($ox + 220 * $s), ($oy + 178 * $s), ($ox + 237 * $s), ($oy + 163 * $s))
    # Down arrow
    $g.DrawLine($pen, ($ox + 163 * $s), ($oy + 180 * $s), ($ox + 163 * $s), ($oy + 236 * $s))
    $g.DrawLine($pen, ($ox + 148 * $s), ($oy + 220 * $s), ($ox + 163 * $s), ($oy + 237 * $s))
    $g.DrawLine($pen, ($ox + 178 * $s), ($oy + 220 * $s), ($ox + 163 * $s), ($oy + 237 * $s))

    $sf = New-Object System.Drawing.StringFormat
    $sf.Alignment = [System.Drawing.StringAlignment]::Center
    $sf.LineAlignment = [System.Drawing.StringAlignment]::Center

    $fontBig = New-Object System.Drawing.Font('Georgia', [Math]::Max(6, 116 * $s), [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
    $fontMed = New-Object System.Drawing.Font('Georgia', [Math]::Max(5, 102 * $s), [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)

    $rectTopRight = New-Object System.Drawing.RectangleF(($ox + 262 * $s), ($oy + 76 * $s), (174 * $s), (174 * $s))
    $rectBotLeft  = New-Object System.Drawing.RectangleF(($ox + 76 * $s),  ($oy + 262 * $s), (174 * $s), (174 * $s))
    $rectBotRight = New-Object System.Drawing.RectangleF(($ox + 262 * $s), ($oy + 262 * $s), (174 * $s), (174 * $s))

    $schwa = [char]0x018F
    $g.DrawString([string]$schwa, $fontBig, $bNavy, $rectTopRight, $sf)
    $g.DrawString('S', $fontMed, $bNavy, $rectBotLeft, $sf)
    $g.DrawString('X', $fontMed, $bNavy, $rectBotRight, $sf)

    $fontBig.Dispose(); $fontMed.Dispose(); $sf.Dispose(); $pen.Dispose()
    $bNavy.Dispose(); $bBorder.Dispose(); $bClue.Dispose(); $bYellow.Dispose(); $bCream.Dispose(); $bSoft.Dispose()
}

function Save-IconPng([string]$outPath, [int]$size, [bool]$roundedOuter, [float]$innerScale = 1.0, [bool]$roundClip = $false) {
    $bmp = New-Object System.Drawing.Bitmap($size, $size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit

    if ($roundClip) {
        $g.Clear([System.Drawing.Color]::Transparent)
        $clipPath = New-Object System.Drawing.Drawing2D.GraphicsPath
        $clipPath.AddEllipse(0, 0, $size, $size)
        $g.SetClip($clipPath)
        $clipPath.Dispose()
    } elseif ($innerScale -lt 1.0) {
        $g.Clear([System.Drawing.ColorTranslator]::FromHtml('#101D32'))
    } else {
        $g.Clear([System.Drawing.Color]::Transparent)
    }

    $inner = $size * $innerScale
    $offset = ($size - $inner) / 2.0
    Draw-SoxzanaGlyph $g $offset $offset $inner $roundedOuter
    $bmp.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $g.Dispose(); $bmp.Dispose()
}

function Save-SplashPng([string]$outPath, [int]$w, [int]$h) {
    $bmp = New-Object System.Drawing.Bitmap($w, $h, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit

    $bg = [System.Drawing.ColorTranslator]::FromHtml('#FAF8F3')
    $navy = [System.Drawing.ColorTranslator]::FromHtml('#101D32')
    $muted = [System.Drawing.ColorTranslator]::FromHtml('#64748B')
    $yellow = [System.Drawing.ColorTranslator]::FromHtml('#FFD000')
    $g.Clear($bg)

    $iconSize = [Math]::Min($w, $h) * 0.30
    $ix = ($w - $iconSize) / 2.0
    $iy = $h * 0.33
    Draw-SoxzanaGlyph $g $ix $iy $iconSize $true

    $bNavy = New-Object System.Drawing.SolidBrush($navy)
    $bMuted = New-Object System.Drawing.SolidBrush($muted)
    $bYellow = New-Object System.Drawing.SolidBrush($yellow)

    $titleSize = [Math]::Max(18, $iconSize * 0.30)
    $subSize = [Math]::Max(10, $iconSize * 0.10)
    $fontTitle = New-Object System.Drawing.Font('Georgia', $titleSize, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
    $fontSub = New-Object System.Drawing.Font('Segoe UI', $subSize, [System.Drawing.FontStyle]::Regular, [System.Drawing.GraphicsUnit]::Pixel)

    $title = 'S' + [char]0x00F6 + 'zXana'
    $measured = $g.MeasureString($title, $fontTitle)
    $dotSize = [Math]::Max(4, $titleSize * 0.22)
    $totalW = $measured.Width + $dotSize * 0.4
    $tx = ($w - $totalW) / 2.0
    $ty = $iy + $iconSize + $iconSize * 0.14
    $g.DrawString($title, $fontTitle, $bNavy, $tx, $ty)
    $g.FillRectangle($bYellow, ($tx + $measured.Width - $dotSize * 0.3), ($ty + $measured.Height * 0.68), $dotSize, $dotSize)

    $sf = New-Object System.Drawing.StringFormat
    $sf.Alignment = [System.Drawing.StringAlignment]::Center
    $subText = 'Az' + [char]0x0259 + 'rbaycan Skandinav Krossvordu'
    $subRect = New-Object System.Drawing.RectangleF(0, ($ty + $measured.Height + $dotSize * 0.5), $w, ($subSize * 2.2))
    $g.DrawString($subText, $fontSub, $bMuted, $subRect, $sf)

    $bmp.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $sf.Dispose(); $fontTitle.Dispose(); $fontSub.Dispose()
    $bNavy.Dispose(); $bMuted.Dispose(); $bYellow.Dispose()
    $g.Dispose(); $bmp.Dispose()
}

# PWA Icons
Save-IconPng (Join-Path $publicIcons 'icon-192.png') 192 $true 1.0 $false
Save-IconPng (Join-Path $publicIcons 'icon-512.png') 512 $true 1.0 $false
Save-IconPng (Join-Path $publicIcons 'apple-touch-icon.png') 180 $false 1.0 $false
Save-IconPng (Join-Path $publicIcons 'favicon-48.png') 48 $true 1.0 $false
Save-IconPng (Join-Path $publicIcons 'icon-maskable-512.png') 512 $false 0.72 $false
Write-Output 'Generated PWA icons.'

# Android Icons & Splash Screens
$androidRes = Join-Path $root 'android\app\src\main\res'
if (Test-Path $androidRes) {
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
        Save-IconPng (Join-Path $dir 'ic_launcher.png') $d.icon $true 1.0 $false
        Save-IconPng (Join-Path $dir 'ic_launcher_round.png') $d.icon $false 1.0 $true
        Save-IconPng (Join-Path $dir 'ic_launcher_foreground.png') $d.fg $true 0.68 $false
    }

    $drawableDir = Join-Path $androidRes 'drawable'
    New-Item -ItemType Directory -Force -Path $drawableDir | Out-Null
    Save-SplashPng (Join-Path $drawableDir 'splash.png') 1080 1920

    $ports = @(
        @{ dir = 'drawable-port-mdpi';    w = 320;  h = 480 },
        @{ dir = 'drawable-port-hdpi';    w = 480;  h = 800 },
        @{ dir = 'drawable-port-xhdpi';   w = 720;  h = 1280 },
        @{ dir = 'drawable-port-xxhdpi';  w = 960;  h = 1600 },
        @{ dir = 'drawable-port-xxxhdpi'; w = 1280; h = 1920 }
    )
    foreach ($sp in $ports) {
        $dir = Join-Path $androidRes $sp.dir
        if (Test-Path $dir) {
            Save-SplashPng (Join-Path $dir 'splash.png') $sp.w $sp.h
        }
    }

    $lands = @(
        @{ dir = 'drawable-land-mdpi';    w = 480;  h = 320 },
        @{ dir = 'drawable-land-hdpi';    w = 800;  h = 480 },
        @{ dir = 'drawable-land-xhdpi';   w = 1280; h = 720 },
        @{ dir = 'drawable-land-xxhdpi';  w = 1600; h = 960 },
        @{ dir = 'drawable-land-xxxhdpi'; w = 1920; h = 1280 }
    )
    foreach ($sp in $lands) {
        $dir = Join-Path $androidRes $sp.dir
        if (Test-Path $dir) {
            Save-SplashPng (Join-Path $dir 'splash.png') $sp.w $sp.h
        }
    }
    Write-Output 'Generated Android launcher icons and splash screens.'
}
