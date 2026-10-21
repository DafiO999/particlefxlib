"""Build overview/contact sheets from the twelve real isolated Minecraft comparison captures."""
import argparse
from pathlib import Path
from PIL import Image


THEMES = ["orbits", "helix", "vortex", "comets", "ripple", "starburst",
          "fountain", "fireflies", "nebula", "smoke", "splash", "sigil"]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("captures", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--qa-directory", type=Path)
    args = parser.parse_args()
    frames = []
    for theme in THEMES:
        path = args.captures / f"showcase-{theme}-comparison.png"
        with Image.open(path) as image:
            if image.size != (1280, 720):
                raise SystemExit(f"Unexpected capture size: {path}")
            frames.append(image.convert("RGB"))

    overview = Image.new("RGB", (1920, 1440), "#0c101a")
    for index, frame in enumerate(frames):
        x, y = (index % 3) * 640, (index // 3) * 360
        overview.paste(frame.resize((640, 360), Image.Resampling.LANCZOS), (x, y))
    args.output.parent.mkdir(parents=True, exist_ok=True)
    overview.save(args.output)

    if args.qa_directory:
        args.qa_directory.mkdir(parents=True, exist_ok=True)
        for group in range(3):
            sheet = Image.new("RGB", (1920, 1080), "#0c101a")
            for cell in range(4):
                index = group * 4 + cell
                x, y = cell % 2 * 960, cell // 2 * 540
                sheet.paste(frames[index].resize((960, 540), Image.Resampling.LANCZOS), (x, y))
            sheet.save(args.qa_directory / f"showcase-review-{group + 1}.png")
    print(f"Saved twelve real comparison captures as {args.output.resolve()}")


if __name__ == "__main__":
    main()
