package dev.riftverse.client.lumora;

import dev.riftverse.lumora.ding.Herbarium;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Das aufgeschlagene Herbarium: 36 Felder auf zwei Seiten, Unbekanntes als Schatten mit einem Hinweis auf den Fundort. */
public class HerbariumScreen extends Screen {
    private static final int BREIT = 236, HOCH = 176, FELD = 34, JE_SEITE = 18;
    private static final int LEDER = 0xFF2B1D3B, PAPIER = 0xFFF1E6CC, PAPIER_RAND = 0xFFD8C79F, TINTE = 0xFF3B2C4A, LEUCHT = 0xFF2FB8A8;

    private final List<String> gefunden;
    private final int anzahl;

    private HerbariumScreen(ItemStack stack) {
        super(Component.translatable("item.riftverse.herbarium"));
        this.gefunden = Herbarium.gefunden(stack);
        this.anzahl = Herbarium.anzahl(stack);
    }

    public static void oeffnen(ItemStack stack) {
        Minecraft.getInstance().setScreen(new HerbariumScreen(stack));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        int x0 = (width - BREIT) / 2, y0 = (height - HOCH) / 2;
        List<Herbarium.Eintrag> alle = Herbarium.eintraege();
        Herbarium.Eintrag unterMaus = null;
        for (int i = 0; i < alle.size(); i++) {
            int seite = i / JE_SEITE, k = i % JE_SEITE;
            int x = x0 + 9 + seite * (BREIT / 2) + (k % 3) * FELD, y = y0 + 26 + (k / 3) * 22;
            Herbarium.Eintrag e = alle.get(i);
            boolean da = gefunden.contains(e.id());
            g.fill(x, y, x + FELD - 3, y + 20, da ? 0xFFE3F2DF : PAPIER_RAND);
            g.renderOutline(x, y, FELD - 3, 20, da ? LEUCHT : 0xFFC4B083);
            ItemStack bild = new ItemStack(e.bild().get());
            g.renderFakeItem(bild, x + 7, y + 2);
            if (!da) {
                // Schatten: das Bild fast zudecken und ein Fragezeichen darüber
                g.pose().pushPose();
                g.pose().translate(0, 0, 250);
                g.fill(x + 1, y + 1, x + FELD - 4, y + 19, 0xD8CDBB92);
                g.drawString(font, "?", x + 13, y + 6, 0xFF8A7650, false);
                g.pose().popPose();
            }
            if (mx >= x && mx < x + FELD - 3 && my >= y && my < y + 20) unterMaus = e;
        }
        if (unterMaus != null) {
            boolean da = gefunden.contains(unterMaus.id());
            g.renderComponentTooltip(font, List.of(da ? unterMaus.name().copy().withStyle(ChatFormatting.AQUA)
                            : Component.translatable("herbarium.riftverse.unbekannt").withStyle(ChatFormatting.GRAY),
                    unterMaus.fundort().copy().withStyle(ChatFormatting.DARK_AQUA)), mx, my);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        super.renderBackground(g, mx, my, partial);
        int x0 = (width - BREIT) / 2, y0 = (height - HOCH) / 2;
        g.fill(x0 - 5, y0 - 5, x0 + BREIT + 5, y0 + HOCH + 5, 0xFF150C20);
        g.fill(x0 - 4, y0 - 4, x0 + BREIT + 4, y0 + HOCH + 4, LEDER);
        g.fill(x0, y0, x0 + BREIT, y0 + HOCH, PAPIER);
        // Falz in der Mitte
        for (int i = 0; i < 6; i++) {
            int a = (60 - i * 10) << 24;
            g.fill(x0 + BREIT / 2 - i - 1, y0, x0 + BREIT / 2 - i, y0 + HOCH, a);
            g.fill(x0 + BREIT / 2 + i, y0, x0 + BREIT / 2 + i + 1, y0 + HOCH, a);
        }
        g.drawString(font, title, x0 + 10, y0 + 9, TINTE, false);
        Component stand = Component.translatable("herbarium.riftverse.stand", anzahl, Herbarium.eintraege().size());
        g.drawString(font, stand, x0 + BREIT - 10 - font.width(stand), y0 + 9, TINTE, false);
        // Fortschritt
        int bw = BREIT - 20;
        g.fill(x0 + 10, y0 + HOCH - 14, x0 + 10 + bw, y0 + HOCH - 9, PAPIER_RAND);
        g.fill(x0 + 10, y0 + HOCH - 14, x0 + 10 + bw * anzahl / Herbarium.eintraege().size(), y0 + HOCH - 9, LEUCHT);
    }
}
