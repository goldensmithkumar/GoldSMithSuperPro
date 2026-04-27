[Reflection.Assembly]::LoadWithPartialName("System.Drawing") | Out-Null
$srcPath = "C:\Users\User\.gemini\antigravity\brain\5049fb1b-0031-4b89-a910-e661aaf26ab9\uploaded_image_1768575169074.jpg"
$destPath = "e:\gold\GoldSMith Pro v23\android\app\src\main\res\drawable\ic_launcher_monolith.png"

if (Test-Path $srcPath) {
    echo "Loading source image..."
    $bmp = New-Object System.Drawing.Bitmap($srcPath)
    
    echo "Making black transparent..."
    $bmp.MakeTransparent([System.Drawing.Color]::Black)
    
    echo "Resizing to 512x512..."
    $newBmp = New-Object System.Drawing.Bitmap(512, 512)
    $g = [System.Drawing.Graphics]::FromImage($newBmp)
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.DrawImage($bmp, 0, 0, 512, 512)
    
    echo "Saving to $destPath..."
    $newBmp.Save($destPath, [System.Drawing.Imaging.ImageFormat]::Png)
    
    $g.Dispose()
    $bmp.Dispose()
    $newBmp.Dispose()
    echo "Icon processed successfully!"
} else {
    echo "Error: Source file not found at $srcPath"
    exit 1
}
