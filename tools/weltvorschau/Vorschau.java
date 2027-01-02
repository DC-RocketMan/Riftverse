import dev.riftverse.universe.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.regex.*;
import javax.imageio.ImageIO;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Kommandozeile der Weltvorschau, siehe vorschau.py. */
public class Vorschau {
    static Path wurzel;
    public static final Map<String, String> opt = new HashMap<>();

    public static void main(String[] a) throws Exception {
        wurzel = Path.of(a[0]);
        List<String> rest = new ArrayList<>();
        for (int i = 1; i < a.length; i++) {
            if (a[i].equals("--nacht")) opt.put("nacht", "1");
            else if (a[i].startsWith("--")) opt.put(a[i].substring(2), a[++i]);
            else rest.add(a[i]);
        }
        Material.texturen = wurzel.resolve("src/main/resources/assets/riftverse/textures/block").toFile();
        String was = rest.isEmpty() ? "hilfe" : rest.get(0);
        switch (was) {
            case "orte" -> {
                UniverseProfile p = UniverseProfile.get(new UniverseId(UniverseType.VERLASSENE_MINEN, 0, 0));
                int c = Multiverse.cellCenter(UniverseType.VERLASSENE_MINEN, 0);
                if (p.gelaende instanceof dev.riftverse.universe.minen.MinenGelaende g) {
                    for (var w : g.werke()) System.out.println(w.art() + " " + (w.x() - c) + "," + (w.z() - c) + " y" + w.y() + " d" + w.dreh() + " a" + w.a());
                    for (var w : g.stollen()) System.out.println("stollen " + (w.x0() - c) + "," + (w.z0() - c) + " -> " + (w.x1() - c) + "," + (w.z1() - c) + " y" + w.y() + (w.haupt() ? " haupt" : dev.riftverse.universe.minen.MinenBau.hatBunker(w) ? " bunker" : ""));
                    for (var w : g.gruben()) System.out.println("grube " + w.name() + " " + (w.x() - c) + "," + (w.z() - c) + " r" + (int) w.r() + " boden" + w.boden() + " wasser" + w.wasser());
                }
            }
            case "bild" -> bild(UniverseType.byId(rest.get(1)));
            case "pruefen" -> {
                List<UniverseType> typen = rest.size() > 1 ? List.of(UniverseType.byId(rest.get(1))) : List.of(UniverseType.values());
                boolean gut = true;
                for (UniverseType t : typen) for (int z = 0; z < (t.einzigartig() ? 1 : zahl("zellen", 3)); z++) gut &= pruefen(t, t.einzigartig() ? 0 : z * 7 - 5, t.einzigartig() ? 0 : z * 3 - 2);
                if (opt.containsKey("eigenschaften")) for (String e : new TreeSet<>(net.minecraft.world.level.block.state.Property.GESETZT)) System.out.println("    " + e);
                if (!gut) System.exit(1);
            }
            case "erze" -> erze(UniverseType.byId(rest.get(1)));
            default -> System.out.println("erze <typ> [--mitte dx,dz] [--radius 128]\nbild <typ> [--zelle x,z] [--mitte dx,dz] [--radius 128] [--kamera schraeg|schnitt|spieler|karte,…] [--az 35] [--neig -30] [--zoom 1] [--y 90] [--nacht] [--groesse 1280x720] [--ss 2] [--aus datei.png]\npruefen [typ] [--zellen 3]");
        }
    }

    static int zahl(String n, int std) { return (int) dz(n, std); }
    static double dz(String n, double std) { return opt.containsKey(n) ? Double.parseDouble(opt.get(n)) : std; }
    static int[] paar(String n, String trenner) { return opt.containsKey(n) ? Arrays.stream(opt.get(n).split(trenner)).mapToInt(Integer::parseInt).toArray() : null; }

    static void bild(UniverseType typ) throws Exception {
        int[] zelle = paar("zelle", ","), mitte = paar("mitte", ",");
        UniverseId id = new UniverseId(typ, zelle == null ? 0 : zelle[0], zelle == null ? 0 : zelle[1]);
        UniverseProfile p = UniverseProfile.get(id);
        int[] farben = biom(p);
        Material.gras = farben[2]; Material.wasser = farben[3];
        Einzigartig e = Einzigartig.of(typ);
        if (mitte == null) mitte = e != null ? new int[]{e.ankunftDx(), e.ankunftDz()} : new int[]{0, 0};
        int mx = id.mitteX() + mitte[0], mz = id.mitteZ() + mitte[1];
        int radius = zahl("radius", 128);
        boolean nacht = opt.containsKey("nacht");
        long t0 = System.currentTimeMillis();
        Welt w = new Welt(typ, mx, mz, radius);
        if (p.gelaende instanceof dev.riftverse.universe.dichte.GenomGelaende gg && gg.plan() != null) {
            Material.spalten = true;
            w.farben(gg.landschaft(), Vorschau::biomfarben);
            int[] o = biomfarben(gg.landschaft().ort(mx, mz).biom);
            farben[0] = o[0]; farben[1] = o[1];
        }
        w.materialien(nacht);
        if (nacht || radius < 200) w.beleuchten();
        long t1 = System.currentTimeMillis();
        int[] g = opt.containsKey("groesse") ? paar("groesse", "x") : new int[]{1280, 720};
        String[] kams = opt.getOrDefault("kamera", "schraeg").split(",");
        List<BufferedImage> bilder = new ArrayList<>();
        int cx = mx - w.x0, cz = mz - w.z0;
        for (String k : kams) {
            Kamera c = kamera(w, k, cx, cz, radius);
            if (opt.containsKey("sonne")) { int[] so = paar("sonne", ","); c.sonne(so[0], so[1]); }
            c.himmel = farben[0]; c.dunst = farben[1]; c.nacht = nacht;
            bilder.add(c.bild(g[0], g[1], zahl("ss", 2)));
        }
        String titel = p.title() + " \"" + p.name + "\" · " + typ.id() + " · " + p.terrain.label + " · " + p.palette.name() + " · Mitte " + mx + "/" + mz;
        int sp = bilder.size() > 1 ? 2 : 1, ze = (bilder.size() + sp - 1) / sp;
        BufferedImage out = new BufferedImage(g[0] * sp, g[1] * ze, BufferedImage.TYPE_INT_RGB);
        Graphics2D q = out.createGraphics();
        q.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        q.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        for (int i = 0; i < bilder.size(); i++) {
            int x = i % sp * g[0], y = i / sp * g[1];
            q.drawImage(bilder.get(i), x, y, null);
            String s = bilder.size() > 1 ? (i == 0 ? titel + " · " : "") + kams[i] : titel;
            q.setColor(new Color(0, 0, 0, 150));
            q.fillRect(x, y, q.getFontMetrics().stringWidth(s) + 20, 30);
            q.setColor(Color.WHITE);
            q.drawString(s, x + 10, y + 21);
        }
        File f = new File(opt.getOrDefault("aus", "weltvorschau.png"));
        ImageIO.write(out, "png", f);
        System.out.printf(Locale.ROOT, "%s%n%d x %d Blöcke in %.1f s generiert (%.2f ms je Chunk), %d Bild(er) in %.1f s -> %s%n", titel, w.sx, w.sz, (t1 - t0) / 1e3,
                w.msProChunk, bilder.size(), (System.currentTimeMillis() - t1) / 1e3, f);
        if (!Material.UNBEKANNT.isEmpty()) System.out.println("Ohne Farbe/Textur (magenta): " + Material.UNBEKANNT);
    }

    static Kamera kamera(Welt w, String art, int cx, int cz, int radius) {
        Kamera c = new Kamera(w);
        // Bildausschnitt: von der tiefsten Oberfläche bis zum höchsten Block
        int tief = w.h, hoch = 0;
        for (int x = 4; x < w.sx; x += 8) for (int z = 4; z < w.sz; z += 8) {
            int o = w.oben(x, z);
            if (o < 0) continue;
            hoch = Math.max(hoch, o);
            int b = o;
            while (b > 0 && w.bei(x, b, z) != 0) b--;              // Unterseite von Schwebendem
            for (int y = b; y > 0; y--) if (w.fest(x, y, z)) { o = y; b = 0; break; }   // Boden darunter
            tief = Math.min(tief, b > 0 ? b : o);
        }
        if (hoch == 0) { tief = 60; hoch = 140; }
        double my = opt.containsKey("y") ? dz("y", 0) - w.minY : (tief + hoch) / 2.0;
        double weit = Math.max(radius, (hoch - tief) * .95);
        double az = dz("az", 35), zoom = dz("zoom", 1);
        switch (art) {
            case "schnitt" -> {
                c.cut = cz;
                c.sonne(160, 50);
                c.umkreise(cx, my - 14, cz, dz("az", 12), dz("neig", -12), weit * 2.75 / zoom, 45);
            }
            case "karte" -> {
                c.sonne(315, 40);
                c.blick(cx, w.h + 5, cz, 0, -89.99, 60);
                c.ortho = radius * 2 / zoom * 16 / 9.0;
            }
            case "spieler" -> {
                int bo = w.oben(cx, cz);
                for (int s = 0; bo < 0 && s < radius; s += 4) bo = Math.max(w.oben(cx + s, cz), w.oben(cx, cz + s));
                double auge = opt.containsKey("y") ? dz("y", 0) - w.minY : bo + 2.62 + dz("hoch", 0);
                c.blick(cx + .5, auge, cz + .5, az, dz("neig", -4), 80);
                if (!opt.containsKey("klar")) { c.nebelAb = radius * .45; c.nebelBis = radius * 1.02; }
            }
            default -> c.umkreise(cx, my, cz, az, dz("neig", -32), weit * 2.9 / zoom, 45);
        }
        return c;
    }

    /** Himmel, Nebel, Gras und Laub eines Bioms. */
    static int[] biomfarben(String name) {
        int[] f = {0x78A7FF, 0xC0D8FF, 0x7FB238, 0x6FA238};
        try {
            String s = Files.readString(wurzel.resolve("src/main/resources/data/riftverse/worldgen/biome/" + name + ".json"));
            String[] n = {"sky_color", "fog_color", "grass_color", "foliage_color"};
            for (int k = 0; k < 4; k++) {
                Matcher q = Pattern.compile("\"" + n[k] + "\"\\s*:\\s*(\\d+)").matcher(s);
                if (q.find()) f[k] = Integer.parseInt(q.group(1));
            }
        } catch (java.io.IOException e) {
            System.out.println("Biom fehlt: " + name);
        }
        return f;
    }

    /** Himmel, Nebel, Gras und Wasser aus dem Biom des Universums. */
    static int[] biom(UniverseProfile p) throws Exception {
        int[] f = {0x78A7FF, 0xC0D8FF, 0x7FB238, 0x3F76E4};
        Path daten = wurzel.resolve("src/main/resources/data/riftverse");
        Path dim = daten.resolve("dimension/" + p.type.id() + ".json");
        if (!Files.exists(dim)) return f;
        Matcher m = Pattern.compile("\"biomes\"\\s*:\\s*\\[([^\\]]*)").matcher(Files.readString(dim));
        if (!m.find()) return f;
        String[] b = m.group(1).replaceAll("[\"\\s]", "").split(",");
        // Sonderbiome (Meilenstein 11c) hängen hinten an; Himmel und Nebel kommen aus den Grundbiomen
        b = java.util.Arrays.stream(b).filter(n -> !dev.riftverse.universe.dichte.Unterart.istSonderbiom(n.replace("riftverse:", ""))).toArray(String[]::new);
        int i = Math.floorMod(p.biomeRoll, b.length);
        if (p.zucht != null && b.length >= 16) i = Zucht.BASIS.indexOf(p.look) * 2 + Math.floorMod(p.biomeRoll, 2);
        Path bio = daten.resolve("worldgen/biome/" + b[i].replace("riftverse:", "") + ".json");
        if (!Files.exists(bio)) return f;
        String s = Files.readString(bio);
        String[] n = {"sky_color", "fog_color", "grass_color", "water_color"};
        for (int k = 0; k < 4; k++) {
            Matcher q = Pattern.compile("\"" + n[k] + "\"\\s*:\\s*(\\d+)").matcher(s);
            if (q.find()) f[k] = Integer.parseInt(q.group(1));
        }
        return f;
    }

    /** Zahlen statt Bilder: Fehler, die man dem Bild nicht sicher ansieht. */
    /** Zählt Erzblöcke je Chunk, getrennt nach Höhe, und wie viele davon offen an Luft oder Wasser liegen. */
    static void erze(UniverseType typ) throws Exception {
        int[] z = paar("zelle", ","), m0 = paar("mitte", ",");
        Welt w = new Welt(typ, Multiverse.cellCenter(typ, z == null ? 0 : z[0]) + (m0 == null ? 0 : m0[0]), Multiverse.cellCenter(typ, z == null ? 0 : z[1]) + (m0 == null ? 0 : m0[1]), zahl("radius", 128));
        w.materialien(false);
        int[] grenzen = {-9999, -92, 0, 60, 9999};
        double chunks = w.sx * w.sz / 256.0;
        Map<String, int[]> n = new TreeMap<>();
        for (int y = 1; y < w.h - 1; y++) for (int q = 1; q < w.sz - 1; q++) for (int x = 1; x < w.sx - 1; x++) {
            String name = w.m(x, y, q).name;
            if (!name.matches(".*(_ore|erz|schwebstein|spiegelkristall|ancient_debris)$")) continue;
            int[] a = n.computeIfAbsent(name.replace("deepslate_", "").replace("riftverse:", ""), k -> new int[6]);
            int hoehe = y + w.minY, i = 0;
            while (hoehe >= grenzen[i + 1]) i++;
            a[i]++;
            a[4]++;
            if (!w.fest(x + 1, y, q) || !w.fest(x - 1, y, q) || !w.fest(x, y, q + 1) || !w.fest(x, y, q - 1) || !w.fest(x, y + 1, q) || !w.fest(x, y - 1, q)) a[5]++;
        }
        System.out.printf(Locale.ROOT, "%s, %.0f Chunks, Blöcke je Chunk%n%-22s %9s %9s %9s %9s %9s %9s%n", typ.id(), chunks, "", "< -92", "-92..0", "0..60", "> 60", "gesamt", "offen");
        n.forEach((k, a) -> System.out.printf(Locale.ROOT, "%-22s %9.2f %9.2f %9.2f %9.2f %9.2f %9.2f%n", k, a[0] / chunks, a[1] / chunks, a[2] / chunks, a[3] / chunks, a[4] / chunks, a[5] / chunks));
    }

    static boolean pruefen(UniverseType typ, int zx, int zz) {
        UniverseId id = new UniverseId(typ, zx, zz);
        UniverseProfile p = UniverseProfile.get(id);
        ChunkAccess.DANEBEN.set(0); ChunkAccess.ZU_HOCH.set(0);
        int[] m0 = paar("mitte", ",");
        Welt w = new Welt(typ, Multiverse.cellCenter(typ, zx) + (m0 == null ? 0 : m0[0]), Multiverse.cellCenter(typ, zz) + (m0 == null ? 0 : m0[1]), zahl("radius", 128));
        w.materialien(false);
        int min = 9999, max = -1, land = 0, wasser = 0, einzel = 0, schwebt = 0, stufe = 0;
        String wo = "", woE = "";
        Map<String, Integer> arten = new HashMap<>(), sp = new TreeMap<>();
        for (int x = 1; x < w.sx - 1; x++) for (int z = 1; z < w.sz - 1; z++) {
            int o = w.oben(x, z);
            if (o < 0) continue;
            land++;
            min = Math.min(min, o); max = Math.max(max, o);
            if (w.m(x, o + 1, z).art == Material.Art.FLUESSIG) wasser++;
            stufe += Math.abs(o - Math.max(0, w.oben(x + 1, z)));
        }
        for (int y = 1; y < w.h - 1; y++) for (int z = 1; z < w.sz - 1; z++) for (int x = 1; x < w.sx - 1; x++) {
            Material m = w.m(x, y, z);
            if (m.art == Material.Art.LUFT) continue;
            arten.merge(m.name, 1, Integer::sum);
            boolean unten = w.m(x, y - 1, z).art == Material.Art.LUFT;
            // Hängendes (Ranken, Wurzeln, Tropfsteine, nach unten gerichtete Kristalle) darf unten frei sein, wenn es oben hält
            boolean haengt = m.name.matches("amethyst_cluster|hanging_roots|cave_vines(_plant)?|glow_lichen|pointed_dripstone|riftverse:fluxkristall_cluster")
                    && (w.fest(x, y + 1, z) || w.m(x, y + 1, z).name.startsWith("cave_vines")
                    || m.name.endsWith("cluster") && (w.fest(x + 1, y, z) || w.fest(x - 1, y, z) || w.fest(x, y, z + 1) || w.fest(x, y, z - 1)));
            // Lumora: Lianen, Ranken, Knollen und Blüten hängen von oben; Orchideen und Ranken sitzen seitlich an Stämmen
            boolean lumora = m.name.matches("riftverse:(lichtliane|perlenranke|traenenranke)(_spitze)?|riftverse:(luftknolle|seufzerbluete|funkenorchidee|wuergranke|teppichflechte)")
                    && !w.m(x, y + 1, z).name.equals("air");
            if (m.name.matches("riftverse:(funkenorchidee|wuergranke)")) lumora = true;
            if (unten && m.art == Material.Art.KREUZ && !haengt && !lumora && !m.name.matches("riftverse:(lichtranke|kraeuterbuendel)")) {
                schwebt++; sp.merge(m.name, 1, Integer::sum);
                if (wo.isEmpty()) wo = (w.x0 + x) + "/" + (w.minY + y) + "/" + (w.z0 + z);
            }
            if (m.art == Material.Art.VOLL && unten && !w.fest(x, y + 1, z) && !w.fest(x + 1, y, z) && !w.fest(x - 1, y, z) && !w.fest(x, y, z + 1) && !w.fest(x, y, z - 1)) {
                einzel++;
                if (woE.isEmpty()) woE = m.name + " " + (w.x0 + x) + "/" + (w.minY + y) + "/" + (w.z0 + z);
            }
        }
        long daneben = ChunkAccess.DANEBEN.get(), hoch = ChunkAccess.ZU_HOCH.get();
        System.out.printf(Locale.ROOT, "%-20s %-7s %-20s Y %4d..%-4d Land %3d%% Wasser %3d%% Stufe %.2f  %3d Blockarten  %5.2f ms/Chunk%n", typ.id(), zx + "," + zz, p.terrain.label,
                min + w.minY, max + w.minY, 100 * land / ((w.sx - 2) * (w.sz - 2)), land == 0 ? 0 : 100 * wasser / land, land == 0 ? 0 : (double) stufe / land, arten.size(), w.msProChunk);
        if (daneben > 0) System.out.println("    FEHLER: " + daneben + " Blöcke neben den Chunk gesetzt (landen im Spiel auf der Gegenseite)");
        if (hoch > 0) System.out.println("    FEHLER: " + hoch + " Blöcke außerhalb der Weltenhöhe");
        if (schwebt > 0) System.out.println("    FEHLER: " + schwebt + " Pflanzen über Luft " + sp + ", z. B. " + wo);
        if (einzel > 0) System.out.println("    Hinweis: " + einzel + " einzeln schwebende Blöcke, z. B. " + woE);
        return daneben == 0 && hoch == 0 && schwebt == 0;
    }
}
