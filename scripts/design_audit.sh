#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source_dir="$project_root/docs/assets/doc03/media"
golden_dir="$project_root/app/src/screenshotTestDebug/reference/com/coupleworld/app/WorldScreenPreviewsKt"
rendered_dir="$project_root/app/build/outputs/screenshotTest-results/preview/debug/rendered/com/coupleworld/app/WorldScreenPreviewsKt"
report_dir="$project_root/app/build/reports/design-audit"

mkdir -p "$report_dir/pages"
rm -f "$report_dir/pages/"*.png "$report_dir/metrics.tsv"
printf 'page\tsource\tgolden\traw_rmse\n' > "$report_dir/metrics.tsv"

pages=(welcome pairing permissions home footprint map trends notifications settings)
sources=(image2.png image3.png image4.png image5.png image6.png image7.png image8.png image9.png image10.png)
previews=(Welcome Pairing Permissions Home Footprint Map Trends Notifications Settings)
triptychs=()

for index in "${!pages[@]}"; do
    page="${pages[$index]}"
    source_file="$source_dir/${sources[$index]}"
    page_candidate_dir="$golden_dir"
    rendered_file=""
    if [[ -d "$rendered_dir" ]]; then
        rendered_file="$(find "$rendered_dir" -maxdepth 1 -type f -name "${previews[$index]}Preview_Reference_*.png" -print -quit)"
    fi
    if [[ -n "$rendered_file" && -f "$rendered_file" ]]; then
        golden_file="$rendered_file"
        page_candidate_dir="$rendered_dir"
    else
        golden_file="$(find "$golden_dir" -maxdepth 1 -type f -name "${previews[$index]}Preview_Reference_*.png" -print -quit)"
    fi

    if [[ ! -f "$source_file" || -z "$golden_file" || ! -f "$golden_file" ]]; then
        printf 'Missing baseline for %s\n' "$page" >&2
        exit 1
    fi

    dimensions="$(magick identify -format '%wx%h' "$golden_file")"
    normalized="$report_dir/pages/${page}-source.png"
    difference="$report_dir/pages/${page}-diff.png"
    triptych="$report_dir/pages/${page}-audit.png"

    magick "$source_file" -filter Lanczos -resize "${dimensions}!" "$normalized"
    metric="$(compare -metric RMSE "$normalized" "$golden_file" "$difference" 2>&1 >/dev/null || true)"
    magick "$normalized" "$golden_file" "$difference" \
        -set label '%f' -background '#E8E5D8' -fill '#3F5A38' -pointsize 28 \
        -gravity center -append "$triptych"

    printf '%s\t%s\t%s/%s\t%s\n' "$page" "${sources[$index]}" "$(basename "$page_candidate_dir")" "$(basename "$golden_file")" "$metric" >> "$report_dir/metrics.tsv"
    triptychs+=("$triptych")
done

magick montage "${triptychs[@]}" -tile 3x -geometry '344x1832+8+12' \
    -background '#D9D6CC' "$report_dir/source-app-diff.png"

printf 'Design audit: %s\nMetrics: %s\n' \
    "$report_dir/source-app-diff.png" "$report_dir/metrics.tsv"
