# Fotostudio

Macht echte Bilder aus Minecraft, ohne dass jemand am Rechner sitzt. Der Workflow `Fotos` (`.github/workflows/fotos.yml`)
startet auf GitHub ein Spiel mit dem Mod, arbeitet `skript.txt` ab, lädt die Bilder als Artefakt `fotos` hoch und legt sie in
den Zweig `fotos` (ein einziger Commit, wird jedes Mal ersetzt). Er läuft
bei jedem Push, der `skript.txt` ändert. Lokal geht es mit `./gradlew runFotos`.

Eine Zeile ist ein Schritt, `#` leitet einen Kommentar ein:

| Schritt | Wirkung |
|---|---|
| `welt <typ>` | in die Dimension des Universumstyps wechseln, zum Beispiel `welt lumora` |
| `befehl <…>` | ein Minecraft-Befehl ohne `/`, läuft in der aktuellen Dimension |
| `kamera x y z nach x y z` | Kamera aufstellen und auf den zweiten Punkt richten |
| `tier <typ> <abstand> <höhe>` | Kamera schräg vor das nächste Tier dieser Art, mit freier Sicht |
| `herbarium <name> <anzahl>` | Bild vom aufgeschlagenen Herbarium mit so vielen Einträgen |
| `zaehle <text>` | schreibt die Zahl der GeckoLib-Tiere je Art ins Log |
| `spur` | legt in der Weißen Ebene eine fremde Fußspur quer vor die Kamera |
| `blick <sonne\|sonne2\|mond\|planet\|galaxie> [drehung] [neigung]` | dreht die Kamera zu diesem Himmelskörper, auf Wunsch ein paar Grad daneben |
| `sicht <grad>` | Bildwinkel (Standard 70) |
| `anim <name>` | alle GeckoLib-Tiere spielen diese Animation |
| `warte <ticks>` | warten |
| `foto <name>` | warten, bis die Umgebung gezeichnet ist, dann ein Bild machen |
| `serie <name> <anzahl> <ticks>` | mehrere Bilder im Abstand von so vielen Ticks |
| `film <name> <anzahl> <ticks>` | wie `serie`, beginnt aber sofort (für kurze Aktionen) |
| `sofort <name>` | ein Bild machen, ohne auf die Umgebung zu warten |
| `fern <AUS\|NIEDRIG\|MITTEL\|HOCH>` | Stufe der Fernsicht |
| `f3` | schreibt alles, was im F3-Bildschirm stünde, ins Log |
| `dh` | gibt Distant Horizons mehr Rechenzeit, ohne das kommt es auf der Software-Grafik nicht nach |

`{b:x,z}` wird durch die Höhe des obersten Bodenblocks plus eins ersetzt, `{b:x,z,+3}` durch drei Blöcke darüber.
`{u:x,z}` macht dasselbe für den Boden unter schwebenden Bergen.

**Bewegtbilder:** Die Software-Grafik schafft nur wenige Bilder pro Sekunde. Mit `befehl tick rate 5` läuft das Spiel
langsamer, dann zeigt `film <name> <anzahl> 1` jeden Tick. Danach `befehl tick rate 20`.

**Zusammen mit anderen Mods:** Am Anfang des Skripts dürfen diese Zeilen stehen:

```
# mods: sodium distanthorizons          neueste Version von Modrinth dazuladen
# gradle: -Pneo_version=21.1.262        mit einer anderen NeoForge-Version starten
# option: renderDistance:4              eine Zeile aus options.txt überschreiben
```
