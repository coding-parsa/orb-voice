#!/usr/bin/env python3
"""Generates Orb's logo, wordmark and README mockups as SVG + PNG.

The phone images are hand-built vector mockups of the Jetpack Compose UI, not
device screenshots (no Android device or emulator was attached while building
v0.1.0). Outputs:

  assets/logo.svg, assets/logo.png                 512 px app mark
  assets/wordmark.svg, assets/wordmark.png         README header banner
  assets/mockups/<name>.svg, .png                  390x844 dp screens at 2x

Requirements: Python 3 + Pillow (text measurement), rsvg-convert, and the
Outfit typeface installed for fontconfig (or pass ORB_FONT_DIR).
Usage: python3 scripts/gen-assets.py
"""
from __future__ import annotations

import html
import os
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FONT_DIR = Path(os.environ.get("ORB_FONT_DIR", ROOT / "app/src/main/res/font"))
OUT = ROOT / "assets"
MOCKUPS = OUT / "mockups"

from PIL import ImageFont  # noqa: E402

WEIGHT_FILE = {
    400: "outfit_regular.ttf",
    500: "outfit_medium.ttf",
    600: "outfit_semibold.ttf",
    700: "outfit_bold.ttf",
}
_font_cache: dict[tuple[int, int], ImageFont.FreeTypeFont] = {}
_len_cache: dict[tuple[str, int, int], float] = {}


def text_width(text: str, size: float, weight: int = 400) -> float:
    key = (text, int(round(size * 10)), weight)
    if key not in _len_cache:
        fk = (weight, int(round(size * 4)))
        if fk not in _font_cache:
            _font_cache[fk] = ImageFont.truetype(str(FONT_DIR / WEIGHT_FILE[weight]), fk[1])
        _len_cache[key] = _font_cache[fk].getlength(text) / 4.0
    return _len_cache[key]


def wrap(text: str, max_width: float, size: float, weight: int = 400) -> list[str]:
    words, lines, cur = text.split(), [], ""
    for w in words:
        trial = w if not cur else cur + " " + w
        if text_width(trial, size, weight) <= max_width or not cur:
            cur = trial
        else:
            lines.append(cur)
            cur = w
    if cur:
        lines.append(cur)
    return lines


def esc(s: str) -> str:
    return html.escape(s, quote=True)


def f(v: float) -> str:
    s = f"{v:.2f}".rstrip("0").rstrip(".")
    return s if s not in ("-0", "") else "0"


# ---- palette (mirrors ui/theme/OrbTheme.kt) ---------------------------------

DARK = dict(
    dark=True,
    bg="#120E1B", on_bg="#F4EEF7",
    surface="#1A1426", on_surface="#F4EEF7",
    surface_variant="#292135", on_surface_variant="#CCBFDA",
    container_low="#161120", container="#1C1629", container_high="#241C33", container_highest="#2C233D",
    lowest="#0D0915",
    outline="#4D4360", outline_variant="#322942",
    primary="#FF8FB4", on_primary="#610A32",
    primary_container="#7E1B4B", on_primary_container="#FFD9E5",
    secondary_container="#3E2670", on_secondary_container="#EDE2FF",
    tertiary_container="#7A3000", on_tertiary_container="#FFDBCA",
    error="#FFB4AB", on_error="#690005",
    error_container="#93000A", on_error_container="#FFDAD6",
    ink="#120E1B", porcelain="#FFF8F4",
)
LIGHT = dict(
    dark=False,
    bg="#FFF8F4", on_bg="#231A24",
    surface="#FFFCFA", on_surface="#231A24",
    surface_variant="#F4E9E2", on_surface_variant="#6C5D6B",
    container_low="#FFF7F2", container="#FBF1EB", container_high="#F6EAE3", container_highest="#F0E3DC",
    lowest="#FFFFFF",
    outline="#D8C7C0", outline_variant="#EFE1DA",
    primary="#D6336C", on_primary="#FFFFFF",
    primary_container="#FFDDE8", on_primary_container="#5C0A2C",
    secondary_container="#EDE2FF", on_secondary_container="#2B0F4D",
    tertiary_container="#FFE0D1", on_tertiary_container="#4A1500",
    error="#B3261E", on_error="#FFFFFF",
    error_container="#FFDAD6", on_error_container="#410002",
    ink="#120E1B", porcelain="#FFF8F4",
)

ICONS = {
    "Settings": "M19.14,12.94c0.04,-0.3 0.06,-0.61 0.06,-0.94c0,-0.32 -0.02,-0.64 -0.07,-0.94l2.03,-1.58c0.18,-0.14 0.23,-0.41 0.12,-0.61l-1.92,-3.32c-0.12,-0.22 -0.37,-0.29 -0.59,-0.22l-2.39,0.96c-0.5,-0.38 -1.03,-0.7 -1.62,-0.94L14.4,2.81c-0.04,-0.24 -0.24,-0.41 -0.48,-0.41h-3.84c-0.24,0 -0.43,0.17 -0.47,0.41L9.25,5.35C8.66,5.59 8.12,5.92 7.63,6.29L5.24,5.33c-0.22,-0.08 -0.47,0 -0.59,0.22L2.74,8.87C2.62,9.08 2.66,9.34 2.86,9.48l2.03,1.58C4.84,11.36 4.8,11.69 4.8,12s0.02,0.64 0.07,0.94l-2.03,1.58c-0.18,0.14 -0.23,0.41 -0.12,0.61l1.92,3.32c0.12,0.22 0.37,0.29 0.59,0.22l2.39,-0.96c0.5,0.38 1.03,0.7 1.62,0.94l0.36,2.54c0.05,0.24 0.24,0.41 0.48,0.41h3.84c0.24,0 0.44,-0.17 0.47,-0.41l0.36,-2.54c0.59,-0.24 1.13,-0.56 1.62,-0.94l2.39,0.96c0.22,0.08 0.47,0 0.59,-0.22l1.92,-3.32c0.12,-0.22 0.07,-0.47 -0.12,-0.61L19.14,12.94zM12,15.6c-1.98,0 -3.6,-1.62 -3.6,-3.6s1.62,-3.6 3.6,-3.6s3.6,1.62 3.6,3.6S13.98,15.6 12,15.6z",
    "Check": "M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z",
    "Search": "M15.5,14h-0.79l-0.28,-0.27C15.41,12.59 16,11.11 16,9.5 16,5.91 13.09,3 9.5,3S3,5.91 3,9.5 5.91,16 9.5,16c1.61,0 3.09,-0.59 4.23,-1.57l0.27,0.28v0.79l5,4.99L20.49,19l-4.99,-5zM9.5,14C7.01,14 5,11.99 5,9.5S7.01,5 9.5,5 14,7.01 14,9.5 11.99,14 9.5,14z",
    "Mic": "M12,14c1.66,0 2.99,-1.34 2.99,-3L15,5c0,-1.66 -1.34,-3 -3,-3S9,3.34 9,5v6c0,1.66 1.34,3 3,3zM17.3,11c0,3 -2.54,5.1 -5.3,5.1S6.7,14 6.7,11H5c0,3.41 2.72,6.23 6,6.72V21h2v-3.28c3.28,-0.48 6,-3.3 6,-6.72h-1.7z",
    "Info": "M11,7h2v2h-2zM11,11h2v6h-2zM12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8 8,3.59 8,8 -3.59,8 -8,8z",
    "Warning": "M1,21h22L12,2 1,21zM13,18h-2v-2h2v2zM13,14h-2v-4h2v4z",
    "Download": "M19,9h-4V3H9v6H5l7,7 7,-7zM5,18v2h14v-2H5z",
    "Keyboard": "M20,5H4c-1.1,0 -1.99,0.9 -1.99,2L2,17c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V7c0,-1.1 -0.9,-2 -2,-2zM11,8h2v2h-2V8zM11,11h2v2h-2v-2zM8,8h2v2H8V8zM8,11h2v2H8v-2zM7,13H5v-2h2v2zM7,10H5V8h2v2zM16,15H8v-2h8v2zM16,11h-2v-2h2v2zM19,13h-2v-2h2v2zM19,10h-2V8h2v2z",
    "Layers": "M11.99,18.54l-7.37,-5.73L3,14.07l9,7 9,-7 -1.63,-1.27 -7.38,5.74zM12,16l7.36,-5.73L21,9l-9,-7 -9,7 1.63,1.27L12,16z",
    "Home": "M10,20v-6h4v6h5v-8h3L12,3 2,12h3v8z",
    "Pin": "M16,9V4l1,0c0.55,0 1,-0.45 1,-1s-0.45,-1 -1,-1H7C6.45,2 6,2.45 6,3s0.45,1 1,1l1,0v5c0,1.66 -1.34,3 -3,3v2h5.97v7l1,1 1,-1v-7H19v-2c-1.66,0 -3,-1.34 -3,-3z",
    "Shield": "M12,1L3,5v6c0,5.55 3.84,10.74 9,12 5.16,-1.26 9,-6.45 9,-12V5l-9,-4zM10,17l-4,-4 1.41,-1.41L10,14.17l6.59,-6.59L18,9l-8,8z",
    "Timer": "M15,1H9v2h6V1zM11,14h2V8h-2v6zM19.03,7.39l1.42,-1.42c-0.43,-0.51 -0.9,-0.99 -1.41,-1.41l-1.42,1.42C16.07,4.74 14.12,4 12,4c-4.97,0 -9,4.03 -9,9s4.02,9 9,9 9,-4.03 9,-9c0,-2.12 -0.74,-4.07 -1.97,-5.61zM12,20c-3.87,0 -7,-3.13 -7,-7s3.13,-7 7,-7 7,3.13 7,7 -3.13,7 -7,7z",
}


class Canvas:
    def __init__(self, w: float, h: float):
        self.w, self.h = w, h
        self.defs: list[str] = []
        self.body: list[str] = []
        self.n = 0

    def uid(self, p: str) -> str:
        self.n += 1
        return f"{p}{self.n}"

    def add(self, s: str) -> None:
        self.body.append(s)

    # primitives
    def rect(self, x, y, w, h, rx=0, fill="none", stroke=None, sw=1, opacity=None, extra=""):
        s = f'<rect x="{f(x)}" y="{f(y)}" width="{f(w)}" height="{f(h)}"'
        if rx:
            s += f' rx="{f(rx)}"'
        s += f' fill="{fill}"'
        if stroke:
            s += f' stroke="{stroke}" stroke-width="{f(sw)}"'
        if opacity is not None:
            s += f' opacity="{f(opacity)}"'
        if extra:
            s += " " + extra
        self.add(s + "/>")

    def circle(self, cx, cy, r, fill="none", stroke=None, sw=1, opacity=None):
        s = f'<circle cx="{f(cx)}" cy="{f(cy)}" r="{f(r)}" fill="{fill}"'
        if stroke:
            s += f' stroke="{stroke}" stroke-width="{f(sw)}"'
        if opacity is not None:
            s += f' opacity="{f(opacity)}"'
        self.add(s + "/>")

    def line(self, x1, y1, x2, y2, stroke, sw=1, opacity=None, cap="butt", dash=None):
        s = f'<line x1="{f(x1)}" y1="{f(y1)}" x2="{f(x2)}" y2="{f(y2)}" stroke="{stroke}" stroke-width="{f(sw)}" stroke-linecap="{cap}"'
        if opacity is not None:
            s += f' opacity="{f(opacity)}"'
        if dash:
            s += f' stroke-dasharray="{dash}"'
        self.add(s + "/>")

    def path(self, d, fill="none", stroke=None, sw=1, opacity=None, cap="round", join="round"):
        s = f'<path d="{d}" fill="{fill}"'
        if stroke:
            s += f' stroke="{stroke}" stroke-width="{f(sw)}" stroke-linecap="{cap}" stroke-linejoin="{join}"'
        if opacity is not None:
            s += f' opacity="{f(opacity)}"'
        self.add(s + "/>")

    def text(self, x, y, txt, size=14, weight=400, fill="#FFFFFF", anchor="start", opacity=None, ls=None):
        s = f'<text x="{f(x)}" y="{f(y)}" font-family="Outfit" font-size="{f(size)}" font-weight="{weight}" fill="{fill}" text-anchor="{anchor}"'
        if opacity is not None:
            s += f' opacity="{f(opacity)}"'
        if ls is not None:
            s += f' letter-spacing="{f(ls)}"'
        self.add(s + f' xml:space="preserve">{esc(txt)}</text>')

    def wrapped(self, x, y, txt, max_w, size=13, weight=400, fill="#FFFFFF", lh=None, opacity=None, anchor="start") -> float:
        lh = lh or size * 1.45
        lines = wrap(txt, max_w, size, weight)
        for i, ln in enumerate(lines):
            self.text(x, y + i * lh, ln, size, weight, fill, anchor=anchor, opacity=opacity)
        return y + len(lines) * lh

    def icon(self, name, x, y, size, fill, opacity=None):
        self.path(ICONS[name], fill=fill, opacity=opacity)
        # patch transform: redo cleanly
        self.body.pop()
        s = f'<path d="{ICONS[name]}" fill="{fill}" transform="translate({f(x)},{f(y)}) scale({f(size / 24.0)})"'
        if opacity is not None:
            s += f' opacity="{f(opacity)}"'
        self.add(s + "/>")

    def icon_c(self, name, cx, cy, size, fill, opacity=None):
        self.icon(name, cx - size / 2, cy - size / 2, size, fill, opacity)

    # orb mark (matches OrbVisuals.OrbMark: sphere + gloss + rim + mic glyph)
    def orb_mark(self, cx, cy, r, glow=True, glyph=True, arcs=False):
        gg, sg, lg, hl = self.uid("gg"), self.uid("sg"), self.uid("lg"), self.uid("hl")
        self.defs.append(
            f'<radialGradient id="{gg}" cx="0.5" cy="0.5" r="0.5">'
            f'<stop offset="0" stop-color="#FF4D8D" stop-opacity="0.35"/><stop offset="1" stop-color="#FF4D8D" stop-opacity="0"/>'
            f'</radialGradient>'
        )
        self.defs.append(
            f'<radialGradient id="{sg}" gradientUnits="userSpaceOnUse" cx="{f(cx - r * 0.34)}" cy="{f(cy - r * 0.4)}" r="{f(r * 1.85)}">'
            f'<stop offset="0" stop-color="#FFC08A"/><stop offset="0.33" stop-color="#FF8A5B"/>'
            f'<stop offset="0.66" stop-color="#FF4D8D"/><stop offset="1" stop-color="#7C5CFF"/>'
            f'</radialGradient>'
        )
        self.defs.append(
            f'<linearGradient id="{lg}" gradientUnits="userSpaceOnUse" x1="{f(cx - r)}" y1="{f(cy - r)}" x2="{f(cx + r)}" y2="{f(cy + r)}">'
            f'<stop offset="0" stop-color="#FFFFFF" stop-opacity="0.55"/><stop offset="0.5" stop-color="#FFFFFF" stop-opacity="0"/>'
            f'<stop offset="1" stop-color="#000000" stop-opacity="0.18"/>'
            f'</linearGradient>'
        )
        if glow:
            self.circle(cx, cy, r * 1.28, fill=f"url(#{gg})")
        if arcs:
            self._voice_arcs(cx, cy, r)
        self.circle(cx, cy, r, fill=f"url(#{sg})")
        self.circle(cx - r * 0.32, cy - r * 0.4, r * 0.3, fill="#FFFFFF", opacity=0.22)
        self.circle(cx, cy, r, stroke=f"url(#{lg})", sw=r * 0.05)
        if glyph:
            w, h = r * 0.36, r * 0.56
            self.rect(cx - w / 2, cy - r * 0.46, w, h, rx=w / 2, fill="#FFFFFF", opacity=0.96)
            er = r * 0.34
            self.path(
                f"M {f(cx - er)},{f(cy + r * 0.08)} A {f(er)},{f(er)} 0 0 0 {f(cx + er)},{f(cy + r * 0.08)}",
                stroke="#FFFFFF", sw=r * 0.09, opacity=0.96,
            )
            self.line(cx, cy + r * 0.42, cx, cy + r * 0.6, "#FFFFFF", r * 0.09, opacity=0.96, cap="round")

    def _voice_arcs(self, cx, cy, r):
        def arc(radius, a0, a1):
            import math

            x0, y0 = cx + radius * math.cos(math.radians(a0)), cy + radius * math.sin(math.radians(a0))
            x1, y1 = cx + radius * math.cos(math.radians(a1)), cy + radius * math.sin(math.radians(a1))
            return f"M {f(x0)},{f(y0)} A {f(radius)},{f(radius)} 0 0 1 {f(x1)},{f(y1)}"

        self.path(arc(r * 1.44, -32, 32), stroke="#FFC08A", sw=r * 0.12, opacity=0.85)
        self.path(arc(r * 1.78, -20, 20), stroke="#FF7FA6", sw=r * 0.095, opacity=0.45)
        self.path(arc(r * 1.44, 148, 212), stroke="#FFC08A", sw=r * 0.12, opacity=0.6)

    def render_svg(self) -> str:
        return (
            f'<svg xmlns="http://www.w3.org/2000/svg" width="{f(self.w)}" height="{f(self.h)}" '
            f'viewBox="0 0 {f(self.w)} {f(self.h)}">\n<defs>\n' + "\n".join(self.defs) + "\n</defs>\n"
            + "\n".join(self.body) + "\n</svg>\n"
        )


def radial_glow(c: Canvas, cid: str, stops: list[tuple[float, str, float]]):
    c.defs.append(
        f'<radialGradient id="{cid}" cx="0.5" cy="0.5" r="0.5">'
        + "".join(f'<stop offset="{o}" stop-color="{col}" stop-opacity="{a}"/>' for o, col, a in stops)
        + "</radialGradient>"
    )


def badge(c: Canvas, x, y, short, p, size=34, highlighted=False):
    if highlighted:
        fill, fg, stroke = p["primary_container"], p["on_primary_container"], p["primary"]
    else:
        fill, fg, stroke = p["surface_variant"], p["on_surface"], None
    c.rect(x, y, size, size, rx=size * 0.32, fill=fill, stroke=stroke, sw=1)
    c.text(x + size / 2, y + size / 2 + 4.2, short, 11.5, 600, fg, anchor="middle")


def pill(c: Canvas, x, y, label, bg, fg, icon=None, size=10.5, h=23, pad=10):
    tw = text_width(label, size, 500)
    iw = 15 if icon else 0
    w = tw + pad * 2 + iw
    c.rect(x, y, w, h, rx=h / 2, fill=bg)
    tx = x + pad
    if icon:
        c.icon(icon, tx, y + (h - 11) / 2, 11, fg)
        tx += iw
    c.text(tx, y + h / 2 + size * 0.36, label, size, 500, fg)
    return w


def orb_button(c: Canvas, cx, cy, r, p, phase="idle", level=1.0):
    """Big round microphone orb on the keyboard (OrbVisuals.OrbMicButton)."""
    if phase == "recording":
        hid = c.uid("halo")
        radial_glow(c, hid, [(0, "#FF4D8D", 0.42), (1, "#FF4D8D", 0.0)])
        c.circle(cx, cy, r * 1.56, fill=f"url(#{hid})")
        # voice arcs, level-reactive
        import math

        sweep = 34 + 34 * level
        for center in (180.0, 0.0):
            a0, a1 = math.radians(center - sweep / 2), math.radians(center + sweep / 2)
            rr = r + 8
            x0, y0 = cx + rr * math.cos(a0), cy + rr * math.sin(a0)
            x1, y1 = cx + rr * math.cos(a1), cy + rr * math.sin(a1)
            c.path(f"M {f(x0)},{f(y0)} A {f(rr)},{f(rr)} 0 0 1 {f(x1)},{f(y1)}", stroke="#FF8A5B", sw=3, opacity=0.8)
    sg, lg = c.uid("sph"), c.uid("rim")
    c.defs.append(
        f'<radialGradient id="{sg}" gradientUnits="userSpaceOnUse" cx="{f(cx - r * 0.34)}" cy="{f(cy - r * 0.4)}" r="{f(r * 1.9)}">'
        f'<stop offset="0" stop-color="#FFC08A"/><stop offset="0.33" stop-color="#FF8A5B"/>'
        f'<stop offset="0.66" stop-color="#FF4D8D"/><stop offset="1" stop-color="#7C5CFF"/></radialGradient>'
    )
    c.defs.append(
        f'<linearGradient id="{lg}" gradientUnits="userSpaceOnUse" x1="{f(cx - r)}" y1="{f(cy - r)}" x2="{f(cx + r)}" y2="{f(cy + r)}">'
        f'<stop offset="0" stop-color="#FFFFFF" stop-opacity="0.5"/><stop offset="0.5" stop-color="#FFFFFF" stop-opacity="0"/>'
        f'<stop offset="1" stop-color="#000000" stop-opacity="0.2"/></linearGradient>'
    )
    c.circle(cx, cy + r * 0.08, r, fill="#000000", opacity=0.45 if p["dark"] else 0.16)
    c.circle(cx, cy, r, fill=f"url(#{sg})")
    c.circle(cx - r * 0.34, cy - r * 0.4, r * 0.3, fill="#FFFFFF", opacity=0.24)
    c.circle(cx, cy, r, stroke=f"url(#{lg})", sw=max(1.6, r * 0.045))
    if phase == "recording":
        s = r * 0.3
        c.rect(cx - s, cy - s, s * 2, s * 2, rx=s * 0.24, fill="#FFFFFF", opacity=0.96)
    else:
        m = r * 0.42
        c.icon_c("Mic", cx, cy, m, "#FFFFFF", opacity=0.96)


def status_bar(c: Canvas, p: dict):
    fg = p["on_bg"]
    c.text(28, 24, "9:41", 13, 600, fg)
    # signal bars
    for i in range(4):
        h = 3 + i * 2.1
        c.rect(310 + i * 4.3, 26 - h, 2.8, h, rx=0.8, fill=fg, opacity=0.9)
    # wifi
    for rad, op in ((8.5, 0.9), (5.5, 0.9)):
        c.path(f"M {f(335 - rad)},{f(22.5 - 2)} A {f(rad)},{f(rad)} 0 0 1 {f(335 + rad)},{f(22.5 - 2)}", stroke=fg, sw=1.8, opacity=op)
    c.circle(335, 25.5, 1.3, fill=fg, opacity=0.9)
    # battery
    c.rect(346, 15.5, 22, 11, rx=3, stroke=fg, sw=1.2, opacity=0.75)
    c.rect(348.2, 17.7, 15, 6.6, rx=1.5, fill=fg, opacity=0.9)
    c.rect(369, 19, 1.8, 4, rx=0.9, fill=fg, opacity=0.7)


def phone(c: Canvas, p: dict, body_cb):
    """Clips everything to a rounded 390x844 screen and draws the phone chrome."""
    clip = c.uid("scr")
    c.defs.append(f'<clipPath id="{clip}"><rect x="0" y="0" width="390" height="844" rx="44"/></clipPath>')
    c.add(f'<g clip-path="url(#{clip})">')
    c.rect(0, 0, 390, 844, fill=p["bg"])
    status_bar(c, p)
    body_cb(c)
    c.add("</g>")
    c.rect(0.75, 0.75, 388.5, 842.5, rx=43.25, stroke=p["outline"], sw=1.5, opacity=0.55)
    c.rect(139, 831, 112, 4, rx=2, fill=p["on_bg"], opacity=0.35)


def bottom_bar(c: Canvas, p: dict, selected: str):
    c.rect(0, 760, 390, 84, fill=p["surface"])
    c.line(0, 760, 390, 760, p["outline_variant"], 1, opacity=0.65)
    items = [("Home", "Home"), ("Models", "Layers"), ("Settings", "Settings")]
    w = (390 - 28 - 16) / 3
    for i, (label, icon_name) in enumerate(items):
        x = 14 + i * (w + 8)
        y = 770
        sel = label == selected
        if sel:
            c.rect(x, y, w, 40, rx=20, fill=p["primary_container"])
        tint = p["on_primary_container"] if sel else p["on_surface_variant"]
        tw = text_width(label, 14.5, 600 if sel else 500)
        total = 18 + 6 + tw
        sx = x + (w - total) / 2
        c.icon(icon_name, sx, y + 11, 18, tint)
        c.text(sx + 24, y + 25.5, label, 14.5, 600 if sel else 500, tint)


# ---- companion app screens --------------------------------------------------

def icon_bubble(c: Canvas, p: dict, x, y, name, size=34, bg=None, fg=None):
    bg = bg or p["secondary_container"]
    fg = fg or p["on_secondary_container"]
    c.circle(x + size / 2, y + size / 2, size / 2, fill=bg)
    c.icon_c(name, x + size / 2, y + size / 2, size * 0.53, fg)


def home_body(p: dict):
    def body(c: Canvas):
        # brand row
        c.orb_mark(39, 66, 19)
        c.text(67, 65, "Orb", 20, 700, p["on_bg"])
        c.text(67, 80, "Voice keyboard", 11, 500, p["on_surface_variant"])
        pw = text_width("On-device", 10.5, 500) + 20 + 15
        pill(c, 370 - pw, 53, "On-device", p["secondary_container"], p["on_secondary_container"], icon="Shield")
        # hero
        c.rect(20, 101, 14, 3, rx=1.5, fill="#FF8A5B")
        c.text(40, 108, "PRIVATE VOICE TYPING", 10.5, 600, p["primary"], ls=1.2)
        c.text(20, 150, "Speak.", 34, 700, p["on_bg"])
        c.text(20, 187, "It types.", 34, 700, p["on_bg"])
        c.wrapped(20, 212, "A tiny voice keyboard that turns speech into text inside any app, fully on your device. No account, no cloud, no tracking.", 350, 14.5, 400, p["on_surface_variant"], lh=21)
        # engine banner (real UI wraps the copy inside the row's weighted column)
        c.rect(20, 268, 350, 98, rx=26, fill=p["ink"], stroke=p["outline_variant"], sw=1)
        c.circle(70, 317, 32, fill="#FFFFFF", opacity=0.06)
        c.orb_mark(70, 317, 26)
        c.text(116, 306, "Powered by TinyASR", 16, 600, "#FFFFFF")
        c.wrapped(116, 323, "Streaming speech recognition from a ~33 MB pack, running entirely on your phone's CPU.", 240, 11.5, 400, "#FFFFFF", lh=14.5, opacity=0.72)
        # setup card
        top = 382
        c.rect(20, top, 350, 260, rx=24, fill=p["surface"], stroke=p["outline_variant"], sw=1, opacity=1)
        c.text(36, top + 28, "Set up Orb", 16, 600, p["on_surface"])
        c.text(36, top + 44, "4 of 4 ready", 12, 400, p["on_surface_variant"])
        steps = [
            ("Microphone permission", "Allowed. Audio is processed in memory and never saved.", True),
            ("Enable Orb keyboard", "Orb Voice is enabled in system settings.", True),
            ("Switch to Orb keyboard", "Orb Voice is your current keyboard.", True),
            ("Get a voice model", "2 model packs installed.", True),
        ]
        y = top + 56
        for i, (title, sub, done) in enumerate(steps):
            row_h = 52 if i == 0 else 46
            if i > 0:
                c.line(36, y, 354, y, p["outline_variant"], 1, opacity=0.55)
            cy = y + row_h / 2
            c.circle(52, cy, 15, fill=p["primary_container"])
            c.icon_c("Check", 52, cy, 15, p["on_primary_container"])
            c.text(76, cy - 1, title, 14, 600, p["on_surface_variant"])
            if i == 0:
                c.text(76, cy + 11, "Allowed. Audio is processed in memory and", 11.5, 400, p["on_surface_variant"])
                c.text(76, cy + 24, "never saved.", 11.5, 400, p["on_surface_variant"])
            else:
                c.text(76, cy + 13, sub, 11.5, 400, p["on_surface_variant"])
            c.text(354, cy + 4, "Ready", 10.5, 600, p["primary"], anchor="end")
            y += row_h
        # practice card peeking below the fold
        c.rect(20, 656, 350, 200, rx=24, fill=p["surface"], stroke=p["outline_variant"], sw=1)
        icon_bubble(c, p, 36, 672, "Keyboard")
        c.text(80, 686, "Practice field", 16, 600, p["on_surface"])
        c.text(80, 702, "Open any text field, switch to Orb Voice and tap the orb.", 11.5, 400, p["on_surface_variant"])
        c.rect(36, 722, 318, 96, rx=18, fill=p["container_low"], stroke=p["outline_variant"], sw=1)
        c.text(50, 748, "Tap here, switch to Orb Voice, then tap the", 14, 400, p["on_surface_variant"], opacity=0.8)
        c.text(50, 770, "orb and speak…", 14, 400, p["on_surface_variant"], opacity=0.8)
        bottom_bar(c, p, "Home")

    return body


def models_body(p: dict):
    def body(c: Canvas):
        c.rect(20, 54, 14, 3, rx=1.5, fill="#FF8A5B")
        c.text(40, 61, "MODEL LIBRARY", 10.5, 600, p["primary"], ls=1.2)
        c.text(20, 96, "Models", 26, 700, p["on_bg"])
        c.wrapped(20, 118, "38 official TinyASR packs, downloaded on demand and verified on your device. No model is bundled in the app.", 350, 13.5, 400, p["on_surface_variant"], lh=18)
        # stats
        for i, (title, value, icon) in enumerate([
            ("Installed", "1 of 38", "Layers"),
            ("On-device storage", "40.5 MB", "Shield"),
        ]):
            x = 20 + i * 180
            c.rect(x, 152, 170, 64, rx=20, fill=p["surface"], stroke=p["outline_variant"], sw=1)
            c.icon(icon, x + 14, 165, 13.5, p["primary"])
            c.text(x + 33, 175, title, 11, 500, p["on_surface_variant"])
            c.text(x + 14, 202, value, 20, 700, p["on_surface"])
        # search
        c.rect(20, 228, 350, 46, rx=18, fill=p["container_low"], stroke=p["outline_variant"], sw=1)
        c.icon("Search", 34, 242, 18, p["on_surface_variant"])
        c.text(60, 255.5, "Search packs, languages or codes", 13.5, 400, p["on_surface_variant"], opacity=0.82)
        # VAD card
        c.rect(20, 286, 350, 66, rx=22, fill=p["surface"], stroke=p["outline_variant"], sw=1)
        icon_bubble(c, p, 34, 300, "Timer", 38, p["tertiary_container"], p["on_tertiary_container"])
        c.text(86, 312, "Silero voice activity detector · 1.9 MB", 13, 600, p["on_surface"])
        c.text(86, 329, "Ready for offline dictation.", 11.5, 400, p["on_surface_variant"])
        c.icon_c("Check", 346, 319, 20, p["primary"])

        def pack_card(top, name, size_label, shorts, names, summary, state):
            h = 152 if state == "installed" else 130
            c.rect(20, top, 350, h, rx=24, fill=p["surface"], stroke=p["outline_variant"], sw=1)
            c.text(36, top + 26, name, 16, 600, p["on_surface"])
            c.text(354, top + 24, size_label, 14, 600, p["on_surface"], anchor="end")
            c.text(354, top + 38, "download", 10.5, 500, p["on_surface_variant"], anchor="end")
            bx = 36
            for s in shorts:
                badge(c, bx, top + 36, s, p, 34)
                bx += 40
            c.text(36, top + 88, names, 11.5, 400, p["on_surface_variant"])
            if summary:
                c.text(36, top + 104, summary, 11.5, 400, p["on_surface_variant"])
            if state == "installed":
                c.line(36, top + 116, 354, top + 116, p["outline_variant"], 1, opacity=0.55)
                c.icon_c("Check", 44, top + 133, 17, p["primary"])
                c.text(58, top + 138, "Installed", 14, 600, p["primary"])
                c.text(354, top + 138, "Remove", 12.5, 500, p["error"], anchor="end")
            else:
                c.line(36, top + 104, 354, top + 104, p["outline_variant"], 1, opacity=0.55)
                c.text(36, top + 121, "62% · 19.9 MB of 32.3 MB", 11.5, 400, p["on_surface_variant"])
                c.text(354, top + 121, "Cancel", 12.5, 500, p["error"], anchor="end")

        pack_card(364, "English, Russian & Ukrainian", "33.4 MB", ["EN", "RU", "UK"], "English, Russian, Ukrainian", "One shared model for three languages", "installed")
        # downloading card with progress bar
        top = 528
        c.rect(20, top, 350, 134, rx=24, fill=p["surface"], stroke=p["outline_variant"], sw=1)
        c.text(36, top + 26, "French & German", 16, 600, p["on_surface"])
        c.text(354, top + 24, "32.3 MB", 14, 600, p["on_surface"], anchor="end")
        c.text(354, top + 38, "download", 10.5, 500, p["on_surface_variant"], anchor="end")
        badge(c, 36, top + 36, "FR", p)
        badge(c, 76, top + 36, "DE", p)
        c.text(36, top + 88, "French, German", 11.5, 400, p["on_surface_variant"])
        c.line(36, top + 104, 354, top + 104, p["outline_variant"], 1, opacity=0.55)
        c.text(36, top + 121, "62% · 19.9 MB of 32.3 MB", 11.5, 400, p["on_surface_variant"])
        c.text(354, top + 121, "Cancel", 12.5, 500, p["error"], anchor="end")
        pg = c.uid("pg")
        c.defs.append(f'<linearGradient id="{pg}" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#FF8A5B"/><stop offset="0.55" stop-color="#FF4D8D"/><stop offset="1" stop-color="#7C5CFF"/></linearGradient>')
        c.rect(36, top + 132 - 4, 318, 4, rx=2, fill=p["surface_variant"])
        c.rect(36, top + 132 - 4, 318 * 0.62, 4, rx=2, fill=f"url(#{pg})")
        # next card peeking
        top = 674
        c.rect(20, top, 350, 134, rx=24, fill=p["surface"], stroke=p["outline_variant"], sw=1)
        c.text(36, top + 26, "Chinese", 16, 600, p["on_surface"])
        c.text(354, top + 24, "37.2 MB", 14, 600, p["on_surface"], anchor="end")
        c.text(354, top + 38, "download", 10.5, 500, p["on_surface_variant"], anchor="end")
        badge(c, 36, top + 36, "ZH", p)
        badge(c, 76, top + 36, "ZH-T", p)
        c.text(36, top + 88, "Chinese (Simplified), Chinese (Traditional)", 11.5, 400, p["on_surface_variant"])
        bottom_bar(c, p, "Models")

    return body


def settings_body(p: dict):
    def body(c: Canvas):
        c.rect(20, 54, 14, 3, rx=1.5, fill="#FF8A5B")
        c.text(40, 61, "PREFERENCES", 10.5, 600, p["primary"], ls=1.2)
        c.text(20, 96, "Settings", 26, 700, p["on_bg"])
        c.wrapped(20, 118, "Tune how Orb listens, looks and types. Everything is stored only on this device.", 350, 13.5, 400, p["on_surface_variant"], lh=18)

        # Language fan card
        top = 154
        c.rect(20, top, 350, 250, rx=24, fill=p["surface"], stroke=p["outline_variant"], sw=1)
        icon_bubble(c, p, 36, top + 16, "Pin")
        c.text(80, top + 28, "Language fan", 16, 600, p["on_surface"])
        c.text(80, top + 44, "Up to 5 pinned languages · 3 pinned", 11.5, 400, p["on_surface_variant"])
        c.text(354, top + 34, "Browse", 12.5, 500, p["primary"], anchor="end")
        rows = [
            ("EN", "English", "English · en", True),
            ("RU", "Russian", "Русский · ru", False),
            ("UK", "Ukrainian", "Українська · uk", False),
        ]
        y = top + 62
        for short, name, native, active in rows:
            badge(c, 36, y, short, p, 34, highlighted=active)
            c.text(80, y + 13, name, 14, 600, p["on_surface"])
            if active:
                pill(c, 80 + text_width(name, 14, 600) + 7, y - 1, "Active", p["primary_container"], p["on_primary_container"], size=10.5, h=21, pad=8)
            c.text(80, y + 28, native, 11.5, 400, p["on_surface_variant"])
            c.text(354, y + 21, "Unpin", 12.5, 500, p["on_surface_variant"], anchor="end")
            y += 48
        c.wrapped(36, y + 11, "Tap a pinned language to make it the active one for the orb. Removing a model unpins its languages automatically.", 318, 11.5, 400, p["on_surface_variant"], lh=16)

        # Recording card
        top = 418
        c.rect(20, top, 350, 190, rx=24, fill=p["surface"], stroke=p["outline_variant"], sw=1)
        icon_bubble(c, p, 36, top + 16, "Timer")
        c.text(80, top + 28, "Recording", 16, 600, p["on_surface"])
        c.text(80, top + 44, "Dictation stops automatically when you reach the limit.", 11.5, 400, p["on_surface_variant"])
        c.text(36, top + 74, "Auto-stop after", 12.5, 500, p["on_surface_variant"])
        seg_x, seg_y, seg_w, seg_h = 36, top + 84, 318, 38
        c.rect(seg_x, seg_y, seg_w, seg_h, rx=19, fill=p["container_high"])
        opts = [("30 s", False), ("60 s", True), ("120 s", False)]
        ow = (seg_w - 6 - 4) / 3
        for i, (label, sel) in enumerate(opts):
            ox = seg_x + 3 + i * (ow + 2)
            if sel:
                c.rect(ox, seg_y + 3, ow, seg_h - 6, rx=(seg_h - 6) / 2, fill=p["primary"])
            c.text(ox + ow / 2, seg_y + 24, label, 13, 500, p["on_primary"] if sel else p["on_surface_variant"], anchor="middle")
        c.line(36, top + 136, 354, top + 136, p["outline_variant"], 1, opacity=0.55)
        # haptic toggle row
        c.text(36, top + 158, "Haptic feedback", 14, 600, p["on_surface"])
        c.text(36, top + 174, "A gentle buzz when you start, stop or switch language.", 11.5, 400, p["on_surface_variant"])
        c.rect(326, top + 148, 46, 28, rx=14, fill=p["primary"])
        c.circle(358, top + 162, 10.5, fill=p["on_primary"])

        # Appearance card peeking
        top = 622
        c.rect(20, top, 350, 170, rx=24, fill=p["surface"], stroke=p["outline_variant"], sw=1)
        icon_bubble(c, p, 36, top + 16, "Settings")
        c.text(80, top + 28, "Appearance", 16, 600, p["on_surface"])
        c.text(80, top + 44, "The Orb palette: warm coral, magenta and violet.", 11.5, 400, p["on_surface_variant"])
        c.text(36, top + 76, "Theme", 12.5, 500, p["on_surface_variant"])
        seg_x, seg_y, seg_w, seg_h = 36, top + 86, 318, 38
        c.rect(seg_x, seg_y, seg_w, seg_h, rx=19, fill=p["container_high"])
        opts = [("System", True), ("Light", False), ("Dark", False)]
        ow = (seg_w - 6 - 4) / 3
        for i, (label, sel) in enumerate(opts):
            ox = seg_x + 3 + i * (ow + 2)
            if sel:
                c.rect(ox, seg_y + 3, ow, seg_h - 6, rx=(seg_h - 6) / 2, fill=p["primary"])
            c.text(ox + ow / 2, seg_y + 24, label, 13, 500, p["on_primary"] if sel else p["on_surface_variant"], anchor="middle")
        bottom_bar(c, p, "Settings")

    return body


# ---- keyboard (IME) ---------------------------------------------------------

def keyboard_body(p0: dict, mode: str):
    """mode: idle | languages | recording"""
    dark = p0["dark"]

    def body(c: Canvas):
        kb_top = 514
        # host notes app content
        c.text(20, 62, "Notes", 20, 700, p0["on_bg"])
        c.rect(326, 44, 44, 26, rx=13, fill=p0["surface_variant"])
        c.icon("Shield", 340, 51, 12, p0["on_surface_variant"])
        c.text(355, 61, "On", 10.5, 500, p0["on_surface_variant"])
        c.line(0, 78, 390, 78, p0["outline_variant"], 1, opacity=0.6)
        c.text(20, 100, "TODAY · 9:41", 10.5, 600, p0["on_surface_variant"], ls=0.8)
        c.text(20, 130, "Quick note", 23, 700, p0["on_bg"])
        c.text(20, 162, "Remember to call the plumber.", 15.5, 400, p0["on_bg"], opacity=0.9)
        c.text(20, 186, "Then pick up the dry cleaning.", 15.5, 400, p0["on_bg"], opacity=0.9)
        if mode == "recording":
            live = "Hello, this is Orb typing for me."
            c.text(20, 222, live, 15.5, 400, p0["on_bg"])
            # composing underline under the open part
            lw = text_width(live, 15.5, 400)
            c.line(20, 228, 20 + lw, 228, p0["primary"], 1.4, opacity=0.85)
            c.line(22 + lw, 208, 22 + lw, 226, p0["primary"], 2, cap="round")
        else:
            c.text(20, 222, "Tap the orb below and start dictating…", 15.5, 400, p0["on_surface_variant"], opacity=0.65)
            c.line(20, 208, 20, 226, p0["primary"], 2, cap="round")

        # keyboard surface
        kg = c.uid("kbgrad")
        if dark:
            c.defs.append(f'<linearGradient id="{kg}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#161120"/><stop offset="0.55" stop-color="#1A1426"/><stop offset="1" stop-color="#1A1426"/></linearGradient>')
        else:
            c.defs.append(f'<linearGradient id="{kg}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFF7F2"/><stop offset="0.55" stop-color="#FFFCFA"/><stop offset="1" stop-color="#FFFCFA"/></linearGradient>')
        c.rect(0, kb_top, 390, 330, fill=f"url(#{kg})")
        c.line(0, kb_top, 390, kb_top, p0["outline_variant"], 1, opacity=0.7)
        # warm glow under the orb
        glow = c.uid("orbglow")
        if dark:
            radial_glow(c, glow, [(0, "#FF4D8D", 0.22), (0.55, "#FF8A5B", 0.08), (1, "#FF8A5B", 0.0)])
        else:
            radial_glow(c, glow, [(0, "#FF4D8D", 0.15), (0.55, "#FF8A5B", 0.06), (1, "#FF8A5B", 0.0)])
        c.circle(195, 686, 156, fill=f"url(#{glow})")

        if mode == "languages":
            # satellites from SatelliteLayout.compute(count=6, center=(195,172), 390x236, d=46)
            import math

            step, n, r = 26.0, 6, 23.0
            radius = 56 / (2 * math.sin(math.radians(step / 2)))
            entries = [("EN", True), ("RU", False), ("UK", False), ("ES", False), ("FR", False), ("gear", False)]
            for i, (label, selected) in enumerate(entries):
                ang = math.radians(-90 + (i - (n - 1) / 2) * step)
                cx = 195 + radius * math.cos(ang)
                cy = kb_top + 172 + radius * math.sin(ang)
                if label == "gear":
                    c.circle(cx, cy, r, fill=p0["on_surface"])
                    c.icon_c("Settings", cx, cy, 21, p0["surface"])
                    continue
                fill = p0["primary_container"] if selected else p0["container_high"]
                stroke = p0["primary"] if selected else p0["outline_variant"]
                c.circle(cx, cy, r, fill=fill, stroke=stroke, sw=2.0 if selected else 1.0)
                fg = p0["on_primary_container"] if selected else p0["on_surface"]
                c.text(cx, cy + 4.6, label, 13, 700, fg, anchor="middle")

        # orb
        if mode == "recording":
            orb_button(c, 195, 686, 44, p0, phase="recording")
        else:
            orb_button(c, 195, 686, 42, p0, phase="idle")

        # language chip at orb top-right
        chip_cx, chip_cy = 195 + 22 + 19, 630 + 19
        if mode == "languages":
            c.circle(chip_cx, chip_cy, 19, fill=p0["primary"], stroke=p0["primary"], sw=1)
            c.text(chip_cx, chip_cy + 4.5, "EN", 12.5, 700, p0["on_primary"], anchor="middle")
        else:
            c.circle(chip_cx, chip_cy, 19, fill=p0["container_high"], stroke=p0["outline_variant"], sw=1)
            c.text(chip_cx, chip_cy + 4.5, "EN", 12.5, 700, p0["on_surface"], anchor="middle")

        # transcript pill while recording
        if mode == "recording":
            txt = "Hello, this is Orb typing for me."
            tw = text_width(txt, 14, 400)
            w = 14 + 8 + 8 + tw + 14
            px = 195 - w / 2
            c.rect(px, kb_top + 8, w, 36, rx=18, fill=p0["container_high"], stroke=p0["outline_variant"], sw=1)
            c.circle(px + 14 + 4, kb_top + 26, 4, fill="#FF4D8D")
            c.text(px + 14 + 8 + 8, kb_top + 31, txt, 14, 400, p0["on_surface"])

        # hint
        hint = {
            "idle": "Tap to speak · English",
            "languages": "Tap to speak · English",
            "recording": "Listening… Tap to finish",
        }[mode]
        c.text(195, 770, hint, 13, 500, p0["primary"] if mode == "recording" else p0["on_surface_variant"], anchor="middle")

    return body


# ---- logo & wordmark --------------------------------------------------------

def logo_svg() -> Canvas:
    c = Canvas(512, 512)
    bg = c.uid("bg")
    c.defs.append(
        f'<linearGradient id="{bg}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#221436"/>'
        f'<stop offset="0.55" stop-color="#151022"/><stop offset="1" stop-color="#0E0A16"/></linearGradient>'
    )
    c.rect(0, 0, 512, 512, rx=112, fill=f"url(#{bg})")
    c.orb_mark(256, 256, 112, glow=True, glyph=True, arcs=True)
    return c


def wordmark_svg() -> Canvas:
    c = Canvas(1200, 360)
    bg = c.uid("bg")
    c.defs.append(
        f'<linearGradient id="{bg}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#221436"/>'
        f'<stop offset="0.55" stop-color="#151022"/><stop offset="1" stop-color="#0E0A16"/></linearGradient>'
    )
    c.rect(0, 0, 1200, 360, rx=40, fill=f"url(#{bg})")
    # soft coral glow on the right side
    glow = c.uid("wmglow")
    radial_glow(c, glow, [(0, "#FF4D8D", 0.26), (0.6, "#7C5CFF", 0.1), (1, "#7C5CFF", 0.0)])
    c.circle(1010, 60, 300, fill=f"url(#{glow})")
    c.orb_mark(174, 180, 92, glow=True, glyph=True, arcs=False)
    # wordmark: "Orb" white + "Voice" gradient
    x = 322
    c.text(x, 190, "Orb", 118, 700, "#FFF8F4")
    x2 = x + text_width("Orb", 118, 700) + 22
    vg = c.uid("vg")
    c.defs.append(
        f'<linearGradient id="{vg}" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#FF8A5B"/>'
        f'<stop offset="0.5" stop-color="#FF4D8D"/><stop offset="1" stop-color="#B06BFF"/></linearGradient>'
    )
    c.text(x2, 190, "Voice", 118, 700, f"url(#{vg})")
    c.text(x + 4, 246, "Private, on-device voice keyboard · powered by TinyASR", 27, 500, "#FFF8F4", opacity=0.74)
    c.text(1200 - 42, 322, "v0.1.0 · GPL-3.0-or-later", 18, 500, "#FFF8F4", anchor="end", opacity=0.45)
    return c


def write(out_svg: Path, out_png: Path, c: Canvas, width_px: int | None = None):
    out_svg.parent.mkdir(parents=True, exist_ok=True)
    out_svg.write_text(c.render_svg(), encoding="utf-8")
    if shutil.which("rsvg-convert"):
        cmd = ["rsvg-convert", str(out_svg), "-o", str(out_png)]
        if width_px:
            cmd += ["-w", str(width_px)]
        subprocess.run(cmd, check=True)
        print(f"  {out_png.relative_to(ROOT)}  ({out_svg.relative_to(ROOT)})")
    else:
        print(f"  {out_svg.relative_to(ROOT)} (rsvg-convert not found; skipped PNG)")


def screen(name: str, p: dict, body_cb):
    c = Canvas(390, 844)
    phone(c, p, body_cb)
    write(MOCKUPS / f"{name}.svg", MOCKUPS / f"{name}.png", c, width_px=780)


def main():
    print("Generating Orb assets…")
    write(OUT / "logo.svg", OUT / "logo.png", logo_svg(), width_px=512)
    write(OUT / "wordmark.svg", OUT / "wordmark.png", wordmark_svg(), width_px=1200)
    screen("01-home-dark", DARK, home_body(DARK))
    screen("02-models-dark", DARK, models_body(DARK))
    screen("03-settings-dark", DARK, settings_body(DARK))
    screen("04-keyboard-idle-dark", DARK, keyboard_body(DARK, "idle"))
    screen("05-keyboard-languages-dark", DARK, keyboard_body(DARK, "languages"))
    screen("06-keyboard-recording-dark", DARK, keyboard_body(DARK, "recording"))
    screen("07-keyboard-recording-light", LIGHT, keyboard_body(LIGHT, "recording"))
    screen("08-home-light", LIGHT, home_body(LIGHT))
    print("Done. These are UI mockups, not screenshots from a physical device.")


if __name__ == "__main__":
    sys.exit(main())
