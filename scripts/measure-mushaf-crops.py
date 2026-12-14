#!/usr/bin/env python3
"""Reproduce the per-page crop asset for the IslamWeb Madinah Hafs edition.

Usage: python scripts/measure-mushaf-crops.py quran.pdf app/src/main/assets/mushaf-crops.txt
Requires PyMuPDF and NumPy. Keep the uncropped source PDF on devices.
"""
import argparse
import hashlib
from pathlib import Path
import numpy as np
import pymupdf

EXPECTED_SHA = 'f66dc0ebc88b172f7167019b86723def155b8f82ba92024413513417ce935622'


def spans(mask):
    edges = np.flatnonzero(np.diff(np.r_[False, mask, False]))
    return list(zip(edges[::2], edges[1::2]))


def bounds(rgb, page):
    h, w, _ = rgb.shape
    r, g, b = rgb.astype(np.int16).transpose(2, 0, 1)
    if page <= 2:
        # The ornate opening pages have a curved surround, not four straight rails.
        # In the central panel measure the complete ink block, including the surah title.
        # The central inset contains all the title and verse marks. Find its
        # neutral dark strokes (the surround is green), then pad the result.
        mask = (r < 135) & (g < 150) & (b < 135) & (g-r < 13)
        y1, y2, x1, x2 = round(h*.267), round(h*.692), round(w*.239), round(w*.763)
        y, x = np.where(mask[y1:y2, x1:x2])
        assert len(x) > 100, page
        return min(x1+x.min()-4, round(w*.254)), y1+y.min()-4, max(x1+x.max()+5, round(w*.746)), y1+y.max()+5
    green = (g-r > 14) & (g-b > 7) & (r < 210)
    vertical = spans(green[round(h*.20):round(h*.76)].mean(0) > .38)
    rails = [s for s in vertical if s[1]-s[0] >= w*.019]
    assert len(rails) == 2, (page, rails)
    left, right = rails[0][1], rails[1][0]
    horizontal = spans(green[:,left+16:right-16].mean(1) > .38)
    assert len(horizontal) >= 2 and .09*h <= horizontal[0][1] <= .15*h and .85*h <= horizontal[-1][0] <= .92*h, page
    top, bottom = horizontal[0][1], horizontal[-1][0]
    assert right-left > .65*w and bottom-top > .70*h, page
    return left+1, top+1, right-1, bottom-1


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('pdf', type=Path)
    parser.add_argument('out', type=Path)
    args = parser.parse_args()
    assert hashlib.sha256(args.pdf.read_bytes()).hexdigest() == EXPECTED_SHA, 'Unrecognized source PDF'
    pdf = pymupdf.open(args.pdf)
    assert len(pdf) == 604
    rows = []
    for page, source in enumerate(pdf, 1):
        pm = source.get_pixmap()
        rgb = np.frombuffer(pm.samples, np.uint8).reshape(pm.height, pm.width, 3)
        box = bounds(rgb, page)
        rows.append(' '.join(f'{n/d:.7f}' for n, d in zip(box, [pm.width,pm.height]*2)))
    args.out.write_text('\n'.join(rows)+'\n')


if __name__ == '__main__':
    main()
