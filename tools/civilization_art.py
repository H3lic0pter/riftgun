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

# VillagerModel UV sheets. All designs below are clothing overlays on the
# game's base skin. Dots expose the skin, including the face and folded hands.
# 0..5 main cloth, a..f secondary material, A..E leather, g..j brass.
dyes = {
    'flax': '584134 806047 ac855f cba67b e2c598 f4dfb3',
    'chalk': '56473e 796558 998777 b2a390 d4c5ab efe2ca',
    'madder': '482623 6e3025 993e28 be5330 db7544 f3a866',
    'moss': '293126 3e4b2c 566738 778947 9da856 c4c46d',
    'straw': '67401f 935a26 b67930 d69a3a edb849 f8d878',
    'indigo': '192237 233752 2f536e 3a7790 60a5aa 91cebf',
    'iron': '181b23 363743 626574 898c98 b4b6b7 e3e1d5',
    'soot': '1d1c22 32292a 4b3932 67483a 896047 b07d56',
    'hide': '34201d 633422 894a2a aa673e c58859 dfa576',
}
hardware = dict(zip('ABCDEghij', '2b1c1a 4b2d21 76432b 9e5c35 c7854b 80451c c47b27 f2b843 fff198'.split()))


def panel(x, y, rows):
    lines = rows.split()
    assert all(len(row) == len(lines[0]) for row in lines), rows
    for j, row in enumerate(lines):
        for i, key in enumerate(row):
            if key != '.':
                rect(x+i, y+j, x+i, y+j, ink[key])


def outfit(job, cloth, accent, head, bib):
    global ink
    ink = dict(hardware)
    ink.update(zip('012345', dyes[cloth].split()))
    ink.update(zip('abcdef', dyes[accent].split()))
    start(64)
    # Worn high boots, lapped puttees and separate trouser legs.
    panel(0, 26, '''
        1122223112121121 2122122112221211 2112222111222111
        1112121121221121 2333344343333223 1122222221211221
        CCCCDDEDDCCDCCCC BCCBCCCDCCCBBCBC BCBBBCDCBCCBBBCC
        BBCBCCCDBCCBBBCB BBBCDDCCCBBCBBCC AAAABBBBAAAAAAAA''')
    # Outer tunic. The weave wraps continuously across the two side seams.
    for x, width in [(0, 6), (6, 8), (14, 6), (20, 8)]:
        for u in range(width):
            fold = [1, 2, 3, 2, 1, 2, 3, 2][u]
            for y in range(20):
                shade = min(4, fold + (y < 3) + (y == 17))
                if y in (3, 8, 19):
                    shade = max(0, shade-1)
                rect(x+u, 44+y, x+u, 44+y, ink[str(shade)])
    for x in (0, 14):
        panel(x, 44, '''
            344443 233332 123321 122221 122121 132221 122221 122121
            AAAAAA DCDCDC BCCBCB ABAABA 232121 232221 132121 122221
            132221 132231 344443 111111''')
    # Jacket top and underside, and the visible shoulder and sleeve faces.
    rect(6, 38, 13, 43, ink['3'])
    rect(14, 38, 21, 43, ink['0'])
    rect(16, 20, 43, 37, ink['1'])
    panel(44, 26, '''
        2334344333232322 2234334322122232 1223223212221212
        1122122222212121 1223233222321221 0112121122111110
        2334343343333332 1112112211112111''')
    panel(48, 22, '23333222 34443222 34433211 23332111')
    panel(40, 42, '''
        233434....43223222333222 122323....32112222212221
        112212....21111121222111 011111....11001111111110''')
    panel(44, 38, '23....3222211221 23....3222211221 23....3222211221 12....2111100110')
    # The folded sleeves catch a narrow highlight along the cuff.
    if job in ('miner', 'armorer', 'berry_grower'):
        panel(44, 42, 'DC....CD CB....BC BC....CB BA....AB')
        panel(44, 31, 'BCCDEDDDCDCCCDCB ABBCCCCCBCBCCBBB 0111111111111110')
    # A scarf tucked under the belt, straps crossing the back of work aprons.
    panel(20, 44, '''
        cdeeeedc bcdddccb 2bcccb22 32bbb232 32212232 21211222
        23212232 22221232 AAAAAAAA DCCDDCCD BBCCBCCB AABBAAAA
        12322231 22312231 22312221 13212231 13213221 23212231
        34433443 11211121''')
    if job in ('mason', 'armorer', 'berry_grower', 'miner'):
        panel(20, 44, '''
            .DC..CD. .CB..BC. ..DCBC.. ..BDBA.. ...DC... ..CBCB..
            .DC..BC. .CB..CD. .BA..AB.''')
    if job == 'water_keeper':
        panel(20, 44, '''
            cdeffedc cdeeeedc 3cdeedc3 32cddc23 323cc323 222hh222
            22hiih22 22ghhg22 BBBggBBB CDDCCDDC BCCBBCCB AABBAAAA
            12322321 22322321 22322321 13233231 13h33h31 23ghhg32
            34433443 11211121''')
    panel(6, 44, bib)
    # A different outer head shape for each occupation. Hairline is y=11.
    panel(40, 8, head)
    if job in ('none', 'water_keeper', 'mason'):
        # Folded linen over the crown and a loose, asymmetric tail down the nape.
        panel(40, 0, '''
            cdeeedcc deeffedd deeeeded cddddded eedccddd
            feedddcc eeefffed ccdeeeed''')
        for x in (32, 48, 56):
            panel(x, 8, '''
                deeeffed cddcdeee eedddccc cdeeeedd bccddedc
                .bcddeed ..bccded ...bcded ....bcdd .....bc.''')
        panel(48, 8, '''
            deeeeffe eeedcccc cccddeee dddeeedc cdeeedcb
            deedecc. dedccb.. edcb.... dcb..... cb......''')
        panel(56, 8, '''
            eedccdee cdeeedcc eeddcddd dccdfeed cdeeecdc
            dddccdec cdcbcdec bcb.bdec .b..cdec ....cdb.''')
        panel(24, 44, 'cdec decb dec. cdc. bc..')
        if job == 'water_keeper':
            for x in (32, 48, 56):
                panel(x, 10, '23332322 hghhhhgh')
            panel(48, 12, 'gi. hi. gh. g..')
            panel(37, 12, '.ig .ih .hg ..g')
        if job == 'mason':
            for x in (32, 48, 56):
                panel(x, 10, '23334332 12232212')
            panel(55, 11, '232 343 223 13. 12. .1.')
            panel(6, 56, 'dcdd.... cded.... cdd..... .c...e.. ..e.....')
    elif job == 'berry_grower':
        panel(40, 0, '''
            23343432 34454543 34333444 45323354 34333343
            43434434 34454543 23343432''')
        for x in (32, 48, 56):
            panel(x, 8, '34344343 23332332 cdccdcdc bcbccbcb')
        # Hat rim is a rotated 16 x 16 plane. Clip the corners in steps.
        for i in range(16):
            for j in range(16):
                d = max(abs(2*i-15),abs(2*j-15),abs(2*i-15)+abs(2*j-15)-9)
                if d > 15:
                    continue
                shade = (1 if d == 15 else 3 if d >= 12 else 2) + (i+j)%2
                for x in (31, 48):
                    rect(x+i, 48+j, x+i, 48+j, ink[str(shade)])
        panel(47, 8, '..e. .ed. ddc. ghg. hij. .g..')
        panel(33, 11, 'gh.. ijge .hdd .gh. ..i.')
        panel(1, 54, 'bbcd cdec chig bhiA AgA.')
        panel(44, 42, 'ed....de dc....cd dc....cd cb....bc')
        panel(44, 30, 'bcccddeeddedddcc cddddeddededdddc bccddccddccddccb 0bbbcbbccbbbbbb0')
        panel(6, 57, 'bcddcccb bcdecddb bcddeccb bcdcdcdb bcdccddb bcddddcb 1bbbbbb1')
    else:
        # Riveted iron caps. The smith wears a raised visor, the miner a lamp.
        panel(40, 0, '''
            bccddccb cddedddc ccccccdc ccdcccdc ccddccdc
            cddccddc cdddedec bccddccb''')
        for x in (32, 48, 56):
            panel(x, 8, 'ccddccdc ccdcccdc bbcccccb CDDCCDCD BBCCBBBC')
        panel(32, 11, 'DDCCDDDC BCCBCghg ..bcbhiA ..bcccba ...bcba. ....ba..')
        panel(48, 11, 'DCCDDDCD ghgBCCCB Aihbcb.. abcccb.. .abcb... ..ab....')
        if job == 'armorer':
            panel(56, 11, 'cddedddc bccccccb abbabbba')
            panel(0, 56, 'Bghg.. Bhhg.. .bb... .cb... .bb...')
            panel(44, 26, 'bccdddeeedccddcc ccdeeffeeedddddc bccdccdcccddcccb abbhbbbhbbbhbbba')
            panel(6, 56, '1CDDDDC1 1DEDDDC1 1CBBBBC1 1CDDDDC1 1CCCDBC1 1BCDDCB1 1ABBBBA1 01111110')
        else:
            panel(20, 49, '....Bghg ....Bihg ....Bhhg ....Bhhg ....Bghg ....ABBA')
    save('entity/resident/' + job)

# Front panels, from collar to hem. Leave the right hip free for the rank badge.
outfit('none', 'flax', 'chalk', '''
    cdeeffed eedddcde cdeeeedd bcccddcb b......b''', '''
    34deed43 23cdec32 232cc232 13212231 12213221
    23321232 23312231 13213221 AAAAAAAA DDCDDDCC
    BCCBBCCB AAABBAAA 23CB3231 23DB2231 13CB1231
    23CB1231 23DB1231 23CB2231 34CB3443 11BA1111''')

outfit('berry_grower', 'straw', 'moss', '''
    34354434 23233323 cdccdecc bcbccbbc''', '''
    3DB23BD3 2CD32DC2 2BCCCCB2 2cdeedc2 2cdcddc2
    2cccddc2 2cddcdc2 2cccccc2 AAAAAAAA DDDghgCD
    BCChigCB ABAggAAA 2bcdcdc2 2cdddcc2 2bcddbc2
    2bcddcc2 2bcdcbc2 2bcddcc2 3bccccb3 11bbbb11''')

outfit('water_keeper', 'indigo', 'chalk', '''
    deeeffed eedccdee 33344333 hhijjihh c..gh..c d......d''', '''
    de3443ed cde33edc 2cdeedc2 32cddc23 232cc232
    2c3hh3c2 2c2332c2 2c2332c2 0b0000b0 hhighihh
    ggghhggg 0a0000a0 2d2332d2 2d2332d2 2d2332d2
    2e2332e2 2dh33hd2 2dghhgd2 3e3443e3 1b1221b1''')

outfit('miner', 'soot', 'iron', '''
    ccddddcc cdbggbdc bbhiihbb CDijjiDC BBhiihBB ...gg...''', '''
    2EC33DE2 2DC22CD2 2BC22CB2 2BCDCCB2 2BCDCDB2
    2BCCDCB2 2BCBCCB2 2BCCBCB2 AAAAAAAA DDDghgCD
    BCChigCB ABAggAAA BCCCBCB2 CDDEDCB2 BCghBCB2
    BCChBCB2 ABBABCB2 2BCCDCB2 2ABBBBA2 01111110''')

outfit('mason', 'madder', 'chalk', '''
    deeffeed feddcdee 34433343 12222221 .1....1.''', '''
    3BC23CB3 2DB32BD2 2BCDDCB2 2ccdcdc2 2cddedc2
    2cdddcc2 2ccdcdc2 2cccdcc2 AAAAAAAA DCCDDCCD
    BCCBBCCB AAAABBAA Bcddedc2 Dcdeddc2 Dcdcddc2
    Bcddcdc2 Bcdcdcc2 2ccddbc2 2bbbbbb2 11121111''')

outfit('armorer', 'hide', 'iron', '''
    cdeeeedc deeffeed ihcccchi baaaaaab deeeeded abbbbbba''', '''
    cdb33bdc bcghhgcb 2bddddb2 2ccddcc2 2bccccb2
    2bcddcb2 2abbbba2 2BCDDCB2 AAAAAAAA DDDggDDD
    BCChhCCB ABAggABA 2BCDCCB2 2BCCDCB2 2BCBCCB2
    2BCCDCB2 2BCCCBB2 2ABBBBA2 12211221 01111110''')


# Copper corner plates and an eclipse lock on the vault doors.
start()
tile((73, 69, 70), 8)
for x in (0, 14):
    rect(x, 0, x+1, 15, "422a2c")
    rect(x, 1, x, 14, "ad5936")
for y in (1, 12):
    rect(0, y, 15, y+2, "643528")
    rect(0, y, 15, y, "e7955c")
    rect(1, y+1, 14, y+1, "b66540")
    for x in (1, 13):
        rect(x, y, x+1, y+2, "914831")
        rect(x, y, x, y, "ffc88b")
rect(0, 6, 15, 6, "2f2426")
sprite(5, 4, ".0000. 012210 023320 023320 012210 .0110. ..00..",
       ["63351c", "c37b22", "ffce51", "2c242b"])
save("block/copper_cabinet")

start()
sprite(3, 2, drop, ["ffd052", "165992", "249dbf", "92ecff"])
save("map/decorations/reservoir")
