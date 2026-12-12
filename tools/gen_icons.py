from PIL import Image, ImageDraw, ImageFilter
import numpy as np
import os

SRC = 'assets-src/logo.jpg'


def load_tile():
    rgb = Image.open(SRC).convert('RGB')
    a = np.asarray(rgb).astype(np.float32)
    lum = a @ np.array([0.299, 0.587, 0.114], dtype=np.float32)

    navy = np.median(a[lum < 40], axis=0)
    navy_l = float(navy @ np.array([0.299, 0.587, 0.114]))

    probe = Image.fromarray(np.where(lum > 200, 255, 0).astype(np.uint8))
    probe.putpixel((0, 0), 255)
    ImageDraw.floodfill(probe, (0, 0), 128)
    outside = np.asarray(probe) == 128

    band = np.asarray(Image.fromarray((outside * 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(7))) > 0
    t = np.clip((lum - navy_l) / (250.0 - navy_l), 0, 1)
    alpha = np.where(outside, 0.0, np.where(band, 1.0 - t, 1.0))
    out = a.copy()
    out[band & ~outside] = navy
    out[outside] = navy

    rgba = np.dstack([out, alpha * 255]).clip(0, 255).astype(np.uint8)
    img = Image.fromarray(rgba, 'RGBA')

    box = Image.fromarray((alpha * 255).astype(np.uint8)).point(lambda v: 255 if v > 128 else 0).getbbox()
    img = img.crop(box)
    w, h = img.size
    s = min(w, h)
    l, t0 = (w - s) // 2, (h - s) // 2
    return img.crop((l, t0, l + s, t0 + s)), tuple(int(round(v)) for v in navy)


tile, NAVY = load_tile()


def sized(size):
    return tile.resize((size, size), Image.LANCZOS)


os.makedirs('res/drawable-nodpi', exist_ok=True)

Image.new('RGB', (108, 108), NAVY).save('res/drawable-nodpi/ic_bg.png')
fg = Image.new('RGBA', (432, 432), (0, 0, 0, 0))
m = sized(round(432 * 0.66))
fg.alpha_composite(m, ((432 - m.width) // 2, (432 - m.height) // 2))
fg.save('res/drawable-nodpi/ic_fg.png')

sized(192).save('res/drawable-nodpi/logo_mark.png')

for d, s in [('mdpi', 48), ('hdpi', 72), ('xhdpi', 96), ('xxhdpi', 144), ('xxxhdpi', 192)]:
    os.makedirs('res/mipmap-' + d, exist_ok=True)
    sized(s).save('res/mipmap-%s/ic_launcher.png' % d)

print('navy', NAVY)
