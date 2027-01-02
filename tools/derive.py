"""Makes the source folders for older versions from newer ones by renaming what changed.

common/v1210 and common/e1210 (1.21.9 and 1.21.10) come from common/v263 and common/e1211:
ResourceLocation was renamed to Identifier in 1.21.11, and PlayerModel moved. Run again after changing the originals.
"""
import os
import re
import shutil

ROOT = os.path.abspath(os.path.dirname(__file__) + "/..")
JOBS = [("v263", "v1210", "rl"), ("e1211", "e1210", "rl")]


def rl(text):
    text = text.replace("net.minecraft.resources.Identifier", "net.minecraft.resources.ResourceLocation")
    text = text.replace("net.minecraft.client.model.player.PlayerModel", "net.minecraft.client.model.PlayerModel")
    return re.sub(r"\bIdentifier\b", "ResourceLocation", text)


def main():
    for src, dst, how in JOBS:
        s, d = f"{ROOT}/common/{src}", f"{ROOT}/common/{dst}"
        shutil.rmtree(d, ignore_errors=True)
        for base, _, files in os.walk(s):
            for f in files:
                p = os.path.join(base, f)
                out = os.path.join(d, os.path.relpath(p, s))
                os.makedirs(os.path.dirname(out), exist_ok=True)
                text = open(p).read()
                open(out, "w").write(globals()[how](text))
        print(src, "->", dst)


if __name__ == "__main__":
    main()
