# Generate mipmap launcher icons for all densities
[Reflection.Assembly]::LoadWithPartialName("System.Drawing") | Out-Null

$srcPath = "e:\gold\GoldSMith Pro v23\android\app\src\main\res\drawable\ic_launcher_monolith.png"
$basePath = "e:\gold\GoldSMith Pro v23\android\app\src\main\res"

# Define density mappings with sizes
$densities = @{
    "mipmap-mdpi"    = 48
    "mipmap-hdpi"    = 72
    "mipmap-xhdpi"   = 96
    "mipmap-xxhdpi"  = 144
    "mipmap-xxxhdpi" = 192
}

if (Test-Path $srcPath) {
    echo "Loading source icon..."
    $srcBmp = New-Object System.Drawing.Bitmap($srcPath)
    
    foreach ($density in $densities.Keys) {
        $size = $densities[$density]
        $destPath = "$basePath\$density\ic_launcher.png"
        
        echo "Generating $density ($size x $size)..."
        
        $newBmp = New-Object System.Drawing.Bitmap($size, $size)
        $g = [System.Drawing.Graphics]::FromImage($newBmp)
        $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $g.DrawImage($srcBmp, 0, 0, $size, $size)
        
        $newBmp.Save($destPath, [System.Drawing.Imaging.ImageFormat]::Png)
        $newBmp.Dispose()
        $g.Dispose()
        
        echo "  Saved: $destPath"
    }
    
    $srcBmp.Dispose()
    echo "All mipmap icons generated successfully!"
}
else {
    echo "Error: Source icon not found at $srcPath"
    exit 1
}
