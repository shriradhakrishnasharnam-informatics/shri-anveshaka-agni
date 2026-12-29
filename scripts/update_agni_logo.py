#!/usr/bin/env python3
"""Replaces the Shriradhakrishna Anveshaka Agni logo everywhere in the GeckoView Android repo:
- Inline/embedded <svg> (HTML, Kotlin, Java, JS, XML) including base64/URL data URIs
- Standalone .svg files
- Android adaptive icons (drawable/ + mipmap-anydpi-v26/)
- Legacy mipmap-* PNGs (via rsvg-convert if installed)
"""

import base64
import pathlib
import re
import shutil
import struct
import subprocess
import sys
import urllib.parse

REPO_ROOT = pathlib.Path(__file__).resolve().parent.parent
APP_MAIN = REPO_ROOT / "android" / "app" / "src" / "main"
RES_DIR = APP_MAIN / "res"

SHRI_PATH = (
    "M134.46808510638297 282.06382978723406 L116.0 263.0"
    "Q126.42553191489361 257.93617021276594 139.68085106382978 250.63829787234042"
    "Q152.93617021276594 243.3404255319149 165.14893617021278 235.29787234042556"
    "Q149.95744680851064 226.06382978723406 140.27659574468083 214.29787234042556"
    "Q130.59574468085106 202.53191489361703 130.59574468085106 188.82978723404256"
    "Q130.59574468085106 174.82978723404256 141.02127659574467 164.55319148936172"
    "Q151.4468085106383 154.27659574468086 168.4255319148936 154.27659574468086"
    "Q181.82978723404256 154.27659574468086 193.8936170212766 161.1276595744681"
    "Q205.95744680851064 167.97872340425533 213.40425531914894 179.14893617021278"
    "Q220.85106382978722 190.31914893617022 220.85106382978722 203.72340425531917"
    "Q220.85106382978722 213.55319148936172 216.08510638297872 222.19148936170214"
    "Q211.31914893617022 230.82978723404256 202.68085106382978 238.5744680851064"
    "Q215.7872340425532 242.74468085106383 229.63829787234044 245.27659574468086"
    "Q243.48936170212767 247.8085106382979 256.0 249.29787234042556"
    "L256.59574468085106 180.48936170212767H230.97872340425533"
    "L220.85106382978722 161.12765957446808V158.14893617021278H306.3404255319149"
    "L316.468085106383 177.51063829787236V180.48936170212767H281.6170212765958"
    "L282.2127659574468 347.29787234042556H279.23404255319144"
    "L255.40425531914894 331.8085106382979L256.0 270.44680851063833"
    "L175.87234042553192 325.5531914893617L159.1914893617021 307.6808510638298"
    "L230.68085106382978 260.9148936170213"
    "Q220.5531914893617 258.531914893617 210.5744680851064 255.25531914893617"
    "Q200.59574468085106 251.97872340425533 191.06382978723406 248.10638297872342"
    "Q179.74468085106383 256.44680851063833 165.14893617021278 264.7872340425532"
    "Q150.5531914893617 273.1276595744681 134.46808510638297 282.06382978723406Z"
    "M176.17021276595744 227.55319148936172"
    "Q186.8936170212766 219.8085106382979 193.74468085106383 211.76595744680853"
    "Q200.59574468085106 203.72340425531917 200.59574468085106 193.59574468085108"
    "Q200.59574468085106 184.6595744680851 194.63829787234042 179.29787234042556"
    "Q188.68085106382978 173.93617021276597 179.14893617021278 173.93617021276597"
    "Q169.02127659574467 173.93617021276597 161.12765957446808 180.63829787234044"
    "Q153.2340425531915 187.34042553191492 153.2340425531915 197.76595744680853"
    "Q153.2340425531915 207.0 159.63829787234044 214.29787234042553"
    "Q166.04255319148936 221.59574468085106 176.17021276595744 227.55319148936172Z"
    "M361.74468085106383 347.29787234042556H358.7659574468085"
    "L334.93617021276594 331.8085106382979L336.1276595744681 180.48936170212767"
    "H309.9148936170213L299.7872340425532 161.12765957446808V158.14893617021278"
    "H338.2127659574468Q336.1276595744681 138.19148936170214 329.2765957446809 126.27659574468086"
    "Q322.4255319148936 114.36170212765958 312.7446808510638 109.00000000000001"
    "Q303.063829787234 103.63829787234044 292.63829787234044 103.63829787234044"
    "Q278.93617021276594 103.63829787234044 271.48936170212767 110.93617021276597"
    "Q264.04255319148933 118.2340425531915 264.04255319148933 129.55319148936172"
    "Q264.04255319148933 137.29787234042556 268.2127659574468 146.53191489361703"
    "L259.27659574468083 151.59574468085108"
    "Q251.82978723404256 143.85106382978725 248.1063829787234 135.06382978723406"
    "Q244.38297872340425 126.27659574468086 244.38297872340425 117.63829787234044"
    "Q244.38297872340425 102.74468085106383 254.80851063829783 91.72340425531917"
    "Q265.23404255319144 80.7021276595745 284.59574468085106 80.7021276595745"
    "Q301.5744680851064 80.7021276595745 316.3191489361702 90.08510638297875"
    "Q331.063829787234 99.468085106383 341.93617021276594 116.89361702127661"
    "Q352.8085106382979 134.31914893617022 357.8723404255319 158.14893617021278"
    "H385.8723404255319L396.0 177.51063829787236V180.48936170212767H361.1489361702128Z"
)

LOTUS_PATH = (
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

INLINE_SVG = (
    '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" role="img" aria-label="Shriradhakrishna Anveshaka Agni">'
    '<defs>'
    '<radialGradient id="agniBg" gradientUnits="userSpaceOnUse" cx="180" cy="130" r="440">'
    '<stop offset="0" stop-color="#D9531E"/>'
    '<stop offset="0.5" stop-color="#9E1B32"/>'
    '<stop offset="1" stop-color="#3D0A24"/>'
    '</radialGradient>'
    '<linearGradient id="agniGold" gradientUnits="userSpaceOnUse" x1="0" y1="80" x2="0" y2="450">'
    '<stop offset="0" stop-color="#FFF6D5"/>'
    '<stop offset="1" stop-color="#F2C45A"/>'
    '</linearGradient>'
    '</defs>'
    '<circle cx="256" cy="256" r="256" fill="url(#agniBg)"/>'
    '<g transform="translate(256,256) scale(1.02) translate(-256,-265)" fill="url(#agniGold)">'
    f'<path d="{SHRI_PATH}" stroke="url(#agniGold)" stroke-width="5"/>'
    f'<path d="{LOTUS_PATH}" fill-rule="evenodd"/>'
    '</g></svg>'
)

STANDALONE_SVG = (
    '<?xml version="1.0" encoding="UTF-8"?>\n'
    '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512">\n'
    '  <title>श्रीराधाकृष्ण अन्वेषक अग्नि · Shriradhakrishna Anveshaka Agni</title>\n'
    '  <defs>\n'
    '    <radialGradient id="bg" gradientUnits="userSpaceOnUse" cx="180" cy="130" r="440">\n'
    '      <stop offset="0" stop-color="#D9531E"/>\n'
    '      <stop offset="0.5" stop-color="#9E1B32"/>\n'
    '      <stop offset="1" stop-color="#3D0A24"/>\n'
    '    </radialGradient>\n'
    '    <linearGradient id="gold" gradientUnits="userSpaceOnUse" x1="0" y1="80" x2="0" y2="450">\n'
    '      <stop offset="0" stop-color="#FFF6D5"/>\n'
    '      <stop offset="1" stop-color="#F2C45A"/>\n'
    '    </linearGradient>\n'
    '  </defs>\n'
    '  <circle cx="256" cy="256" r="256" fill="url(#bg)"/>\n'
    '  <g transform="translate(256,256) scale(1.02) translate(-256,-265)" fill="url(#gold)">\n'
    f'    <path d="{SHRI_PATH}" stroke="url(#gold)" stroke-width="5"/>\n'
    f'    <path d="{LOTUS_PATH}" fill-rule="evenodd"/>\n'
    '  </g>\n'
    '</svg>\n'
)

BG_XML = """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0H108V108H0Z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:centerX="37.97"
                android:centerY="27.42"
                android:gradientRadius="92.81"
                android:type="radial">
                <item android:color="#FFD9531E" android:offset="0.0" />
                <item android:color="#FF9E1B32" android:offset="0.5" />
                <item android:color="#FF3D0A24" android:offset="1.0" />
            </gradient>
        </aapt:attr>
    </path>
</vector>
"""

FG_XML = f"""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group
        android:scaleX="0.148"
        android:scaleY="0.148"
        android:translateX="16.112"
        android:translateY="14.780">
        <path
            android:pathData="{SHRI_PATH}"
            android:strokeWidth="5">
            <aapt:attr name="android:fillColor">
                <gradient
                    android:startX="0"
                    android:startY="80"
                    android:endX="0"
                    android:endY="450"
                    android:type="linear">
                    <item android:color="#FFFFF6D5" android:offset="0.0" />
                    <item android:color="#FFF2C45A" android:offset="1.0" />
                </gradient>
            </aapt:attr>
            <aapt:attr name="android:strokeColor">
                <gradient
                    android:startX="0"
                    android:startY="80"
                    android:endX="0"
                    android:endY="450"
                    android:type="linear">
                    <item android:color="#FFFFF6D5" android:offset="0.0" />
                    <item android:color="#FFF2C45A" android:offset="1.0" />
                </gradient>
            </aapt:attr>
        </path>
        <path
            android:fillType="evenOdd"
            android:pathData="{LOTUS_PATH}">
            <aapt:attr name="android:fillColor">
                <gradient
                    android:startX="0"
                    android:startY="80"
                    android:endX="0"
                    android:endY="450"
                    android:type="linear">
                    <item android:color="#FFFFF6D5" android:offset="0.0" />
                    <item android:color="#FFF2C45A" android:offset="1.0" />
                </gradient>
            </aapt:attr>
        </path>
    </group>
</vector>
"""

MONO_XML = f"""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group
        android:scaleX="0.148"
        android:scaleY="0.148"
        android:translateX="16.112"
        android:translateY="14.780">
        <path
            android:fillColor="#FFFFFFFF"
            android:strokeColor="#FFFFFFFF"
            android:strokeWidth="5"
            android:pathData="{SHRI_PATH}" />
        <path
            android:fillColor="#FFFFFFFF"
            android:fillType="evenOdd"
            android:pathData="{LOTUS_PATH}" />
    </group>
</vector>
"""

ADAPTIVE_XML = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
"""

IN_APP_DRAWABLE_XML = f"""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="128dp"
    android:height="128dp"
    android:viewportWidth="512"
    android:viewportHeight="512">
    <path android:pathData="M256,0 A256,256 0 1,0 256,512 A256,256 0 1,0 256,0 Z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:centerX="180"
                android:centerY="130"
                android:gradientRadius="440"
                android:type="radial">
                <item android:color="#FFD9531E" android:offset="0.0" />
                <item android:color="#FF9E1B32" android:offset="0.5" />
                <item android:color="#FF3D0A24" android:offset="1.0" />
            </gradient>
        </aapt:attr>
    </path>
    <group
        android:scaleX="1.02"
        android:scaleY="1.02"
        android:translateX="-5.12"
        android:translateY="-14.30">
        <path
            android:pathData="{SHRI_PATH}"
            android:strokeWidth="5">
            <aapt:attr name="android:fillColor">
                <gradient
                    android:startX="0"
                    android:startY="80"
                    android:endX="0"
                    android:endY="450"
                    android:type="linear">
                    <item android:color="#FFFFF6D5" android:offset="0.0" />
                    <item android:color="#FFF2C45A" android:offset="1.0" />
                </gradient>
            </aapt:attr>
            <aapt:attr name="android:strokeColor">
                <gradient
                    android:startX="0"
                    android:startY="80"
                    android:endX="0"
                    android:endY="450"
                    android:type="linear">
                    <item android:color="#FFFFF6D5" android:offset="0.0" />
                    <item android:color="#FFF2C45A" android:offset="1.0" />
                </gradient>
            </aapt:attr>
        </path>
        <path
            android:fillType="evenOdd"
            android:pathData="{LOTUS_PATH}">
            <aapt:attr name="android:fillColor">
                <gradient
                    android:startX="0"
                    android:startY="80"
                    android:endX="0"
                    android:endY="450"
                    android:type="linear">
                    <item android:color="#FFFFF6D5" android:offset="0.0" />
                    <item android:color="#FFF2C45A" android:offset="1.0" />
                </gradient>
            </aapt:attr>
        </path>
    </group>
</vector>
"""


def write_file(path: pathlib.Path, content: str):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding="utf-8")
    print(f"[written] {path.relative_to(REPO_ROOT)}")


def update_android_resources():
    if not RES_DIR.is_dir():
        print(f"[warn] Android res dir not found at {RES_DIR}")
        return

    write_file(RES_DIR / "drawable" / "ic_launcher_background.xml", BG_XML)
    write_file(RES_DIR / "drawable" / "ic_launcher_foreground.xml", FG_XML)
    write_file(RES_DIR / "drawable" / "ic_launcher_monochrome.xml", MONO_XML)
    write_file(RES_DIR / "drawable" / "ic_shri_agni_logo.xml", IN_APP_DRAWABLE_XML)
    write_file(RES_DIR / "mipmap-anydpi-v26" / "ic_launcher.xml", ADAPTIVE_XML)
    write_file(RES_DIR / "mipmap-anydpi-v26" / "ic_launcher_round.xml", ADAPTIVE_XML)

    # Also overwrite any existing drawable/ic_launcher_background|foreground in drawable-v24 etc.
    for p in RES_DIR.glob("drawable-*/ic_launcher_background.xml"):
        write_file(p, BG_XML)
    for p in RES_DIR.glob("drawable-*/ic_launcher_foreground.xml"):
        write_file(p, FG_XML)

    # Save master SVG in repo assets
    master_svg = REPO_ROOT / "assets" / "icons" / "shriradhakrishna-anveshaka-agni-icon.svg"
    write_file(master_svg, STANDALONE_SVG)

    # Re-render any existing PNG launcher/logo files in res/mipmap-* or res/drawable-*
    rsvg = shutil.which("rsvg-convert")
    pngs = list(RES_DIR.glob("mipmap-*/ic_launcher*.png")) + list(RES_DIR.glob("drawable-*/ic_launcher*.png"))
    if pngs:
        if rsvg:
            for png in pngs:
                data = png.read_bytes()
                if len(data) >= 24 and data[:8] == b"\x89PNG\r\n\x1a\n":
                    w, h = struct.unpack(">II", data[16:24])
                    if w > 0 and h > 0:
                        subprocess.run([rsvg, "-w", str(w), "-h", str(h), "-o", str(png), str(master_svg)], check=True)
                        print(f"[rendered] {png.relative_to(REPO_ROOT)} ({w}x{h})")
        else:
            print("[warn] Found legacy PNG icons but rsvg-convert is not installed. Run: pkg install librsvg")

    # Inspect AndroidManifest.xml so you can verify exact android:icon name
    manifest = APP_MAIN / "AndroidManifest.xml"
    if manifest.is_file():
        m_text = manifest.read_text(encoding="utf-8", errors="ignore")
        icons = re.findall(r'android:(?:round)?[Ii]con="([^"]+)"', m_text)
        print(f"[manifest] Declared icons: {icons}")


def replace_old_svgs_everywhere():
    # Markers from the old square Shri icon (and its gradient/text)
    old_markers = ("shriBg", "#FF8F00", "#D84315", "#880E4F", "softGlow")
    skip_dirs = {".git", "build", ".gradle", "node_modules"}
    text_exts = {".svg", ".html", ".htm", ".kt", ".java", ".js", ".css", ".xml", ".md"}

    svg_block_re = re.compile(r"<svg\b[^>]*>.*?</svg>", re.DOTALL | re.IGNORECASE)
    escaped_svg_re = re.compile(r"<svg\\b.*?/svg>", re.DOTALL | re.IGNORECASE)
    b64_uri_re = re.compile(r"data:image/svg\+xml;base64,([A-Za-z0-9+/=]+)")
    url_uri_re = re.compile(r"data:image/svg\+xml,(?:utf8,)?([^\"'\\)\s]+)")

    new_b64 = "data:image/svg+xml;base64," + base64.b64encode(INLINE_SVG.encode("utf-8")).decode("ascii")
    new_urlencoded = "data:image/svg+xml," + urllib.parse.quote(INLINE_SVG, safe="")

    updated_count = 0
    for path in REPO_ROOT.rglob("*"):
        if not path.is_file() or any(part in skip_dirs for part in path.parts):
            continue
        if path.resolve() == pathlib.Path(__file__).resolve():
            continue
        if path.suffix.lower() not in text_exts:
            continue

        orig = path.read_text(encoding="utf-8", errors="ignore")
        text = orig

        # 1. Standalone .svg file matching old icon (never overwrite org logo or wordmark logos!)
        if path.suffix.lower() == ".svg":
            lname = path.name.lower()
            if "informatics-logo" in lname or lname.endswith("-logo.svg"):
                continue
            if any(m in text for m in old_markers):
                if text != STANDALONE_SVG:
                    path.write_text(STANDALONE_SVG, encoding="utf-8")
                    print(f"[replaced svg] {path.relative_to(REPO_ROOT)}")
                    updated_count += 1
            continue

        # 2. Inline <svg>...</svg> in HTML / Kotlin raw strings / JS / MD
        def repl_svg(match: re.Match) -> str:
            block = match.group(0)
            if any(m in block for m in old_markers) or ("श्री" in block and "<text" in block):
                # Preserve existing class / width / height attributes from the original <svg> tag
                open_tag = block.split(">", 1)[0]
                extra_attrs = []
                for attr in ("class", "id", "width", "height", "style"):
                    m = re.search(rf'\b{attr}\s*=\s*"([^"]*)"', open_tag)
                    if m:
                        extra_attrs.append(f'{attr}="{m.group(1)}"')
                if extra_attrs:
                    return INLINE_SVG.replace(
                        "<svg ", f"<svg {' '.join(extra_attrs)} ", 1
                    )
                return INLINE_SVG
            return block

        text = svg_block_re.sub(repl_svg, text)

        # 3. Escaped inline SVG inside Kotlin/Java string literals (\"shriBg\")
        if '\\"shriBg\\"' in text:
            escaped_new = INLINE_SVG.replace('"', '\\"')
            text = re.sub(
                r'<svg\b[^>]*\\"shriBg\\".*?</svg>',
                lambda _: escaped_new,
                text,
                flags=re.DOTALL | re.IGNORECASE,
            )

        # 4. Base64 data:image/svg+xml URIs
        def repl_b64(match: re.Match) -> str:
            try:
                decoded = base64.b64decode(match.group(1)).decode("utf-8", errors="ignore")
                if any(m in decoded for m in old_markers) or ("श्री" in decoded and "<text" in decoded):
                    return new_b64
            except Exception:
                pass
            return match.group(0)

        text = b64_uri_re.sub(repl_b64, text)

        # 5. URL-encoded data:image/svg+xml URIs
        def repl_url(match: re.Match) -> str:
            decoded = urllib.parse.unquote(match.group(1))
            if any(m in decoded for m in old_markers) or ("श्री" in decoded and "<text" in decoded):
                return new_urlencoded
            return match.group(0)

        text = url_uri_re.sub(repl_url, text)

        if text != orig:
            path.write_text(text, encoding="utf-8")
            print(f"[updated in-app logo] {path.relative_to(REPO_ROOT)}")
            updated_count += 1

    print(f"Done. Updated {updated_count} SVG / in-app file(s).")


if __name__ == "__main__":
    update_android_resources()
    replace_old_svgs_everywhere()
