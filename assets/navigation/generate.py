"""Export the original navigation SVG paths as Android VectorDrawable resources."""

import argparse
import os
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parent
POPKIT = Path(os.environ.get("POPKIT_DIR", ROOT.parents[2] / "popkit"))
DRAWABLE = POPKIT / "popkit/src/main/res/drawable"
if not DRAWABLE.is_dir():
    raise SystemExit("PopKit drawable directory not found. Set POPKIT_DIR to its repository path.")
ANDROID = "http://schemas.android.com/apk/res/android"
SVG = "{http://www.w3.org/2000/svg}"
ET.register_namespace("android", ANDROID)


def android(**attributes):
    return {f"{{{ANDROID}}}{name}": value for name, value in attributes.items()}


def export(source, prefix="popkit_nav"):
    svg = ET.parse(source).getroot()
    clips = {node.attrib["id"]: node.find(f"{SVG}path").attrib["d"] for node in svg.iter(f"{SVG}clipPath")}
    vector = ET.Element("vector", android(width="64dp", height="64dp", viewportWidth="64", viewportHeight="64"))

    def children(parent, output):
        for node in parent:
            if "transform" in node.attrib:
                raise ValueError("Flatten SVG transforms before exporting")
            if node.tag == f"{SVG}defs":
                continue
            if node.tag == f"{SVG}g":
                group = ET.SubElement(output, "group")
                clip = node.get("clip-path")
                if clip:
                    ET.SubElement(
                        group, "clip-path", android(pathData=clips[clip.removeprefix("url(#").removesuffix(")")])
                    )
                children(node, group)
                continue
            if node.tag != f"{SVG}path":
                raise ValueError(f"Unsupported SVG element: {node.tag}")
            attributes = android(pathData=node.attrib["d"])
            for svg_name, android_name in {
                "fill": "fillColor",
                "fill-opacity": "fillAlpha",
                "stroke": "strokeColor",
                "stroke-opacity": "strokeAlpha",
                "stroke-width": "strokeWidth",
                "stroke-linecap": "strokeLineCap",
                "stroke-linejoin": "strokeLineJoin",
            }.items():
                if svg_name in node.attrib:
                    value = node.attrib[svg_name]
                    attributes[f"{{{ANDROID}}}{android_name}"] = "#00000000" if value == "none" else value
            ET.SubElement(output, "path", attributes)

    children(svg, vector)
    ET.indent(vector, space="    ")
    ET.ElementTree(vector).write(DRAWABLE / f"{prefix}_{source.stem}.xml", encoding="utf-8", xml_declaration=True)


def preview(source_dir=ROOT, names=("home", "groups", "activity", "account")):
    ET.register_namespace("", SVG[1:-1])
    width = len(names) * 160
    svg = ET.Element(f"{SVG}svg", {"width": str(width), "height": "288", "viewBox": f"0 0 {width} 288"})
    for row, background in enumerate(("#FFFFFF", "#142127")):
        ET.SubElement(svg, f"{SVG}path", {"d": f"M0 {row * 144} H{width} V{(row + 1) * 144} H0 Z", "fill": background})
        for index, name in enumerate(names):
            group = ET.SubElement(svg, f"{SVG}g", {"transform": f"translate({index * 160 + 48} {row * 144 + 36})"})
            for child in ET.parse(source_dir / f"{name}.svg").getroot():
                for node in child.iter():
                    if "id" in node.attrib:
                        node.set("id", node.get("id") + str(row))
                    if "clip-path" in node.attrib:
                        node.set("clip-path", node.get("clip-path").replace(")", str(row) + ")"))
                group.append(child)
    ET.indent(svg, space="  ")
    ET.ElementTree(svg).write(source_dir / "preview.svg", encoding="utf-8", xml_declaration=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, default=ROOT)
    parser.add_argument("--prefix", default="popkit_nav")
    parser.add_argument("names", nargs="*", default=["home", "groups", "activity", "account"])
    options = parser.parse_args()
    for name in options.names:
        export(options.source / f"{name}.svg", options.prefix)
    preview(options.source, options.names)
