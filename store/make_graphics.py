"""Draws the store icon and feature graphic from the launcher icon's shapes. Needs Pillow."""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

OUT = Path(__file__).resolve().parent.parent / "fastlane/metadata/android/en-US/images"
GREEN = (15, 108, 31)
WHITE = (255, 255, 255)
SCALE = 4  # draw large, then shrink, for smooth edges


def mark(draw, left, top, size):
    """The folder with a message bubble from ic_launcher_foreground.xml (108 x 108 viewport)."""
    def box(x0, y0, x1, y1):
        return [left + x0 * size / 108, top + y0 * size / 108, left + x1 * size / 108, top + y1 * size / 108]

    def points(*pairs):
        return [(left + x * size / 108, top + y * size / 108) for x, y in pairs]

    draw.rounded_rectangle(box(28, 40, 80, 74), radius=4 * size / 108, fill=WHITE)
    draw.rounded_rectangle(box(28, 34, 50, 48), radius=4 * size / 108, fill=WHITE)
    draw.polygon(points((46, 34), (48, 34), (54, 40), (46, 41)), fill=WHITE)
    draw.polygon(points((40, 47), (68, 47), (68, 63), (52, 63), (45, 69), (45, 63), (40, 63)), fill=GREEN)


def canvas(width, height):
    image = Image.new("RGB", (width * SCALE, height * SCALE), GREEN)
    return image, ImageDraw.Draw(image)


def save(image, width, height, name):
    image.resize((width, height), Image.LANCZOS).save(OUT / name)


icon, draw = canvas(512, 512)
# a launcher shows the middle two thirds of an adaptive icon
mark(draw, -128 * SCALE, -128 * SCALE, 768 * SCALE)
save(icon, 512, 512, "icon.png")

banner, draw = canvas(1024, 500)
mark(draw, 0, 60 * SCALE, 380 * SCALE)
title = ImageFont.truetype("segoeuib.ttf", 68 * SCALE)
line = ImageFont.truetype("segoeui.ttf", 34 * SCALE)
draw.text((350 * SCALE, 165 * SCALE), "Open Organizer", font=title, fill=WHITE)
draw.text((354 * SCALE, 265 * SCALE), "Your SMS inbox, sorted on your phone", font=line, fill=WHITE)
save(banner, 1024, 500, "featureGraphic.png")
