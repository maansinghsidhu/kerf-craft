#!/usr/bin/env python3
"""Generate contact sheets for button E2E screenshots and 13-language i18n screenshots."""

import glob
import math
import os
from PIL import Image, ImageDraw, ImageFont


def build_contact_sheet(pattern: str, out_path: str, cols: int = 5, thumb_w: int = 320, label_h: int = 28) -> None:
    files = sorted(glob.glob(pattern))
    if not files:
        print(f"No screenshots matched {pattern}; skipping {out_path}")
        return

    with Image.open(files[0]) as sample:
        ratio = sample.height / max(sample.width, 1)
    thumb_h = max(1, int(round(thumb_w * ratio)))
    pad = 12
    rows = math.ceil(len(files) / cols)
    sheet_w = cols * (thumb_w + pad) + pad
    sheet_h = rows * (thumb_h + label_h + pad) + pad

    sheet = Image.new("RGB", (sheet_w, sheet_h), (24, 24, 28))
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default()

    for idx, fpath in enumerate(files):
        r = idx // cols
        c = idx % cols
        x = pad + c * (thumb_w + pad)
        y = pad + r * (thumb_h + label_h + pad)
        with Image.open(fpath) as img:
            resized = img.convert("RGB").resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
            sheet.paste(resized, (x, y))
        name = os.path.splitext(os.path.basename(fpath))[0]
        draw.rectangle([x, y + thumb_h, x + thumb_w, y + thumb_h + label_h], fill=(38, 38, 44))
        draw.text((x + 6, y + thumb_h + 7), name[:42], fill=(240, 240, 240), font=font)

    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    sheet.save(out_path, optimize=True)
    print(f"Wrote {out_path} ({len(files)} tiles, {sheet_w}x{sheet_h})")


if __name__ == "__main__":
    build_contact_sheet("maestro-artifacts/buttons/*.png", "maestro-artifacts/buttons_contact_sheet.png", cols=6, thumb_w=280)
    build_contact_sheet("maestro-artifacts/i18n/*.png", "maestro-artifacts/i18n_contact_sheet.png", cols=4, thumb_w=320)
