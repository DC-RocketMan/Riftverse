import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import javax.imageio.ImageIO;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Aussehen eines Blocks: Mod-Blöcke mit ihren echten Texturen, Vanilla-Blöcke als gemusterte Farbe. */
final class Material {
    enum Art { LUFT, VOLL, LAUB, FLUESSIG, GLAS, KREUZ, KISTEN }

    Art art = Art.VOLL;
    int[] oben, seite, unten;
    float[][] kisten;
    int licht;
    boolean leuchtet;
    final String name;

    static File texturen;
    static int gras = 0x7FB238, wasser = 0x3F76E4;
    private static final Map<String, Integer> FARBE = new HashMap<>();
    private static final Set<String> KREUZE = Set.of("short_grass", "fern", "tall_grass", "dead_bush", "poppy", "red_tulip", "orange_tulip",
            "white_tulip", "pink_tulip", "dandelion", "cornflower", "azure_bluet", "allium", "lily_of_the_valley", "oxeye_daisy", "rose_bush",
            "peony", "lilac", "wheat", "potatoes", "kelp", "kelp_plant", "seagrass", "potted_oxeye_daisy", "potted_red_tulip", "brown_mushroom", "red_mushroom", "crimson_roots", "sweet_berry_bush", "amethyst_cluster", "sugar_cane", "potted_fern", "potted_red_mushroom");
    /** Licht der Mod-Blöcke (aus ModBlocks/ModDorf) und der benutzten Vanilla-Blöcke. */
    private static final Map<String, Integer> LICHT = new HashMap<>();

    static {
        f("farmland 5a3d25 oak_planks a2824e dark_oak_leaves 3f6a24 wheat c8a84a potatoes 5c8a3c hay_block b8941e kelp 4c7a2c kelp_plant 4c7a2c seagrass 3c8a3a composter 7a5c34 deepslate_tile_stairs 38383c deepslate_tiles 38383c deepslate_tile_slab 38383c dark_oak_stairs 42301a dark_oak_slab 42301a dark_oak_door 4a3620 crimson_door 7a2c3c green_bed 5c7c1c white_bed e9ecec smoker 6a5a48 spruce_pressure_plate 725430 potted_oxeye_daisy c8ccb0 potted_red_tulip c04030 red_concrete 8e2020 lectern b08a54 mossy_cobblestone_wall 6a7a5a chiseled_stone_bricks 777777 glass_pane b8d4dc "
                + "dirt_path 94793f loom 8e7452 orange_bed e06101 orange_carpet e06101 red_bed a02722 red_carpet a02722 blue_carpet 35399d cyan_carpet 158991 white_carpet e9ecec spruce_fence_gate 725430 spruce_door 6a5030 sugar_cane 94c065 bedrock 555555 stone 7f7f7f deepslate 4f4f54 cobbled_deepslate 4d4d52 deepslate_bricks 464649 cracked_deepslate_bricks 404043 polished_deepslate 48484a andesite 888888 diorite bdbdbe tuff 6c6d66 "
                + "calcite dfe0dc dirt 866043 coarse_dirt 77553b rooted_dirt 90684c grass_block 7fb238 podzol 5b3f18 mycelium 6f6265 moss_block 596d2d moss_carpet 596d2d "
                + "mud 3c3a3d packed_mud 8e6b50 mud_bricks 89684f clay a0a6b3 gravel 837f7e sand dbcfa3 sandstone d8cb9b red_sand be6621 red_sandstone b5611f "
                + "terracotta 985e43 smooth_basalt 48484e basalt 505156 blackstone 2a242a dripstone_block 866b5c nether_wart_block 730302 bone_block e5e1cf "
                + "obsidian 0f0b19 crying_obsidian 2a0b4a snow_block f9fefe snow f9fefe ice 91b7fd packed_ice 8db4fa quartz_block ece6df smooth_stone 9e9e9e "
                + "stone_bricks 7a7a7a mossy_stone_bricks 737969 cracked_stone_bricks 767676 chiseled_stone_bricks 777777 cobblestone 7f7f7f mossy_cobblestone 6e765e bricks 976253 "
                + "water 3f76e4 lava d45a12 iron_block dcdcdc oxidized_cut_copper 4f997e weathered_cut_copper 6d916b exposed_cut_copper 9b7a65 amethyst_block 8662bf "
                + "coal_ore 2f2f2f iron_ore d8af93 copper_ore e0734d gold_ore fcee4b redstone_ore ff0000 lapis_ore 1f4fa8 diamond_ore 5decf5 "
                + "mangrove_log 544329 stripped_dark_oak_log 60472e birch_log d8d7d2 cherry_log 37212c stripped_cherry_log d89a99 cherry_leaves e5adc2 flowering_azalea_leaves 646f3d "
                + "shroomlight f09347 sea_lantern acc8be spawner 24303f cactus 587d2d glass d0eaf0 lily_pad 208030 "
                + "bookshelf 9b7a4c chiseled_bookshelf 9b7a4c chest a2702c barrel 86643b crafting_table 8a6038 furnace 6e6e6e smoker 5a4a38 blast_furnace 55555a hay_block b8960f "
                + "composter 70461f lectern ad8a52 cartography_table 5a4530 enchanting_table 80303a anvil 444444 smithing_table 3a3b47 stonecutter 7a6f66 grindstone 8c8c8c "
                + "brewing_stand 7a6a50 cake f0e0d0 water_cauldron 4a4a4a campfire e08a2a lantern f7c766 ladder 7c5f36 spruce_door 6b5030 cherry_door dfa9a6 cherry_stairs e2b3ad "
                + "cherry_fence e2b3ad cherry_pressure_plate e2b3ad pink_petals f7b5da smooth_stone_slab 9e9e9e polished_deepslate_slab 48484a stone_brick_slab 7a7a7a "
                + "mossy_stone_brick_slab 737969 stone_brick_wall 7a7a7a mossy_stone_brick_wall 737969 "
                + "short_grass 7fb238 fern 6fa238 tall_grass 7fb238 dead_bush 946428 poppy e02c20 red_tulip d0301c orange_tulip e67a1e white_tulip f0f0ee pink_tulip e8a8d8 dandelion ffe030 "
                + "cornflower 466aeb azure_bluet f0f4f0 allium b878e8 lily_of_the_valley f8f8f8 oxeye_daisy f4f4f0 rose_bush d02818 peony e8b8e0 lilac c898c0 brown_mushroom 9a7554 "
                + "red_mushroom d02828 crimson_roots 8a1020 sweet_berry_bush 3c6a34 amethyst_cluster a678f1 potted_fern 6fa238 potted_red_mushroom d02828 "
                + "white_concrete cfd5d6 orange_concrete e06101 magenta_concrete a9309f light_blue_concrete 2489c7 yellow_concrete f1af15 lime_concrete 5ea919 "
                + "brown_terracotta 4d3324 red_terracotta 8f3d2e green_terracotta 4c532a pink_terracotta a24e4f purple_terracotta 764656 light_gray_terracotta 876b62 gray_terracotta 392a23 black_terracotta 251610 cyan_terracotta 575b5b blue_terracotta 4a3b5b "
                + "slime_block 70c05a lime_stained_glass 80c71a pearlescent_froglight f2dcef verdant_froglight dff4d8 black_concrete_powder 191b20 black_concrete 08090e polished_basalt 5c5b60 polished_blackstone 35303b "
                + "mushroom_stem cbc4b9 red_mushroom_block c62e2c brown_mushroom_block 957051 warped_wart_block 16827f cave_vines 5f7a2c cave_vines_plant 5f7a2c glow_lichen 7fa08e hanging_roots a1735c mangrove_roots 4a3a28 pointed_dripstone 856b5c "
                + "magenta_stained_glass b44fd8 pink_stained_glass f08cb2 purple_stained_glass 7f3fb4 light_blue_stained_glass 6aa0dc white_stained_glass f4f4f4 green_stained_glass 667f33 tinted_glass 2c2632 prismarine 63a395 "
                + "oak_log 6d5532 oak_leaves 4a7d2a birch_leaves 6a9a42 azalea_leaves 5a7d2e vine 4a6c20 end_rod e6dcd2 spruce_log 3b2814 spruce_leaves 3d5c3d dark_oak_log 3c2c18 "
                + "polished_andesite 848685 granite 95674f brick_wall 976253 black_concrete_ 08090e coal_block 101010 gray_wool 3f4448 gray_carpet 3f4448 gray_stained_glass 4c4c4c gray_stained_glass_pane 4c4c4c glass_pane c0d8e0 orange_stained_glass d87f33 spruce_planks 72542f spruce_slab 72542f spruce_stairs 72542f spruce_fence 72542f spruce_trapdoor 5f4526 spruce_pressure_plate 72542f stripped_spruce_log 745930 dark_oak_fence 422b14 dark_oak_stairs 422b14 deepslate_tiles 36363a deepslate_tile_stairs 36363a cobbled_deepslate_wall 4d4d52 chain 3a3f4d rail 7a6a50 lever 6a5a40 candle e0d0a0 cauldron 4a4a4a flower_pot 7c4535 bell e0b040 cobweb e8e8e8 iron_bars 888888 lightning_rod b0704a white_terracotta d2b2a1 orange_terracotta a25426 magenta_terracotta 96586d light_blue_terracotta 716d8a yellow_terracotta ba8523 lime_terracotta 687635 "
                + "white_candle e8eeee orange_candle f07818 magenta_candle c040b0 light_blue_candle 40a8e0 yellow_candle f8c830 lime_candle 78c828 "
                + "pink_bed ef8dac purple_bed 7b2aad light_blue_bed 3ab0da lime_bed 70b919 yellow_bed f8c628 magenta_carpet bf45b4 pink_carpet ef8dac");
        for (String s : ("shroomlight 15 sea_lantern 15 lava 15 lantern 15 campfire 15 crying_obsidian 10 amethyst_cluster 5 enchanting_table 7 brewing_stand 1 "
                + "riftverse:schwebelaterne 15 riftverse:feenlicht 15 riftverse:lichtranke 9 riftverse:funkellaub 4 riftverse:sternglas 3 "
                + "riftverse:fluxkristall_block 12 riftverse:fluxkristall_ore 4 riftverse:fluxkristall_cluster 6 riftverse:knospender_fluxkristall 8 riftverse:saeure 3 "
                + "riftverse:schwebstein 3 riftverse:chronoglas 6 riftverse:chronoglas_sand 4 riftverse:gravitit_ore 2 riftverse:spiegelkristall 6 riftverse:nullmaterie_erz 3 "
                + "riftverse:xenit_ore 2 riftverse:deepslate_xenit_ore 2 riftverse:mondkraut 7 riftverse:sternenblume_weiss 8 riftverse:sternenblume_gold 8 "
                + "riftverse:leuchtglocke_blau 9 riftverse:leuchtglocke_violett 9 riftverse:leuchtglocke_tuerkis 9 riftverse:leuchtglocke_rosa 9 riftverse:funkenmohn_rot 7 "
                + "riftverse:funkenmohn_orange 7 riftverse:zauberpilz_violett 9 riftverse:zauberpilz_gruen 9 "
                // Lumora: Nachtlicht der Pflanzen und festes Licht der Bausteine
                + "riftverse:glockenbusch 10 riftverse:dornenlicht 8 riftverse:federbusch 5 riftverse:sternenklee 6 riftverse:kugelpilz 9 "
                + "riftverse:wirbelbluete 9 riftverse:kristallrose 11 riftverse:tauglocke 7 riftverse:schwebsamen 6 riftverse:fangkelch 7 "
                + "riftverse:faecherfarn 6 riftverse:laternengras 9 riftverse:leuchtschilf 9 riftverse:atemblatt 5 riftverse:sonnenkelch 12 "
                + "riftverse:mondlilie 11 riftverse:seufzerbluete 8 riftverse:luftknolle 6 riftverse:perlenranke 7 riftverse:perlenranke_spitze 7 "
                + "riftverse:traenenranke 6 riftverse:traenenranke_spitze 6 riftverse:lichtliane 9 riftverse:lichtliane_spitze 9 riftverse:pulsmoos 3 "
                + "riftverse:teppichflechte 7 riftverse:funkenorchidee 9 riftverse:wuergranke 4 riftverse:spiegelseerose 8 riftverse:schleiertang 8 "
                + "riftverse:lumenholz_ader 11 riftverse:lumenlaub 2 riftverse:schirmlaub_unterseite 8 riftverse:wurzelholz_ader 9 riftverse:traenenlaub 3 "
                + "riftverse:palmholz 5 riftverse:hoehenbirke_holz 5 riftverse:farnwedel 2 riftverse:schirmling_hut 3 riftverse:schirmling_lamellen 11 "
                + "riftverse:sporenturm_kappe 9 riftverse:fallwasser 2 riftverse:grubenlampe 15 riftverse:flutlicht 15 riftverse:warnleuchte 9 riftverse:blindschirm 7 riftverse:kernstein_ader 7 riftverse:kernherz 10").split(" (?=[a-z])")) {
            String[] t = s.split(" ");
            LICHT.put(t[0], Integer.parseInt(t[1]));
        }
    }

    private static void f(String s) {
        String[] t = s.split(" ");
        for (int i = 0; i + 1 < t.length; i += 2) FARBE.put(t[i], Integer.parseInt(t[i + 1], 16));
    }

    /** Vanilla-Blöcke ohne eigene Farbe (werden magenta gemalt und gemeldet). */
    static final Set<String> UNBEKANNT = new TreeSet<>();

    Material(BlockState s, boolean nacht) {
        String n = s.getBlock().name;
        name = n;
        licht = LICHT.getOrDefault(n, 0);
        if (n.matches("riftverse:(grubenlampe|flutlicht|warnleuchte)") && !Vorschau.opt.containsKey("strom")) licht = 0;
        leuchtet = licht >= 7;
        if (n.equals("air") || n.equals("riftverse:gischt") || n.equals("riftverse:gluehwuermchen")) { art = Art.LUFT; return; }
        if (n.startsWith("riftverse:")) mod(lumora(n.substring(10), s), nacht);
        else vanilla(n);
        form(n, s);
    }

    /** Lumora (Meilenstein 12a): Textur nach Zustand (Hälfte der hohen Pflanzen, Teil der Seerose, Beeren). */
    private String lumora(String n, BlockState s) {
        Object half = s.wert("half"), level = s.wert("level"), beeren = s.wert("berries");
        if (half != null) return n + ("UPPER".equals(String.valueOf(half)) ? "_oben" : "_unten");
        if (level != null && n.equals("spiegelseerose")) return n + "_" + level;
        if (Boolean.TRUE.equals(beeren)) return n + "_beeren";
        if (n.equals("spiegelseerose")) return n + "_4";
        return n;
    }

    /** Farbe kommt je Spalte vom Biom: Alpha 254 heißt Grasfarbe (in der Wüste Sandfarbe), 253 Laubfarbe. */
    static boolean spalten;

    private static int[] ton(int[] roh, int art) {
        int[] t = new int[256];
        for (int i = 0; i < 256; i++) t[i] = (roh[i] >>> 24) < 100 ? 0 : art << 24 | roh[i] & 0xFFFFFF;
        return t;
    }

    private void mod(String n, boolean nacht) {
        if (n.equals("duenensand") || n.equals("sandwehe")) {
            oben = ton(lade("duenensand_" + (n.hashCode() & 3)), 254);
            seite = unten = ton(lade("duenensand_seite"), 254);
            return;
        }
        if (n.equals("grasnarbe")) { oben = ton(muster(0x939393, 5, 0.16), 254); seite = oben; unten = muster(0x866043, 7, 0.13); return; }
        if (n.equals("erdschicht")) { oben = seite = unten = muster(0x775539, 7, 0.16); return; }
        if (n.equals("kurzgras")) { oben = unten = seite = ton(pflanze(0xA0A0A0, "short_grass", 9), 254); art = Art.KREUZ; return; }
        if (n.equals("horstgras")) { oben = unten = seite = ton(lade(n), 254); art = Art.KREUZ; return; }
        if (n.matches("(bruchstein|reet)_(treppe|stufe).*")) n = n.substring(0, n.indexOf('_'));
        if (n.equals("leuchtfeuer")) { oben = seite = unten = muster(0xFFF2C8, 3, 0.05); return; }
        if (n.equals("torfstapel")) { oben = unten = lade("torfstapel_top"); seite = lade("torfstapel_side"); return; }
        if (n.matches("agave|silberstrauch|salbei|binsen|heidekraut|klippengold|schafgarbe|rotklee|stechginster")) { oben = unten = seite = lade(n); art = Art.KREUZ; return; }
        if (n.equals("windgras") && spalten) { oben = unten = seite = ton(lade("windgras_3"), 254); art = Art.KREUZ; return; }
        if (n.equals("windgras")) {
            // im Spiel acht animierte Graubilder in der Grasfarbe
            int[] roh = lade("windgras_3");
            seite = new int[256];
            for (int i = 0; i < 256; i++) {
                int a = roh[i] >>> 24, h = roh[i] & 255;
                seite[i] = a << 24 | (gras >> 16 & 255) * h / 255 << 16 | (gras >> 8 & 255) * h / 255 << 8 | (gras & 255) * h / 255;
            }
            oben = unten = seite;
            art = Art.KREUZ;
            return;
        }
        String t = n.replaceAll("_(treppe|stufe)$", "").replaceAll("^(flutlicht|brecher|dienstplan|zettel|warnplakat|schaufelrad|bunkertuer|grubengenerator|seilrolle)$", "@$1");
        if (t.startsWith("@")) t = Map.of("@flutlicht", "flutlicht_front", "@brecher", "brecher_front", "@dienstplan", "aushang_0", "@zettel", "aushang_1",
                "@warnplakat", "aushang_2", "@schaufelrad", "stahlblech", "@bunkertuer", "bunkertuer_oben", "@grubengenerator", "grubengenerator_front_0", "@seilrolle", "stahlblech").get(t);
        int[] an = nacht ? lade(t + "_an") : null;
        seite = an != null ? an : lade(t);
        if (seite == null) seite = lade(t + "_still");
        if (seite == null) seite = lade(t + "_side");
        if (seite == null) { UNBEKANNT.add("riftverse:" + n); seite = muster(0xFF00FF, 0, 1); }
        oben = lade(t + "_top");
        if (oben == null) oben = seite;
        unten = oben;
        if (n.equals("saeure")) art = Art.FLUESSIG;
        else if (n.matches("chronoglas|sternglas|sonnenglas")) art = Art.GLAS;
        else if (n.equals("funkellaub") || n.matches("dattellaub|lumenlaub|schirmlaub.*|traenenlaub|palmwedel|hoehenbirke_laub|farnwedel")) art = Art.LAUB;
        else if (n.equals("fallwasser")) art = Art.GLAS;
        else if (n.matches("(glockenbusch|dornenlicht|federbusch|sternenklee|kugelpilz|wirbelbluete|kristallrose|tauglocke|schwebsamen|fangkelch"
                + "|faecherfarn|laternengras|leuchtschilf|atemblatt|sonnenkelch|mondlilie|seufzerbluete|luftknolle|perlenranke|traenenranke|lichtliane"
                + "|schleiertang|teppichflechte|funkenorchidee|wuergranke)(_.*)?")) art = Art.KREUZ;
        else if (n.matches("blindschirm|fluxkristall_cluster|fressende_flora|lichtranke|kraeuterbuendel|mondkraut|(sternenblume|leuchtglocke|funkenmohn|zauberpilz)_.*")) art = Art.KREUZ;
    }

    private void vanilla(String n) {
        String basis = n.startsWith("deepslate_") && n.endsWith("_ore") ? n.substring(10) : n;
        Integer c = FARBE.get(basis);
        if (c == null) { UNBEKANNT.add(n); c = 0xFF00FF; }
        long h = n.hashCode();
        if (KREUZE.contains(n)) {
            art = Art.KREUZ;
            boolean gr = n.equals("short_grass") || n.equals("tall_grass");
            if (gr) c = spalten ? 0xA0A0A0 : gras;
            seite = oben = unten = pflanze(c, n, h);
            if (gr && spalten) seite = oben = unten = ton(seite, 254);
            return;
        }
        if (n.endsWith("_ore")) {
            seite = muster(n.startsWith("deepslate") ? 0x4f4f54 : 0x7f7f7f, h, 0.10);
            Random r = new Random(h);
            for (int k = 0; k < 7; k++) {
                int x = 2 + r.nextInt(11), y = 2 + r.nextInt(11);
                for (int i = 0; i < 4; i++) seite[(y + i / 2) * 16 + x + i % 2] = 0xFF000000 | c;
            }
            oben = unten = seite;
            return;
        }
        if (n.equals("grass_block") && spalten) {
            oben = ton(muster(0x939393, h, 0.16), 254);
            unten = muster(FARBE.get("dirt"), 7, 0.13);
            seite = unten.clone();
            Random r = new Random(h);
            for (int x = 0; x < 16; x++) for (int y = 0, e = 3 + r.nextInt(3); y < e; y++) seite[y * 16 + x] = oben[y * 16 + x];
            return;
        }
        if (n.equals("grass_block") || n.equals("mycelium") || n.equals("podzol")) {
            int top = n.equals("grass_block") ? gras : c;
            oben = muster(top, h, 0.13);
            unten = muster(FARBE.get("dirt"), 7, 0.13);
            seite = unten.clone();
            Random r = new Random(h);
            for (int x = 0; x < 16; x++) for (int y = 0, e = 3 + r.nextInt(3); y < e; y++) seite[y * 16 + x] = oben[y * 16 + x];
            return;
        }
        double rau = n.matches(".*concrete|snow.*|quartz.*|smooth_stone.*|glass|.*candle|.*bed|.*carpet|.*ice") ? 0.03
                : n.matches(".*terracotta") ? 0.05 : 0.12;
        seite = muster(c, h, rau);
        if (n.matches(".*bricks|bricks|cobblestone|mossy_cobblestone")) {
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++)
                if (y % 8 == 7 || (x + (y / 8) * 8) % 16 == 15) seite[y * 16 + x] = mal(seite[y * 16 + x], 0.72);
        }
        if (n.endsWith("_log")) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x += 3) seite[y * 16 + x] = mal(seite[y * 16 + x], 0.78);
        oben = unten = seite;
        if (n.equals("water")) { art = Art.FLUESSIG; seite = oben = unten = muster(wasser, 3, 0.03); }
        else if (n.equals("glass")) art = Art.GLAS;
        else if (n.endsWith("_leaves")) { art = Art.LAUB; oben = seite = unten = muster(c, h, 0.28); }
    }

    /** Um so viel steht eine Pflanze tiefer, weil unter ihr nur eine Schicht liegt. */
    double tief;
    boolean schicht;

    private void form(String n, BlockState s) {
        if (s.wert("tief") instanceof Integer i) tief = i / 8.0;
        String typ = String.valueOf(s.wert("type"));
        if (n.matches(".*_(slab|stufe)")) kisten = typ.equals("DOUBLE") ? null : typ.equals("TOP") ? k(0, .5, 0, 1, 1, 1) : k(0, 0, 0, 1, .5, 1);
        else if (n.matches(".*_(stairs|treppe)")) {
            boolean kopf = "TOP".equals(String.valueOf(s.wert("half")));
            double a = kopf ? .5 : 0, b = kopf ? 0 : .5;
            Direction f = s.wert("facing") instanceof Direction d ? d : Direction.NORTH;
            float[] halb = k(0, a, 0, 1, a + .5, 1)[0];
            float[] st = switch (f) {
                case NORTH -> k(0, b, 0, 1, b + .5, .5)[0];
                case SOUTH -> k(0, b, .5, 1, b + .5, 1)[0];
                case WEST -> k(0, b, 0, .5, b + .5, 1)[0];
                default -> k(.5, b, 0, 1, b + .5, 1)[0];
            };
            kisten = new float[][]{halb, st};
        } else if (n.endsWith("_candle")) kisten = k(.4375, 0, .4375, .5625, .375, .5625);
        else if (n.equals("riftverse:gischt")) art = Art.LUFT;
        else if (n.equals("riftverse:pulsmoos") || n.equals("riftverse:spiegelseerose")) kisten = k(0, 0, 0, 1, .07, 1);
        else if (n.matches("riftverse:(teppichflechte|funkenorchidee|wuergranke)")) {
            Direction f = s.wert("facing") instanceof Direction d ? d : Direction.UP;
            kisten = switch (f) {
                case UP -> k(0, 0, 0, 1, .07, 1);
                case DOWN -> k(0, .93, 0, 1, 1, 1);
                case SOUTH -> k(0, 0, 0, 1, 1, .07);
                case NORTH -> k(0, 0, .93, 1, 1, 1);
                case EAST -> k(0, 0, 0, .07, 1, 1);
                default -> k(.93, 0, 0, 1, 1, 1);
            };
        }
        else if (n.equals("chain")) {
            Object a = s.wert("axis");
            kisten = a == Direction.Axis.X ? k(0, .4, .4, 1, .6, .6) : a == Direction.Axis.Z ? k(.4, .4, 0, .6, .6, 1) : k(.4, 0, .4, .6, 1, .6);
        }
        else if (n.equals("riftverse:gitterrost")) kisten = k(0, .85, 0, 1, 1, 1);
        else if (n.equals("riftverse:rostgitter") || n.endsWith("glass_pane") || n.equals("iron_bars")) kisten = k(.4, 0, .4, .6, 1, .6);
        else if (n.equals("riftverse:grubengleis") || n.equals("rail")) kisten = k(0, 0, 0, 1, .08, 1);
        else if (n.equals("riftverse:grubenlampe") || n.equals("riftverse:warnleuchte")) kisten = k(.25, .25, .25, .75, .75, .75);
        else if (n.matches("riftverse:(kratzspuren|stempeluhr|dienstplan|zettel|warnplakat)")) {
            Direction f = s.wert("facing") instanceof Direction d ? d : Direction.UP;
            kisten = switch (f) {
                case SOUTH -> k(0, 0, 0, 1, 1, .07);
                case NORTH -> k(0, 0, .93, 1, 1, 1);
                case EAST -> k(0, 0, 0, .07, 1, 1);
                default -> k(.93, 0, 0, 1, 1, 1);
            };
        }
        else if (n.equals("lightning_rod") || n.equals("candle") || n.equals("lever") || n.equals("flower_pot")) kisten = k(.4, 0, .4, .6, .8, .6);
        else if (n.equals("spruce_trapdoor")) kisten = k(0, 0, .8, 1, 1, 1);
        else if (n.endsWith("_carpet") || n.equals("lily_pad") || n.equals("pink_petals") || n.endsWith("pressure_plate")) kisten = k(0, 0, 0, 1, .07, 1);
        else if (n.equals("snow")) kisten = k(0, 0, 0, 1, s.wert("layers") instanceof Integer i ? i / 8.0 : .125, 1);
        else if (n.matches("riftverse:(sandwehe|grasnarbe|erdschicht)")) kisten = k(0, 0, 0, 1, (Integer) s.wert("schicht") / 8.0, 1);
        else if (n.equals("riftverse:trockenmauer")) kisten = k(.2, 0, .2, .8, .9, .8);
        else if (n.equals("riftverse:leuchtfeuer")) { kisten = k(.2, 0, .2, .8, 1, .8); leuchtet = true; }
        else if (n.endsWith("_wall")) kisten = k(.25, 0, .25, .75, 1, .75);
        else if (n.endsWith("_fence")) kisten = k(.375, 0, .375, .625, 1, .625);
        else if (n.equals("lantern")) kisten = k(.3, 0, .3, .7, .55, .7);
        else if (n.equals("riftverse:schwebelaterne")) kisten = k(.25, .15, .25, .75, .85, .75);
        else if (n.equals("riftverse:feenlicht")) kisten = k(.38, .38, .38, .62, .62, .62);
        else if (n.endsWith("_bed")) kisten = k(0, 0, 0, 1, .56, 1);
        else if (n.equals("campfire")) kisten = k(0, 0, 0, 1, .44, 1);
        else if (n.equals("cactus")) kisten = k(.06, 0, .06, .94, 1, .94);
        else if (n.equals("ladder") || n.endsWith("_door")) {
            Direction f = s.wert("facing") instanceof Direction d ? d : Direction.NORTH;
            kisten = switch (f) {
                case NORTH -> k(0, 0, .81, 1, 1, 1);
                case SOUTH -> k(0, 0, 0, 1, 1, .19);
                case WEST -> k(.81, 0, 0, 1, 1, 1);
                default -> k(0, 0, 0, .19, 1, 1);
            };
        }
        schicht = n.matches("riftverse:(sandwehe|grasnarbe|erdschicht)|snow");
        if (kisten != null) art = Art.KISTEN;
    }

    private static float[][] k(double... v) {
        return new float[][]{{(float) v[0], (float) v[1], (float) v[2], (float) v[3], (float) v[4], (float) v[5]}};
    }

    static int mal(int c, double f) {
        int r = (int) Math.min(255, ((c >> 16) & 255) * f), g = (int) Math.min(255, ((c >> 8) & 255) * f), b = (int) Math.min(255, (c & 255) * f);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int[] muster(int c, long seed, double rau) {
        Random r = new Random(seed * 31 + 5);
        int[] t = new int[256];
        for (int i = 0; i < 256; i++) t[i] = mal(c, 1 + (r.nextDouble() * 2 - 1) * rau);
        return t;
    }

    /** Kleines Pflanzenbild: Halme für Gräser, sonst Stängel mit Blüte. */
    private static int[] pflanze(int c, String n, long seed) {
        int[] t = new int[256];
        Random r = new Random(seed);
        if (n.matches("short_grass|fern|tall_grass|dead_bush|crimson_roots|sweet_berry_bush|amethyst_cluster|potted_fern")) {
            for (int k = 0; k < 8; k++) {
                double x = 1 + k * 2, dx = (r.nextDouble() - .5) * .5;
                int hoch = 7 + r.nextInt(8);
                for (int y = 0; y < hoch; y++, x += dx) { int xi = (int) x; if (xi >= 0 && xi < 16) t[(15 - y) * 16 + xi] = mal(c, .75 + y * .03); }
            }
            return t;
        }
        int kopf = n.matches("rose_bush|peony|lilac") ? 4 : 2, h = n.endsWith("mushroom") ? 3 : 7;
        for (int y = 0; y < h; y++) t[(15 - y) * 16 + 7] = t[(15 - y) * 16 + 8] = n.endsWith("mushroom") ? 0xFFE0D0B8 : 0xFF4A8A2E;
        for (int y = -kopf; y <= kopf - 1; y++) for (int x = -kopf; x <= kopf - 1; x++) {
            if ((x == -kopf || x == kopf - 1) && (y == -kopf || y == kopf - 1)) continue;
            int yy = 15 - h - kopf + 1 + y;
            if (yy >= 0) t[yy * 16 + 8 + x] = mal(c, .85 + r.nextDouble() * .3);
        }
        return t;
    }

    private static int[] lade(String n) {
        try {
            File f = new File(texturen, n + ".png");
            if (!f.exists()) return null;
            BufferedImage b = ImageIO.read(f);
            int s = b.getWidth();
            int[] t = new int[256];
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) t[y * 16 + x] = b.getRGB(x * s / 16, y * s / 16);
            return t;
        } catch (Exception e) {
            return null;
        }
    }
}
