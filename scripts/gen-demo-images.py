# -*- coding: utf-8 -*-
"""生成 backend/uploads/demo/ 下的演示占位图。

data.sql 里的封面、样片、摄影师头像、类型图标、轮播图都指向 /uploads/demo/，
本脚本按同一套命名规则生成占位图，让系统在装好数据库后立刻能跑通；
答辩前请按 PRD 8.3 的要求替换为可公开使用的真实图片。

配色遵循第 7 章已确认的「黑白 + 砖红点缀」：底色为灰阶，仅在角标处使用砖红 #C0432F。

用法：
    python scripts/gen-demo-images.py            # 只补缺失的
    python scripts/gen-demo-images.py --force    # 全部重写
    python scripts/gen-demo-images.py --out D:/some/dir
"""

import argparse
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DEFAULT_OUT = os.path.join(ROOT, "backend", "uploads", "demo")

INK = (20, 20, 20)
MUTED = (85, 85, 85)
BRICK = (192, 67, 47)

FONT_CANDIDATES = [
    r"C:\Windows\Fonts\msyh.ttc",
    r"C:\Windows\Fonts\simhei.ttf",
    r"C:\Windows\Fonts\simsun.ttc",
    "/System/Library/Fonts/PingFang.ttc",
    "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
    "/usr/share/fonts/truetype/wqy/wqy-microhei.ttc",
]

SIZES = {
    "cover": (1200, 900),      # 横向 4:3，与管理端封面上传比例一致
    "sample": (1200, 800),     # 横向 3:2
    "photographer": (800, 1000),  # 竖向 4:5
    "cat": (400, 400),         # 1:1
    "banner": (1920, 1080),    # 横向 16:9，与管理端轮播图上传比例一致
}

# 套餐名称，与 data.sql 的 photo_package 一致
PACKAGES = {
    1: "清风个人写真", 2: "浮光个人写真", 3: "拾光婚纱轻旅拍", 4: "锦瑟婚纱全套系",
    5: "暖阳亲子双人", 6: "阖家欢全家福", 7: "鹿鸣情侣写真", 8: "暮色情侣夜景",
    9: "职业形象照", 10: "证件照＋形象照套餐", 11: "毕业季宿舍合拍", 12: "毕业季个人纪念",
}
CATEGORIES = {
    1: "个人写真", 2: "婚纱摄影", 3: "亲子家庭",
    4: "情侣写真", 5: "证件形象照", 6: "毕业纪念",
}
PHOTOGRAPHERS = {
    1: "沈知白", 2: "顾清禾", 3: "陆景行", 4: "温以宁", 5: "江叙白",
}
BANNERS = {
    1: "十二月档期开放", 2: "个人写真 · 两人同行", 3: "毕业季 · 提前预约", 4: "亲子家庭 · 记录成长",
    5: "证件形象照 · 职场新人专享",
}


def load_font(size):
    for path in FONT_CANDIDATES:
        if os.path.exists(path):
            try:
                return ImageFont.truetype(path, size)
            except OSError:
                continue
    return ImageFont.load_default()


def gradient(size, seed):
    """生成一张灰阶渐变底图，带轻微暗角，模拟照片的光感。"""
    w, h = size
    rng = random.Random(seed)
    base = rng.randint(150, 205)
    top = min(255, base + rng.randint(10, 35))
    bottom = max(60, base - rng.randint(20, 55))
    angle = rng.choice(["vertical", "diagonal"])

    img = Image.new("RGB", (w, h))
    px = img.load()
    for y in range(h):
        t = y / max(1, h - 1)
        if angle == "diagonal":
            for x in range(w):
                tt = (t * 0.65) + (x / max(1, w - 1)) * 0.35
                v = int(top + (bottom - top) * tt)
                px[x, y] = (v, v, v)
        else:
            v = int(top + (bottom - top) * t)
            for x in range(w):
                px[x, y] = (v, v, v)

    # 暗角
    vignette = Image.new("L", (w, h), 0)
    vd = ImageDraw.Draw(vignette)
    vd.ellipse((-w * 0.25, -h * 0.25, w * 1.25, h * 1.25), fill=255)
    vignette = vignette.filter(ImageFilter.GaussianBlur(radius=max(w, h) * 0.12))
    dark = Image.new("RGB", (w, h), (18, 18, 18))
    img = Image.composite(img, dark, vignette)
    return img


def decorate(img, kind, title, subtitle, seed):
    w, h = img.size
    d = ImageDraw.Draw(img, "RGBA")

    # 砖红角标
    mark = max(10, int(min(w, h) * 0.035))
    d.rectangle((w - mark * 4, 0, w, mark), fill=BRICK + (255,))

    if kind == "banner":
        # 轮播图的标题由前端叠加在左下角，图上只留右上角标，避免两行标题叠在一起
        sub_font = load_font(int(h * 0.045))
        pad = int(min(w, h) * 0.045)
        d.text((pad, pad), "DEMO · %s" % subtitle, font=sub_font, fill=(255, 255, 255, 200))
        return img

    d.rectangle((0, h - mark, mark, h), fill=BRICK + (255,))

    if kind == "cat":
        title_font = load_font(int(h * 0.13))
        sub_font = load_font(int(h * 0.075))
    else:
        title_font = load_font(int(h * 0.085))
        sub_font = load_font(int(h * 0.042))

    # 文字底衬，保证任何灰阶下都可读
    pad = int(min(w, h) * 0.045)
    box_top = int(h * 0.56)
    d.rectangle((0, box_top, w, h), fill=(12, 12, 12, 120))

    d.text((pad, box_top + pad), title, font=title_font, fill=(255, 255, 255, 255))
    if subtitle:
        d.text((pad, box_top + pad + int(title_font.size * 1.25)),
               subtitle, font=sub_font, fill=(235, 235, 235, 235))

    d.text((pad, pad), "DEMO", font=sub_font, fill=(255, 255, 255, 200))
    return img


def build(name, kind, title, subtitle, seed, out_dir, force):
    path = os.path.join(out_dir, name)
    if os.path.exists(path) and not force:
        return False
    img = gradient(SIZES[kind], seed)
    img = decorate(img, kind, title, subtitle, seed)
    img.save(path, "JPEG", quality=84, optimize=True)
    return True


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default=DEFAULT_OUT, help="输出目录，默认 backend/uploads/demo")
    ap.add_argument("--force", action="store_true", help="已存在的文件也重写")
    args = ap.parse_args()

    out_dir = args.out
    os.makedirs(out_dir, exist_ok=True)

    jobs = []
    for pid, pname in PACKAGES.items():
        jobs.append(("pkg%d-cover.jpg" % pid, "cover", pname, "封面占位图", 1000 + pid))
        for k in range(1, 5):
            jobs.append(("pkg%d-%d.jpg" % (pid, k), "sample", pname, "样片 %d / 4" % k, pid * 10 + k))
    for cid, cname in CATEGORIES.items():
        jobs.append(("cat%d.jpg" % cid, "cat", cname, "类型图标", 2000 + cid))
    for phid, phname in PHOTOGRAPHERS.items():
        jobs.append(("photographer%d.jpg" % phid, "photographer", phname, "摄影师头像", 3000 + phid))
    for bid, btitle in BANNERS.items():
        jobs.append(("banner%d.jpg" % bid, "banner", btitle, "轮播图占位", 4000 + bid))

    made = skipped = 0
    for name, kind, title, subtitle, seed in jobs:
        if build(name, kind, title, subtitle, seed, out_dir, args.force):
            made += 1
        else:
            skipped += 1

    total = sum(os.path.getsize(os.path.join(out_dir, n)) for n, *_ in jobs
                if os.path.exists(os.path.join(out_dir, n)))
    print("输出目录: %s" % out_dir)
    print("生成 %d 张，跳过 %d 张，共 %d 张，约 %.1f MB"
          % (made, skipped, made + skipped, total / 1048576.0))
    print("答辩前请按 PRD 8.3 替换为可公开使用的真实图片。")


if __name__ == "__main__":
    sys.exit(main())
