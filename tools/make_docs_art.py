#!/usr/bin/env python3
"""Regenerate the README artwork in docs/shots from live Paparazzi snapshots.

Identity: deep violet orbit backdrop, dotted orbit rings with player-palette
planets, phone mockups with a dark bezel, side buttons, soft accent glow and
drop shadow. Accents rotate per hero: dial=purple, teams=teal, race=gold.
Run from the repo root:  python3 tools/make_docs_art.py
"""
import io
import math
import os
import pathlib

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

REPO = pathlib.Path(__file__).resolve().parents[1]
SNAPS = str(REPO / "app/src/test/snapshots/images")
OUT = str(REPO / "docs/shots")
os.makedirs(OUT, exist_ok=True)

FONTS = "/usr/share/fonts/noto"
F_BLACK = ImageFont.truetype(f"{FONTS}/NotoSans-Black.ttf", 100)
F_BOLD = ImageFont.truetype(f"{FONTS}/NotoSans-Bold.ttf", 100)
F_REG = ImageFont.truetype(f"{FONTS}/NotoSans-Regular.ttf", 100)


def font(size, weight="bold"):
    f = {"black": F_BLACK, "bold": F_BOLD, "reg": F_REG}[weight]
    return f.font_variant(size=size)


# backdrop -------------------------------------------------------------------
def background(w, h, tint=(0x6A, 0x3F, 0xC8), glow2=(0x18, 0x8F, 0xB0), seed=7):
    """Vertical deep-space gradient + soft radial glows + faint stars."""
    top = np.array([0x1D, 0x14, 0x39], float)   # violet night
    bot = np.array([0x0A, 0x09, 0x1B], float)   # near-black indigo
    t = (np.linspace(0, 1, h) ** 1.25)[:, None, None]
    base = (1 - t) * top[None, None, :] + t * bot[None, None, :]
    img = np.repeat(base, w, axis=1).reshape(h, w, 3)
    yy, xx = np.mgrid[0:h, 0:w]

    def radial(cx, cy, rad, color, strength):
        nonlocal img
        d2 = ((xx - cx) ** 2 + (yy - cy) ** 2) / (rad * rad)
        alpha = np.exp(-d2 * 1.4) * strength
        img = img + alpha[..., None] * np.array(color, float)

    radial(0.02 * w, -0.06 * h, 0.75 * w, tint, 0.34)
    radial(1.05 * w, 1.02 * h, 0.65 * w, glow2, 0.16)
    out = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").convert("RGBA")

    # faint star field
    rng = np.random.default_rng(seed)
    stars = Image.new("RGBA", out.size, (0, 0, 0, 0))
    ds = ImageDraw.Draw(stars)
    for _ in range(int(w * h / 9000)):
        x = rng.uniform(0, w)
        y = rng.uniform(0, h)
        r = rng.uniform(0.8, 2.0)
        a = int(rng.uniform(28, 95))
        ds.ellipse([x - r, y - r, x + r, y + r], fill=(225, 220, 255, a))
    out.alpha_composite(stars)
    return out


# orbit motif ----------------------------------------------------------------
PAL = [0xE53935, 0x43A047, 0x1E88E5, 0xFBC02D, 0xAB47BC, 0x00897B, 0xFD7E14,
       0x3949AB, 0xEC407A, 0x00ACC1, 0xF5F5F5, 0x9CCC65]


def hx(v):
    return (v >> 16 & 255, v >> 8 & 255, v & 255)


def ellipse_pt(cx, cy, rx, ry, deg, t):
    a = math.radians(deg)
    x = rx * math.cos(t)
    y = ry * math.sin(t)
    return (cx + x * math.cos(a) - y * math.sin(a),
            cy + x * math.sin(a) + y * math.cos(a))


def dotted_ellipse(dr, cx, cy, rx, ry, deg, color, alpha, dot=2.4, every=2):
    n = int((2.6 * math.pi * max(rx, ry)) / 7)
    for i in range(n):
        if i % every:
            continue
        x, y = ellipse_pt(cx, cy, rx, ry, deg, i / n * 2 * math.pi)
        r = dot * (1 - 0.25 * (math.sin(i / n * 2 * math.pi) ** 2))
        dr.ellipse([x - r, y - r, x + r, y + r], fill=color + (alpha,))


def planet(dr, x, y, r, color, glow=True):
    if glow:
        dr.ellipse([x - r * 2.0, y - r * 2.0, x + r * 2.0, y + r * 2.0], fill=color + (36,))
    dr.ellipse([x - r, y - r, x + r, y + r], fill=color + (255,))


def orbit_motif(img, cx, cy, rx, ry, deg, accent, palette=(3, 4, 5, 1, 8), alpha=120):
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    dr = ImageDraw.Draw(layer)
    dotted_ellipse(dr, cx, cy, rx, ry, deg, accent, alpha, dot=2.6)
    dotted_ellipse(dr, cx + rx * 0.04, cy + ry * 0.10, rx * 0.76, ry * 0.70, deg,
                   (0x9A, 0x86, 0xF2), int(alpha * 0.75), dot=2.0)
    n = len(palette)
    for i, p in enumerate(palette):
        t = (i / n) * 2 * math.pi + (0.35 if i % 2 else -0.2)
        x, y = ellipse_pt(cx, cy, rx, ry, deg, t)
        planet(dr, x, y, 8, hx(PAL[p]))
    img.alpha_composite(layer)
    return img


# device mockup --------------------------------------------------------------
def snap(name):
    p = f"{SNAPS}/com.scoreorbit.android_ScreenshotsTest_{name}.png"
    d = open(p, "rb").read()
    e = d.rfind(b"IEND") + 8
    return Image.open(io.BytesIO(d[:e])).convert("RGB")


def device(snapimg, content_h, accent=(0x9D, 0x8C, 0xE0), glow=True):
    """Phone mockup: dark bezel, side buttons, accent halo, layered drop shadow.
    Returns RGBA whose center is the phone body (canvas is larger)."""
    W, H = snapimg.size
    rim = max(5, round(content_h * 0.011))          # bezel thickness
    inner_h = content_h - 2 * rim
    s = inner_h / H
    cw, ch_in = round(W * s), inner_h
    content = snapimg.resize((cw, ch_in), Image.LANCZOS)

    pad = round(content_h * 0.075) + 34            # room for glow/shadow/buttons
    canvas = Image.new("RGBA", (cw + 2 * rim + 2 * pad, content_h + 2 * pad), (0, 0, 0, 0))
    bx0, by0 = pad, pad
    bx1, by1 = bx0 + cw + 2 * rim, by0 + content_h
    rad = round(content_h * 0.062)

    # layered drop shadow
    shadow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.rounded_rectangle([bx0 + 28, by0 + 44, bx1 - 10, by1 + 64], rad, fill=(0, 0, 0, 70))
    canvas.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(48)))
    shadow2 = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    ImageDraw.Draw(shadow2).rounded_rectangle([bx0 + 6, by0 + 16, bx1 - 6, by1 + 22],
                                              rad, fill=(0, 0, 0, 120))
    canvas.alpha_composite(shadow2.filter(ImageFilter.GaussianBlur(22)))

    if glow:  # accent halo behind the phone
        halo = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
        ImageDraw.Draw(halo).rounded_rectangle([bx0, by0, bx1, by1], rad, fill=accent + (120,))
        canvas.alpha_composite(halo.filter(ImageFilter.GaussianBlur(22)))

    # side buttons (fit inside pad)
    btns = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    bd = ImageDraw.Draw(btns)
    bw = max(3, rim - 2)
    for fy0, fy1 in ((0.20, 0.29), (0.33, 0.42)):
        bd.rounded_rectangle([bx0 - bw, by0 + content_h * fy0, bx0 + 3, by0 + content_h * fy1],
                             bw // 2, fill=(0x24, 0x20, 0x33, 255))
    bd.rounded_rectangle([bx1 - 3, by0 + content_h * 0.26, bx1 + bw, by0 + content_h * 0.40],
                         bw // 2, fill=(0x24, 0x20, 0x33, 255))
    canvas.alpha_composite(btns)

    # body + screen
    body = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    ImageDraw.Draw(body).rounded_rectangle([bx0, by0, bx1, by1], rad, fill=(0x0C, 0x0A, 0x16, 255))
    canvas.alpha_composite(body)

    sx0, sy0 = bx0 + rim, by0 + rim
    screen = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    screen.paste(content, (sx0, sy0))
    mask = Image.new("L", canvas.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle([sx0, sy0, sx0 + cw, sy0 + ch_in],
                                           max(1, rad - rim), fill=255)
    canvas.paste(screen, (0, 0), mask)

    dr = ImageDraw.Draw(canvas)
    # thin rim highlight so the edge catches light
    dr.rounded_rectangle([bx0, by0, bx1, by1], rad, outline=(255, 255, 255, 46), width=2)
    dr.rounded_rectangle([bx0 + 1, by0 + 1, bx1 - 1, by1 - 1], rad,
                         outline=accent + (70,), width=1)
    return canvas


def place(img, dev, cx, cy, deg=0.0):
    if deg:
        dev = dev.rotate(deg, expand=True, resample=Image.BICUBIC)
    img.alpha_composite(dev, (round(cx - dev.width / 2), round(cy - dev.height / 2)))


# typography -----------------------------------------------------------------
def text(dr, xy, s, f, fill=(255, 255, 255, 255), anchor=None, tracking=0):
    if tracking <= 0:
        dr.text(xy, s, font=f, fill=fill, anchor=anchor)
        return
    x, y = xy
    for ch in s:
        dr.text((x, y), ch, font=f, fill=fill, anchor="ls")
        x += dr.textlength(ch, font=f) + tracking


def fit_font(dr, s, weight, size, maxw):
    size = int(size)
    while sz_ok(dr, s, weight, size, maxw) is False and size > 20:
        size -= 2
    return font(size, weight)


def sz_ok(dr, s, weight, size, maxw):
    return dr.textlength(s, font=font(size, weight)) <= maxw


def wrap(dr, s, f, maxw):
    lines, cur = [], ""
    for w in s.split():
        trial = (cur + " " + w).strip()
        if dr.textlength(trial, font=f) <= maxw:
            cur = trial
        else:
            lines.append(cur)
            cur = w
    if cur:
        lines.append(cur)
    return lines


# palette --------------------------------------------------------------------
ACC_PU = (0xA9, 0x8B, 0xF5)   # purple
ACC_TE = (0x2D, 0xD9, 0xC0)   # teal
ACC_GO = (0xFF, 0xD5, 0x4F)   # gold
ACC_BL = (0x64, 0xA8, 0xF2)   # blue

W_SUB = (0xDA, 0xD5, 0xF6, 255)
W_BODY = (0xC9, 0xC4, 0xE8, 255)
W_MUTE = (0x9A, 0x93, 0xC8, 255)


def hero(dev_name, eyebrow, title, body, bullets, accent, pal, seed=7):
    """1600x940: text column on the left, one phone on the right. No overlap."""
    H = 940
    img = background(1600, H, tint=accent,
                     glow2=(0x18, 0x8F, 0xB0) if accent == ACC_TE else (0x4C, 0x2A, 0xA8),
                     seed=seed)
    orbit_motif(img, 1290, 470, 420, 340, -12, accent, palette=pal, alpha=60)
    dr = ImageDraw.Draw(img)
    x, maxw = 110, 770

    # eyebrow
    text(dr, (x, 150), " ".join(eyebrow.upper()), font(28, "bold"),
         accent + (255,), tracking=9)
    # title (auto-fit)
    tf = fit_font(dr, title, "black", 84, maxw)
    text(dr, (x, 286), title, tf, (255, 255, 255), anchor="ls")

    # body
    body_f = font(33, "reg")
    y = 382
    for line in wrap(dr, body, body_f, maxw - 20):
        text(dr, (x, y), line, body_f, W_BODY, anchor="ls")
        y += 51

    # bullets
    y = y + 66
    for i, b in enumerate(bullets):
        c = hx(PAL[pal[i % len(pal)]])
        dr.ellipse([x - 2, y - 22, x + 18, y - 2], fill=c + (42,))
        dr.ellipse([x + 3, y - 17, x + 13, y - 7], fill=c + (255,))
        bf = fit_font(dr, b, "reg", 29, maxw - 52)
        text(dr, (x + 42, y - 12), b, bf, (0xE3, 0xDF, 0xF8, 255), anchor="lm")
        y += 84

    dev = device(snap(dev_name), 800, accent)
    place(img, dev, 1235, 470, -3)
    return img


def duo(a_name, b_name, accent_a, accent_b, seed=11):
    """1400x920: two phones side by side, no text, reads as two screenshots."""
    W, H = 1400, 920
    img = background(W, H, tint=accent_a, glow2=accent_b, seed=seed)
    orbit_motif(img, 700, 470, 600, 390, -10, accent_a, palette=(4, 6, 2, 8, 1), alpha=70)
    d1 = device(snap(a_name), 760, accent_a)
    d2 = device(snap(b_name), 760, accent_b)
    place(img, d1, 385, 462, -2.5)
    place(img, d2, 1015, 462, 2.5)
    return img


def hr_img():
    w, h = 2000, 34
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    dr = ImageDraw.Draw(img)
    cols = [(0xA9, 0x8B, 0xF5), (0x64, 0xA8, 0xF2), (0x2D, 0xD9, 0xC0)]
    for x in range(w):
        t = x / w
        a = int(255 * min(1, 4 * min(t, 1 - t)))
        i = min(2, int(t * 3))
        f = t * 3 - i
        c = cols[i] if i < 2 else cols[2]
        c2 = cols[i + 1] if i < 2 else cols[2]
        col = tuple(int(c[j] + (c2[j] - c[j]) * f) for j in range(3))
        dr.line([(x, 16), (x, 17)], fill=col + (a if a > 40 else 0,))
    dr.ellipse([w // 2 - 9, 8, w // 2 + 9, 26], fill=cols[0] + (255,))
    dr.ellipse([w // 2 - 16, 1, w // 2 + 16, 33], fill=cols[0] + (60,))
    return img


def header():
    W, H = 2000, 880
    img = background(W, H, tint=(0x6A, 0x3F, 0xC8), glow2=(0x18, 0x8F, 0xB0), seed=3)
    orbit_motif(img, 1560, 480, 560, 370, -14, ACC_PU, palette=(4, 6, 2, 8, 1), alpha=80)
    dr = ImageDraw.Draw(img)
    x = 130

    text(dr, (x, 292), "SCORE", font(168, "black"), (255, 255, 255), tracking=2)
    text(dr, (x, 476), "ORBIT", font(168, "black"), (0xB9, 0x9C, 0xFF), tracking=2)

    sub = "Ring scorekeeper for game night — spin to score."
    sf = fit_font(dr, sub, "reg", 46, 960)
    text(dr, (x, 606), sub, sf, W_SUB, anchor="lm")

    # accent underline + feature line
    dr.rounded_rectangle([x, 664, x + 120, 672], 4, fill=ACC_PU + (255,))
    text(dr, (x, 728), "1–12 PLAYERS · TEAMS · TIMERS · TROPHIES",
         font(29, "bold"), W_MUTE, anchor="lm", tracking=4)

    b1 = device(snap("board"), 660, ACC_PU)
    place(img, b1, 1440, 420, -6)
    b2 = device(snap("leaderboard"), 550, ACC_GO)
    place(img, b2, 1782, 566, 6)

    for px, py, c in [(700, 92, 3), (1010, 120, 8), (1160, 800, 5), (1960, 90, 9)]:
        planet(dr, px, py, 10, hx(PAL[c]))
    return img


# generate -------------------------------------------------------------------
out = {}
out["header.png"] = header()

for i, (name, dev, ey, ti, bo, bu, acc, pal) in enumerate([
    ("hero-score.png", "board", "the dial", "Spin to score",
     "The board stays on the table and the dial does the arithmetic — drag around the ring the way you'd dial an old rotary phone.",
     ["A full turn banks your points", "Tap a dot for a quick score",
      "Long-press and drop a score on another seat to swap"],
     ACC_PU, [6, 2, 8]),
    ("hero-teams.png", "fullHouseBoard", "teams", "Split the table",
     "Pick a team count and players are dealt out evenly. Every area carries its live team total while everyone still scores on their own.",
     ["Two teams split the board top and bottom",
      "More teams get quadrants",
      "Drag a score into another area to move a player"],
     ACC_TE, [5, 6, 3]),
    ("hero-race.png", "leaderboard", "standings", "Know who's winning",
     "Trophies follow the Highest or Lowest setting, the leaderboard ranks everyone, and a Score Goal ends the game in confetti.",
     ["Medals for the top three, ties share a rank",
      "Leaderboard switches between players and teams",
      "Score history keeps the ledger with undo and redo"],
     ACC_BL, [3, 4, 2]),
]):
    out[name] = hero(dev, ey, ti, bo, bu, acc, pal, seed=7 + i)

for i, (name, a, b, acc_a, acc_b) in enumerate([
    ("duo-score.png", "board", "scoreHistory", ACC_PU, ACC_TE),
    ("duo-teams.png", "teamsBoard", "teamsLeaderboard", ACC_TE, ACC_GO),
    ("duo-setup.png", "onboardingTableSetupTeams", "teamsPlayerSetup", ACC_GO, ACC_BL),
    ("duo-more.png", "crowdedBoard", "settings", ACC_PU, ACC_BL),
]):
    out[name] = duo(a, b, acc_a, acc_b, seed=21 + i)

out["hr.png"] = hr_img()

for fn, im in out.items():
    if fn == "hr.png":
        im.save(f"{OUT}/{fn}")           # keep alpha for the divider
    else:
        im.convert("RGB").save(f"{OUT}/{fn}", optimize=True)
    print(fn, im.size)
