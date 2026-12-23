"""Draws the sidebar's link icons. Run with Python 3 and Pillow: python make_icons.py <output folder>."""
import math, re, sys
from PIL import Image, ImageDraw

SCALE = 8
SIZE = 16

# GitHub's mark, from the open-source Octicons set (MIT licence), on a 16 x 16 grid.
GITHUB = ("M8 0C3.58 0 0 3.58 0 8c0 3.54 2.29 6.53 5.47 7.59.4.07.55-.17.55-.38 0-.19-.01-.82-.01-1.49-2.01.37-2.53-.49-2.69-.94"
	"-.09-.23-.48-.94-.82-1.13-.28-.15-.68-.52-.01-.53.63-.01 1.08.58 1.23.82.72 1.21 1.87.87 2.33.66.07-.52.28-.87.51-1.07"
	"-1.78-.2-3.64-.89-3.64-3.95 0-.87.31-1.59.82-2.15-.08-.2-.36-1.02.08-2.12 0 0 .67-.21 2.2.82.64-.18 1.32-.27 2-.27"
	".68 0 1.36.09 2 .27 1.53-1.04 2.2-.82 2.2-.82.44 1.1.16 1.92.08 2.12.51.56.82 1.27.82 2.15 0 3.07-1.87 3.75-3.65 3.95"
	".29.25.54.73.54 1.48 0 1.07-.01 1.93-.01 2.2 0 .21.15.46.55.38A8.013 8.013 0 0016 8c0-4.42-3.58-8-8-8z")

def tokens(path):
	for t in re.findall(r"[A-Za-z]|-?(?:\d+\.\d*|\.\d+|\d+)(?:e-?\d+)?", path):
		yield t

def cubic(p0, p1, p2, p3, out, n=12):
	for i in range(1, n + 1):
		t = i / n
		a = (1 - t) ** 3; b = 3 * (1 - t) ** 2 * t; c = 3 * (1 - t) * t * t; d = t ** 3
		out.append((a * p0[0] + b * p1[0] + c * p2[0] + d * p3[0], a * p0[1] + b * p1[1] + c * p2[1] + d * p3[1]))

def arc(p0, rx, ry, large, sweep, p1, out, n=24):
	# A circular arc between two points, the short or long way round.
	x1, y1 = p0; x2, y2 = p1; r = rx
	mx, my = (x1 + x2) / 2, (y1 + y2) / 2
	dx, dy = x2 - x1, y2 - y1; d = math.hypot(dx, dy)
	h = math.sqrt(max(0.0, r * r - (d / 2) ** 2))
	sign = 1 if large != sweep else -1
	cx, cy = mx - sign * h * dy / d, my + sign * h * dx / d
	a1 = math.atan2(y1 - cy, x1 - cx); a2 = math.atan2(y2 - cy, x2 - cx)
	da = a2 - a1
	if sweep and da < 0: da += 2 * math.pi
	if not sweep and da > 0: da -= 2 * math.pi
	for i in range(1, n + 1):
		a = a1 + da * i / n
		out.append((cx + r * math.cos(a), cy + r * math.sin(a)))

def polygon(path):
	it = list(tokens(path)); i = 0; pts = []; cur = (0, 0); cmd = None
	def num():
		nonlocal i
		v = float(it[i]); i += 1; return v
	while i < len(it):
		if it[i].isalpha(): cmd = it[i]; i += 1
		if cmd in "Mm":
			x, y = num(), num(); cur = (x, y) if cmd == "M" else (cur[0] + x, cur[1] + y); pts.append(cur); cmd = "L" if cmd == "M" else "l"
		elif cmd in "Cc":
			v = [num() for _ in range(6)]
			if cmd == "c": v = [v[0] + cur[0], v[1] + cur[1], v[2] + cur[0], v[3] + cur[1], v[4] + cur[0], v[5] + cur[1]]
			cubic(cur, (v[0], v[1]), (v[2], v[3]), (v[4], v[5]), pts); cur = (v[4], v[5])
		elif cmd in "Ll":
			x, y = num(), num(); cur = (x, y) if cmd == "L" else (cur[0] + x, cur[1] + y); pts.append(cur)
		elif cmd == "A":
			rx, ry, rot = num(), num(), num()
			# Flags may run into the next number, as in "0016".
			flags = it[i]
			if len(flags) > 1 and flags[0] in "01" and flags[1] in "01":
				large, sweep = int(flags[0]), int(flags[1]); rest = flags[2:]; i += 1
				x = float(rest) if rest else num()
			else:
				large = int(num()); sweep = int(num()); x = num()
			y = num(); arc(cur, rx, ry, large, sweep, (x, y), pts); cur = (x, y)
		elif cmd in "Zz":
			continue
		else:
			raise ValueError(cmd)
	return pts

def save(image, name):
	image.resize((SIZE, SIZE), Image.LANCZOS).save(f"{sys.argv[1]}/{name}")

colour = (220, 230, 242, 255)

github = Image.new("RGBA", (SIZE * SCALE, SIZE * SCALE), (0, 0, 0, 0))
ImageDraw.Draw(github).polygon([(x * SCALE, y * SCALE) for x, y in polygon(GITHUB)], fill=colour)
save(github, "github.png")

# A cup with a heart, like Ko-fi's, drawn on the same grid.
kofi = Image.new("RGBA", (SIZE * SCALE, SIZE * SCALE), (0, 0, 0, 0))
draw = ImageDraw.Draw(kofi)
s = SCALE
draw.rounded_rectangle([1 * s, 3 * s, 12 * s, 14 * s], radius=2 * s, fill=colour)
draw.rounded_rectangle([10 * s, 5 * s, 15.5 * s, 10.5 * s], radius=2.5 * s, outline=colour, width=int(1.6 * s))
heart = []
for k in range(64):
	t = 2 * math.pi * k / 64
	heart.append((6.5 * s + 0.21 * s * 16 * math.sin(t) ** 3, 8.2 * s - 0.21 * s * (13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t))))
draw.polygon(heart, fill=(0, 0, 0, 0))
save(kofi, "kofi.png")
