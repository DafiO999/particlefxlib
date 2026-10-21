"""Encode the isolated showcase's real Minecraft frames; requires Pillow."""
import argparse
import hashlib
import json
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("frames", type=Path, help="Linux mirror's particlefxlib/run/screenshots directory")
    parser.add_argument("output", type=Path)
    parser.add_argument("--contact-sheet", type=Path)
    args = parser.parse_args()
    paths = [args.frames / f"sharpness-bloom-{index:03d}.png" for index in range(80)]
    missing = [path.name for path in paths if not path.is_file()]
    if missing:
        raise SystemExit(f"Missing native frames: {', '.join(missing)}")

    frames = []
    for path in paths:
        with Image.open(path) as source:
            if source.size != (1280, 720):
                raise SystemExit(f"Unexpected capture size: {path.name}: {source.size}")
            # Keep the complete bloom and observatory arch while removing distant empty sky.
            frames.append(source.convert("RGB").crop((280, 90, 1000, 630))
                          .resize((800, 600), Image.Resampling.LANCZOS))
    unique = len({hashlib.sha256(frame.tobytes()).digest() for frame in frames})
    if unique < 50:
        raise SystemExit(f"Expected moving rendered particles; only {unique} distinct frames")

    # One palette for the whole clip prevents sky/stone colors flickering between frames.
    samples = Image.new("RGB", (384 * 4, 216 * 3))
    for index in range(12):
        sample = frames[round(index * 79 / 11)].resize((384, 216), Image.Resampling.LANCZOS)
        samples.paste(sample, ((index % 4) * 384, (index // 4) * 216))
    palette = samples.quantize(colors=256, method=Image.Quantize.MEDIANCUT)
    encoded = [frame.quantize(palette=palette, dither=Image.Dither.NONE) for frame in frames]
    args.output.parent.mkdir(parents=True, exist_ok=True)
    encoded[0].save(args.output, save_all=True, append_images=encoded[1:], duration=100,
                    loop=0, disposal=1, optimize=False)

    with Image.open(args.output) as gif:
        count = gif.n_frames
        duration = 0
        for index in range(count):
            gif.seek(index)
            source_index = duration // 100
            if ImageChops.difference(gif.convert("RGB"), encoded[source_index].convert("RGB")).getbbox():
                raise SystemExit(f"GIF disposal/palette corrupted frame {index}")
            duration += gif.info.get("duration", 0)
        if count < 60 or duration != 8000 or gif.info.get("loop") != 0:
            raise SystemExit(f"Invalid animation: {count} frames, {duration} ms, loop={gif.info.get('loop')}")

    if args.contact_sheet:
        sheet = Image.new("RGB", (800, 648), "#131723")
        draw = ImageDraw.Draw(sheet)
        for cell, (index, label) in enumerate([(10, "1.0s / soft arrival"), (30, "3.0s / sharpening"),
                                                (45, "4.5s / crisp bloom"), (67, "6.7s / dissolve")]):
            x, y = cell % 2 * 400, cell // 2 * 324
            sheet.paste(encoded[index].convert("RGB").resize((400, 300), Image.Resampling.LANCZOS), (x, y + 24))
            draw.text((x + 10, y + 5), label, fill="#E4EAF6")
        args.contact_sheet.parent.mkdir(parents=True, exist_ok=True)
        sheet.save(args.contact_sheet)
    print(json.dumps({"output": str(args.output.resolve()), "native_frames": 80, "distinct_native_frames": unique,
                      "gif_frames": count, "duration_ms": duration, "size": [800, 600],
                      "bytes": args.output.stat().st_size}))


if __name__ == "__main__":
    main()
