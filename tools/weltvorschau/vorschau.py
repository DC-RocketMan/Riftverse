#!/usr/bin/env python3
"""Weltvorschau: lässt den echten Weltengenerator ohne Minecraft laufen und rendert ihn als 3D-Bild.

    python3 tools/weltvorschau/vorschau.py bild test_dichte --radius 160 --aus /tmp/dichte.png
    python3 tools/weltvorschau/vorschau.py bild kristallwelt --zelle 3,-2 --kamera schnitt
    python3 tools/weltvorschau/vorschau.py pruefen            # alle Typen, nur Zahlen

Der Generator-Code wird unverändert aus src/main/java kompiliert; Minecraft selbst wird durch die kleinen Nachbauten
in attrappen.txt ersetzt. Braucht nur ein JDK 21 und Python 3, kein Internet.
"""
import pathlib, re, shutil, subprocess, sys

HIER = pathlib.Path(__file__).resolve().parent
WURZEL = HIER.parent.parent
JAVA = WURZEL / "src/main/java"
BAU = WURZEL / "build/weltvorschau"
# Dateien, die 1:1 aus dem Mod kommen
ECHT = ["universe/MultiverseChunkGenerator", "universe/UniverseProfile", "universe/UniverseType", "universe/UniverseId",
        "universe/Multiverse", "universe/WeltDetails", "universe/UniverseModifier", "universe/Einzigartig", "universe/Zucht", "story/NameGen",
        "dorf/DorfBau", "dorf/DorfPlan", "dorf/HausBauer", "dorf/HausTyp", "dorf/Naturorte", "dorf/Beruf", "weiss/WeisseEbene"]
NICHT = {"DichteBefehl"}  # Befehle brauchen einen Server


def quellen():
    d = JAVA / "dev/riftverse"
    out = [d / (e + ".java") for e in ECHT]
    out += [f for f in sorted((d / "universe/dichte").glob("*.java")) if f.stem not in NICHT]
    out += sorted((d / "universe/lumora").glob("*.java"))
    out += sorted((d / "universe/minen").glob("*.java"))
    out += sorted((d / "universe/weite").glob("*.java"))
    return [f for f in out if f.exists()]


def schreibe(ziel, pfad, text):
    f = ziel / pfad
    f.parent.mkdir(parents=True, exist_ok=True)
    f.write_text(text, encoding="utf-8")


def registry(datei, klasse, code):
    """ModBlocks/ModDorf: nur die Blöcke, mit ihren echten Registrierungsnamen."""
    q = (JAVA / f"dev/riftverse/registry/{klasse}.java").read_text(encoding="utf-8")
    zeilen, pflanzen = [], []
    for m in re.finditer(r'DeferredBlock<[^=;]*?>\s+(\w+)\s*=\s*(?:\w+\.)*(\w+)\(\s*"(\w+)"', q):
        feld, wie, name = m.groups()
        t = "LeuchtpflanzeBlock" if wie == "pflanze" else "dev.riftverse.land.Landpflanze" if "Landpflanze" in m.group(0) else "Block"
        zeilen.append(f'  public static final DeferredBlock<{t}> {feld} = new DeferredBlock<>(new {t}("riftverse:{name}"));')
        if wie == "pflanze":
            pflanzen.append(f'    PFLANZEN.put("{name}", {feld});')
    extra = ""
    if pflanzen:
        extra = ("  public static final java.util.Map<String, DeferredBlock<LeuchtpflanzeBlock>> PFLANZEN = new java.util.LinkedHashMap<>();\n"
                 "  static {\n" + "\n".join(pflanzen) + "\n  }\n")
    return (f"package dev.riftverse.registry;\nimport net.neoforged.neoforge.registries.DeferredBlock;\n"
            f"import net.minecraft.world.level.block.Block;\nimport dev.riftverse.dorf.LeuchtpflanzeBlock;\n"
            f"public class {klasse} {{\n" + "\n".join(zeilen) + "\n" + extra + "}\n")


def bauen():
    src, cls = BAU / "src", BAU / "klassen"
    echt = quellen()
    neu = max(f.stat().st_mtime for f in echt + list(HIER.glob("*")) + list((JAVA / "dev/riftverse/registry").glob("Mod*.java")))
    marke = BAU / "fertig"
    if marke.exists() and marke.stat().st_mtime > neu:
        return cls
    shutil.rmtree(BAU, ignore_errors=True)
    for teil in (HIER / "attrappen.txt").read_text(encoding="utf-8").split("\n//// ")[1:]:
        pfad, text = teil.split("\n", 1)
        schreibe(src, pfad.strip(), text)
    code = "\n".join(f.read_text(encoding="utf-8") for f in echt)
    namen = sorted(set(re.findall(r"\bBlocks\.([A-Z_0-9]+)\b", code)) - {"AIR"})
    schreibe(src, "net/minecraft/world/level/block/Blocks.java",
             "package net.minecraft.world.level.block;\npublic class Blocks {\n  public static final Block AIR = new Block(\"air\");\n" +
             "\n".join(f'  public static final Block {n} = new Block("{n.lower()}");' for n in namen) + "\n}\n")
    # Blockklassen mit Eigenschaften (StairBlock.FACING …) und die Eigenschafts-Enums, soweit benutzt
    eig = {}
    for k, p in re.findall(r"setValue\((?:net\.minecraft\.world\.level\.block\.)?(\w+)\.([A-Z_]+)", code):
        eig.setdefault(k, set()).add(p)
    for k in set(re.findall(r"import net\.minecraft\.world\.level\.block\.(\w+Block);", code)) - {"Block", "EntityBlock"}:
        eig.setdefault(k, set())
    typ = {"AXIS": "net.minecraft.core.Direction.Axis", "FACING": "net.minecraft.core.Direction"}
    for k, ps in eig.items():
        schreibe(src, f"net/minecraft/world/level/block/{k}.java",
                 f"package net.minecraft.world.level.block;\nimport net.minecraft.world.level.block.state.Property;\npublic class {k} extends Block {{\n"
                 f"  public {k}(String n) {{ super(n); }}\n" +
                 "".join(f'  public static final Property<{typ.get(p, "Object")}> {p} = new Property<>("{p.lower()}");\n' for p in sorted(ps)) + "}\n")
    for e in set(re.findall(r"import net\.minecraft\.world\.level\.block\.state\.properties\.(\w+);", code)):
        w = sorted(set(re.findall(rf"\b{e}\.([A-Z_]+)\b", code)))
        schreibe(src, f"net/minecraft/world/level/block/state/properties/{e}.java",
                 f"package net.minecraft.world.level.block.state.properties;\npublic enum {e} {{ {', '.join(w)} }}\n")
    for k in ("ModBlocks", "ModDorf", "ModLumora", "ModMinen", "ModHimmel", "ModWeite", "ModLand", "ModKlippen"):
        if (JAVA / f"dev/riftverse/registry/{k}.java").exists():
            schreibe(src, f"dev/riftverse/registry/{k}.java", registry(None, k, code))
    dateien = [str(f) for f in list(src.rglob("*.java")) + echt + sorted(HIER.glob("*.java"))]
    r = subprocess.run(["javac", "-nowarn", "-encoding", "UTF-8", "-proc:none", "-d", str(cls)] + dateien, capture_output=True, text=True)
    if r.returncode:
        sys.exit(r.stderr)
    marke.write_text("ok")
    return cls


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    cls = bauen()
    sys.exit(subprocess.run(["java", "-Xmx5g", "-Djava.awt.headless=true", "-cp", str(cls), "Vorschau", str(WURZEL)] + sys.argv[1:]).returncode)
