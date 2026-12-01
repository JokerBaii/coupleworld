#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
work_dir="$(mktemp -d)"
trap 'rm -rf -- "$work_dir"' EXIT

build_template() {
    local page="$1" source_name="$2" crop_height="$3"
    local source_image="$project_root/docs/assets/doc03/media/$source_name"
    local generated_clean="$project_root/app/src/main/res/drawable-nodpi/screen_${page}_clean_plate.png"
    local dynamic_mask="$project_root/docs/assets/masks/${page}_dynamic_mask.png"
    local output="$project_root/app/src/main/res/drawable-nodpi/screen_${page}_content_pixel_template.png"

    for input in "$source_image" "$generated_clean" "$dynamic_mask"; do
        [[ -f "$input" ]] || { printf 'Missing input: %s\n' "$input" >&2; exit 1; }
    done

    magick "$dynamic_mask" -blur 0x1.2 "$work_dir/${page}-mask.png"
    magick "$source_image" "$generated_clean" "$work_dir/${page}-mask.png" \
        -compose over -composite "$work_dir/${page}-template.png"
    magick "$work_dir/${page}-template.png" -crop "941x${crop_height}+0+75" +repage "$output"
    printf 'Built %s\n' "$output"
}

# Only white mask pixels may come from the clean plate. All other pixels remain derived from
# the design screenshots. Crops exclude the iOS status bar and, for main pages, screenshot nav.
build_template home image5.png 1479
build_template welcome image2.png 1570
build_template pairing image3.png 1570
build_template permissions image4.png 1570
build_template footprint image6.png 1479
build_template map image7.png 1479
build_template trends image8.png 1479
build_template notifications image9.png 1479
build_template settings image10.png 1479
