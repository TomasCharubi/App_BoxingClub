Add-Type -AssemblyName System.Drawing

$path = "c:\Users\tomas\OneDrive\Documentos\APLICACIONES EN JAVA\APP POLIDEPORTIVO\App-poli"

# Crear imagen grande (164x314)
$bmpLarge = New-Object System.Drawing.Bitmap(164, 314)
$gLarge = [System.Drawing.Graphics]::FromImage($bmpLarge)
$gLarge.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias

# Fondo oscuro
$rectLarge = New-Object System.Drawing.Rectangle(0, 0, 164, 314)
$brushBg = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(255, 15, 15, 20))
$gLarge.FillRectangle($brushBg, $rectLarge)

# Dibujar algunas lineas neón
$penBlue = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(255, 0, 191, 255), 3)
$penGreen = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(255, 0, 255, 127), 3)

$gLarge.DrawLine($penBlue, 20, 0, 144, 314)
$gLarge.DrawLine($penGreen, 0, 50, 164, 250)
$gLarge.DrawLine($penBlue, 100, 0, 0, 200)

# Texto
$font = New-Object System.Drawing.Font("Century Gothic", 12, [System.Drawing.FontStyle]::Bold)
$brushText = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::White)
$stringFormat = New-Object System.Drawing.StringFormat
$stringFormat.FormatFlags = [System.Drawing.StringFormatFlags]::DirectionVertical
$gLarge.DrawString("APP POLIDEPORTIVO", $font, $brushText, 10, 60, $stringFormat)

$bmpLarge.Save("$path\wizard_large.bmp", [System.Drawing.Imaging.ImageFormat]::Bmp)
$gLarge.Dispose()
$bmpLarge.Dispose()

# Crear imagen pequeña (55x55)
$bmpSmall = New-Object System.Drawing.Bitmap(55, 55)
$gSmall = [System.Drawing.Graphics]::FromImage($bmpSmall)
$gSmall.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias

$rectSmall = New-Object System.Drawing.Rectangle(0, 0, 55, 55)
$gSmall.FillRectangle($brushBg, $rectSmall)

$penBlue2 = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(255, 0, 191, 255), 2)
$penGreen2 = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(255, 0, 255, 127), 2)

$gSmall.DrawEllipse($penBlue2, 5, 5, 45, 45)
$gSmall.DrawLine($penGreen2, 15, 27, 40, 27)

$fontSmall = New-Object System.Drawing.Font("Century Gothic", 14, [System.Drawing.FontStyle]::Bold)
$gSmall.DrawString("P", $fontSmall, $brushText, 18, 15)

$bmpSmall.Save("$path\wizard_small.bmp", [System.Drawing.Imaging.ImageFormat]::Bmp)
$gSmall.Dispose()
$bmpSmall.Dispose()

Write-Host "Imagenes del instalador generadas con exito."
