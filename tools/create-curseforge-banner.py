"""Animate the three original observatory screenshots as a text-free description banner."""
import argparse
import hashlib
import json
from pathlib import Path
from statistics import median

from PIL import Image, ImageChops, ImageDraw, ImageStat


THEMES = ("celestial", "aurora", "bloom")
PHASES = (50, 105, 95)
CLIP_COUNTS = (220, 160, 160)
COUNT = 160
MAX_BYTES = 2_000_000
SIZE = (840, 160)  # Three landscape screenshots, below CurseForge's 850-pixel width limit.
PANEL_SIZE = (SIZE[0] // len(THEMES), SIZE[1])
CROP = (10, 0, 1270, 720)  # Preserve the floor, pool, arch and pillars from the original screenshots.


def difference(a, b):
    return sum(ImageStat.Stat(ImageChops.difference(a, b)).mean) / 3


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("captures", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--qa-directory", type=Path)
    args = parser.parse_args()
    distinct = {theme: set() for theme in THEMES}
    frames = []
    for index in range(COUNT):
        banner = Image.new("RGB", SIZE)
        for column, (theme, phase, native_count) in enumerate(zip(THEMES, PHASES, CLIP_COUNTS)):
            native_index = ((index + phase) % COUNT) * native_count // COUNT
            path = args.captures / f"banner-{theme}-{native_index:03d}.png"
            with Image.open(path) as source:
                if source.size != (1280, 720):
                    raise SystemExit(f"Unexpected native capture dimensions: {path}")
                panel = source.convert("RGB").crop(CROP).resize(PANEL_SIZE, Image.Resampling.LANCZOS)
            distinct[theme].add(hashlib.sha256(panel.tobytes()).digest())
            banner.paste(panel, (column * PANEL_SIZE[0], 0))
        # Fine separators are the only added graphic. The complete observatory views are native game renders.
        draw = ImageDraw.Draw(banner)
        for column in range(1, len(THEMES)):
            x = column * PANEL_SIZE[0]
            draw.line((x, 0, x, SIZE[1] - 1), fill="#151C2A")
        frames.append(banner)
    for theme, hashes in distinct.items():
        if len(hashes) < 120:
            raise SystemExit(f"Too few distinct moving frames for {theme}: {len(hashes)}")

    # One sampled global palette, no dithering: steady dark backgrounds and clean colored light.
    sampler = Image.new("RGB", (SIZE[0] * 4, SIZE[1] * 4))
    for cell in range(16):
        sampler.paste(frames[cell * 10], ((cell % 4) * SIZE[0], (cell // 4) * SIZE[1]))
    palette = sampler.quantize(colors=256, method=Image.Quantize.MEDIANCUT)
    encoded = [frame.quantize(palette=palette, dither=Image.Dither.NONE) for frame in frames]
    args.output.parent.mkdir(parents=True, exist_ok=True)
    encoded[0].save(args.output, save_all=True, append_images=encoded[1:], duration=50,
                    loop=0, disposal=1, optimize=True)
    if args.output.stat().st_size >= MAX_BYTES:
        raise SystemExit(f"Banner must be smaller than 2 MB: {args.output.stat().st_size} bytes")

    # Decode every GIF frame to catch palette or partial-frame disposal corruption.
    with Image.open(args.output) as gif:
        count = gif.n_frames
        duration = 0
        for index in range(count):
            gif.seek(index)
            source_index = duration // 50
            if ImageChops.difference(gif.convert("RGB"), encoded[source_index].convert("RGB")).getbbox():
                raise SystemExit(f"GIF decode differs from its source at frame {index}")
            duration += gif.info.get("duration", 0)
        if count < 140 or duration != 8000 or gif.info.get("loop") != 0:
            raise SystemExit(f"Invalid GIF: frames={count}, duration={duration}, loop={gif.info.get('loop')}")

    deltas = [difference(frames[i], frames[(i + 1) % COUNT]) for i in range(COUNT)]
    seam = deltas[-1]
    if seam > max(deltas[:-1]) * 1.25:
        raise SystemExit(f"Loop seam is an outlier: {seam:.3f}")
    report = {"output": str(args.output.resolve()), "size": list(SIZE), "duration_ms": duration,
              "fps": 20, "gif_frames": count, "loop": 0, "bytes": args.output.stat().st_size,
              "max_bytes": MAX_BYTES, "optimized": True,
              "panels": list(THEMES), "phase_offsets_frames": list(PHASES),
              "source_capture_frames": list(CLIP_COUNTS), "layout": "three landscape screenshots",
              "distinct_native_frames": {theme: len(hashes) for theme, hashes in distinct.items()},
              "loop_boundary_mean_delta": round(seam, 4), "median_frame_delta": round(median(deltas), 4),
              "maximum_frame_delta": round(max(deltas), 4)}
    if args.qa_directory:
        args.qa_directory.mkdir(parents=True, exist_ok=True)
        sheet = Image.new("RGB", (SIZE[0], SIZE[1] * 4))
        for row, index in enumerate((0, 40, 80, 120)):
            sheet.paste(encoded[index].convert("RGB"), (0, row * SIZE[1]))
        sheet.save(args.qa_directory / "banner-contact.png")
        (args.qa_directory / "banner-report.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report))


if __name__ == "__main__":
    main()
