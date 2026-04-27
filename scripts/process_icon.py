import os
import sys
from PIL import Image
import io

def install_and_import(package):
    import importlib
    try:
        importlib.import_module(package)
    except ImportError:
        import subprocess
        subprocess.check_call([sys.executable, "-m", "pip", "install", package])
    finally:
        globals()[package] = importlib.import_module(package)

def process_icon():
    source_path = r'android\app\src\main\res\drawable\new_icon_source.jpg'
    dest_path = r'android\app\src\main\res\drawable\ic_launcher_monolith.png'
    
    # Check if source exists
    if not os.path.exists(source_path):
        # Try finding it relative to current script if run from scripts folder
        source_path = os.path.join('..', source_path)
        dest_path = os.path.join('..', dest_path)
        
    if not os.path.exists(source_path):
        print(f"Error: Could not find {source_path}")
        return

    print("Checking dependencies...")
    try:
        from rembg import remove
        from PIL import Image
    except ImportError:
        print("Installing rembg and pillow...")
        import subprocess
        subprocess.check_call([sys.executable, "-m", "pip", "install", "rembg", "pillow"])
        from rembg import remove
        from PIL import Image

    print(f"Processing {source_path}...")
    
    with open(source_path, 'rb') as i:
        input_data = i.read()
        subject = remove(input_data)
        img = Image.open(io.BytesIO(subject))
        
        # Resize to 512x512 (Standard Play Store Icon Size)
        # using LANCZOS for high quality downsampling
        img = img.resize((512, 512), Image.Resampling.LANCZOS)
        
        img.save(dest_path)
        print(f"Success! Saved to {dest_path}")
        print(f"New size: {img.size}")

if __name__ == "__main__":
    process_icon()
