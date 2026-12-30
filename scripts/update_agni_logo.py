#!/usr/bin/env python3
# Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
# Copyright (C) 2026 Shriradhakrishnasharnam Informatics
# Founder: B. R. Shriradhakrishnasharnam
# SPDX-License-Identifier: AGPL-3.0-or-later
"""Derives ALL Android adaptive VectorDrawables (background, foreground, monochrome),
in-app logo VectorDrawable, legacy mipmap-{mdpi..xxxhdpi} PNGs, and web/docs icons
directly from the authoritative official SVG logo:
  assets/icons/shriradhakrishna-anveshaka-agni-logo.svg
Zero English-text fallback generation, zero <text> tags.
"""

import pathlib
import re
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET

SVG_NS = "{http://www.w3.org/2000/svg}"


def _parse_transform(t: str):
    tx = ty = 0.0
    sx = sy = 1.0
    if not t:
        return tx, ty, sx, sy
    m_tr = re.search(r"translate\(\s*([+-]?[\d.]+)(?:[\s,]+([+-]?[\d.]+))?\s*\)", t)
    if m_tr:
        tx = float(m_tr.group(1))
        ty = float(m_tr.group(2) or 0.0)
    m_sc = re.search(r"scale\(\s*([+-]?[\d.]+)(?:[\s,]+([+-]?[\d.]+))?\s*\)", t)
    if m_sc:
        sx = float(m_sc.group(1))
        sy = float(m_sc.group(2) or sx)
    return tx, ty, sx, sy


def _circle_to_path(cx: float, cy: float, r: float) -> str:
    return (
        f"M{cx - r:.2f},{cy:.2f}"
        f"A{r:.2f},{r:.2f} 0 1,0 {cx + r:.2f},{cy:.2f}"
        f"A{r:.2f},{r:.2f} 0 1,0 {cx - r:.2f},{cy:.2f}Z"
    )


def _polygon_to_path(points: str) -> str:
    nums = [float(x) for x in re.findall(r"[+-]?[\d.]+", points)]
    pts = [f"{nums[i]:.2f},{nums[i + 1]:.2f}" for i in range(0, len(nums) - 1, 2)]
    return "M" + "L".join(pts) + "Z" if pts else ""


def _hex_to_argb(c: str) -> str:
    c = c.strip()
    if c.startswith("#") and len(c) == 7:
        return "#FF" + c[1:].upper()
    if c.startswith("#") and len(c) == 9:
        return c.upper()
    return c


def _path_xml(d: str, fill=None, fill_rule=None, stroke=None, stroke_width=None,
              line_cap=None, line_join=None, indent="        ", mono=False,
              gold_grad=True) -> str:
    attrs = [f'android:pathData="{d}"']
    if fill_rule == "evenodd":
        attrs.append('android:fillType="evenOdd"')
    if stroke and stroke != "none":
        if mono:
            attrs.append('android:strokeColor="#FFFFFFFF"')
        elif stroke.startswith("url(#gold)") and gold_grad:
            # Will emit aapt:attr below
            pass
        else:
            attrs.append(f'android:strokeColor="{_hex_to_argb(stroke if not stroke.startswith("url(") else "#FFF6D5")}"')
        if stroke_width:
            attrs.append(f'android:strokeWidth="{stroke_width}"')
        if line_cap in ("round", "square", "butt"):
            attrs.append(f'android:strokeLineCap="{line_cap}"')
        if line_join in ("round", "bevel", "miter"):
            attrs.append(f'android:strokeLineJoin="{line_join}"')
        if not mono and stroke.startswith("url(#gold)") and gold_grad:
            if not fill or fill == "none":
                return (
                    f"{indent}<path " + " ".join(attrs) + ">\n"
                    f'{indent}    <aapt:attr name="android:strokeColor">\n'
                    f"{indent}        <gradient\n"
                    f'{indent}            android:startX="0" android:startY="2"\n'
                    f'{indent}            android:endX="0" android:endY="22"\n'
                    f'{indent}            android:type="linear">\n'
                    f'{indent}            <item android:color="#FFFFF6D5" android:offset="0.0" />\n'
                    f'{indent}            <item android:color="#FFF2C45A" android:offset="1.0" />\n'
                    f"{indent}        </gradient>\n"
                    f"{indent}    </aapt:attr>\n"
                    f"{indent}</path>"
                )
    if fill and fill != "none":
        if mono:
            attrs.append('android:fillColor="#FFFFFFFF"')
            return f"{indent}<path " + " ".join(attrs) + " />"
        if fill.startswith("url(#gold)") and gold_grad:
            return (
                f"{indent}<path " + " ".join(attrs) + ">\n"
                f'{indent}    <aapt:attr name="android:fillColor">\n'
                f"{indent}        <gradient\n"
                f'{indent}            android:startX="0" android:startY="60"\n'
                f'{indent}            android:endX="0" android:endY="440"\n'
                f'{indent}            android:type="linear">\n'
                f'{indent}            <item android:color="#FFFFF6D5" android:offset="0.0" />\n'
                f'{indent}            <item android:color="#FFF2C45A" android:offset="1.0" />\n'
                f"{indent}        </gradient>\n"
                f"{indent}    </aapt:attr>\n"
                f"{indent}</path>"
            )
        attrs.append(f'android:fillColor="{_hex_to_argb(fill if not fill.startswith("url(") else "#FFF8E1")}"')
    return f"{indent}<path " + " ".join(attrs) + " />"


def extract_foreground_nodes(svg_path: pathlib.Path, mono: bool, indent="        "):
    tree = ET.parse(svg_path)
    root = tree.getroot()
    out = []
    has_gold = False

    def walk(elem, cur_fill=None, cur_stroke=None, cur_sw=None, cur_cap=None, cur_join=None, cur_indent=indent):
        nonlocal has_gold
        tag = elem.tag.replace(SVG_NS, "")
        if tag in ("defs", "title", "desc", "metadata"):
            return
        fill = elem.attrib.get("fill", cur_fill)
        stroke = elem.attrib.get("stroke", cur_stroke)
        sw = elem.attrib.get("stroke-width", cur_sw)
        cap = elem.attrib.get("stroke-linecap", cur_cap)
        join = elem.attrib.get("stroke-linejoin", cur_join)
        fill_rule = elem.attrib.get("fill-rule")

        if tag == "circle" and elem.attrib.get("cx") == "256" and elem.attrib.get("cy") == "256" and elem.attrib.get("r") == "256":
            return

        if tag == "g":
            tr = elem.attrib.get("transform", "")
            if tr:
                tx, ty, sx, sy = _parse_transform(tr)
                out.append(
                    f'{cur_indent}<group android:translateX="{tx:.2f}" android:translateY="{ty:.2f}" '
                    f'android:scaleX="{sx:.4f}" android:scaleY="{sy:.4f}">'
                )
                for child in elem:
                    walk(child, fill, stroke, sw, cap, join, cur_indent + "    ")
                out.append(f"{cur_indent}</group>")
            else:
                for child in elem:
                    walk(child, fill, stroke, sw, cap, join, cur_indent)
            return

        if (fill and fill.startswith("url(#gold)")) or (stroke and stroke.startswith("url(#gold)")):
            has_gold = True
        if tag == "path":
            d = elem.attrib["d"]
            out.append(_path_xml(d, fill=fill, fill_rule=fill_rule, stroke=stroke, stroke_width=sw,
                                 line_cap=cap, line_join=join, indent=cur_indent, mono=mono))
        elif tag == "circle":
            cx, cy, r = float(elem.attrib["cx"]), float(elem.attrib["cy"]), float(elem.attrib["r"])
            out.append(_path_xml(_circle_to_path(cx, cy, r), fill=fill, stroke=stroke, stroke_width=sw,
                                 line_cap=cap, line_join=join, indent=cur_indent, mono=mono))
        elif tag == "polygon":
            d = _polygon_to_path(elem.attrib["points"])
            out.append(_path_xml(d, fill=fill, stroke=stroke, stroke_width=sw,
                                 line_cap=cap, line_join=join, indent=cur_indent, mono=mono))

    for child in root:
        walk(child)
    return "\n".join(out), has_gold


def build_agni_icons(repo_root: pathlib.Path):
    icons_dir = repo_root / "assets" / "icons"
    official_svg = icons_dir / "shriradhakrishna-anveshaka-agni-logo.svg"
    if not official_svg.is_file():
        sys.exit(f"ERROR: Missing official logo SVG: {official_svg}")

    bg_xml = """<?xml version="1.0" encoding="utf-8"?>
<!--
  Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
  Copyright (C) 2026 Shriradhakrishnasharnam Informatics
  Founder: B. R. Shriradhakrishnasharnam
  SPDX-License-Identifier: AGPL-3.0-or-later
-->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0H108V108H0Z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:centerX="38.0"
                android:centerY="27.4"
                android:gradientRadius="92.8"
                android:type="radial">
                <item android:color="#FFD9531E" android:offset="0.0" />
                <item android:color="#FF9E1B32" android:offset="0.50" />
                <item android:color="#FF3D0A24" android:offset="1.0" />
            </gradient>
        </aapt:attr>
    </path>
</vector>
"""

    fg_scale = 0.146
    fg_tx = (108.0 - 512.0 * fg_scale) / 2.0
    fg_ty = (108.0 - 512.0 * fg_scale) / 2.0

    fg_body, fg_uses_aapt = extract_foreground_nodes(official_svg, mono=False, indent="        ")
    full_body, _ = extract_foreground_nodes(official_svg, mono=False, indent="    ")
    mono_body, _ = extract_foreground_nodes(official_svg, mono=True, indent="        ")
    aapt_ns = '\n    xmlns:aapt="http://schemas.android.com/aapt"' if fg_uses_aapt else ""

    fg_xml = f"""<?xml version="1.0" encoding="utf-8"?>
<!--
  Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
  Copyright (C) 2026 Shriradhakrishnasharnam Informatics
  Founder: B. R. Shriradhakrishnasharnam
  SPDX-License-Identifier: AGPL-3.0-or-later
-->
<vector xmlns:android="http://schemas.android.com/apk/res/android"{aapt_ns}
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group
        android:scaleX="{fg_scale:.5f}"
        android:scaleY="{fg_scale:.5f}"
        android:translateX="{fg_tx:.4f}"
        android:translateY="{fg_ty:.4f}">
{fg_body}
    </group>
</vector>
"""

    mono_xml = f"""<?xml version="1.0" encoding="utf-8"?>
<!--
  Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
  Copyright (C) 2026 Shriradhakrishnasharnam Informatics
  Founder: B. R. Shriradhakrishnasharnam
  SPDX-License-Identifier: AGPL-3.0-or-later
-->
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
{mono_body}
    </group>
</vector>
"""

    in_app_xml = f"""<?xml version="1.0" encoding="utf-8"?>
<!--
  Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
  Copyright (C) 2026 Shriradhakrishnasharnam Informatics
  Founder: B. R. Shriradhakrishnasharnam
  SPDX-License-Identifier: AGPL-3.0-or-later
-->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="128dp"
    android:height="128dp"
    android:viewportWidth="512"
    android:viewportHeight="512">
    <path android:pathData="M256,0A256,256 0 1,0 256,512A256,256 0 1,0 256,0Z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:centerX="180"
                android:centerY="130"
                android:gradientRadius="440"
                android:type="radial">
                <item android:color="#FFD9531E" android:offset="0.0" />
                <item android:color="#FF9E1B32" android:offset="0.50" />
                <item android:color="#FF3D0A24" android:offset="1.0" />
            </gradient>
        </aapt:attr>
    </path>
{full_body}
</vector>
"""

    adaptive_xml = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
"""

    res_dir = repo_root / "android/app/src/main/res"
    for rel, content in (
        ("drawable/ic_launcher_background.xml", bg_xml),
        ("drawable/ic_launcher_foreground.xml", fg_xml),
        ("drawable/ic_launcher_monochrome.xml", mono_xml),
        ("drawable/ic_shriradhakrishna_agni_logo.xml", in_app_xml),
        ("mipmap-anydpi-v26/ic_launcher.xml", adaptive_xml),
        ("mipmap-anydpi-v26/ic_launcher_round.xml", adaptive_xml),
    ):
        ET.fromstring(content)
        target = res_dir / rel
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(content, encoding="utf-8")

    # Remove stale legacy icon XML if present
    for stale_xml in ("drawable/ic_shri_agni_logo.xml",):
        p = res_dir / stale_xml
        if p.exists():
            p.unlink()

    # Sync shriradhakrishna-anveshaka-agni-icon.svg strictly to the official logo SVG
    shutil.copyfile(official_svg, icons_dir / "shriradhakrishna-anveshaka-agni-icon.svg")

    rsvg = shutil.which("rsvg-convert")
    if rsvg:
        def render(size: int, out_png: pathlib.Path):
            out_png.parent.mkdir(parents=True, exist_ok=True)
            subprocess.run([rsvg, "-w", str(size), "-h", str(size), "-o", str(out_png), str(official_svg)], check=True)

        render(192, icons_dir / "icon-192.png")
        render(512, icons_dir / "icon-512.png")
        render(180, icons_dir / "apple-touch-icon.png")
        docs_dir = repo_root / "docs"
        if docs_dir.is_dir():
            shutil.copyfile(official_svg, docs_dir / "favicon.svg")
            render(192, docs_dir / "icon-192.png")
            render(512, docs_dir / "icon-512.png")
            render(180, docs_dir / "apple-touch-icon.png")

        densities = [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]
        for d, px in densities:
            md = res_dir / f"mipmap-{d}"
            md.mkdir(parents=True, exist_ok=True)
            for stale in md.glob("ic_launcher*.webp"):
                stale.unlink()
            render(px, md / "ic_launcher.png")
            render(px, md / "ic_launcher_round.png")

    print(f"[ok] Derived all Agni icons & legacy mipmap PNGs from {official_svg.name} (scale={fg_scale})")


if __name__ == "__main__":
    build_agni_icons(pathlib.Path(__file__).resolve().parent.parent)
