"""Draws illustrative README mock-ups with fake sample data (no personal information)."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

OUT = Path(__file__).resolve().parent.parent / "docs" / "screenshots"
OUT.mkdir(parents=True, exist_ok=True)

W, H = 540, 1170
S = 2  # draw at 2x so the README stays sharp on high-density screens
BG = (11, 15, 26)
PANEL = (21, 27, 43)
PANEL2 = (30, 38, 64)
DIM = (148, 163, 184)
TEXT = (229, 233, 245)
AMBER = (251, 191, 36)
POS = (52, 211, 153)
DANGER = (248, 113, 113)
ACCENT = (124, 156, 255)
TEAL = (45, 212, 191)
UPI = (56, 189, 248)
CARD1 = (249, 115, 22)
CARD2 = (30, 64, 175)
CASH = (52, 211, 153)

FONT_PATHS = [
    "C:/Windows/Fonts/segoeui.ttf",
    "C:/Windows/Fonts/arial.ttf",
]
BOLD_PATHS = [
    "C:/Windows/Fonts/segoeuib.ttf",
    "C:/Windows/Fonts/arialbd.ttf",
]


def font(size, bold=False):
    for p in (BOLD_PATHS if bold else FONT_PATHS):
        if Path(p).exists():
            return ImageFont.truetype(p, size * S)
    return ImageFont.load_default()


class Pen:
    """Wraps ImageDraw so drawing code keeps logical (540-wide) coordinates while rendering at S times the size."""

    def __init__(self, draw):
        self.d = draw

    def _xy(self, xy):
        return tuple(v * S for v in xy)

    def text(self, xy, text, font=None, fill=None):
        self.d.text((xy[0] * S, xy[1] * S), text, font=font, fill=fill)

    def textlength(self, text, font=None):
        return self.d.textlength(text, font=font) / S

    def rectangle(self, xy, fill=None, outline=None, width=1):
        self.d.rectangle(self._xy(xy), fill=fill, outline=outline, width=width * S)

    def rounded_rectangle(self, xy, radius=0, fill=None, outline=None, width=1):
        self.d.rounded_rectangle(self._xy(xy), radius=radius * S, fill=fill, outline=outline, width=width * S)

    def ellipse(self, xy, fill=None, outline=None, width=1):
        self.d.ellipse(self._xy(xy), fill=fill, outline=outline, width=width * S)


def base(title):
    img = Image.new("RGB", (W * S, H * S), BG)
    d = Pen(ImageDraw.Draw(img))
    d.text((28, 70), title, font=font(34, True), fill=TEXT)
    return img, d


def rrect(d, xy, r, fill):
    d.rounded_rectangle(xy, radius=r, fill=fill)


def nav(d, active):
    d.rectangle((0, H - 92, W, H), fill=(24, 31, 52))
    labels = ["Overview", "Activity", "Needs/Wants", "Owes", "Trends", "Pending"]
    step = W / len(labels)
    for i, lab in enumerate(labels):
        x = int(i * step + step / 2)
        col = ACCENT if i == active else DIM
        f = font(15, i == active)
        tw = d.textlength(lab, font=f)
        d.text((x - tw / 2, H - 52), lab, font=f, fill=col)


def finish(img, name):
    img.save(OUT / name, optimize=True)


def overview():
    img, d = base("Overview")
    d.text((28, 118), "December 2026", font=font(22, True), fill=TEXT)
    d.text((28, 160), "Total spent", font=font(18), fill=DIM)
    d.text((28, 186), "₹1,24,380", font=font(46, True), fill=TEXT)
    d.text((28, 246), "86 transactions", font=font(18), fill=DIM)
    rrect(d, (24, 290, W - 24, 360), 20, (50, 42, 20))
    d.text((44, 310), "3 payments waiting for a category", font=font(18, True), fill=AMBER)
    rrect(d, (24, 376, W - 24, 452), 20, PANEL)
    d.text((44, 396), "2 split payments", font=font(19, True), fill=TEXT)
    d.text((44, 424), "₹0 still to collect", font=font(16), fill=DIM)
    rrect(d, (24, 470, W - 24, 800), 24, PANEL)
    d.text((44, 492), "By payment method & card", font=font(19, True), fill=TEXT)
    x0, x1, y = 44, W - 44, 530
    widths = [(UPI, 0.70), (CARD1, 0.15), (CARD2, 0.15)]
    cx = x0
    for col, frac in widths:
        w = (x1 - x0) * frac
        d.rectangle((cx, y, cx + w, y + 12), fill=col)
        cx += w
    rows = [("UPI", "₹87,650", "70%", UPI), ("Card 0602", "₹18,900", "15%", CARD1), ("Card 1145", "₹17,830", "15%", CARD2)]
    yy = 572
    for name, amt, pct, col in rows:
        d.ellipse((44, yy + 8, 58, yy + 22), fill=col)
        d.text((74, yy), name, font=font(18), fill=TEXT)
        d.text((x1 - 170, yy), amt, font=font(18, True), fill=TEXT)
        d.text((x1 - 50, yy), pct, font=font(16), fill=DIM)
        yy += 56
    rrect(d, (24, 820, W - 24, 1040), 24, PANEL)
    d.text((44, 842), "Spend by category", font=font(19, True), fill=TEXT)
    cats = [("Food", 0.32, (245, 158, 11)), ("Travel", 0.24, (59, 130, 246)), ("Investment", 0.30, (16, 185, 129)), ("Misc", 0.14, (139, 92, 246))]
    cy = 884
    for name, frac, col in cats:
        d.text((44, cy), name, font=font(16), fill=TEXT)
        d.rounded_rectangle((170, cy + 6, 170 + int((W - 240) * frac), cy + 20), radius=7, fill=col)
        cy += 36
    nav(d, 0)
    finish(img, "overview.png")


def activity():
    img, d = base("Activity")
    rrect(d, (24, 120, 200, 168), 22, PANEL2)
    d.text((58, 133), "Month", font=font(18, True), fill=TEXT)
    rrect(d, (214, 120, 300, 168), 22, PANEL)
    d.text((234, 133), "Week", font=font(18), fill=DIM)
    rrect(d, (314, 120, W - 24, 168), 22, PANEL)
    d.text((334, 133), "Date range", font=font(18), fill=DIM)
    rrect(d, (24, 186, W - 24, 232), 22, (26, 62, 74))
    d.text((44, 198), "Export to Excel", font=font(18, True), fill=ACCENT)
    d.text((28, 250), "86 payments  ·  ₹1,19,400 your share", font=font(16), fill=DIM)
    rrect(d, (24, 282, W - 24, 330), 22, PANEL)
    d.text((48, 296), "Search merchant or note", font=font(17), fill=DIM)
    rows = [
        ("Sat, 29 Nov", None),
        ("Blue Tokai Coffee", ("Food", "₹480", "7:40 pm", "UPI", UPI, False)),
        ("Raj Travels", ("Travel", "₹1,250", "6:12 pm", "Card 0602", CARD1, False)),
        ("Rent + maid", ("House", "₹22,000", "Split 3 ways", "Other", (251, 146, 60), True)),
        ("Mutual fund SIP", ("Investment", "₹15,000", "Auto", "UPI", UPI, False)),
        ("Netflix", ("Subscription", "₹649", "9:01 am", "Card 1145", CARD2, False)),
    ]
    y = 352
    for title, data in rows:
        if data is None:
            d.text((28, y), title, font=font(16, True), fill=DIM)
            y += 40
            continue
        cat, amt, sub, meth, col, split = data
        rrect(d, (24, y, W - 24, y + 104), 20, PANEL)
        d.rectangle((24, y + 10, 30, y + 94), fill=col)
        d.ellipse((50, y + 26, 100, y + 76), fill=PANEL2)
        d.text((118, y + 18), title, font=font(19, True), fill=TEXT)
        d.text((118, y + 50), cat, font=font(15), fill=DIM)
        if split:
            rrect(d, (118 + d.textlength(title, font=font(19, True)) + 10, y + 16, 118 + d.textlength(title, font=font(19, True)) + 96, y + 42), 8, (20, 60, 60))
            d.text((126 + d.textlength(title, font=font(19, True)) + 10, y + 19), "SPLIT", font=font(13, True), fill=TEAL)
        d.text((W - 150, y + 18), amt, font=font(19, True), fill=TEXT)
        d.text((W - 150, y + 50), f"{sub} · {meth}", font=font(14), fill=DIM)
        y += 118
    nav(d, 1)
    finish(img, "activity.png")


def split():
    img, d = base("Split payment")
    d.text((28, 118), "₹22,000", font=font(40, True), fill=TEXT)
    d.text((28, 170), "Rent + maid + maintenance", font=font(18), fill=DIM)
    rrect(d, (24, 210, W - 24, 258), 22, PANEL2)
    d.text((48, 224), "Equal", font=font(18, True), fill=TEXT)
    d.text((W // 2 - 50, 224), "By %", font=font(18), fill=DIM)
    d.text((W - 150, 224), "By ₹", font=font(18), fill=DIM)
    people = [("You", 7000, "🙂"), ("Ananya", 7500, "A"), ("Rahul", 7500, "R")]
    y = 290
    for name, amt, _ in people:
        rrect(d, (24, y, W - 24, y + 76), 20, PANEL)
        d.ellipse((42, y + 16, 82, y + 56), fill=PANEL2)
        d.text((54, y + 22), name[0], font=font(18, True), fill=TEXT)
        d.text((100, y + 18), name, font=font(19, True), fill=TEXT)
        d.text((100, y + 46), f"₹{amt:,}", font=font(14), fill=DIM)
        rrect(d, (W - 170, y + 18, W - 40, y + 58), 12, PANEL2)
        d.text((W - 150, y + 25), f"{amt:,}", font=font(18), fill=TEXT)
        y += 90
    rrect(d, (24, y + 4, W - 24, y + 56), 14, (20, 50, 44))
    d.text((44, y + 18), "Fully assigned: ₹22,000", font=font(18, True), fill=POS)
    rrect(d, (24, y + 74, W - 24, y + 126), 26, ACCENT)
    d.text((W // 2 - 60, y + 88), "Save", font=font(20, True), fill=BG)
    finish(img, "split.png")


def trends():
    img, d = base("Trends")
    rrect(d, (24, 118, 180, 164), 22, PANEL2)
    d.text((56, 130), "Weekly", font=font(18, True), fill=TEXT)
    rrect(d, (194, 118, 340, 164), 22, PANEL)
    d.text((224, 130), "Monthly", font=font(18), fill=DIM)
    rrect(d, (24, 186, W - 24, 620), 24, PANEL)
    d.text((44, 206), "Last 8 weeks", font=font(19, True), fill=TEXT)
    vals = [18, 22, 15, 30, 24, 20, 27, 19]
    maxv = max(vals)
    base_y = 580
    bw = 34
    gap = (W - 96 - bw * 8) / 7
    for i, v in enumerate(vals):
        x = 48 + i * (bw + gap)
        h = int(330 * v / maxv)
        parts = [(0.45, (245, 158, 11)), (0.3, (16, 185, 129)), (0.25, (59, 130, 246))]
        yy = base_y
        for frac, col in parts:
            ph = h * frac
            d.rounded_rectangle((x, yy - ph, x + bw, yy), radius=6, fill=col)
            yy -= ph
        d.text((x - 2, base_y + 10), f"W{i + 1}", font=font(13), fill=DIM)
    for label, value, color in [("This week", "₹6,840", TEXT), ("vs last week", "▼ 12%", POS), ("Weekly average", "₹5,930", TEXT), ("Top category", "🍔 Food", TEXT)]:
        pass
    stats = [("This week", "₹6,840", None), ("vs last week", "▼ 12%", POS), ("Weekly average", "₹5,930", None), ("Top category", "Food", None)]
    for i, (lab, val, col) in enumerate(stats):
        x = 24 if i % 2 == 0 else W // 2 + 6
        y = 640 + (i // 2) * 120
        rrect(d, (x, y, x + W // 2 - 30, y + 104), 22, PANEL)
        d.text((x + 20, y + 18), lab, font=font(15), fill=DIM)
        d.text((x + 20, y + 48), val, font=font(22, True), fill=col or TEXT)
    nav(d, 4)
    finish(img, "trends.png")


def updates():
    img, d = base("Updates")
    rrect(d, (24, 120, W - 24, 200), 22, PANEL)
    d.text((44, 134), "Installed version", font=font(15), fill=DIM)
    d.text((44, 158), "v1.4", font=font(26, True), fill=TEXT)
    rrect(d, (24, 224, W - 24, 500), 24, PANEL)
    d.text((44, 246), "Version 1.5 is available", font=font(21, True), fill=AMBER)
    d.text((44, 282), "Splits now support percentages,", font=font(17), fill=DIM)
    d.text((44, 306), "and the Add button stays visible.", font=font(17), fill=DIM)
    rrect(d, (44, 390, W - 44, 446), 22, ACCENT)
    d.text((W // 2 - 90, 404), "Download & install", font=font(19, True), fill=BG)
    d.text((44, 466), "Your data is kept.", font=font(14), fill=DIM)
    rrect(d, (24, 524, W - 24, 640), 24, PANEL)
    d.text((44, 544), "Latest push to main", font=font(15), fill=DIM)
    d.text((44, 570), "Publish update v1.5", font=font(19, True), fill=TEXT)
    d.text((44, 600), "1 Dec 2026, 10:14 pm", font=font(15), fill=DIM)
    d.rounded_rectangle((24, 664, W - 24, 720), radius=22, outline=DIM, width=2)
    d.text((W // 2 - 110, 683), "Check for updates", font=font(18, True), fill=ACCENT)
    nav(d, -1)
    finish(img, "updates.png")


def plan():
    img, d = base("Needs & Wants")
    rrect(d, (24, 110, W - 24, 370), 24, PANEL)
    d.text((44, 130), "This month", font=font(19, True), fill=TEXT)
    x0, x1, y = 44, W - 44, 166
    parts = [(0.46, (56, 189, 248)), (0.31, (249, 115, 22)), (0.15, (52, 211, 153)), (0.08, (60, 70, 90))]
    cx = x0
    for frac, col in parts:
        w = (x1 - x0) * frac
        d.rectangle((cx, y, cx + w, y + 12), fill=col)
        cx += w
    rows = [
        ("Need", "₹18,400", "of ₹25,000", 0.74, (56, 189, 248)),
        ("Want", "₹9,850", "of ₹15,000", 0.66, (249, 115, 22)),
        ("Saving", "₹12,000", "of ₹10,000", 1.0, (52, 211, 153)),
    ]
    yy = 200
    for name, amt, plan_txt, frac, col in rows:
        d.text((44, yy), name, font=font(18, True), fill=TEXT)
        d.text((x1 - 190, yy), amt, font=font(18, True), fill=TEXT)
        d.text((x1 - 90, yy), plan_txt, font=font(14), fill=DIM)
        d.rounded_rectangle((44, yy + 30, x1, yy + 38), radius=4, fill=(30, 38, 64))
        d.rounded_rectangle((44, yy + 30, 44 + (x1 - 44) * frac, yy + 38), radius=4, fill=col)
        yy += 54
    rrect(d, (24, 388, W - 24, 940), 24, PANEL)
    d.text((44, 408), "Your monthly split", font=font(19, True), fill=TEXT)
    d.text((44, 436), "Enter income and percentages. Savings is what's left.", font=font(13), fill=DIM)
    rrect(d, (44, 456, W - 44, 500), 14, PANEL2)
    d.text((64, 468), "Income  ₹50,000", font=font(17), fill=TEXT)
    rrect(d, (44, 516, 44 + (W - 88) / 2 - 6, 560), 14, PANEL2)
    d.text((64, 529), "Needs  50 %", font=font(16), fill=TEXT)
    rrect(d, (44 + (W - 88) / 2 + 6, 516, W - 44, 560), 14, PANEL2)
    d.text((64 + (W - 88) / 2 + 6, 529), "Wants  30 %", font=font(16), fill=TEXT)
    d.text((44, 576), "Savings  20 % (what's left)  =  ₹10,000", font=font(14), fill=DIM)

    def chips(x, y, labels, selected):
        cx = x
        for t in labels:
            tw = d.textlength(t, font=font(13, True)) + 18
            rrect(d, (cx, y, cx + tw, y + 30), 12, ACCENT if t == selected else PANEL2)
            d.text((cx + 9, y + 7), t, font=font(13, True), fill=BG if t == selected else TEXT)
            cx += tw + 6

    chips(44, 606, ["50/30/20", "60/20/20", "40/30/30"], "50/30/20")
    d.text((44, 650), "Need ₹25,000  ·  Want ₹15,000  ·  Savings ₹10,000 a month", font=font(13), fill=DIM)
    d.text((44, 690), "Alerts", font=font(19, True), fill=TEXT)
    d.text((44, 716), "Off means no notification at all.", font=font(13), fill=DIM)
    opts = ["Off", "50%", "60%", "70%", "80%", "90%", "100%"]
    d.text((44, 742), "Need", font=font(15, True), fill=TEXT)
    chips(44, 764, opts, "80%")
    d.text((44, 806), "Want", font=font(15, True), fill=TEXT)
    chips(44, 828, opts, "Off")
    d.text((44, 870), "Saving", font=font(15, True), fill=TEXT)
    chips(44, 892, opts, "100%")
    rrect(d, (24, 958, W - 24, 1046), 22, (20, 50, 44))
    d.text((44, 976), "Needs alert at 80%: you'll be told at ₹20,000", font=font(17, True), fill=POS)
    d.text((44, 1008), "Wants are set to Off, so you won't get any wants alerts.", font=font(14), fill=DIM)
    nav(d, 2)
    finish(img, "plan.png")


if __name__ == "__main__":
    overview()
    activity()
    split()
    trends()
    updates()
    plan()
    print("wrote", sorted(p.name for p in OUT.glob("*.png")))
