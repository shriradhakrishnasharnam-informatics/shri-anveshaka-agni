#!/usr/bin/env python3
# Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
# Copyright (C) 2026 Shriradhakrishnasharnam Informatics
# Founder: B. R. Shriradhakrishnasharnam
# SPDX-License-Identifier: AGPL-3.0-or-later
"""Prepare seamless light (#fdf8f2), dark (#160e0a), and transparent cutout
Shriradhakrishna artwork from the master illustration."""

from collections import deque
import pathlib
import sys
import numpy as np
from PIL import Image
from scipy import ndimage

LIGHT_BG = np.array([0xFD, 0xF8, 0xF2], dtype=np.float32)  # #fdf8f2
DARK_BG = np.array([0x16, 0x0E, 0x0A], dtype=np.float32)   # #160e0a


def fit_border_bg_model(rgb: np.ndarray) -> np.ndarray:
    """Fit a smooth quadratic RGB surface to border pixels (left, top, right)."""
    h, w, _ = rgb.shape
    ys, xs = [], []
    vals = []
    step = max(1, w // 120)
    # Top edge
    for x in range(0, w, step):
        for y in (4, 16, 32):
            xs.append(x / w); ys.append(y / h); vals.append(rgb[y, x])
    # Left & right edges (upper 78% where background is purest)
    y_max = int(h * 0.78)
    for y in range(0, y_max, step):
        for x in (4, 16, w - 17, w - 5):
            xs.append(x / w); ys.append(y / h); vals.append(rgb[y, x])

    xs = np.array(xs, dtype=np.float32)
    ys = np.array(ys, dtype=np.float32)
    vals = np.array(vals, dtype=np.float32)

    # Basis: 1, x, y, x^2, xy, y^2, r_dist (distance from head halo center)
    dx = xs - 0.50
    dy = ys - 0.28
    r = np.sqrt(dx * dx + dy * dy)
    A = np.stack([np.ones_like(xs), xs, ys, xs * xs, xs * ys, ys * ys, r], axis=1)
    coeffs, _, _, _ = np.linalg.lstsq(A, vals, rcond=None)

    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    xn = xx / w
    yn = yy / h
    rn = np.sqrt((xn - 0.50) ** 2 + (yn - 0.28) ** 2)
    bg = (
        coeffs[0]
        + coeffs[1] * xn[..., None]
        + coeffs[2] * yn[..., None]
        + coeffs[3] * (xn * xn)[..., None]
        + coeffs[4] * (xn * yn)[..., None]
        + coeffs[5] * (yn * yn)[..., None]
        + coeffs[6] * rn[..., None]
    )
    return np.clip(bg, 0, 255)


def rgb_to_chroma(arr: np.ndarray) -> np.ndarray:
    s = np.maximum(arr.sum(axis=-1, keepdims=True), 1.0)
    return arr / s


def build_alpha_and_despill(src_path: pathlib.Path, out_max_side: int = 1280):
    img = Image.open(src_path).convert("RGB")
    if max(img.size) > out_max_side:
        scale = out_max_side / max(img.size)
        img = img.resize((round(img.width * scale), round(img.height * scale)), Image.Resampling.LANCZOS)
    rgb = np.asarray(img, dtype=np.float32)
    h, w, _ = rgb.shape

    bg_model = fit_border_bg_model(rgb)
    # Chromaticity difference + orange-amber hue detector
    c_rgb = rgb_to_chroma(rgb)
    c_bg = rgb_to_chroma(bg_model)
    chroma_dist = np.linalg.norm(c_rgb - c_bg, axis=-1)
    rgb_dist = np.linalg.norm(rgb - bg_model, axis=-1)

    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    sat = (np.maximum.reduce([r, g, b]) - np.minimum.reduce([r, g, b])) / np.maximum(np.maximum.reduce([r, g, b]), 1.0)
    # Background rays & sparkles are warm orange-amber: r > g > b, high saturation, low b/r
    b_ratio = b / np.maximum(r, 1.0)
    g_ratio = g / np.maximum(r, 1.0)
    is_orange_hue = (r > g * 1.08) & (g > b * 1.25) & (b_ratio < 0.44) & (g_ratio < 0.86) & (sat > 0.46)

    # Golden halo rays directly behind the crown are brighter amber/gold (higher g_ratio, still low b_ratio)
    is_halo_ray = (r > 155) & (g > b * 1.55) & (b_ratio < 0.48) & (chroma_dist < 0.14)

    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    xn, yn = xx / w, yy / h

    # Candidate background pixels (permissive on pure orange sky above elbows, conservative on lower silk garments!)
    upper_bg = (yn < 0.58) & (
        ((chroma_dist < 0.085) & (rgb_dist < 95) & is_orange_hue)
        | ((chroma_dist < 0.055) & (rgb_dist < 65) & (r > b * 1.8))
        | (is_halo_ray & (rgb_dist < 108))
    )
    mid_bg = (yn >= 0.58) & (yn < 0.72) & (
        ((chroma_dist < 0.068) & (rgb_dist < 76) & is_orange_hue)
        | ((chroma_dist < 0.045) & (rgb_dist < 52) & (r > b * 1.9))
    )
    lower_bg = (yn >= 0.72) & (
        (chroma_dist < 0.045) & (rgb_dist < 54) & is_orange_hue
    )
    bg_candidate = upper_bg | mid_bg | lower_bg

    # Protect core silhouette anchor zone (flute, faces, jewelry, peacock eye, hands)
    # Seed flood fill from top, left, right borders (NOT bottom center where garments touch!)
    seed = np.zeros((h, w), dtype=bool)
    seed[:6, :] = True
    seed[:, :6] = True
    seed[:, -6:] = True
    seed[:int(h * 0.96), :3] = True
    seed[:int(h * 0.96), -3:] = True

    # Connected component labeling on allowed pixels; keep components touching top/left/right border
    allowed = bg_candidate | seed
    labeled, _ = ndimage.label(allowed)
    border_labels = np.unique(np.concatenate([
        labeled[0, :], labeled[:, 0], labeled[:, -1]
    ]))
    border_labels = border_labels[border_labels > 0]
    bg_mask = np.isin(labeled, border_labels)

    # Also absorb tiny isolated sparkle dots inside the orange background
    fg_raw = ~bg_mask
    # Gentle closing seals narrow bites inside silk folds (shawl/veil) without blooming silhouette
    fg_raw = ndimage.binary_closing(fg_raw, iterations=3)
    fg_labeled, n_fg = ndimage.label(fg_raw)
    if n_fg > 0:
        sizes = ndimage.sum(fg_raw, fg_labeled, range(1, n_fg + 1))
        main_label = int(np.argmax(sizes)) + 1
        keep_mask = np.zeros((h, w), dtype=bool)
        for lbl_idx, sz in enumerate(sizes, start=1):
            if lbl_idx == main_label or sz > (h * w * 0.0025):
                keep_mask |= (fg_labeled == lbl_idx)
        bg_mask = ~keep_mask

    # Fill tiny enclosed orange holes *strictly* if they're near the peacock feather/crown gap? No, actually
    # remove enclosed holes between crown & veil or under arm by checking their color vs bg_model
    # Only punch out enclosed pockets that clearly match deep orange background AND lie in top/side outer zones
    inner_orange = (
        ~bg_mask
        & (chroma_dist < 0.048)
        & (rgb_dist < 42)
        & is_orange_hue
        & (yn < 0.65)
        & ((xn < 0.34) | (xn > 0.72) | (yn < 0.19))
    )
    # Only punch out reasonably sized gaps (not golden jewelry highlights!)
    in_lab, n_in = ndimage.label(inner_orange)
    if n_in > 0:
        in_sizes = ndimage.sum(inner_orange, in_lab, range(1, n_in + 1))
        for idx, sz in enumerate(in_sizes, start=1):
            if sz > 180:
                bg_mask |= (in_lab == idx)

    # Smooth silhouette boundary (anti-aliased soft alpha, zero jagged stair-steps)
    fg_mask = ~bg_mask
    dist_in = ndimage.distance_transform_edt(fg_mask)
    dist_out = ndimage.distance_transform_edt(bg_mask)

    # Core foreground alpha ramps smoothly from 0 at 1.5px outside to 1 at 3.5px inside
    alpha = np.clip((dist_in - dist_out + 1.2) / 5.5, 0.0, 1.0)
    # Further soften ONLY within the 12px transition band using chroma distance so translucent veil/rays fade smoothly
    edge_band = (dist_in < 14.0) & fg_mask
    soft_color = np.clip((chroma_dist - 0.042) / 0.075, 0.0, 1.0)
    # Blend geometric edge + color softness carefully on warm edges (veil/halo)
    warm_edge = edge_band & (r > b * 1.35) & (g < r * 0.92)
    alpha = np.where(warm_edge, np.minimum(alpha, 0.35 + 0.65 * soft_color), alpha)
    alpha = ndimage.gaussian_filter(alpha, sigma=1.15)
    # Re-ensure interior > 18px inside stays 100% solid opaque!
    alpha = np.where(dist_in > 18.0, 1.0, alpha)
    # Ensure far background > 6px outside stays 0%
    alpha = np.where(dist_out > 6.0, 0.0, alpha)

    # Gentle bottom fade (last 13% height) and subtle left/right lower corner vignette fade
    # so the garment melts effortlessly into #fdf8f2 / #160e0a with zero rectangular cutoff
    fade_start = 0.81
    bottom_fade = np.clip((1.0 - yn) / (1.0 - fade_start), 0.0, 1.0)
    bottom_fade = bottom_fade * bottom_fade * (3.0 - 2.0 * bottom_fade)  # smoothstep
    alpha *= bottom_fade

    # Very subtle bottom-side fade for flowing dupatta/dhoti reaching side edges
    side_zone = np.clip((yn - 0.62) / 0.38, 0.0, 1.0)
    edge_x = np.minimum(xn, 1.0 - xn)
    side_fade = np.clip(edge_x / 0.09, 0.0, 1.0)
    side_fade = side_fade * side_fade * (3.0 - 2.0 * side_fade)
    alpha *= (1.0 - side_zone * (1.0 - side_fade))

    # Color despill on semi-transparent / outer orange-fringed pixels to kill orange halo!
    clean_rgb = rgb.copy()
    fringe = (alpha > 0.01) & (alpha < 0.97)
    # Estimate true foreground RGB near edge by unmixing orange background
    safe_a = np.maximum(alpha[..., None], 0.22)
    unmixed = np.clip((rgb - (1.0 - alpha[..., None]) * bg_model) / safe_a, 0.0, 255.0)
    # Also gently neutralize excess red-orange chroma inside the outermost 6px halo
    outer_warm = fringe & (r > b * 1.45) & (dist_in < 10.0)
    # Pull toward warm ivory-gold neutral rather than neon orange
    lum = 0.299 * r + 0.587 * g + 0.114 * b
    despilled = np.stack([
        np.minimum(unmixed[..., 0], lum * 1.08 + 18.0),
        np.minimum(unmixed[..., 1], lum * 1.04 + 14.0),
        np.maximum(unmixed[..., 2], lum * 0.78),
    ], axis=-1)
    mix = np.clip((1.0 - alpha[..., None]) * 0.95, 0.0, 0.85)
    clean_rgb = np.where(outer_warm[..., None], clean_rgb * (1.0 - mix) + despilled * mix, clean_rgb)

    # Zero out RGB in fully transparent pixels to save bytes & prevent fringe bilinear filtering
    clean_rgb = np.where((alpha > 0.004)[..., None], clean_rgb, 0.0)

    rgba = np.dstack([np.clip(clean_rgb, 0, 255).astype(np.uint8), np.clip(alpha * 255.0, 0, 255).astype(np.uint8)])

    # Tightly trim excessive empty horizontal/top padding while preserving balanced framing
    ys_nz, xs_nz = np.where(rgba[..., 3] > 6)
    pad = int(w * 0.03)
    y0 = max(0, int(ys_nz.min()) - pad)
    y1 = h  # keep bottom fade to exact bottom edge
    x0 = max(0, int(xs_nz.min()) - pad)
    x1 = min(w, int(xs_nz.max()) + pad)
    rgba = rgba[y0:y1, x0:x1]

    return rgba


def composite_on(rgba: np.ndarray, bg_rgb: np.ndarray, dark_glow: bool = False) -> Image.Image:
    rgb = rgba[..., :3].astype(np.float32)
    a = rgba[..., 3:4].astype(np.float32) / 255.0
    h, w, _ = rgb.shape
    bg = np.broadcast_to(bg_rgb, (h, w, 3)).copy()
    if dark_glow:
        # Subtle radial warm sanctuary glow (#2a1810) strictly centered behind figures, fading cleanly to #160e0a
        yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
        d = np.sqrt(((xx / w - 0.5) / 0.42) ** 2 + ((yy / h - 0.42) / 0.44) ** 2)
        glow = np.exp(-d * d * 2.2)[..., None] * 0.55
        glow_col = np.array([0x3A, 0x20, 0x12], dtype=np.float32)
        bg = bg * (1.0 - glow) + glow_col * glow
        # Force border pixels strictly to exact #160e0a for 100% seamless blend!
        edge_d = np.minimum.reduce([xx / w, (w - 1 - xx) / w, yy / h, (h - 1 - yy) / h])
        border_w = np.clip(edge_d / 0.10, 0.0, 1.0)[..., None]
        bg = bg_rgb * (1.0 - border_w) + bg * border_w
    out = rgb * a + bg * (1.0 - a)
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), mode="RGB")


def main():
    repo_root = pathlib.Path(__file__).resolve().parent.parent
    candidates = [
        repo_root / "assets/wallpapers/shriradhakrishna-anveshaka-agni-wallpaper.webp",
        repo_root / "assets/wallpapers/shriradhakrishna-anveshaka-wallpaper.webp",
        repo_root / "android/app/src/main/res/drawable-nodpi/default_agni_wallpaper.webp",
    ]
    src = next((c for c in candidates if c.exists()), candidates[0])
    if len(sys.argv) > 1:
        src = pathlib.Path(sys.argv[1])
    out_dir = repo_root / "assets/wallpapers"
    if len(sys.argv) > 2:
        out_dir = pathlib.Path(sys.argv[2])
    out_dir.mkdir(parents=True, exist_ok=True)

    print(f"[artwork] Processing {src} ...")
    rgba = build_alpha_and_despill(src, out_max_side=1200)
    trans_img = Image.fromarray(rgba, mode="RGBA")
    light_img = composite_on(rgba, LIGHT_BG, dark_glow=False)
    dark_img = composite_on(rgba, DARK_BG, dark_glow=True)

    trans_img.save(out_dir / "shriradhakrishna_transparent.png", optimize=True)
    light_img.save(out_dir / "shriradhakrishna_light.png", optimize=True)
    light_img.save(out_dir / "shriradhakrishna_light.webp", "WEBP", quality=88, method=6)
    dark_img.save(out_dir / "shriradhakrishna_dark.png", optimize=True)
    dark_img.save(out_dir / "shriradhakrishna_dark.webp", "WEBP", quality=88, method=6)

    print(f"[artwork] Saved outputs to {out_dir} ({trans_img.size})")


if __name__ == "__main__":
    main()
