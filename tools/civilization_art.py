from PIL import Image, ImageDraw
from pathlib import Path
from random import Random

rng = Random(912)
root = Path("src/main/resources/assets/riftgun/textures")


def start(size=16):
    global im, pen
    im = Image.new("RGBA", (size, size))
    pen = ImageDraw.Draw(im)


def save(name):
    path = root / (name + ".png")
    path.parent.mkdir(exist_ok=True, parents=True)
    im.save(path)


def rect(x, y, r, b, color):
    pen.rectangle((x, y, r, b), "#" + color)


def tile(base, spread):
    for x in range(im.width):
        for y in range(im.height):
            shift = rng.randint(-spread, spread)
            im.putpixel((x, y), tuple(max(0, min(255, i+shift)) for i in base))


def sprite(x, y, rows, colors):
    for j, row in enumerate(rows.split()):
        for i, c in enumerate(row):
            if c != ".":
                rect(x+i, y+j, x+i, y+j, colors[int(c)])


start()
sprite(1, 1, """
..0000000000..
.023333333320.
02322222222210
03211133111210
03211344311210
03213444431210
03234444443210
03234444443210
03213444431210
03211344311210
03211133111210
01222222222210
.011111111110.
..0000000000..
""", ["693821", "c37524", "ffbc35", "fff798", "302139"])
save("item/eclipse_coin")

drop = "....00.... ...0220... ...0320... ..033220.. .03332220. .03322220. 0332222210 0322222210 0322222110 0222221110 .02111110. ..000000.."
blue = ["193459", "12619e", "38bef5", "d1ffff"]
start(18)
sprite(4, 3, drop, blue)
save("mob_effect/wet")

for desk in (False, True):
    start()
    tile((94, 89, 89), 12)
    for y in (0, 7, 14):
        rect(0, y, 15, y, "b3aba0")
        rect(0, y+1, 15, y+1, "42383b")
    for x in (1, 13):
        rect(x, 0, x+1, 15, "573733")
        rect(x, 1, x, 14, "c0794e")
        for y in (2, 12):
            rect(x, y, x, y, "ffd585")
    if desk:
        rect(3, 1, 12, 14, "163244")
        sprite(3, 2, drop, blue)
    else:
        rect(5, 6, 10, 9, "422e2b")
        rect(6, 7, 9, 8, "da864b")
        rect(7, 7, 8, 7, "ffe08c")
    save("block/water_desk" if desk else "block/stone_press")

start()
tile((245, 171, 34), 14)
for _ in range(12):
    x, y = rng.randrange(16), rng.randrange(16)
    rect(x, y, x+2, y, "ffe071")
save("block/pressed_juice")
start()
tile((104, 65, 26), 18)
for _ in range(33):
    x, y = rng.randrange(15), rng.randrange(15)
    sprite(x, y, "21 10", ["be5515", "f2931a", "ffe058"])
save("block/crushed_berries")

# VillagerModel head, hat, robe, folded arms and mirrored legs.
for name, cloth, edge, trim in [
    ("none", "8c5843", "643932", "e5b373"),
    ("miner", "514048", "362831", "f6a53d"),
    ("water_keeper", "245682", "142b4a", "63e3e1"),
    ("berry_grower", "607137", "38492d", "ffb339"),
    ("mason", "93897a", "554e50", "eacfac"),
    ("armorer", "4e5462", "2e2e3c", "ed7743"),
]:
    start(64)
    rect(0, 0, 31, 18, "ad7053")
    rect(0, 8, 31, 10, "95543e")
    rect(0, 14, 31, 17, "764439")
    rect(8, 14, 15, 15, "9a5943")
    rect(9, 12, 14, 12, "423031")
    for x in (9, 13):
        rect(x, 13, x+1, 13, "fff4bc")
        rect(x+int(x == 9), 13, x+int(x == 9), 13, "826022")
    rect(24, 0, 31, 5, "97543c")
    rect(26, 2, 27, 4, "c17f59")
    rect(32, 0, 63, 9, cloth)
    rect(32, 10, 63, 10, trim)
    rect(32, 8, 63, 8, edge)
    rect(32, 11, 39, 16, cloth)
    rect(48, 11, 63, 16, cloth)
    rect(42, 8, 45, 10, edge)
    rect(43, 8, 44, 9, trim)
    rect(0, 22, 15, 37, edge)
    rect(0, 35, 15, 37, "37292c")
    rect(16, 20, 43, 37, cloth)
    rect(0, 38, 27, 61, cloth)
    rect(40, 38, 63, 45, cloth)
    rect(44, 22, 59, 33, cloth)
    rect(44, 30, 59, 30, trim)
    rect(44, 31, 59, 33, edge)
    rect(46, 42, 49, 44, "a0664a")
    rect(50, 42, 50, 44, "774333")
    rect(40, 45, 63, 45, edge)
    for x in (6, 13, 20, 26):
        rect(x, 44, x, 59, edge)
    rect(0, 59, 27, 59, trim)
    rect(0, 60, 27, 61, edge)
    rect(0, 51, 27, 52, "4f332a")
    rect(9, 51, 10, 52, "f8be66")
    rect(9, 44, 10, 50, trim)
    motifs = dict(none="....", miner="111. .11. .1.1 1...", water_keeper=".1.. .11. 1111 .11.",
                  berry_grower="1..1 .11. 1..1 .11.", mason="1111 .... 11.1", armorer="1..1 1111 1111 .11.")
    sprite(8, 54, motifs[name], [edge, trim])
    save("entity/resident/" + name)
