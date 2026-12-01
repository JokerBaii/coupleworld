#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
work_dir="$(mktemp -d)"
trap 'rm -rf -- "$work_dir"' EXIT

verify_template() {
    local page="$1" source_name="$2" crop_height="$3"
    local source_image="$project_root/docs/assets/doc03/media/$source_name"
    local template="$project_root/app/src/main/res/drawable-nodpi/screen_${page}_content_pixel_template.png"
    local dynamic_mask="$project_root/docs/assets/masks/${page}_dynamic_mask.png"

    magick "$source_image" -crop "941x${crop_height}+0+75" +repage "$work_dir/${page}-source.png"
    # Template construction feathers dynamic-mask edges by 1.2px. The immutable region starts
    # four pixels outside that authored mask, preventing seam pixels from becoming false alarms.
    magick "$dynamic_mask" -crop "941x${crop_height}+0+75" +repage -threshold 0 \
        -morphology Dilate Disk:8 -negate "$work_dir/${page}-fixed-mask.png"
    magick "$work_dir/${page}-source.png" "$work_dir/${page}-fixed-mask.png" \
        -alpha off -compose Multiply -composite "$work_dir/${page}-source-fixed.png"
    magick "$template" "$work_dir/${page}-fixed-mask.png" \
        -alpha off -compose Multiply -composite "$work_dir/${page}-template-fixed.png"

    local changed changed_count
    # ImageMagick may quantize a fully transparent edge channel by one 16-bit code value while
    # applying CopyOpacity. A 0.001% fuzz removes only that numerical artifact, not visible RGB.
    changed="$(compare -metric AE -channel RGB -fuzz 0.001% "$work_dir/${page}-source-fixed.png" "$work_dir/${page}-template-fixed.png" null: 2>&1 || true)"
    changed_count="${changed%% *}"
    # AE can report a fractional subpixel when ImageMagick compares 16-bit alpha-multiplied
    # channels. Anything below one pixel is quantization noise; one or more pixels is a defect.
    if ! awk -v changed="$changed_count" 'BEGIN { exit !(changed < 1) }'; then
        printf 'Fixed-pixel gate failed (%s): %s unmasked pixels changed\n' "$page" "$changed_count" >&2
        exit 1
    fi
    printf 'Fixed-pixel gate passed (%s): every unmasked pixel matches %s\n' "$page" "$source_name"
}

verify_template home image5.png 1479
verify_template welcome image2.png 1570
verify_template pairing image3.png 1570
verify_template permissions image4.png 1570
verify_template footprint image6.png 1479
verify_template map image7.png 1479
verify_template trends image8.png 1479
verify_template notifications image9.png 1479
verify_template settings image10.png 1479
