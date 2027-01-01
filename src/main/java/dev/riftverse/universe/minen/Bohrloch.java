package dev.riftverse.universe.minen;

import dev.riftverse.registry.ModMinen;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Das Bohrloch in Grube Irmgard (Meilenstein 13c): am Ende der tiefsten Sohle die Bohrkammer mit dem Büro des Steigers, darunter ein
 * Schacht von 90 Blöcken und ganz unten, was niemand hätte anbohren sollen: eine glatte schwarze Kugelhöhle. Das Gestänge
 * steckt in etwas, das pulsiert. Ursprung ist die Mitte des Lochs auf Höhe des Kammerbodens, der Stollen kommt von Westen (−x).
 */
final class Bohrloch {
    private static final int R = MinenGelaende.KUGEL_R;

    private Bohrloch() {
    }

    /** @param tief Abstand vom Kammerboden zur Mitte der Kugel */
    static void bauen(Zeichner q, int tief) {
        kammer(q);
        buero(q);
        kugel(q, tief);
        schacht(q, tief);
    }

    private static double w(Zeichner q, int x, int y, int z, long salz) {
        return MinenGelaende.einheit(MinenGelaende.hash(q.weltX(x, z) * 31L + q.weltY(y), q.weltZ(x, z), 0x424F4852L + salz), 8);
    }

    private static BlockState wand(Zeichner q, int x, int y, int z) {
        double w = w(q, x, y, z, 1);
        return (w < 0.55 ? Blocks.DEEPSLATE_BRICKS : w < 0.75 ? Blocks.CRACKED_DEEPSLATE_BRICKS : w < 0.9 ? Blocks.COBBLED_DEEPSLATE : Blocks.TUFF).defaultBlockState();
    }

    /** Halle 19 × 15, 10 hoch, mit Bohrgerüst über dem offenen Loch. */
    private static void kammer(Zeichner q) {
        for (int x = -10; x <= 10; x++) for (int z = -8; z <= 8; z++) for (int y = 0; y <= 11; y++) {
            boolean rand = Math.abs(x) == 10 || Math.abs(z) == 8 || y == 0 || y == 11;
            q.set(x, y, z, rand ? (y == 0 ? (w(q, x, 0, z, 2) < 0.4 ? Blocks.GRAVEL : Blocks.COBBLED_DEEPSLATE).defaultBlockState() : wand(q, x, y, z)) : Blocks.AIR.defaultBlockState());
        }
        // Der Hauptstollen mündet von Westen, sein Gleis endet am Prellbock
        q.leer(-14, 1, -2, -10, 4, 2);
        for (int x = -14; x <= -5; x++) q.set(x, 1, 0, ModMinen.GRUBENGLEIS.get().defaultBlockState().setValue(net.minecraft.world.level.block.PoweredRailBlock.SHAPE,
                net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST));
        q.set(-4, 1, 0, ModMinen.WARNSTREIFEN.get());
        // Stahlträger an Wänden und Decke
        for (int x = -8; x <= 8; x += 8) for (int s = -1; s <= 1; s += 2) {
            q.box(x, 1, s * 7, x, 10, s * 7, q.saeule(ModMinen.STAHLTRAEGER.get(), 1));
            q.box(x, 10, -7, x, 10, 7, q.saeule(ModMinen.STAHLTRAEGER.get(), 2));
        }
        // Bohrgerüst: vier Beine, die sich über dem Loch treffen
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) q.linie(sx * 4, 1, sz * 4, sx, 10, sz, ModMinen.STAHLTRAEGER.get());
        for (int s = -1; s <= 1; s += 2) {
            q.linie(-3, 4, s * 3, 3, 4, s * 3, ModMinen.ROSTGITTER.get());
            q.linie(s * 3, 7, -2, s * 3, 7, 2, ModMinen.ROSTGITTER.get());
        }
        q.box(-1, 8, -1, 1, 9, 1, ModMinen.MASCHINENBLECH.get());
        // Rand des Lochs mit Warnstreifen und einem Geländer, das nach innen gedrückt ist
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (Math.max(Math.abs(x), Math.abs(z)) == 3) {
            q.set(x, 0, z, ModMinen.WARNSTREIFEN.get());
            if (x != 0 && z != 0 && w(q, x, 1, z, 3) < 0.6) q.dazu(x, 1, z, ModMinen.ROSTGITTER.get());
        }
        for (int x = -5; x <= 5; x += 10) q.set(x, 9, 0, q.an(ModMinen.GRUBENLAMPE.get(), 5));
        q.set(-9, 5, 0, q.an(ModMinen.WARNLEUCHTE.get(), 0));
        // Gerät am Rand
        q.set(8, 1, 6, Blocks.BARREL);
        q.set(7, 1, 6, Blocks.BARREL);
        q.set(8, 2, 6, Blocks.BARREL);
        q.set(-8, 1, 6, q.waag(Blocks.CHEST, 3));
        for (int k = 0; k < 4; k++) q.set(4 + k, 1, 7, q.saeule(ModMinen.STAHLTRAEGER.get(), 0));
        for (int k = 0; k < 3; k++) q.set(4 + k, 2, 7, q.saeule(ModMinen.STAHLTRAEGER.get(), 0));
        // Kratzspuren: alle auf der Seite, die vom Loch wegzeigt, und alle auf Armhöhe eines sehr großen Mannes
        for (int z = -6; z <= 6; z++) if (z != 0 && w(q, 9, 4, z, 4) < 0.55) q.set(9, 3 + (w(q, 9, 5, z, 5) < 0.5 ? 1 : 0), z, q.an(ModMinen.KRATZSPUREN.get(), 2));
        q.pult(5, 1, -5, 2, 13);
    }

    /** Büro des Steigers an der Nordwand: Schreibtisch, zwölf Haken, elf davon leer, und der Tresor. */
    private static void buero(Zeichner q) {
        for (int x = -8; x <= 0; x++) for (int z = -15; z <= -8; z++) for (int y = 0; y <= 5; y++) {
            boolean rand = x == -8 || x == 0 || z == -15 || z == -8 || y == 0 || y == 5;
            q.set(x, y, z, rand ? (y == 0 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : wand(q, x, y, z)) : Blocks.AIR.defaultBlockState());
        }
        q.leer(-5, 1, -8, -4, 3, -8);
        q.set(-2, 2, -8, ModMinen.ROSTGITTER.get());
        q.set(-2, 3, -8, ModMinen.ROSTGITTER.get());
        q.set(-4, 2, -14, q.waag(ModMinen.TRESOR.get(), 1));
        q.set(-4, 1, -14, ModMinen.STAHLBLECH.get());
        q.set(-5, 1, -14, ModMinen.STAHLTRAEGER.get());
        q.set(-3, 1, -14, ModMinen.STAHLTRAEGER.get());
        q.set(-1, 1, -12, q.stufe(Blocks.SPRUCE_SLAB, true));
        q.set(-1, 1, -11, q.stufe(Blocks.SPRUCE_SLAB, true));
        q.set(-2, 1, -11, q.treppe(Blocks.SPRUCE_STAIRS, 2));
        q.pult(-1, 1, -10, 2, 14);
        q.set(-7, 1, -10, Blocks.BARREL);
        q.set(-7, 1, -13, q.waag(Blocks.CHEST, 0));
        q.set(-7, 3, -11, q.an(ModMinen.DIENSTPLAN.get(), 0));
        q.set(-7, 2, -12, q.an(ModMinen.STEMPELUHR.get(), 0));
        q.set(-4, 4, -11, q.an(ModMinen.GRUBENLAMPE.get(), 5));
    }

    /** Der Bohrschacht: 5 × 5 im rohen Fels, Gestänge in der Mitte, Leiter an der Nordwand, alle zwölf Blöcke ein halbes Podest. */
    private static void schacht(Zeichner q, int tief) {
        int ende = tief - R + 2;
        for (int y = 0; y >= -ende; y--) {
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                if (m == 3) {
                    if (y < 0 && w(q, x, y, z, 6) < (y < -ende * 0.7 ? 0.5 : 0.18)) q.set(x, y, z, y < -ende * 0.55 ? ModMinen.HOHLSTEIN.get() : Blocks.COBBLED_DEEPSLATE);
                    else if (y < 0 && q.luft(x, y, z)) q.set(x, y, z, Blocks.DEEPSLATE);
                } else q.set(x, y, z, Blocks.AIR);
            }
            q.set(0, y, -3, Blocks.DEEPSLATE);
            q.set(0, y, -2, q.leiter(1));
            boolean podest = y < -4 && Math.floorMod(y, 12) == 0;
            if (podest) for (int x = -2; x <= 2; x++) for (int z = -1; z <= 2; z++) if (w(q, x, y, z, 7) > 0.14) q.set(x, y, z, ModMinen.GITTERROST.get());
            if (podest && Math.floorMod(y, 24) == 0) q.set(2, y + 2, 0, q.an(ModMinen.GRUBENLAMPE.get(), 2));
        }
        // Gestänge: bis in den Kern, unten mit einer Leiter
        for (int y = 9; y >= -tief - R + 4; y--) {
            q.set(0, y, 0, q.saeule(ModMinen.STAHLTRAEGER.get(), 1));
            if (y < -ende + 1 && y > -tief - R + 5) q.set(0, y, -1, q.leiter(3));
        }
    }

    /** Eine Kugel aus einem Stein, den es sonst nirgends gibt. Zu rund, zu glatt. */
    private static void kugel(Zeichner q, int tief) {
        int boden = -tief - R;
        for (int x = -R - 2; x <= R + 2; x++) for (int z = -R - 2; z <= R + 2; z++) {
            if (!q.drin(x, z)) continue;
            for (int y = -R - 2; y <= R + 2; y++) {
                double d = Math.sqrt(x * x + y * y + z * z);
                if (d > R + 1.6) continue;
                boolean hohl = d < R - 0.4;
                Block b = hohl ? Blocks.AIR : ModMinen.HOHLSTEIN.get();
                // Kernstein sitzt in Nestern in der Haut der Kugel, unten mehr als oben
                if (!hohl && d < R + 0.7 && nest(q, x, y - tief, z) > (y < 0 ? 0.972 : 0.990) && w(q, x, y - tief, z, 11) > 0.3) b = ModMinen.KERNSTEIN_ADER.get();
                q.set(x, y - tief, z, b);
            }
        }
        // Der Kern: Was hier pulsiert, steckt am Ende des Gestänges
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int y = 0; y <= 7; y++) {
            double d = Math.sqrt(x * x + z * z + (y - 2.6) * (y - 2.6) * 1.2) + 0.8 * (w(q, x, y, z, 9) - 0.5);
            if (d < 3.1) q.set(x, boden + y, z, ModMinen.KERNHERZ.get());
            else if (d < 4.1 && w(q, x, y, z, 12) < 0.62) q.set(x, boden + y, z, w(q, x, y, z, 10) < 0.3 ? ModMinen.KERNSTEIN_ADER.get() : ModMinen.HOHLSTEIN.get());
        }
        q.pult(6, -tief - standhoehe(6, 2), 2, 2, 15);
    }

    /** So viele Blöcke unter der Mitte liegt der begehbare Boden der Kugel. */
    private static int standhoehe(int x, int z) {
        int y = 0;
        while (Math.sqrt(x * x + z * z + (y + 1) * (y + 1)) < R - 0.4) y++;
        return y;
    }

    private static double nest(Zeichner q, int x, int y, int z) {
        int gx = Math.floorDiv(x + 90, 5), gy = Math.floorDiv(y + 400, 5), gz = Math.floorDiv(z + 90, 5);
        return MinenGelaende.einheit(MinenGelaende.hash(gx * 977L + gy, gz, 0x4B45524EL), 8);
    }
}
