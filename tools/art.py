"""Рисует оригинальных чиби-персонажей для стилей меню (200x300 PNG)."""
from PIL import Image, ImageDraw
import math, os

S = 4  # суперсэмплинг
W, H = 200, 300
OUT = os.path.join(os.path.dirname(__file__), "../src/main/resources/assets/visualhud/textures/menu")
LINE = (38, 24, 40, 255)


def P(pts):
    return [(x * S, y * S) for x, y in pts]


def curve(*p, n=24):
    """Кривая Безье по контрольным точкам."""
    out = []
    for i in range(n + 1):
        t = i / n
        q = list(p)
        while len(q) > 1:
            q = [((1 - t) * a[0] + t * b[0], (1 - t) * a[1] + t * b[1]) for a, b in zip(q, q[1:])]
        out.append(q[0])
    return out


def shape(d, pts, fill, line=LINE, w=2.2):
    d.polygon(P(pts), fill=fill)
    if line:
        d.line(P(pts + pts[:2]), fill=line, width=int(w * S), joint="curve")


def oval(d, x0, y0, x1, y1, fill, line=LINE, w=2.2):
    d.ellipse([x0 * S, y0 * S, x1 * S, y1 * S], fill=fill, outline=line, width=int(w * S) if line else 0)


def stroke(d, pts, color=LINE, w=2.0):
    d.line(P(pts), fill=color, width=max(1, int(w * S)), joint="curve")


def eye(d, cx, cy, iris, dark, sharp=False):
    top = cy - (12 if sharp else 17)
    oval(d, cx - 13, top, cx + 13, cy + 17, (255, 255, 255, 255), None)
    oval(d, cx - 10, top + 2, cx + 10, cy + 16, iris, None)
    oval(d, cx - 6, cy - 6, cx + 6, cy + 11, dark, None)
    oval(d, cx - 8, top + 4, cx, top + 13, (255, 255, 255, 255), None)
    oval(d, cx + 3, cy + 7, cx + 8, cy + 12, (255, 255, 255, 220), None)
    if sharp:
        stroke(d, [(cx - 16, top + 3), (cx - 4, top - 1), (cx + 16, top + 2)], w=4.5)
    else:
        stroke(d, curve((cx - 16, cy - 8), (cx, cy - 26), (cx + 16, cy - 9)), w=4.5)


def face(d, iris, dark, sharp=False, mouth="smile"):
    skin = (255, 226, 208, 255)
    shape(d, curve((48, 82), (46, 150), (100, 170)) + curve((100, 170), (154, 150), (152, 82))
          + curve((152, 82), (100, 30), (48, 82)), skin)
    eye(d, 76, 116, iris, dark, sharp)
    eye(d, 124, 116, iris, dark, sharp)
    for x in (62, 138):
        oval(d, x - 9, 135, x + 9, 143, (255, 140, 150, 110), None)
    stroke(d, [(99, 134), (101, 137)], (210, 140, 130, 255), 1.6)
    if mouth == "smile":
        stroke(d, curve((91, 147), (100, 157), (109, 147)), w=2)
    elif mouth == "cat":
        stroke(d, curve((89, 147), (94, 155), (100, 148)) + curve((100, 148), (106, 155), (111, 147)), w=2)
    else:
        stroke(d, curve((92, 150), (102, 152), (112, 146)), w=2)


def body(d, main, trim, skirt=None):
    skin = (255, 226, 208, 255)
    # ноги и обувь
    for x in (80, 108):
        shape(d, [(x, 232), (x + 13, 232), (x + 12, 276), (x + 1, 276)], skin if skirt else (46, 40, 56, 255))
        shape(d, curve((x - 4, 290), (x - 2, 268), (x + 15, 272), (x + 17, 290)), trim)
    # руки
    for side in (-1, 1):
        sx = 100 + side * 26
        shape(d, [(sx, 170), (sx + side * 24, 214), (sx + side * 13, 222), (sx - side * 6, 188)], main)
        oval(d, sx + side * 18 - 8, 212, sx + side * 18 + 8, 228, skin)
    # туловище
    shape(d, [(77, 164), (123, 164), (130, 222), (70, 222)], main)
    if skirt:
        shape(d, [(72, 214), (128, 214), (146, 248), (54, 248)], skirt)
        for x in (70, 85, 100, 115, 130):
            stroke(d, [(100 + (x - 100) * 0.62, 217), (x, 247)], w=1.4)
    else:
        shape(d, [(70, 218), (130, 218), (134, 246), (104, 246), (100, 232), (96, 246), (66, 246)], main)
    shape(d, [(77, 213), (123, 213), (125, 222), (75, 222)], trim)


def bangs(d, color, shine, points):
    top = curve((42, 112), (30, 22), (100, 24)) + curve((100, 24), (170, 22), (158, 112))
    shape(d, top + points, color)
    stroke(d, curve((62, 52), (100, 34), (138, 52)), shine, 5)


def sakura():
    hair, shine = (255, 150, 190, 255), (255, 214, 230, 255)
    img, d = new()
    for side in (-1, 1):  # хвостики
        X = lambda x: 100 + side * x
        shape(d, curve((X(52), 68), (X(108), 80), (X(78), 170), (X(96), 232))
              + curve((X(96), 232), (X(50), 196), (X(58), 140), (X(44), 100)), hair)
        stroke(d, curve((X(68), 96), (X(80), 130), (X(68), 176)), shine, 3)
    body(d, (250, 244, 250, 255), (214, 66, 112, 255), skirt=(120, 54, 96, 255))
    shape(d, [(86, 166), (100, 180), (114, 166), (108, 190), (100, 182), (92, 190)], (214, 66, 112, 255))
    face(d, (232, 70, 130, 255), (120, 20, 70, 255))
    bangs(d, hair, shine, [(152, 130), (141, 92), (128, 108), (118, 74), (102, 102), (90, 72), (74, 106),
                           (64, 86), (54, 128), (48, 138)])
    for cx in (46, 154):  # цветки
        for k in range(5):
            a = k * math.tau / 5 - math.pi / 2
            oval(d, cx + math.cos(a) * 8 - 7, 70 + math.sin(a) * 8 - 7,
                 cx + math.cos(a) * 8 + 7, 70 + math.sin(a) * 8 + 7, (255, 236, 244, 255), w=1.4)
        oval(d, cx - 4, 66, cx + 4, 74, (255, 196, 60, 255), None)
    for x, y in ((22, 40), (178, 190), (30, 250), (168, 30), (14, 160)):
        oval(d, x, y, x + 10, y + 7, (255, 176, 208, 230), None)
    return img


def samurai():
    hair, shine = (40, 34, 48, 255), (196, 40, 60, 255)
    img, d = new()
    # катана за спиной
    stroke(d, [(30, 250), (178, 54)], LINE, 10)
    stroke(d, [(31, 248), (150, 92)], (120, 20, 34, 255), 6)
    stroke(d, [(152, 90), (176, 57)], (232, 226, 214, 255), 6)
    stroke(d, [(142, 84), (162, 100)], (230, 180, 60, 255), 6)
    shape(d, curve((48, 70), (14, 130), (36, 190)) + [(56, 160), (62, 188), (78, 150), (122, 150),
          (140, 186), (146, 160), (166, 188)] + curve((166, 188), (186, 130), (152, 70)), hair)
    body(d, (52, 36, 48, 255), (186, 34, 52, 255))
    shape(d, [(80, 164), (100, 196), (120, 164), (112, 164), (100, 182), (88, 164)], (232, 226, 214, 255))
    face(d, (224, 40, 52, 255), (90, 0, 16, 255), sharp=True, mouth="smirk")
    bangs(d, hair, shine, [(160, 136), (140, 96), (136, 118), (116, 76), (108, 112), (88, 72),
                           (80, 122), (68, 90), (48, 134), (44, 144)])
    shape(d, curve((45, 76), (100, 50), (155, 76)) + curve((155, 89), (100, 63), (45, 89)), (186, 34, 52, 255))
    shape(d, [(154, 80), (188, 66), (176, 84), (192, 98), (154, 90)], (186, 34, 52, 255))
    oval(d, 93, 60, 107, 74, (230, 180, 60, 255), w=1.6)
    return img


def neko():
    hair, shine = (226, 240, 255, 255), (130, 206, 255, 255)
    img, d = new()
    stroke(d, curve((122, 226), (196, 250), (192, 170), (164, 176)), LINE, 17)
    stroke(d, curve((122, 226), (196, 250), (192, 170), (164, 176)), hair, 12)
    shape(d, curve((48, 68), (16, 140), (38, 206)) + curve((38, 206), (70, 214), (76, 160)) + [(124, 160)]
          + curve((124, 160), (130, 214), (162, 206)) + curve((162, 206), (184, 140), (152, 68)), hair)
    for side in (-1, 1):  # уши
        X = lambda x: 100 + side * x
        shape(d, [(X(20), 44), (X(62), 8), (X(62), 78)], hair)
        shape(d, [(X(33), 45), (X(54), 25), (X(54), 62)], (255, 168, 190, 255), None)
    body(d, (44, 66, 116, 255), (96, 220, 255, 255), skirt=(30, 40, 72, 255))
    oval(d, 93, 166, 107, 180, (255, 210, 70, 255), w=1.6)
    face(d, (50, 180, 255, 255), (10, 60, 130, 255), mouth="cat")
    bangs(d, hair, shine, [(156, 132), (142, 94), (126, 114), (112, 76), (98, 110), (86, 74), (72, 112),
                           (60, 90), (46, 138)])
    stroke(d, curve((42, 104), (36, 12), (164, 12), (158, 104)), LINE, 8)
    stroke(d, curve((42, 104), (36, 12), (164, 12), (158, 104)), (44, 66, 116, 255), 5)
    for x in (30, 150):  # наушники
        oval(d, x, 92, x + 20, 136, (44, 66, 116, 255))
        oval(d, x + 5, 102, x + 15, 126, (96, 220, 255, 255), None)
    return img


def new():
    img = Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0))
    return img, ImageDraw.Draw(img, "RGBA")


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for name, fn in (("sakura", sakura), ("samurai", samurai), ("neko", neko)):
        fn().resize((W, H), Image.LANCZOS).save(os.path.join(OUT, name + ".png"))
