#!/usr/bin/env python3
"""
clean_edges.py - clean up edge artifacts left by manual background removal.

Typical input: an RGBA PNG whose subject (e.g. an orange-red car) is opaque and
whose background is transparent, but the outline has:
  * white/light fringe & specks ("白点") from the cut-out,
  * hard color jumps (颜色突变) where semi-transparent edge pixels still carry
    the old background color,
  * a crunchy / aliased alpha boundary.

Pipeline:
  1. Color decontamination (defringe): replace every edge pixel's RGB with the
     nearest *non-white opaque* subject color, so the fringe stops being
     white/gray and the edge color becomes continuous. Applied to semi-transparent
     pixels and to near-white pixels inside a thin edge band, so interior
     highlights are preserved.
  2. Isolated-speck removal: drop small opaque blobs not connected to the subject.
  3. Hole filling: fill tiny transparent holes enclosed by the subject.
  4. Alpha cleanup: light Gaussian + threshold -> clean, anti-aliased outline.

Only pixel statistics are computed; the image is never visually inspected.

Usage:
    python3 clean_edges.py [src] [dst] [--white-thresh 200] [--defringe-radius 4]
                           [--alpha-sigma 0.8] [--alpha-low 10] [--alpha-high 210]
                           [--min-speck-px 8] [--max-hole-px 32] [--no-fill-holes]
Defaults: src=fav.png  dst=fav_clean.png
"""
import argparse
import sys

import numpy as np
from PIL import Image
from scipy import ndimage


def clean_edges(src, dst, *, white_thresh=200, defringe_radius=4,
                alpha_sigma=0.8, alpha_low=10, alpha_high=210,
                min_speck_px=8, max_hole_px=32, fill_holes=True):
    im = Image.open(src).convert("RGBA")
    arr = np.array(im)
    rgb = arr[..., :3].astype(np.float32)
    alpha = arr[..., 3].astype(np.float32)

    opaque = alpha >= 250                      # solid subject
    semi = (alpha > 0) & (alpha < 250)         # anti-alias / fringe band
    # "white" = all channels bright (cut-out artifact); an orange-red car won't match.
    white = rgb.min(axis=2) > white_thresh
    opaque_nonwhite = opaque & ~white

    stats = {}

    # --- nearest non-white opaque color for every pixel (the "fill" color) ---
    if opaque_nonwhite.any():
        _, idx = ndimage.distance_transform_edt(~opaque_nonwhite, return_indices=True)
        filled = rgb[idx[0], idx[1]]
    else:
        filled = rgb

    # --- 1) defringe / decontaminate -----------------------------------------
    # edge band of the solid subject (within defringe_radius of the boundary)
    dist_interior = ndimage.distance_transform_edt(opaque)
    edge_zone = (dist_interior <= defringe_radius) & opaque
    artifact = white & (alpha > 0) & (edge_zone | semi)   # white specks/fringe at the edge
    decontam = semi | artifact                            # AA edges + white artifacts
    n_decontam = int(decontam.sum())
    rgb = np.where(decontam[..., None], filled, rgb)

    # --- 2) drop isolated opaque specks (not connected to the main subject) --
    labels, n = ndimage.label(opaque)
    n_speck = 0
    if n > 1:
        sizes = ndimage.sum(np.ones_like(labels), labels, index=range(1, n + 1))
        largest = 1 + int(np.argmax(sizes))
        keep = np.zeros(n + 1, bool)
        keep[1:] = sizes >= min_speck_px
        keep[largest] = True                       # never drop the biggest blob
        speck = opaque & ~keep[labels]
        n_speck = int(speck.sum())
        alpha[speck] = 0
        opaque = opaque & ~speck

    # --- 3) fill tiny enclosed transparent holes -----------------------------
    n_holes = 0
    if fill_holes:
        filled_mask = ndimage.binary_fill_holes(opaque)
        holes = filled_mask & ~opaque
        if holes.any():
            lab, nh = ndimage.label(holes)
            if nh:
                hsizes = ndimage.sum(np.ones_like(lab), lab, index=range(1, nh + 1))
                small = np.zeros(nh + 1, bool)
                small[1:] = hsizes <= max_hole_px
                fill = small[lab] & holes
                n_holes = int(fill.sum())
                rgb = np.where(fill[..., None], filled, rgb)
                alpha[fill] = 255
                opaque = opaque | fill

    # --- 4) smooth + threshold alpha for a clean anti-aliased outline -------
    a = ndimage.gaussian_filter(alpha, sigma=alpha_sigma)
    alpha_out = np.where(a < alpha_low, 0.0,
                         np.where(a > alpha_high, 255.0, a)).astype(np.uint8)
    rgb_u = np.clip(rgb, 0, 255).astype(np.uint8)

    out = np.dstack([rgb_u, alpha_out])
    Image.fromarray(out, "RGBA").save(dst)

    stats.update(
        size=tuple(im.size),
        decontaminated_px=n_decontam,
        white_artifact_px=int(artifact.sum()),
        specks_dropped_px=n_speck,
        holes_filled_px=n_holes,
        opaque_after=int((alpha_out >= 250).sum()),
        semi_after=int(((alpha_out > 0) & (alpha_out < 250)).sum()),
    )
    return stats


def main():
    p = argparse.ArgumentParser(description=__doc__,
                                formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("src", nargs="?", default="fav.png")
    p.add_argument("dst", nargs="?", default="fav_clean.png")
    p.add_argument("--white-thresh", type=int, default=200,
                   help="R=G=B above this counts as 'white' artifact (default 200).")
    p.add_argument("--defringe-radius", type=int, default=4,
                   help="edge band width (px) checked for white specks (default 4).")
    p.add_argument("--alpha-sigma", type=float, default=0.8,
                   help="Gaussian sigma for alpha smoothing (default 0.8).")
    p.add_argument("--alpha-low", type=int, default=10,
                   help="alpha below this -> fully transparent (default 10).")
    p.add_argument("--alpha-high", type=int, default=210,
                   help="alpha above this -> fully opaque (default 210).")
    p.add_argument("--min-speck-px", type=int, default=8,
                   help="opaque blobs smaller than this (not the main subject) are dropped (default 8).")
    p.add_argument("--max-hole-px", type=int, default=32,
                   help="enclosed transparent holes up to this size are filled (default 32).")
    p.add_argument("--no-fill-holes", action="store_true")
    args = p.parse_args()

    s = clean_edges(args.src, args.dst,
                    white_thresh=args.white_thresh,
                    defringe_radius=args.defringe_radius,
                    alpha_sigma=args.alpha_sigma,
                    alpha_low=args.alpha_low,
                    alpha_high=args.alpha_high,
                    min_speck_px=args.min_speck_px,
                    max_hole_px=args.max_hole_px,
                    fill_holes=not args.no_fill_holes)
    print(f"{args.src} -> {args.dst}")
    for k, v in s.items():
        print(f"  {k}: {v}")


if __name__ == "__main__":
    sys.exit(main())
