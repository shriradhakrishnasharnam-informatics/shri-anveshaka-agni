#!/usr/bin/env python3
# Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
# Copyright (C) 2026 Shriradhakrishnasharnam Informatics
# Founder: B. R. Shriradhakrishnasharnam
# SPDX-License-Identifier: AGPL-3.0-or-later
"""Generates upgraded Shriradhakrishna Anveshaka Agni & Shriradhakrishna Anveshaka
browser icons with pure <path>-outlined typography (zero <text> elements):
  - Top line:    Shriradhakrishna
  - Center:      Golden sacred Lotus emblem
  - Bottom line: Anveshaka Agni (or Anveshaka)
Fits comfortably inside the 66% Android adaptive icon safe zone.
"""

import base64
import pathlib
import re
import shutil
import subprocess
import sys
import urllib.parse

try:
    from fontTools.pens.svgPathPen import SVGPathPen
    from fontTools.ttLib import TTFont
except ImportError:
    print("[icons] fontTools not installed; keeping committed pre-generated icons.")
    sys.exit(0)

FONT_CANDIDATES = [
    "/usr/share/fonts/truetype/noto/NotoSerifDisplay-Bold.ttf",
    "/usr/share/fonts/truetype/noto/NotoSerif-Bold.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSerif-Bold.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf",
]

# Exact full LOTUS_PATH from original update_agni_logo.py (all 5 petals preserved verbatim)
FULL_LOTUS_PATH = (
    "M261.4,444.3L266.3,440.4L270.5,436.3L274.2,432.1L278.7,425.4L281.0,420.8"
    "L283.4,413.6L284.2,408.7L284.4,401.2L283.4,393.6L281.9,388.4L278.7,380.6"
    "L275.9,375.4L270.5,367.5L266.3,362.3L261.4,357.1L256.0,352.0L250.6,357.1"
    "L243.5,364.9L239.5,370.1L234.6,378.0L232.1,383.2L229.3,391.0L227.8,398.7"
    "L227.6,406.3L228.6,413.6L231.0,420.8L234.6,427.7L239.5,434.2L243.5,438.4"
    "L248.1,442.4L256.0,448.0Z"
    "M215.5,384.0L210.0,380.8L204.4,378.1L198.5,375.7L192.4,373.7L186.2,372.1"
    "L179.8,370.9L170.0,370.0L170.6,377.0L171.6,383.8L173.1,390.2L176.3,399.3"
    "L178.9,404.9L182.0,410.3L185.4,415.2L191.4,422.1L195.8,426.2L200.5,430.1"
    "L205.6,433.5L213.8,438.0L219.6,440.6L228.8,443.7L235.3,445.4L242.3,446.7"
    "L236.5,441.3L232.2,436.3L228.6,431.3L224.6,423.7L221.9,415.4L220.6,406.9"
    "L220.9,397.7L222.6,388.8Z"
    "M276.7,445.4L286.3,442.8L292.4,440.6L298.2,438.0L303.8,435.1L309.0,431.8"
    "L313.9,428.2L318.5,424.2L322.7,419.9L328.3,412.8L331.6,407.6L334.5,402.2"
    "L336.9,396.4L338.9,390.2L340.4,383.8L341.4,377.0L342.0,370.0L335.4,370.5"
    "L329.0,371.5L322.7,372.9L313.5,375.7L307.6,378.1L302.0,380.8L296.5,384.0"
    "L289.4,388.8L290.8,395.2L291.5,403.9L290.7,412.6L288.6,420.6L286.1,426.4"
    "L281.5,434.1L275.7,441.0L269.7,446.7Z"
    "M156.7,397.4L145.4,397.5L137.9,398.2L127.0,400.1L120.0,402.0L124.7,409.2"
    "L129.9,415.9L135.4,422.1L141.2,427.7L147.4,432.8L153.9,437.4L160.6,441.4"
    "L171.1,446.5L178.3,449.3L185.7,451.6L193.1,453.3L204.4,455.0L212.0,455.5"
    "L223.3,455.2L230.8,454.5L238.6,453.1L227.0,450.5L217.1,447.1L207.6,442.7"
    "L198.9,437.5L193.6,433.6L188.6,429.2L184.0,424.5L179.9,419.6L176.1,414.1"
    "L172.8,408.3L168.3,398.2Z"
    "M284.9,454.9L296.2,455.5L303.8,455.3L311.3,454.5L318.9,453.3L326.3,451.6"
    "L333.7,449.3L340.9,446.5L347.9,443.3L354.8,439.5L361.4,435.2L367.7,430.3"
    "L373.7,425.0L379.4,419.1L384.8,412.6L392.0,402.0L381.4,399.4L370.4,397.8"
    "L362.9,397.4L355.3,397.4L343.7,398.2L339.4,408.0L334.0,416.9L330.2,422.0"
    "L325.8,426.9L318.2,433.7L313.1,437.5L307.4,441.1L298.1,445.8L291.7,448.3"
    "L285.2,450.4L273.4,453.1Z"
)

def find_font() -> pathlib.Path:
    for c in FONT_CANDIDATES:
        p = pathlib.Path(c)
        if p.is_file():
            return p
    raise FileNotFoundError("No bold serif TTF font found for outlining icon text")


class _OffsetSVGPathPen(SVGPathPen):
    def __init__(self, glyph_set, ox, oy, scale_x, scale_y):
        super().__init__(glyph_set)
        self.ox = ox
        self.oy = oy
        self.sx = scale_x
        self.sy = scale_y

    def _pt(self, p):
        return (self.ox + p[0] * self.sx, self.oy - p[1] * self.sy)

    def _moveTo(self, p0):
        x, y = self._pt(p0)
        self._commands.append(f"M{x:.1f},{y:.1f}")

    def _lineTo(self, p1):
        x, y = self._pt(p1)
        self._commands.append(f"L{x:.1f},{y:.1f}")

    def _qCurveToOne(self, p1, p2):
        x1, y1 = self._pt(p1)
        x2, y2 = self._pt(p2)
        self._commands.append(f"Q{x1:.1f},{y1:.1f} {x2:.1f},{y2:.1f}")

    def _curveToOne(self, p1, p2, p3):
        x1, y1 = self._pt(p1)
        x2, y2 = self._pt(p2)
        x3, y3 = self._pt(p3)
        self._commands.append(f"C{x1:.1f},{y1:.1f} {x2:.1f},{y2:.1f} {x3:.1f},{y3:.1f}")

    def _closePath(self):
        self._commands.append("Z")


def text_to_path_d(font: TTFont, text: str, center_x: float, baseline_y: float, target_max_width: float, target_size_px: float, tracking_em: float = 0.015) -> str:
    cmap = font.getBestCmap()
    glyph_set = font.getGlyphSet()
    hmtx = font["hmtx"].metrics
    upm = font["head"].unitsPerEm
    tracking = upm * tracking_em

    # Compute advance width in font units
    glyph_names = [cmap[ord(ch)] for ch in text]
    total_units = sum(hmtx[gn][0] for gn in glyph_names) + tracking * max(0, len(glyph_names) - 1)
    # Scale to fit target_max_width AND cap by target_size_px
    scale = min(target_size_px / upm, target_max_width / max(total_units, 1.0))
    rendered_w = total_units * scale
    cursor_x = center_x - rendered_w / 2.0

    chunks = []
    for i, gn in enumerate(glyph_names):
        g = glyph_set[gn]
        pen = _OffsetSVGPathPen(glyph_set, cursor_x, baseline_y, scale, scale)
        g.draw(pen)
        d = pen.getCommands()
        if d:
            chunks.append(d)
        cursor_x += (hmtx[gn][0] + tracking) * scale
    return " ".join(chunks)


def build_variant(
    font: TTFont,
    title: str,
    bottom_text: str,
    bg_stops: tuple[str, str, str],
    out_repo: pathlib.Path,
    is_agni: bool,
):
    c0, c1, c2 = bg_stops
    # Typography laid out in 512x512 master canvas, comfortably inside central circle & safe zone!
    top_d = text_to_path_d(font, "Shriradhakrishna", 256.0, 174.0, target_max_width=378.0, target_size_px=52.0, tracking_em=0.012)
    bot_d = text_to_path_d(
        font,
        bottom_text,
        256.0,
        366.0,
        target_max_width=364.0 if is_agni else 312.0,
        target_size_px=50.0 if is_agni else 54.0,
        tracking_em=0.018,
    )
    # Delicate horizontal golden ornamental divider lines with center diamond accents
    # Lotus sits cleanly in the center y = 200..308 (centered at y=256!)
    # Original FULL_LOTUS_PATH spans roughly x=120..392 (w=272, cx=256), y=352..455.5 (h=103.5, cy=403.75)
    # Scale lotus slightly (0.86) and center at (256, 256) -> spans y=211..300!
    lotus_transform_svg = "translate(256,256) scale(0.92) translate(-256,-403.8)"
    divider_path = (
        "M96,192 L416,192 "
        "M96,314 L416,314"
    )
    diamond_path = (
        "M256,186 L262,192 L256,198 L250,192 Z "
        "M256,308 L262,314 L256,320 L250,314 Z"
    )

    standalone_svg = f"""<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512">
  <title>{title}</title>
  <defs>
    <radialGradient id="bg" gradientUnits="userSpaceOnUse" cx="195" cy="135" r="430">
      <stop offset="0" stop-color="{c0}"/>
      <stop offset="0.55" stop-color="{c1}"/>
      <stop offset="1" stop-color="{c2}"/>
    </radialGradient>
    <linearGradient id="gold" gradientUnits="userSpaceOnUse" x1="0" y1="120" x2="0" y2="390">
      <stop offset="0" stop-color="#FFF8DC"/>
      <stop offset="0.52" stop-color="#F7D374"/>
      <stop offset="1" stop-color="#E6B242"/>
    </linearGradient>
    <linearGradient id="goldLine" gradientUnits="userSpaceOnUse" x1="90" y1="0" x2="422" y2="0">
      <stop offset="0" stop-color="#F2C45A" stop-opacity="0"/>
      <stop offset="0.5" stop-color="#FFF6D5" stop-opacity="0.82"/>
      <stop offset="1" stop-color="#F2C45A" stop-opacity="0"/>
    </linearGradient>
  </defs>
  <circle cx="256" cy="256" r="256" fill="url(#bg)"/>
  <circle cx="256" cy="256" r="241" fill="none" stroke="url(#gold)" stroke-opacity="0.32" stroke-width="3"/>
  <path d="{divider_path}" stroke="url(#goldLine)" stroke-width="2" fill="none"/>
  <path d="{diamond_path}" fill="url(#gold)" opacity="0.85"/>
  <path d="{top_d}" fill="url(#gold)"/>
  <g transform="{lotus_transform_svg}" fill="url(#gold)">
    <path d="{FULL_LOTUS_PATH}" fill-rule="evenodd"/>
  </g>
  <path d="{bot_d}" fill="url(#gold)"/>
</svg>
"""

    inline_svg = re.sub(r"\s+", " ", standalone_svg.replace('<?xml version="1.0" encoding="UTF-8"?>', "")).strip()

    # Android Adaptive Icon Background (108x108)
    bg_xml = f"""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0H108V108H0Z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:centerX="41.1"
                android:centerY="28.5"
                android:gradientRadius="90.7"
                android:type="radial">
                <item android:color="#FF{c0[1:]}" android:offset="0.0" />
                <item android:color="#FF{c1[1:]}" android:offset="0.55" />
                <item android:color="#FF{c2[1:]}" android:offset="1.0" />
            </gradient>
        </aapt:attr>
    </path>
</vector>
"""

    # Foreground fits strictly inside 66% adaptive safe zone (71.28dp diameter on 108dp canvas -> scale = 70 / 512 = 0.1367)
    fg_scale = 0.140
    fg_tx = (108.0 - 512.0 * fg_scale) / 2.0
    fg_ty = (108.0 - 512.0 * fg_scale) / 2.0

    def grad_fill_attr():
        return """<aapt:attr name="android:fillColor">
                <gradient
                    android:startX="0"
                    android:startY="120"
                    android:endX="0"
                    android:endY="390"
                    android:type="linear">
                    <item android:color="#FFFFF8DC" android:offset="0.0" />
                    <item android:color="#FFF7D374" android:offset="0.52" />
                    <item android:color="#FFE6B242" android:offset="1.0" />
                </gradient>
            </aapt:attr>"""

    fg_xml = f"""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group
        android:scaleX="{fg_scale:.5f}"
        android:scaleY="{fg_scale:.5f}"
        android:translateX="{fg_tx:.4f}"
        android:translateY="{fg_ty:.4f}">
        <path android:pathData="{divider_path}" android:strokeColor="#B8F7D374" android:strokeWidth="2.4" />
        <path android:pathData="{diamond_path}">
            {grad_fill_attr()}
        </path>
        <path android:pathData="{top_d}">
            {grad_fill_attr()}
        </path>
        <group
            android:translateX="256"
            android:translateY="256">
            <group android:scaleX="0.92" android:scaleY="0.92">
                <group android:translateX="-256" android:translateY="-403.8">
                    <path android:fillType="evenOdd" android:pathData="{FULL_LOTUS_PATH}">
                        {grad_fill_attr()}
                    </path>
                </group>
            </group>
        </group>
        <path android:pathData="{bot_d}">
            {grad_fill_attr()}
        </path>
    </group>
</vector>
"""

    mono_xml = f"""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group
        android:scaleX="{fg_scale:.5f}"
        android:scaleY="{fg_scale:.5f}"
        android:translateX="{fg_tx:.4f}"
        android:translateY="{fg_ty:.4f}">
        <path android:pathData="{divider_path}" android:strokeColor="#FFFFFFFF" android:strokeWidth="2.4" />
        <path android:fillColor="#FFFFFFFF" android:pathData="{diamond_path}" />
        <path android:fillColor="#FFFFFFFF" android:pathData="{top_d}" />
        <group android:translateX="256" android:translateY="256">
            <group android:scaleX="0.92" android:scaleY="0.92">
                <group android:translateX="-256" android:translateY="-403.8">
                    <path android:fillColor="#FFFFFFFF" android:fillType="evenOdd" android:pathData="{FULL_LOTUS_PATH}" />
                </group>
            </group>
        </group>
        <path android:fillColor="#FFFFFFFF" android:pathData="{bot_d}" />
    </group>
</vector>
"""

    in_app_xml = f"""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="128dp"
    android:height="128dp"
    android:viewportWidth="512"
    android:viewportHeight="512">
    <path android:pathData="M256,0 A256,256 0 1,0 256,512 A256,256 0 1,0 256,0 Z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:centerX="195"
                android:centerY="135"
                android:gradientRadius="430"
                android:type="radial">
                <item android:color="#FF{c0[1:]}" android:offset="0.0" />
                <item android:color="#FF{c1[1:]}" android:offset="0.55" />
                <item android:color="#FF{c2[1:]}" android:offset="1.0" />
            </gradient>
        </aapt:attr>
    </path>
    <path android:pathData="M256,15 A241,241 0 1,0 256,497 A241,241 0 1,0 256,15 Z" android:strokeColor="#52F7D374" android:strokeWidth="3" />
    <path android:pathData="{divider_path}" android:strokeColor="#B8F7D374" android:strokeWidth="2" />
    <path android:pathData="{diamond_path}">
        {grad_fill_attr()}
    </path>
    <path android:pathData="{top_d}">
        {grad_fill_attr()}
    </path>
    <group android:translateX="256" android:translateY="256">
        <group android:scaleX="0.92" android:scaleY="0.92">
            <group android:translateX="-256" android:translateY="-403.8">
                <path android:fillType="evenOdd" android:pathData="{FULL_LOTUS_PATH}">
                    {grad_fill_attr()}
                </path>
            </group>
        </group>
    </group>
    <path android:pathData="{bot_d}">
        {grad_fill_attr()}
    </path>
</vector>
"""

    adaptive_xml = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
"""

    rsvg = shutil.which("rsvg-convert")

    def render_png(svg_file: pathlib.Path, out_png: pathlib.Path, size: int):
        out_png.parent.mkdir(parents=True, exist_ok=True)
        subprocess.run([rsvg, "-w", str(size), "-h", str(size), "-o", str(out_png), str(svg_file)], check=True)

    icons_dir = out_repo / "assets" / "icons"
    icons_dir.mkdir(parents=True, exist_ok=True)
    if is_agni:
        master_svg = icons_dir / "shriradhakrishna-anveshaka-agni-icon.svg"
    else:
        master_svg = icons_dir / "shriradhakrishna-anveshaka-icon.svg"
    master_svg.write_text(standalone_svg, encoding="utf-8")

    # Docs/Web icons
    if rsvg:
        render_png(master_svg, icons_dir / "icon-192.png", 192)
        render_png(master_svg, icons_dir / "icon-512.png", 512)
        render_png(master_svg, icons_dir / "apple-touch-icon.png", 180)
        docs_dir = out_repo / "docs"
        if docs_dir.is_dir():
            (docs_dir / "favicon.svg").write_text(standalone_svg, encoding="utf-8")
            render_png(master_svg, docs_dir / "icon-192.png", 192)
            render_png(master_svg, docs_dir / "icon-512.png", 512)
            render_png(master_svg, docs_dir / "apple-touch-icon.png", 180)

    if is_agni:
        res_dir = out_repo / "android/app/src/main/res"
        (res_dir / "drawable/ic_launcher_background.xml").write_text(bg_xml, encoding="utf-8")
        (res_dir / "drawable/ic_launcher_foreground.xml").write_text(fg_xml, encoding="utf-8")
        (res_dir / "drawable/ic_launcher_monochrome.xml").write_text(mono_xml, encoding="utf-8")
        (res_dir / "drawable/ic_shriradhakrishna_agni_logo.xml").write_text(in_app_xml, encoding="utf-8")
        old_logo = res_dir / "drawable/ic_shri_agni_logo.xml"
        if old_logo.exists():
            old_logo.unlink()
        (res_dir / "mipmap-anydpi-v26").mkdir(parents=True, exist_ok=True)
        (res_dir / "mipmap-anydpi-v26/ic_launcher.xml").write_text(adaptive_xml, encoding="utf-8")
        (res_dir / "mipmap-anydpi-v26/ic_launcher_round.xml").write_text(adaptive_xml, encoding="utf-8")

        # Generate ALL density PNGs (mdpi..xxxhdpi) & remove stale .webp duplicates
        densities = [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]
        if rsvg:
            for d, px in densities:
                md = res_dir / f"mipmap-{d}"
                md.mkdir(parents=True, exist_ok=True)
                for stale in md.glob("ic_launcher*.webp"):
                    stale.unlink()
                render_png(master_svg, md / "ic_launcher.png", px)
                render_png(master_svg, md / "ic_launcher_round.png", px)
    else:
        # Chromium repo adaptive icon XMLs in assets/icons/
        (icons_dir / "ic_launcher_background.xml").write_text(bg_xml, encoding="utf-8")
        (icons_dir / "ic_launcher_foreground.xml").write_text(fg_xml, encoding="utf-8")
        (icons_dir / "ic_launcher_monochrome.xml").write_text(mono_xml, encoding="utf-8")
        (icons_dir / "ic_launcher.xml").write_text(adaptive_xml, encoding="utf-8")
        (icons_dir / "ic_launcher_round.xml").write_text(adaptive_xml, encoding="utf-8")
        # Remove obsolete shri-anveshaka-icon.svg if present
        old_svg = icons_dir / "shri-anveshaka-icon.svg"
        if old_svg.exists():
            old_svg.unlink()

    print(f"[icons] Generated upgraded pure-<path> icons for {out_repo.name} -> {master_svg.name}")
    return master_svg, standalone_svg


def main():
    font_path = find_font()
    print(f"[icons] Using font: {font_path}")
    font = TTFont(str(font_path))

    repo_root = pathlib.Path(__file__).resolve().parent.parent
    mode = sys.argv[1] if len(sys.argv) > 1 else "agni"
    if mode == "agni":
        build_variant(
            font=font,
            title="Shriradhakrishna Anveshaka Agni",
            bottom_text="Anveshaka Agni",
            bg_stops=("#D9531E", "#9E1B32", "#3D0A24"),
            out_repo=repo_root,
            is_agni=True,
        )
    else:
        build_variant(
            font=font,
            title="Shriradhakrishna Anveshaka",
            bottom_text="Anveshaka",
            bg_stops=("#302218", "#221710", "#140D09"),
            out_repo=repo_root,
            is_agni=False,
        )


if __name__ == "__main__":
    main()
