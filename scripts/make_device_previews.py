#!/usr/bin/env python3
"""Draw device preview images for Camiguin Market.

These are drawn mockups that follow the real Compose layout and Cebuano text
(see ui/Previews.kt for the same three device sizes). They are NOT real app
screenshots. Do not upload them to Google Play as screenshots.

Usage: python3 make_device_previews.py <font_dir> <out_dir>
Needs Pillow and DejaVuSans.ttf / DejaVuSans-Bold.ttf.
"""
import os
import sys
from PIL import Image, ImageDraw, ImageFont

FONT_DIR = sys.argv[1] if len(sys.argv) > 1 else "/tmp/fonts"
OUT_DIR = sys.argv[2] if len(sys.argv) > 2 else os.path.join(os.path.dirname(__file__), "..", "play-assets", "device-previews")
REG = os.path.join(FONT_DIR, "DejaVuSans.ttf")
BOLD = os.path.join(FONT_DIR, "DejaVuSans-Bold.ttf")

BG = (247, 250, 249)
TEAL = (0, 121, 107)
TEAL_SOFT = (178, 223, 219)
TEAL_DARK = (0, 37, 31)
MANGO = (245, 124, 0)
WHITE = (255, 255, 255)
TEXT = (28, 32, 31)
MUTED = (88, 98, 96)
OUTLINE = (186, 196, 193)
BORDER = (226, 232, 230)
ERROR = (186, 26, 26)

DEVICES = [("small-phone-360x640", 360, 640), ("large-phone-412x915", 412, 915), ("tablet-800x1280", 800, 1280)]
SCALE = 2


class C:
    def __init__(self, w_dp, h_dp, scale=SCALE):
        self.s = scale
        self.wd, self.hd = w_dp, h_dp
        self.w, self.h = int(w_dp * scale), int(h_dp * scale)
        self.img = Image.new("RGB", (self.w, self.h), BG)
        self.d = ImageDraw.Draw(self.img)

    def px(self, v):
        return int(round(v * self.s))

    def rect(self, x, y, w, h, fill=None, outline=None, r=0, width=1):
        box = [self.px(x), self.px(y), self.px(x + w), self.px(y + h)]
        if r:
            self.d.rounded_rectangle(box, radius=self.px(r), fill=fill, outline=outline, width=max(1, self.px(width)))
        else:
            self.d.rectangle(box, fill=fill, outline=outline, width=max(1, self.px(width)))

    def circle(self, cx, cy, r, fill=None, outline=None, width=1):
        self.d.ellipse([self.px(cx - r), self.px(cy - r), self.px(cx + r), self.px(cy + r)], fill=fill, outline=outline, width=max(1, self.px(width)))

    def line(self, pts, fill, width=1):
        self.d.line([(self.px(x), self.px(y)) for x, y in pts], fill=fill, width=max(1, self.px(width)))

    def font(self, size, bold=False):
        return ImageFont.truetype(BOLD if bold else REG, self.px(size))

    def tw(self, t, size, bold=False):
        return self.d.textlength(t, font=self.font(size, bold)) / self.s

    def text(self, x, y, t, size=14, color=TEXT, bold=False, anchor="la"):
        self.d.text((self.px(x), self.px(y)), t, font=self.font(size, bold), fill=color, anchor=anchor)

    def wrap(self, x, y, t, size, maxw, color=TEXT, bold=False, lh=1.35, maxlines=99):
        f = self.font(size, bold)
        words, line, yy, n = t.split(), "", y, 0
        for w in words:
            test = (line + " " + w).strip()
            if self.d.textlength(test, font=f) <= self.px(maxw) or not line:
                line = test
            else:
                self.d.text((self.px(x), self.px(yy)), line, font=f, fill=color)
                yy += size * lh
                n += 1
                line = w
                if n >= maxlines:
                    return yy
        if line:
            self.d.text((self.px(x), self.px(yy)), line, font=f, fill=color)
            yy += size * lh
        return yy


# ---------- shared pieces ----------

def status_bar(c):
    c.rect(0, 0, c.wd, 24, fill=BG)
    c.text(16, 6, "9:41", 12, TEXT, bold=True)
    # signal, wifi, battery
    x = c.wd - 70
    for i in range(4):
        c.rect(x + i * 4, 16 - i * 2.5, 2.5, 4 + i * 2.5, fill=TEXT, r=0.6)
    c.circle(x + 26, 15, 6, outline=TEXT, width=1.4)
    c.circle(x + 26, 15, 2.5, fill=TEXT)
    c.rect(x + 38, 8, 20, 10, outline=TEXT, r=2, width=1.2)
    c.rect(x + 40, 10, 13, 6, fill=TEXT, r=1)
    c.rect(x + 59, 11, 2, 4, fill=TEXT, r=0.8)


def icon_refresh(c, cx, cy, col=TEXT):
    c.d.arc([c.px(cx - 8), c.px(cy - 8), c.px(cx + 8), c.px(cy + 8)], 40, 330, fill=col, width=c.px(1.8))
    c.d.polygon([(c.px(cx + 7), c.px(cy - 9)), (c.px(cx + 11), c.px(cy - 2)), (c.px(cx + 3), c.px(cy - 2))], fill=col)


def icon_back(c, cx, cy, col=TEXT):
    c.line([(cx + 5, cy - 7), (cx - 3, cy), (cx + 5, cy + 7)], col, 2)
    c.line([(cx - 3, cy), (cx + 9, cy)], col, 2)


def icon_share(c, cx, cy, col=TEXT):
    for dx, dy in [(-6, 0), (5, -6), (5, 6)]:
        c.circle(cx + dx, cy + dy, 2.6, fill=col)
    c.line([(cx - 4, cy - 1), (cx + 3, cy - 5)], col, 1.6)
    c.line([(cx - 4, cy + 1), (cx + 3, cy + 5)], col, 1.6)


def icon_home(c, cx, cy, col):
    c.d.polygon([(c.px(cx), c.px(cy - 9)), (c.px(cx + 9), c.px(cy - 1)), (c.px(cx - 9), c.px(cy - 1))], fill=col)
    c.rect(cx - 6.5, cy - 1, 13, 9, fill=col, r=1)


def icon_search(c, cx, cy, col):
    c.circle(cx - 1.5, cy - 1.5, 6, outline=col, width=2)
    c.line([(cx + 3, cy + 3), (cx + 8, cy + 8)], col, 2.2)


def icon_mail(c, cx, cy, col):
    c.rect(cx - 9, cy - 6.5, 18, 13, outline=col, r=2, width=1.8)
    c.line([(cx - 8, cy - 5), (cx, cy + 1), (cx + 8, cy - 5)], col, 1.8)


def icon_person(c, cx, cy, col):
    c.circle(cx, cy - 4, 4, fill=col)
    c.d.pieslice([c.px(cx - 8), c.px(cy + 1), c.px(cx + 8), c.px(cy + 17)], 180, 360, fill=col)


def bottom_nav(c, active):
    h = 80
    y = c.hd - h
    c.rect(0, y, c.wd, h, fill=WHITE)
    c.line([(0, y), (c.wd, y)], BORDER, 1)
    tabs = [("Mga Baligya", icon_home), ("Pangitaa", icon_search), ("Mensahe", icon_mail), ("Ako", icon_person)]
    slot = c.wd / 4
    for i, (label, fn) in enumerate(tabs):
        cx = slot * i + slot / 2
        on = i == active
        col = TEAL if on else MUTED
        if on:
            c.rect(cx - 32, y + 10, 64, 32, fill=TEAL_SOFT, r=16)
        fn(c, cx, y + 26, col)
        c.text(cx, y + 50, label, 12, col, bold=on, anchor="ma")


def wrap_lines(c, t, size, maxw, bold=False):
    f = c.font(size, bold)
    lines, line = [], ""
    for w in t.split():
        test = (line + " " + w).strip()
        if c.d.textlength(test, font=f) <= c.px(maxw) or not line:
            line = test
        else:
            lines.append(line)
            line = w
    if line:
        lines.append(line)
    return lines


def top_bar(c, title, subtitle=None, share=False, menu=False):
    status_bar(c)
    icon_back(c, 28, 48)
    c.text(52, 36, title, 16, TEXT, bold=True)
    if subtitle:
        c.text(52, 57, subtitle, 12, MUTED)
    if share:
        icon_share(c, c.wd - 28, 48)
    if menu:
        for dy in (-6, 0, 6):
            c.circle(c.wd - 28, 48 + dy, 1.7, fill=TEXT)
    c.line([(0, 78), (c.wd, 78)], BORDER, 1)


def spinner(c, cx, cy, r=22):
    c.d.arc([c.px(cx - r), c.px(cy - r), c.px(cx + r), c.px(cy + r)], 0, 360, fill=TEAL_SOFT, width=c.px(4))
    c.d.arc([c.px(cx - r), c.px(cy - r), c.px(cx + r), c.px(cy + r)], -90, 120, fill=TEAL, width=c.px(4))


def icon_list(c, cx, cy, col):
    for dy in (-8, 0, 8):
        c.circle(cx - 11, cy + dy, 1.8, fill=col)
        c.line([(cx - 5, cy + dy), (cx + 12, cy + dy)], col, 2)


def icon_cart(c, cx, cy, col):
    c.line([(cx - 13, cy - 10), (cx - 9, cy - 10), (cx - 5, cy + 4), (cx + 9, cy + 4), (cx + 12, cy - 5), (cx - 8, cy - 5)], col, 2)
    c.circle(cx - 4, cy + 10, 2.2, fill=col)
    c.circle(cx + 8, cy + 10, 2.2, fill=col)


def empty_box(c, title, hint=None, icon_fn=icon_list, action=None, top=88, bottom=0):
    """Centered empty state between top and bottom bars."""
    area_top = top
    area_bottom = c.hd - bottom
    cy = (area_top + area_bottom) / 2
    top_h = 56 + 12 + 22 + (4 + len(wrap_lines(c, hint, 14, c.wd - 48)) * 19 if hint else 0) + (16 + 40 if action else 0)
    y = cy - top_h / 2
    icon_fn(c, c.wd / 2, y + 28, TEAL)
    y += 68
    tl = wrap_lines(c, title, 16, c.wd - 48, bold=True)
    for i, l in enumerate(tl):
        c.text(c.wd / 2, y + i * 22, l, 16, TEXT, bold=True, anchor="ma")
    y += len(tl) * 22 + 4
    if hint:
        hl = wrap_lines(c, hint, 14, c.wd - 48)
        for i, l in enumerate(hl):
            c.text(c.wd / 2, y + i * 19, l, 14, MUTED, anchor="ma")
        y += len(hl) * 19
    if action:
        y += 16
        bw = max(96, c.tw(action, 14, True) + 48)
        button(c, c.wd / 2 - bw / 2, y, bw, 40, action)


def button(c, x, y, w, h, label, filled=True, color=TEAL, text_color=None, r=None):
    r = h / 2 if r is None else r
    if text_color is None:
        text_color = WHITE if filled else TEAL
    if filled:
        c.rect(x, y, w, h, fill=color, r=r)
    else:
        c.rect(x, y, w, h, fill=BG, outline=OUTLINE, r=r, width=1)
    c.text(x + w / 2, y + h / 2 - 0.5, label, 14, text_color, bold=True, anchor="mm")


def text_field(c, x, y, w, h, label, value=None, r=4):
    c.rect(x, y, w, h, fill=BG, outline=OUTLINE, r=r, width=1)
    if value is None:
        c.text(x + 14, y + h / 2, label, 14, MUTED, anchor="lm")
    else:
        c.text(x + 14, y + 8, label, 11, MUTED)
        c.text(x + 14, y + 24, value, 15, TEXT)


def chip(c, x, y, label, selected=False):
    w = c.tw(label, 13) + 28
    h = 32
    c.rect(x, y, w, h, fill=TEAL_SOFT if selected else BG, outline=None if selected else OUTLINE, r=8, width=1)
    c.text(x + w / 2, y + h / 2 - 0.5, label, 13, TEAL_DARK if selected else TEXT, bold=selected, anchor="mm")
    return w


# ---------- product art ----------

def art_lanzones(c, x, y, w, h, r=8):
    c.rect(x, y, w, h, fill=(226, 238, 190), r=r)
    cx, cy = x + w / 2, y + h / 2
    k = min(w, h) / 84
    for dx, dy, rr in [(-14, -10, 11), (6, -14, 11), (18, 2, 11), (-4, 6, 12), (-20, 12, 10), (10, 18, 10)]:
        c.circle(cx + dx * k, cy + dy * k, rr * k, fill=(214, 168, 62), outline=(168, 122, 36), width=1)
        c.circle(cx + dx * k - 2 * k, cy + dy * k - 2 * k, 2.2 * k, fill=(240, 210, 130))


def art_fish(c, x, y, w, h, r=8):
    c.rect(x, y, w, h, fill=(196, 228, 240), r=r)
    cx, cy = x + w / 2, y + h / 2
    k = min(w, h) / 84
    c.d.polygon([(c.px(cx + 16 * k), c.px(cy)), (c.px(cx + 34 * k), c.px(cy - 14 * k)), (c.px(cx + 34 * k), c.px(cy + 14 * k))], fill=(58, 132, 178))
    c.d.ellipse([c.px(cx - 26 * k), c.px(cy - 14 * k), c.px(cx + 20 * k), c.px(cy + 14 * k)], fill=(76, 158, 204))
    c.circle(cx - 14 * k, cy - 3 * k, 2.6 * k, fill=WHITE)
    c.circle(cx - 14 * k, cy - 3 * k, 1.3 * k, fill=TEXT)
    c.d.arc([c.px(cx - 4 * k), c.px(cy - 12 * k), c.px(cx + 12 * k), c.px(cy + 6 * k)], 20, 150, fill=(40, 100, 140), width=c.px(1.4 * k))


def art_pastel(c, x, y, w, h, r=8):
    c.rect(x, y, w, h, fill=(250, 236, 200), r=r)
    cx, cy = x + w / 2, y + h / 2
    k = min(w, h) / 84
    for dx, dy in [(-16, 4), (0, -8), (16, 4)]:
        c.rect(cx + dx * k - 11 * k, cy + dy * k - 9 * k, 22 * k, 18 * k, fill=(236, 176, 72), outline=(190, 130, 40), r=6 * k, width=1)
        c.line([(cx + dx * k - 7 * k, cy + dy * k - 2 * k), (cx + dx * k + 7 * k, cy + dy * k - 2 * k)], (255, 226, 160), 1.4 * k)


def art_veggies(c, x, y, w, h, r=8):
    c.rect(x, y, w, h, fill=(206, 232, 204), r=r)
    cx, cy = x + w / 2, y + h / 2
    k = min(w, h) / 84
    c.circle(cx - 12 * k, cy + 4 * k, 13 * k, fill=(92, 160, 84))
    c.circle(cx + 12 * k, cy + 6 * k, 12 * k, fill=(240, 150, 60))
    c.d.polygon([(c.px(cx - 2 * k), c.px(cy - 22 * k)), (c.px(cx + 14 * k), c.px(cy - 4 * k)), (c.px(cx - 14 * k), c.px(cy - 4 * k))], fill=(70, 140, 70))


def art_bag(c, x, y, w, h, r=8):
    c.rect(x, y, w, h, fill=(240, 226, 200), r=r)
    cx, cy = x + w / 2, y + h / 2
    k = min(w, h) / 84
    c.rect(cx - 20 * k, cy - 10 * k, 40 * k, 30 * k, fill=(196, 150, 92), outline=(150, 110, 60), r=4 * k, width=1)
    c.d.arc([c.px(cx - 12 * k), c.px(cy - 26 * k), c.px(cx + 12 * k), c.px(cy - 2 * k)], 180, 360, fill=(150, 110, 60), width=c.px(3 * k))
    for i in range(3):
        c.line([(cx - 16 * k, cy - 2 * k + i * 8 * k), (cx + 16 * k, cy - 2 * k + i * 8 * k)], (168, 126, 74), 1.2 * k)


ARTS = [art_lanzones, art_fish, art_pastel, art_veggies, art_bag]


def listing_card(c, x, y, w, title, price, meta, art):
    h = 108
    c.rect(x, y, w, h, fill=WHITE, outline=BORDER, r=12, width=1)
    art(c, x + 12, y + 12, 84, 84, r=8)
    tx = x + 108
    tw = w - 108 - 12
    yy = c.wrap(tx, y + 14, title, 16, tw, TEXT, bold=True, lh=1.25, maxlines=2)
    c.text(tx, yy + 2, price, 16, TEAL, bold=True)
    c.text(tx, yy + 24, meta, 12, MUTED)


# ---------- screens ----------

def screen_home(c):
    status_bar(c)
    c.text(16, 34, "Mga Baligya", 24, TEXT, bold=True)
    icon_refresh(c, c.wd - 130, 50)
    button(c, c.wd - 16 - 86, 30, 86, 40, "Mag-post")
    items = [
        ("Lanzones — bag-o nga gikan sa tanom", "₱120", "Mambajao · Prutas", art_lanzones),
        ("Bag-ong dakop nga isda", "₱250", "Catarman · Isda", art_fish),
        ("Pastel sa Camiguin (6 ka piraso)", "₱90", "Sagay · Pagkaon", art_pastel),
        ("Kamote ug ube", "₱60", "Mahinog · Gulay", art_veggies),
        ("Hinabol nga bag", "₱350", "Guinsiliban · Handicraft", art_bag),
    ]
    y = 88
    for title, price, meta, art in items:
        if y + 108 > c.hd - 88:
            break
        listing_card(c, 16, y, c.wd - 32, title, price, meta, art)
        y += 120
    bottom_nav(c, 0)


def screen_search(c):
    status_bar(c)
    c.text(16, 34, "Pangitaa", 24, TEXT, bold=True)
    icon_refresh(c, c.wd - 28, 50)
    text_field(c, 16, 80, c.wd - 32, 56, "Pangitaa ang produkto", value="isda")
    x = 16
    for cat in ["Isda", "Pagkaon", "Prutas", "Gulay", "Handicraft", "Souvenirs", "Ubang Pa"]:
        w = c.tw(cat, 13) + 28
        if x + w > c.wd - 8:
            break
        chip(c, x, 148, cat, selected=(cat == "Isda"))
        x += w + 8
    x = 16
    for m in ["Mambajao", "Catarman", "Sagay", "Guinsiliban", "Mahinog"]:
        w = c.tw(m, 13) + 28
        if x + w > c.wd - 8:
            break
        chip(c, x, 188, m)
        x += w + 8
    button(c, 16, 232, max(196, c.tw("Limpyohan ang filter", 14, True) + 34), 40, "Limpyohan ang filter", filled=False)
    y = 288
    for title, price, meta, art in [
        ("Bag-ong dakop nga isda", "₱250", "Catarman · Isda", art_fish),
        ("Tinapa (1 ka kilo)", "₱180", "Mambajao · Isda", art_fish),
        ("Isda nga gisugba", "₱150", "Sagay · Isda", art_fish),
    ]:
        if y + 108 > c.hd - 88:
            break
        listing_card(c, 16, y, c.wd - 32, title, price, meta, art)
        y += 120
    bottom_nav(c, 1)


def screen_product(c):
    top_bar(c, "Detalye sa Baligya", share=True)
    art_lanzones(c, 16, 88, c.wd - 32, 220, r=12)
    y = 320
    y = c.wrap(16, y, "Lanzones — bag-o nga gikan sa tanom", 24, c.wd - 32, TEXT, bold=True, lh=1.25)
    c.text(16, y + 4, "₱120", 24, TEAL, bold=True)
    c.text(16, y + 40, "Prutas · Mambajao", 14, TEXT)
    y = c.wrap(16, y + 66, "Tam-is ug dagko nga lanzones. Gikan sa tanom sa Mambajao. 3 ka kilo ang nabilin.", 15, c.wd - 32, TEXT, lh=1.4)
    y += 12
    # seller card
    c.rect(16, y, c.wd - 32, 72, fill=WHITE, outline=BORDER, r=12, width=1)
    c.text(28, y + 12, "Seller", 12, MUTED)
    c.text(28, y + 28, "Nena", 16, TEXT, bold=True)
    c.text(28, y + 50, "Tan-awa ang seller profile", 12, MUTED)
    y += 88
    if y + 52 <= c.hd - 12:
        button(c, 16, y, c.wd - 32, 52, "Mensahe ang Seller")


def screen_chat(c):
    top_bar(c, "Nena", subtitle="Lanzones — bag-o nga gikan sa tanom", menu=True)
    msgs = [
        (False, "Naa pa'y stock?", "9:41 AM"),
        (True, "Naa pa, 3 ka kilo ang nabilin.", "9:42 AM"),
        (False, "Sige, kuhaon nako ugma. Pila ang presyo?", "9:43 AM"),
        (True, "₱120 ang kilo. Naa ko sa Mambajao merkado.", "9:44 AM"),
        (False, "Salamat! Kita ta ugma.", "9:45 AM"),
    ]
    y = 88
    maxb = c.wd * 0.72
    for mine, text, time in msgs:
        f = c.font(15)
        lines, line = [], ""
        for w in text.split():
            test = (line + " " + w).strip()
            if c.d.textlength(test, font=f) <= c.px(maxb - 24) or not line:
                line = test
            else:
                lines.append(line)
                line = w
        if line:
            lines.append(line)
        bw = max(c.d.textlength(l, font=f) / c.s for l in lines) + 24
        bh = len(lines) * 20 + 30
        if y + bh > c.hd - 80:
            break
        bx = c.wd - 12 - bw if mine else 12
        c.rect(bx, y, bw, bh, fill=TEAL if mine else TEAL_SOFT, r=12)
        col = WHITE if mine else TEAL_DARK
        for i, l in enumerate(lines):
            c.text(bx + 12, y + 8 + i * 20, l, 15, col)
        c.text(bx + bw - 10, y + bh - 18, time, 10, (210, 235, 230) if mine else MUTED, anchor="ra")
        y += bh + 8
    # input row
    iy = c.hd - 72
    c.rect(0, iy - 8, c.wd, 80, fill=BG)
    c.rect(8, iy, c.wd - 8 - 96, 56, fill=BG, outline=OUTLINE, r=4, width=1)
    c.text(22, iy + 28, "Mensahe...", 15, MUTED, anchor="lm")
    button(c, c.wd - 8 - 84, iy + 8, 84, 40, "Ipadala")


def screen_profile(c):
    status_bar(c)
    x = 16
    y = 40
    c.circle(x + 48, y + 48, 48, fill=TEAL_SOFT)
    c.text(x + 48, y + 47, "N", 40, TEAL, bold=True, anchor="mm")
    y += 104
    c.text(x, y, "Nena Dela Cruz", 24, TEXT, bold=True)
    c.text(x, y + 32, "Mambajao", 14, TEXT)
    c.text(x, y + 54, "0917 123 4567", 16, TEAL)
    y += 88
    button(c, x, y, c.wd - 32, 40, "I-edit ang Profile", filled=False)
    y += 48
    button(c, x, y, c.wd - 32, 40, "Logout")
    y += 48
    button(c, x, y, c.wd - 32, 40, "Delete Account", filled=False, text_color=ERROR)
    y += 56
    # notification card (height follows the wrapped text so nothing overlaps)
    tw_max = c.wd - 32 - 12 - 64
    tl = wrap_lines(c, "Mga Notipikasyon sa Mensahe", 16, tw_max, bold=True)
    hl = wrap_lines(c, "Pahibaloon ka kung naa'y bag-ong mensahe.", 12, tw_max)
    th, hh = len(tl) * 20, len(hl) * 15.5
    card_h = 12 + th + 4 + hh + 12
    c.rect(x, y, c.wd - 32, card_h, fill=WHITE, outline=BORDER, r=12, width=1)
    yy = y + 12
    for i, l in enumerate(tl):
        c.text(x + 12, yy + i * 20, l, 16, TEXT, bold=True)
    yy += th + 4
    for i, l in enumerate(hl):
        c.text(x + 12, yy + i * 15.5, l, 12, MUTED)
    # switch on, centered in the card
    sx, sy = c.wd - 16 - 12 - 52, y + (card_h - 32) / 2
    c.rect(sx, sy, 52, 32, fill=TEAL, r=16)
    c.circle(sx + 36, sy + 16, 12, fill=WHITE)
    y += card_h + 16
    c.text(x, y, "Mga Baligya (3)", 16, TEXT, bold=True)
    y += 28
    if y + 108 <= c.hd - 88:
        listing_card(c, x, y, c.wd - 32, "Lanzones — bag-o nga gikan sa tanom", "₱120", "Mambajao · Prutas", art_lanzones)
    bottom_nav(c, 3)


def screen_create(c):
    top_bar(c, "Mag-post og Baligya")
    y = 88
    if y + 180 <= c.hd - 8:
        art_pastel(c, 16, y, c.wd - 32, 180, r=12)
    y += 188
    if y + 40 <= c.hd - 8:
        button(c, 16, y, c.wd - 32, 40, "Usba ang Picture", filled=False)
    y += 52
    if y + 56 <= c.hd - 8:
        text_field(c, 16, y, c.wd - 32, 56, "Titulo sa produkto", value="Pastel sa Camiguin (6 ka piraso)")
    y += 68
    if y + 96 <= c.hd - 8:
        c.rect(16, y, c.wd - 32, 96, fill=BG, outline=OUTLINE, r=4, width=1)
        c.text(30, y + 8, "Deskripsiyon", 11, MUTED)
        c.wrap(30, y + 26, "Init pa ug lami. Gikan sa Sagay.", 15, c.wd - 32 - 28, TEXT, lh=1.3, maxlines=2)
    y += 108
    if y + 56 <= c.hd - 8:
        text_field(c, 16, y, c.wd - 32, 56, "Presyo (₱)", value="90")
    y += 68
    if y + 40 <= c.hd - 8:
        button(c, 16, y, c.wd - 32, 40, "Kategorya: Pagkaon", filled=False)
    y += 48
    if y + 40 <= c.hd - 8:
        button(c, 16, y, c.wd - 32, 40, "Lungsod: Sagay", filled=False)
    y += 60
    if y + 52 <= c.hd - 8:
        button(c, 16, y, c.wd - 32, 52, "I-post ang Baligya")


def screen_home_loading(c):
    status_bar(c)
    c.text(16, 34, "Mga Baligya", 24, TEXT, bold=True)
    icon_refresh(c, c.wd - 130, 50)
    button(c, c.wd - 16 - 86, 30, 86, 40, "Mag-post")
    cy = (88 + c.hd - 80) / 2
    spinner(c, c.wd / 2, cy - 24)
    c.text(c.wd / 2, cy + 22, "Nag-load ang mga baligya...", 14, TEXT, anchor="ma")
    bottom_nav(c, 0)


def screen_home_empty(c):
    status_bar(c)
    c.text(16, 34, "Mga Baligya", 24, TEXT, bold=True)
    icon_refresh(c, c.wd - 130, 50)
    button(c, c.wd - 16 - 86, 30, 86, 40, "Mag-post")
    empty_box(c, "Wala pa'y baligya karon.", "Mag-post ka og una nga baligya.", icon_cart, action="Mag-post", top=88, bottom=80)
    bottom_nav(c, 0)


def screen_search_empty(c):
    status_bar(c)
    c.text(16, 34, "Pangitaa", 24, TEXT, bold=True)
    icon_refresh(c, c.wd - 28, 50)
    text_field(c, 16, 80, c.wd - 32, 56, "Pangitaa ang produkto", value="xyz")
    x = 16
    for cat in ["Isda", "Pagkaon", "Prutas", "Gulay", "Handicraft", "Souvenirs", "Ubang Pa"]:
        w = c.tw(cat, 13) + 28
        if x + w > c.wd - 8:
            break
        chip(c, x, 148, cat)
        x += w + 8
    x = 16
    for m in ["Mambajao", "Catarman", "Sagay", "Guinsiliban", "Mahinog"]:
        w = c.tw(m, 13) + 28
        if x + w > c.wd - 8:
            break
        chip(c, x, 188, m)
        x += w + 8
    bw = max(196, c.tw("Limpyohan ang filter", 14, True) + 34)
    button(c, 16, 232, bw, 40, "Limpyohan ang filter", filled=False)
    empty_box(c, "Wala'y nakit-an nga baligya.", "Usba ang gipangita o limpyohan ang filter.", icon_list, action="Limpyohan ang filter", top=288, bottom=80)
    bottom_nav(c, 1)


def screen_chat_empty(c):
    status_bar(c)
    c.text(16, 34, "Mensahe", 24, TEXT, bold=True)
    empty_box(c, "Wala pa'y mensahe.", "Sugdi ang istorya gikan sa usa ka baligya.", icon_mail, top=88, bottom=80)
    bottom_nav(c, 2)


def screen_chat_list_loading(c):
    status_bar(c)
    c.text(16, 34, "Mensahe", 24, TEXT, bold=True)
    cy = (88 + c.hd - 80) / 2
    spinner(c, c.wd / 2, cy - 24)
    c.text(c.wd / 2, cy + 22, "Nag-load ang mga mensahe...", 14, TEXT, anchor="ma")
    bottom_nav(c, 2)


def chat_input_row(c):
    iy = c.hd - 72
    c.rect(0, iy - 8, c.wd, 80, fill=BG)
    c.rect(8, iy, c.wd - 8 - 96, 56, fill=BG, outline=OUTLINE, r=4, width=1)
    c.text(22, iy + 28, "Mensahe...", 15, MUTED, anchor="lm")
    button(c, c.wd - 8 - 84, iy + 8, 84, 40, "Ipadala")


def screen_chat_loading(c):
    top_bar(c, "Mensahe", menu=True)
    cy = (88 + c.hd - 72) / 2
    spinner(c, c.wd / 2, cy - 24)
    c.text(c.wd / 2, cy + 22, "Nag-load ang mensahe...", 14, TEXT, anchor="ma")
    chat_input_row(c)


def screen_chat_empty_room(c):
    top_bar(c, "Nena", subtitle="Lanzones — bag-o nga gikan sa tanom", menu=True)
    empty_box(c, "Wala pa'y mensahe karon.", "Isulat ang una nga mensahe sa ubos.", icon_mail, top=88, bottom=76)
    chat_input_row(c)


def screen_product_loading(c):
    top_bar(c, "Detalye sa Baligya", share=True)
    cy = (88 + c.hd) / 2
    spinner(c, c.wd / 2, cy - 24)
    c.text(c.wd / 2, cy + 22, "Nag-load ang baligya...", 14, TEXT, anchor="ma")


def screen_seller_loading(c):
    top_bar(c, "Seller Profile")
    cy = (88 + c.hd) / 2
    spinner(c, c.wd / 2, cy - 24)
    c.text(c.wd / 2, cy + 22, "Nag-load ang profile...", 14, TEXT, anchor="ma")


SCREENS = [
    ("home", screen_home),
    ("home-loading", screen_home_loading),
    ("home-empty", screen_home_empty),
    ("search", screen_search),
    ("search-empty", screen_search_empty),
    ("product-detail", screen_product),
    ("product-detail-loading", screen_product_loading),
    ("chat-list-loading", screen_chat_list_loading),
    ("chat-list-empty", screen_chat_empty),
    ("chat-room", screen_chat),
    ("chat-room-loading", screen_chat_loading),
    ("chat-room-empty", screen_chat_empty_room),
    ("ako-profile", screen_profile),
    ("seller-profile-loading", screen_seller_loading),
    ("create-listing", screen_create),
]


def main():
    out = os.path.abspath(OUT_DIR)
    os.makedirs(out, exist_ok=True)
    made = []
    for dev_name, w, h in DEVICES:
        for name, fn in SCREENS:
            c = C(w, h)
            fn(c)
            p = os.path.join(out, f"{name}-{dev_name}.png")
            c.img.save(p, optimize=True)
            made.append(p)
    # overview sheet: home screen on the three devices
    sheet_w, sheet_h = 1500, 860
    sheet = Image.new("RGB", (sheet_w, sheet_h), (0, 121, 107))
    d = ImageDraw.Draw(sheet)
    f1 = ImageFont.truetype(BOLD, 34)
    f2 = ImageFont.truetype(REG, 18)
    d.text((40, 28), "Camiguin Market — device previews", font=f1, fill=WHITE)
    d.text((40, 74), "Home screen on small phone (360x640), large phone (412x915), tablet (800x1280). Drawn mockups from the app UI code, not real screenshots.", font=f2, fill=(210, 240, 235))
    x = 40
    for dev_name, w, h in DEVICES:
        c = C(w, h)
        screen_home(c)
        target_h = 660
        target_w = int(w * target_h / h)
        im = c.img.resize((target_w, target_h), Image.LANCZOS)
        frame = Image.new("RGB", (target_w + 16, target_h + 16), (24, 32, 34))
        frame.paste(im, (8, 8))
        sheet.paste(frame, (x, 130))
        d.text((x, 130 + target_h + 24), dev_name, font=f2, fill=WHITE)
        x += target_w + 48
    sheet.save(os.path.join(out, "overview-home-3-devices.png"), optimize=True)
    print(f"made {len(made)} screen images + overview in {out}")


if __name__ == "__main__":
    main()
