#!/usr/bin/env python3
"""Remove only authored dynamic regions from the ORIGINAL design; never redraw artwork.

Requires numpy and opencv-python-headless. The JSON stores source-pixel rectangles,
including the 75px status area. Outside those masks output is byte-identical to source.
"""
import json
from pathlib import Path
import cv2
import numpy as np

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "app/src/main/res/drawable-nodpi"
PIXEL_TEMPLATES = ROOT / "docs/assets/pixel-templates"
PIXEL_TEMPLATES.mkdir(parents=True, exist_ok=True)
PAGES = dict(zip(
    ["welcome", "pairing", "home", "footprint", "map", "trends", "notifications", "settings"],
    [2, 3, 5, 6, 7, 8, 9, 10],
))
regions = json.loads((ROOT / "scripts/pixel_mask_regions.json").read_text())
portraits = {
    "home": [("home_mine", 66, 655, 110, 112), ("home_partner", 493, 655, 112, 112),
             ("home_location_mine", 69, 1367, 80, 82), ("home_location_partner", 664, 1367, 81, 82)],
    "settings": [("settings_mine", 115, 228, 143, 145), ("settings_partner", 685, 228, 144, 145),
                 ("settings_device_mine", 69, 1375, 73, 76), ("settings_device_partner", 69, 1459, 73, 76)],
    "map": [("map_mine", 82, 930, 124, 125), ("map_partner", 359, 930, 126, 125),
            ("map_pin_mine", 259, 484, 83, 83), ("map_pin_partner", 645, 487, 82, 82)],
}
for page, number in PAGES.items():
    original = cv2.imread(str(ROOT / f"docs/assets/doc03/media/image{number}.png"))
    region_mask = np.zeros(original.shape[:2], dtype=np.uint8)
    for x, y, width, height in regions[page]:
        region_mask[max(0, y - 4):y + height + 4, max(0, x - 4):x + width + 4] = 255
    for name, x, y, width, height in portraits.get(page, []):
        cv2.imwrite(str(ASSETS / f"portrait_{name}.png"), original[y:y + height, x:x + width])
        region_mask[y:y + height, x:x + width] = 255
    # Remove ink, not the card / sign / pill underneath it. Erasing whole rectangles
    # destroys highlights and produces visible blocks even when the label is correct.
    gray = cv2.cvtColor(original, cv2.COLOR_BGR2GRAY)
    mask = ((gray < 175) & (region_mask > 0)).astype(np.uint8) * 255
    white_text = {
        "welcome": [(380, 1317, 181, 52)],
        "home": [(107, 883, 119, 36), (531, 883, 122, 36)],
        "pairing": [(394, 1443, 168, 55)],
        "map": [(397, 1405, 160, 54)],
        "footprint": [(126, 598, 67, 32)],
        "notifications": [(115, 503, 58, 35)],
        "trends": [(110, 473, 46, 30)],
    }
    for x, y, width, height in white_text.get(page, []):
        mask[y:y + height, x:x + width] = (gray[y:y + height, x:x + width] > 210).astype(np.uint8) * 255
    # Charts and native switches replace the complete interactive graphic.
    if page == "trends":
        for x, y, width, height in regions[page]:
            if (y >= 675 and width >= 290) or (y >= 1240):
                mask[y:y + height, x:x + width] = 255
    if page == "settings":
        for y in [706, 792, 878, 964, 1050, 1136]:
            mask[y - 7:y + 62, 750:849] = 255
    if page == "footprint":
        mask[575:650, 64:223] = 255
    if page == "notifications":
        mask[486:551, 70:209] = 255
    # Include the pale antialias / embossed edge, otherwise old letters remain visible.
    mask = cv2.dilate(mask, np.ones((7, 7), dtype=np.uint8))
    mask[region_mask == 0] = 0
    if page == "home":
        for x in [82, 510]:
            mask[878:924, x:x + 160] = 0
        mask[884:913, 130:226] = 255
        mask[884:913, 558:654] = 255
        mask[884:913, 108:128] = 255
        mask[884:913, 536:556] = 255
        mask[811:863, 264:389] = 255
        mask[813:865, 694:814] = 255
    for _, x, y, width, height in portraits.get(page, []):
        mask[y:y + height, x:x + width] = 255
    # Deterministic local reconstruction. No generated scene or replacement card texture.
    clean = cv2.inpaint(original, mask, 5, cv2.INPAINT_TELEA)
    cv2.imwrite(str(PIXEL_TEMPLATES / f"screen_{page}_clean_plate.png"), clean)
    # The compositing mask is a region mask. Feathering an ink mask would blend old
    # character edges back into the clean plate and make the text appear doubled.
    cv2.imwrite(str(ROOT / f"docs/assets/masks/{page}_dynamic_mask.png"), region_mask)
    print(f"Repaired {page}: {(mask > 0).sum()} authored dynamic pixels")
