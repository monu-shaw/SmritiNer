"""Convert the repository picture pool into bounded, offline Android WebP resources.

Requires Pillow and heif-thumbnailer (for AVIF files with misleading JPG names).
Original assets are never changed. Run from any working directory.
"""
from pathlib import Path
import subprocess
import tempfile
from PIL import Image, ImageOps, UnidentifiedImageError

root = Path(__file__).resolve().parent.parent
destination = root / "android/app/src/main/res/drawable-nodpi"
destination.mkdir(parents=True, exist_ok=True)
with tempfile.TemporaryDirectory(prefix="smriti-pictures-") as scratch:
    for source in sorted((root / "assets").iterdir()):
        if source.suffix.lower() not in {".jpg", ".jpeg", ".png", ".webp", ".avif"}:
            continue
        try:
            image = Image.open(source)
        except UnidentifiedImageError:
            decoded = Path(scratch) / (source.stem + ".png")
            subprocess.run(["heif-thumbnailer", "-s", "256", str(source), str(decoded)], check=True)
            image = Image.open(decoded)
        with image:
            image = ImageOps.exif_transpose(image).convert("RGBA")
            image.thumbnail((256, 256), Image.Resampling.LANCZOS)
            target = destination / ("sequence_" + source.stem.replace("-", "_") + ".webp")
            image.save(target, "WEBP", quality=85, method=6)
            print(f"{source.name} -> {target.name}: {image.size}, {target.stat().st_size} bytes")
