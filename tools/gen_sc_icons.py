#!/usr/bin/env python3
import os
import sys

STROKE = 1.8


def n(v):
    s = ('%.2f' % v).rstrip('0').rstrip('.')
    return s if s not in ('-0', '') else '0'


def circ(cx, cy, r):
    return 'M%s,%sa%s,%s 0 1,0 %s,0a%s,%s 0 1,0 %s,0z' % (n(cx - r), n(cy), n(r), n(r), n(2 * r), n(r), n(r), n(-2 * r))


def rrect(x, y, w, h, r):
    return ('M%s,%sh%sa%s,%s 0 0,1 %s,%sv%sa%s,%s 0 0,1 %s,%sh%sa%s,%s 0 0,1 %s,%sv%sa%s,%s 0 0,1 %s,%sz' % (
        n(x + r), n(y), n(w - 2 * r), n(r), n(r), n(r), n(r), n(h - 2 * r), n(r), n(r), n(-r), n(r),
        n(-(w - 2 * r)), n(r), n(r), n(-r), n(-r), n(-(h - 2 * r)), n(r), n(r), n(r), n(-r)))


def ellipse(cx, cy, rx, ry):
    return 'M%s,%sa%s,%s 0 1,0 %s,0a%s,%s 0 1,0 %s,0z' % (n(cx - rx), n(cy), n(rx), n(ry), n(2 * rx), n(rx), n(ry), n(-2 * rx))


def line(x1, y1, x2, y2):
    return 'M%s,%sL%s,%s' % (n(x1), n(y1), n(x2), n(y2))


def dot(cx, cy, r=1.1):
    return circ(cx, cy, r)


ICONS = []


def icon(key, name, strokes, dots=()):
    ICONS.append((key, name, list(strokes), list(dots)))


icon('sc_cat', 'Cat', [
    'M5,9V4.5L9.2,7.2Q12,6.5 14.8,7.2L19,4.5V9Q20.5,11 20.5,13.5Q20.5,19.5 12,19.5Q3.5,19.5 3.5,13.5Q3.5,11 5,9Z',
    line(1.5, 14.2, 4.6, 14.9), line(22.5, 14.2, 19.4, 14.9), line(11, 16.4, 13, 16.4)],
    [dot(9, 12.2, 1.15), dot(15, 12.2, 1.15)])

icon('sc_paw', 'Paw', [
    'M12,12.4c-2.8,0-5,2.5-5,5c0,1.9,1.5,2.6,3,2.4c1-.1,1.4-.4,2-.4s1,.3,2,.4c1.5.2,3-.5,3-2.4c0-2.5-2.2-5-5-5z',
    circ(5.2, 10.4, 1.7), circ(9, 6.2, 1.8), circ(15, 6.2, 1.8), circ(18.8, 10.4, 1.7)])

icon('sc_rocket', 'Rocket', [
    'M12,2.5C16,5 17.6,9 17,14L15,16.5H9L7,14C6.4,9 8,5 12,2.5Z',
    circ(12, 9.4, 1.8),
    'M7.2,12.2L4,16V19L8.6,16.6', 'M16.8,12.2L20,16V19L15.4,16.6', 'M10.4,19.2Q12,22.4 13.6,19.2'])

icon('sc_flame', 'Flame', [
    'M12,2.5C13,6 17.6,8 17.6,13.6A5.6,5.6 0 0,1 6.4,13.6C6.4,11.6 7.4,10 8.8,9C9,10.5 9.8,11 10.6,11C10.2,8 10.8,5 12,2.5Z',
    'M12,19a2.2,2.2 0 0,1-2.2-2.2c0-1.2 1-2 2.2-3.2c1.2,1.2 2.2,2 2.2,3.2A2.2,2.2 0 0,1 12,19z'])

icon('sc_leaf', 'Leaf', [
    'M20,4C9,4 4.5,9 4.5,15c0,2.2 .8,3.8 1.8,4.7C7,13 11,9.8 15,8.5C11.5,10.6 8.5,14 7.3,19.3C9,20.4 10.8,20.5 12.5,20C18,18.5 20.5,12 20,4Z',
    line(4, 21, 6.6, 18.4)])

icon('sc_heart', 'Heart', [
    'M12,20C4.5,14.8 3,11.5 3,8.8A4.6,4.6 0 0,1 12,7.2A4.6,4.6 0 0,1 21,8.8C21,11.5 19.5,14.8 12,20Z',
    'M6.4,9.2Q6.6,7.6 8.2,7.2'])

icon('sc_gem', 'Gem', [
    'M7,4H17L21.5,9.5L12,20.5L2.5,9.5Z', line(2.5, 9.5, 21.5, 9.5), 'M9.5,9.5L12,4L14.5,9.5L12,20.5Z'])

icon('sc_crown', 'Crown', [
    'M3.5,18.5L2.6,7.6L8,12L12,5L16,12L21.4,7.6L20.5,18.5Z', line(4.2, 21.5, 19.8, 21.5)],
    [dot(12, 15, 1.2)])

icon('sc_flag', 'Flag', [
    line(5.5, 3, 5.5, 21.5), 'M5.5,4.5H18.5L15.4,8.8L18.5,13H5.5'], [dot(5.5, 21.5, 1.0)])

icon('sc_bell', 'Bell', [
    'M6,17V11A6,6 0 0,1 18,11V17L19.6,18.6H4.4Z', 'M10,21.2Q12,22.8 14,21.2', line(12, 2.4, 12, 4.6)])

icon('sc_bookmark', 'Bookmark', [
    'M7,3.5H17A1.5,1.5 0 0,1 18.5,5V21L12,16.5L5.5,21V5A1.5,1.5 0 0,1 7,3.5Z'], [dot(12, 9, 1.3)])

icon('sc_target', 'Target', [
    circ(12, 12, 8.4), circ(12, 12, 4.4), line(12, 1.8, 12, 3.6), line(12, 20.4, 12, 22.2),
    line(1.8, 12, 3.6, 12), line(20.4, 12, 22.2, 12)], [dot(12, 12, 1.4)])

icon('sc_chip', 'Chip', [
    rrect(6.8, 6.8, 10.4, 10.4, 2),
    line(9.5, 3, 9.5, 6.8), line(14.5, 3, 14.5, 6.8), line(9.5, 17.2, 9.5, 21), line(14.5, 17.2, 14.5, 21),
    line(3, 9.5, 6.8, 9.5), line(3, 14.5, 6.8, 14.5), line(17.2, 9.5, 21, 9.5), line(17.2, 14.5, 21, 14.5)],
    [dot(12, 12, 1.4)])

icon('sc_terminal', 'Terminal', [
    rrect(2.5, 4, 19, 16, 3), 'M6.6,9.6L10,12.4L6.6,15.2', line(12.4, 15.4, 17.4, 15.4)])

icon('sc_bug', 'Bug', [
    'M12,8.2c3,0 5,2.2 5,5.4c0,3.3-2,5.9-5,5.9s-5-2.6-5-5.9c0-3.2 2-5.4 5-5.4z', circ(12, 5.8, 1.9),
    line(10.6, 4.2, 9.2, 2.6), line(13.4, 4.2, 14.8, 2.6), line(12, 8.6, 12, 19.4),
    line(7.1, 11.2, 3.6, 9.6), line(7, 14, 3, 14), line(7.5, 17.4, 4.2, 19.6),
    line(16.9, 11.2, 20.4, 9.6), line(17, 14, 21, 14), line(16.5, 17.4, 19.8, 19.6)])

icon('sc_plug', 'Plug', [
    line(9, 3, 9, 7.4), line(15, 3, 15, 7.4), 'M6.5,7.4H17.5V11A5.5,5.5 0 0,1 12,16.5A5.5,5.5 0 0,1 6.5,11Z',
    line(12, 16.5, 12, 21.5)])

icon('sc_cloud', 'Cloud', [
    'M7,19A4.5,4.5 0 0,1 6.5,10.1A6,6 0 0,1 18,9.5A4.7,4.7 0 0,1 17.5,19Z', 'M12,16V11.6', 'M9.8,13.6L12,11.4L14.2,13.6'])

icon('sc_signal', 'Signal', [
    line(12, 13.4, 12, 21), line(9, 21, 15, 21),
    'M8.4,7.6A5,5 0 0,0 8.4,14.4', 'M15.6,7.6A5,5 0 0,1 15.6,14.4',
    'M5.2,4.9A9,9 0 0,0 5.2,17.1', 'M18.8,4.9A9,9 0 0,1 18.8,17.1'], [dot(12, 11, 1.8)])

icon('sc_music', 'Music', [
    'M9,17.4V5.2L19,3V15.2', circ(6.4, 17.4, 2.6), circ(16.4, 15.2, 2.6), line(9, 8.8, 19, 6.6)])

icon('sc_film', 'Film', [
    rrect(3, 4.5, 18, 15, 2.5), line(7.6, 4.5, 7.6, 19.5), line(16.4, 4.5, 16.4, 19.5),
    line(3, 9, 7.6, 9), line(3, 12, 7.6, 12), line(3, 15, 7.6, 15),
    line(16.4, 9, 21, 9), line(16.4, 12, 21, 12), line(16.4, 15, 21, 15)])

icon('sc_mic', 'Mic', [
    rrect(9, 2.5, 6, 11, 3), 'M5.5,11A6.5,6.5 0 0,0 18.5,11', line(12, 17.5, 12, 21.5), line(8.6, 21.5, 15.4, 21.5)])

icon('sc_headphones', 'Headphones', [
    'M4,15V12A8,8 0 0,1 20,12V15', rrect(3.4, 14, 4.2, 6.4, 1.9), rrect(16.4, 14, 4.2, 6.4, 1.9)])

icon('sc_coffee', 'Coffee', [
    'M5,9H17V14A5,5 0 0,1 12,19H10A5,5 0 0,1 5,14Z', 'M17,10.5H18.4A2.5,2.5 0 0,1 18.4,15.5H16.6',
    'M9,3.4q-1.3,1.6 0,3.2', 'M13,3.4q-1.3,1.6 0,3.2', line(4, 21.5, 18, 21.5)])

icon('sc_cart', 'Cart', [
    'M2.5,4H5L7.2,15H18L20,7.6H5.9'], [dot(9.2, 19.4, 1.6), dot(16.4, 19.4, 1.6)])

icon('sc_gift', 'Gift', [
    rrect(3.8, 10, 16.4, 11, 1.8), rrect(2.6, 6.6, 18.8, 3.4, 1.2), line(12, 6.6, 12, 21),
    'M12,6.6C10,2 5.4,3.4 8,6.6', 'M12,6.6C14,2 18.6,3.4 16,6.6'])

icon('sc_pin', 'Map pin', [
    'M12,21.5C7,15.5 5.5,12.5 5.5,9.5A6.5,6.5 0 0,1 18.5,9.5C18.5,12.5 17,15.5 12,21.5Z', circ(12, 9.5, 2.4)])

icon('sc_compass', 'Compass', [
    circ(12, 12, 9.4), 'M15.9,8.1L13.5,13.5L8.1,15.9L10.5,10.5Z'], [dot(12, 12, 1.0)])

icon('sc_umbrella', 'Umbrella', [
    'M2.5,12A9.5,9.5 0 0,1 21.5,12a3.17,3.17 0 0,0-6.33,0a3.17,3.17 0 0,0-6.34,0a3.17,3.17 0 0,0-6.33,0z',
    'M12,12V18.4A2,2 0 0,1 8,18.4', line(12, 2.2, 12, 3.2)])

icon('sc_wallet', 'Wallet', [
    rrect(3, 6.6, 18, 13.4, 3), line(6.8, 6.6, 15.2, 3.8), rrect(13.6, 11.8, 7.4, 4.6, 2.2)], [dot(16.6, 14.1, 0.9)])

icon('sc_notebook', 'Notebook', [
    rrect(5.2, 3, 14.4, 18, 2.2), line(5.2, 7.2, 2.8, 7.2), line(5.2, 12, 2.8, 12), line(5.2, 16.8, 2.8, 16.8),
    line(9.2, 8, 15.6, 8), line(9.2, 12, 15.6, 12), line(9.2, 16, 13.2, 16)])

icon('sc_chart', 'Chart', [
    'M3.4,3.4V20.6H21', rrect(7.2, 12.4, 3, 5.6, 0.8), rrect(12.2, 8.4, 3, 9.6, 0.8), rrect(17.2, 5, 3, 13, 0.8)])

icon('sc_layers', 'Layers', [
    'M12,3L21.5,8L12,13L2.5,8Z', 'M2.5,12L12,17L21.5,12', 'M2.5,16L12,21L21.5,16'])

icon('sc_puzzle', 'Puzzle', [
    'M4,8.5H9.3A2.2,2.2 0 1,1 13.7,8.5H18.5V12.3A2.2,2.2 0 1,1 18.5,16.7V20.5H4Z'], [dot(8.6, 15.4, 1.1)])

icon('sc_magnet', 'Magnet', [
    'M4.5,3.5H8.5V12A3.5,3.5 0 0,0 15.5,12V3.5H19.5V12A7.5,7.5 0 0,1 4.5,12Z', line(4.5, 7.6, 8.5, 7.6),
    line(15.5, 7.6, 19.5, 7.6)])

icon('sc_wand', 'Magic wand', [
    'M3.6,18.6L5.4,20.4L16.4,9.4L14.6,7.6Z',
    'M18,2.2L19.2,4.8L21.8,6L19.2,7.2L18,9.8L16.8,7.2L14.2,6L16.8,4.8Z'], [dot(21, 12, 0.8), dot(8.2, 5, 0.8)])

icon('sc_bulb', 'Idea', [
    'M12,2.8A6,6 0 0,1 15.8,13.6C15.2,14.3 15,15 15,16H9C9,15 8.8,14.3 8.2,13.6A6,6 0 0,1 12,2.8Z',
    line(9.4, 18.6, 14.6, 18.6), line(10, 21.2, 14, 21.2), 'M10.4,10.2L12,12L13.6,10.2'])

icon('sc_anchor', 'Anchor', [
    circ(12, 5, 2.2), line(12, 7.2, 12, 21), line(8, 10.6, 16, 10.6),
    'M3.5,13C4.5,18 8,20.6 12,21C16,20.6 19.5,18 20.5,13', 'M3.5,13L6,11.2', 'M20.5,13L18,11.2'])

icon('sc_cube', 'Cube', [
    'M12,2.5L20.5,7.2V16.8L12,21.5L3.5,16.8V7.2Z', 'M3.5,7.2L12,12L20.5,7.2', line(12, 12, 12, 21.5)])

icon('sc_atom', 'Atom', [
    (0, ellipse(12, 12, 9.6, 3.8)), (60, ellipse(12, 12, 9.6, 3.8)), (120, ellipse(12, 12, 9.6, 3.8))],
    [dot(12, 12, 1.7)])

icon('sc_ticket', 'Ticket', [
    'M3.5,6.5H20.5V10A2.2,2.2 0 0,0 20.5,14.5V18H3.5V14.5A2.2,2.2 0 0,0 3.5,10Z'],
    [dot(14.6, 9.6, 0.8), dot(14.6, 12.2, 0.8), dot(14.6, 14.8, 0.8)])


def vector_xml(strokes, dots):
    out = ['<?xml version="1.0" encoding="utf-8"?>',
           '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" '
           'android:viewportWidth="24" android:viewportHeight="24">']
    sp = ('<path android:strokeColor="#FFFFFFFF" android:strokeWidth="%s" android:strokeLineCap="round" '
          'android:strokeLineJoin="round" android:pathData="%%s"/>' % n(STROKE))
    for s in strokes:
        if isinstance(s, tuple):
            out.append('<group android:pivotX="12" android:pivotY="12" android:rotation="%d">' % s[0] + sp % s[1] + '</group>')
        else:
            out.append(sp % s)
    if dots:
        out.append('<path android:fillColor="#FFFFFFFF" android:pathData="%s"/>' % ''.join(dots))
    out.append('</vector>')
    return '\n'.join(out) + '\n'


def svg_inner(strokes, dots):
    parts = []
    for s in strokes:
        if isinstance(s, tuple):
            parts.append('<path transform="rotate(%d 12 12)" d="%s" fill="none" stroke="currentColor" stroke-width="%s" '
                         'stroke-linecap="round" stroke-linejoin="round"/>' % (s[0], s[1], n(STROKE)))
        else:
            parts.append('<path d="%s" fill="none" stroke="currentColor" stroke-width="%s" stroke-linecap="round" '
                         'stroke-linejoin="round"/>' % (s, n(STROKE)))
    if dots:
        parts.append('<path d="%s" fill="currentColor"/>' % ''.join(dots))
    return ''.join(parts)


def main():
    keys = [k for k, _, _, _ in ICONS]
    assert len(set(keys)) == len(keys), 'duplicate icon key'
    os.makedirs('res/drawable', exist_ok=True)
    for key, name, strokes, dots in ICONS:
        with open('res/drawable/%s.xml' % key, 'w') as f:
            f.write(vector_xml(strokes, dots))
    rows = ',\n'.join('        {"%s", "%s"}' % (k, nm) for k, nm, _, _ in ICONS)
    with open('src/app/shortcats/IconData.java', 'w') as f:
        f.write('package app.shortcats;\n\n/** Generated by tools/gen_sc_icons.py. Do not edit by hand: change the generator and run it again. */\n'
                'final class IconData {\n    static final String[][] SET = {\n%s};\n}\n' % rows)
    if '--preview' in sys.argv:
        path = sys.argv[sys.argv.index('--preview') + 1]
        cells = ''.join('<div class="c"><svg viewBox="0 0 24 24" width="72" height="72">%s</svg><span>%s</span></div>'
                        % (svg_inner(s, d), nm) for _, nm, s, d in ICONS)
        html = ('<html><body style="margin:0;background:#16191e;color:#e8ebe0;font:12px sans-serif">'
                '<style>.g{display:grid;grid-template-columns:repeat(8,1fr);gap:10px;padding:14px;width:900px}'
                '.c{display:flex;flex-direction:column;align-items:center;gap:6px}'
                '.c svg{background:#b2ea36;color:#0b0f08;border-radius:20px;padding:10px;box-sizing:content-box}</style>'
                '<div class="g">%s</div></body></html>' % cells)
        open(path, 'w').write(html)
    print('wrote %d icons' % len(ICONS))


if __name__ == '__main__':
    main()
