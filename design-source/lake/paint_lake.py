"""Paints the lake behind Home and the first-time screens, and saves it into the app.

Run:   python design-source/lake/paint_lake.py            (about 40 seconds)
Needs: pip install numpy scipy pillow

Nothing here is a photo: every hill, palm and ripple is worked out below, so there is no photographer to
credit. The colours are mixed from the app's own palette (Palette.kt). The random numbers are seeded, so
running it again gives the same pictures.

Positions are in "screen widths": x goes from 0 at the left to 1 at the right, and y uses the same unit
downwards, so a circle stays round whatever the size of the picture.
"""
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw
from scipy.ndimage import gaussian_filter, map_coordinates, zoom

DRAWABLES = Path(__file__).parents[2] / 'app/src/main/res/drawable-nodpi'

SCENE = 1233                   # the width, in pixels, that the palms were drawn for
LIGHT_X, LIGHT_Y = .60, .455   # the middle of the sun, and of the moon
HORIZON = .515                 # where the water starts

# ---- Colours ----


def rgb(code):
    return np.array([int(code[i:i + 2], 16) for i in (0, 2, 4)]) / 255


def half(a, b, amount):
    """One colour part of the way to another."""
    return a + (b - a) * amount


FIELD, CREAM, CHIP, DISC = map(rgb, ('E8EAE1', 'F7F5ED', 'DEE2D9', 'D3DBD2'))
DEEP, GREEN, MID, NIGHT, BLACK = map(rgb, ('17382D', '245847', '1E483A', '182724', '08100D'))
GOLD, PALE, SAGE = map(rgb, ('C9A24B', 'F0D590', '8FA597'))

# What changes between day and night. The place itself never does.
#   sky: colours from the top of the picture down to the horizon.   clouds: two layers, each a colour and a strength.
#   glows: size, strength, colour.   hills: far to near, each a colour and how much haze sits on it.
#   water, sparkle: the tint of the lake and of the light on it.   page: the screen colour it fades into.
SUNRISE = dict(
    sky=((0, half(DISC, SAGE, .22)), (.45, FIELD), (.75, half(CREAM, PALE, .35)), (1, half(PALE, GOLD, .22))),
    clouds=((half(CREAM, PALE, .5), .75), (half(SAGE, GOLD, .35), .5)),
    glows=((.62, .5, PALE), (.27, .62, half(PALE, CREAM, .3)), (.1, .8, CREAM)), disc=np.array([1, .995, .965]),
    hills=((SAGE, .68), (SAGE, .3), (GREEN, .34)), haze=half(PALE, GOLD, .25), haze_near=.5,
    land=half(DEEP, GREEN, .25), land_lit=(GOLD, .55), water=(half(SAGE, CREAM, .55), .2, .25),
    sparkle=(np.array([1, .985, .92]), 1), page=FIELD, stars=0)
MOONRISE = dict(
    sky=((0, half(BLACK, NIGHT, .75)), (.45, DEEP), (.8, half(DEEP, GREEN, .7)), (1, half(GREEN, SAGE, .42))),
    clouds=((half(SAGE, GREEN, .35), .30), (half(PALE, SAGE, .5), .22)),
    glows=((.55, .30, half(SAGE, GREEN, .3)), (.22, .42, half(SAGE, PALE, .5)), (.085, .75, PALE)), disc=half(CREAM, PALE, .22),
    hills=((GREEN, .30), (MID, .22), (DEEP, .20)), haze=half(SAGE, PALE, .25), haze_near=.34,
    land=half(BLACK, DEEP, .30), land_lit=(half(SAGE, GREEN, .4), .30), water=(half(BLACK, DEEP, .75), .22, .20),
    sparkle=(np.array([1, .985, .92]), .95), page=NIGHT, stars=.9)

# ---- Tools ----


def mix(under, over, strength):
    """Lays one picture over another. `strength` runs from 0 to 1 for every pixel."""
    return under + (over - under) * np.clip(strength, 0, 1)[..., None]


def smooth(start, end, value):
    """0 before `start`, 1 after `end`, and a soft step between."""
    t = np.clip((value - start) / (end - start), 0, 1)
    return t * t * (3 - 2 * t)


class Canvas:
    """The size of a picture, and which part of the scene it shows."""

    def __init__(self, width, height, closer=1., left=0., top=0.):
        self.w, self.h, self.left, self.top = width, height, left, top
        self.unit = width * closer  # pixels in one screen width of the scene
        rows, self.columns = np.mgrid[0:height, 0:width].astype(float)
        self.x, self.y = self.columns / self.unit + left, rows / self.unit + top

    def noise(self, across, down, seed, octaves):
        """Cloud-like noise from 0 to 1, with about `across` by `down` blobs."""
        rng, out, total = np.random.default_rng(seed), np.zeros((self.h, self.w)), 0
        for o in range(octaves):
            nx, ny = int(across * 2 ** o) + 3, int(down * 2 ** o) + 3
            grid = zoom(rng.random((ny, nx)), (self.h / (ny - 2), self.w / (nx - 2)), order=3)[:self.h, :self.w]
            out[:grid.shape[0], :grid.shape[1]] += grid * .5 ** o
            total += .5 ** o
        return np.clip(out / total, 0, 1)

    def ridge(self, across, seed, octaves):
        """The same noise along a single line, for the tops of hills."""
        rng, out, total = np.random.default_rng(seed), np.zeros(self.w), 0
        for o in range(octaves):
            nx = int(across * 2 ** o) + 3
            row = zoom(rng.random((2 ** o + 3, nx))[0], self.w / (nx - 2), order=3)[:self.w]
            out[:len(row)] += row * .5 ** o
            total += .5 ** o
        return np.clip(out / total, 0, 1)


# ---- The scene, from back to front ----


def paint_sky(c, look):
    stops, t = look['sky'], c.y / HORIZON
    sky = np.stack([np.interp(t, [s[0] for s in stops], [s[1][i] for s in stops]) for i in range(3)], -1)
    if look['stars']: sky = mix(sky, CREAM, look['stars'] * stars(c) * smooth(.46, .30, c.y))
    clouds = c.noise(2.2, 9, 5, 6)
    band = smooth(.02, .2, c.y) * smooth(.5, .3, c.y) * smooth(.5, .74, clouds)
    (body, body_strength), (edge, edge_strength) = look['clouds']
    sky = mix(sky, body, band * body_strength)
    sky = mix(sky, edge, smooth(.56, .8, np.roll(clouds, -14, 0)) * band * edge_strength)
    away = np.hypot(c.x - LIGHT_X, c.y - LIGHT_Y)
    for size, strength, colour in look['glows']: sky = mix(sky, colour, strength * np.exp(-(away / size) ** 2 * 2))
    return mix(sky, look['disc'], smooth(.047, .043, away))


def stars(c):
    rng, dots, lowest = np.random.default_rng(4), np.zeros((c.h, c.w)), round((520 / SCENE - c.top) * c.unit)
    for _ in range(int(170 * c.w * c.h / (1233 * 1080))): dots[rng.integers(0, lowest), rng.integers(0, c.w)] = rng.random() ** 3 * 26
    return gaussian_filter(dots, 1.25)


def add_hills(c, look, scene):
    near_light = np.exp(-(np.hypot(c.x - LIGHT_X, c.y - LIGHT_Y) / .2) ** 2)
    for i, (base, rise) in enumerate(((.488, .05), (.502, .036), (.514, .024))):
        tone, haze = look['hills'][i]
        top = base - rise * (c.ridge(2.6 + i * 1.7, 20 + i, 6) - .3) * 1.7
        body = mix(np.broadcast_to(tone, scene.shape), look['haze'], haze + look['haze_near'] * near_light)
        scene = mix(scene, body, smooth(-.0012, .0012, c.y - top))
    return scene


def add_palms(c, look, scene):
    """The bank on the right and its three palms, as one dark shape."""
    s, big = 2, Image.new('L', (c.w * 2, c.h * 2))  # drawn at twice the size, for clean edges
    k = c.unit / SCENE
    for x, height, lean, size, seed in ((1108, 268, -34, 1.02, 3), (1034, 178, 30, .78, 8), (1186, 206, 26, .9, 12)):
        draw_palm(ImageDraw.Draw(big), (x - c.left * SCENE) * k, (640 - c.top * SCENE) * k, height * k, lean * k, size * k, seed, s)
    palms = np.asarray(big.resize((c.w, c.h), Image.LANCZOS)) / 255.
    top = HORIZON + .004 - .055 * smooth(.66, 1.06, c.x) * (.75 + .5 * c.ridge(9, 40, 4))
    bank = smooth(0, .003, c.y - top) * smooth(.66, .7, c.x)
    light, strength = look['land_lit']
    tone = mix(np.broadcast_to(look['land'], scene.shape), light, strength * np.exp(-((c.x - LIGHT_X) / .3) ** 2))
    return mix(scene, tone, np.maximum(palms, bank))


def draw_palm(draw, x, y, height, lean, size, seed, s):
    rng, t = np.random.default_rng(seed), np.linspace(0, 1, 40)
    trunk = np.stack([x + lean * t ** 1.8, y - height * t], -1)
    for (a, b), along in zip(trunk, t):
        r = (5.2 - 2.8 * along) * size
        draw.ellipse([(a - r) * s, (b - r * 1.6) * s, (a + r) * s, (b + r * 1.6) * s], fill=255)
    for angle in np.linspace(-208, 28, 11) + rng.normal(0, 7, 11):
        a, length, k = np.radians(angle), size * rng.uniform(78, 104), np.linspace(0, 1, 34)[:, None]
        frond = trunk[-1] + np.hstack([np.cos(a) * length * k, np.sin(a) * length * k + 58 * size * k ** 2.1])
        draw.line([tuple(p * s) for p in frond], fill=255, width=int(2.2 * size * s))
        for i in range(3, 34):
            along = frond[i] - frond[i - 1]; along /= np.linalg.norm(along) + 1e-9
            leaf = size * 21 * np.sin(np.pi * (i / 35) ** .62) + 2
            for side in (-1, 1):
                way = along * .75 + np.array([-along[1], along[0]]) * side * .5 + [0, .28]
                draw.line([tuple(frond[i] * s), tuple((frond[i] + way * leaf) * s)], fill=255, width=max(1, int(1.15 * size * s)))


def add_water(c, look, scene):
    """The scene upside down, pushed about by ripples that grow towards us."""
    depth = np.clip((c.y - HORIZON) / (1080 / SCENE - HORIZON), 0, 1)
    ripple = c.noise(5, 150, 60, 3) - .5
    from_y = (HORIZON - (c.y - HORIZON) * 1.12 - c.top) * c.unit + ripple * 34 * (depth + .05)
    from_x = c.columns + ripple * 58 * (depth + .1)
    where = [np.clip(from_y, 0, c.h - 1), from_x]
    mirror = np.stack([map_coordinates(scene[..., i], where, order=1, mode='reflect') for i in range(3)], -1)
    tint, near, far = look['water']
    mirror = mix(gaussian_filter(mirror, (1.2, 5, 0)), tint, near + far * depth)
    glitter = smooth(.58, .72, c.noise(16, 190, 61, 2)) * np.exp(-((c.x - LIGHT_X) / (.045 + .16 * depth)) ** 2) * (1 - depth * .7)
    colour, strength = look['sparkle']
    return mix(scene, mix(mirror, colour, glitter * strength), smooth(-.0015, .0015, c.y - HORIZON))


def paint(name, look, shape, fade):
    c = Canvas(*shape)
    picture = add_water(c, look, add_palms(c, look, add_hills(c, look, paint_sky(c, look))))
    # Fine grain keeps the sky from showing bands. It goes last-but-one, so the bottom edge is exactly the screen's colour.
    picture = picture + np.random.default_rng(1).normal(0, .012, (c.h, c.w))[..., None]
    picture = mix(picture, look['page'], smooth(*fade, c.y))
    pixels = (np.clip(picture, 0, 1) * 255).round().astype('uint8')
    Image.fromarray(pixels).save(DRAWABLES / f'{name}.webp', quality=80, method=6)


HOME = (1233, 1080)                      # 411 x 360 dp at 3x
OPENING = (822, 1240, 1.6, .335, -.085)  # 411 x 620 dp at 2x: closer in, with more sky above
PICTURES = (
    ('lake_day', SUNRISE, HOME, (.60, .80)), ('lake_night', MOONRISE, HOME, (.60, .80)),
    ('lake_tall_day', SUNRISE, OPENING, (.56, .80)), ('lake_tall_night', MOONRISE, OPENING, (.56, .80)),
)

if __name__ == '__main__':
    with ProcessPoolExecutor(len(PICTURES)) as pool:
        for job in [pool.submit(paint, *picture) for picture in PICTURES]: job.result()
