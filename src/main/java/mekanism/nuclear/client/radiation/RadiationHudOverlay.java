package mekanism.nuclear.client.radiation;

import java.awt.Rectangle;
import mekanism.nuclear.common.radiation.RadiationDisplay;
import mekanism.nuclear.common.radiation.RadiationManager;
import mekanism.nuclear.common.radiation.MekaSuitRadiationBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Compact warning overlay for hazardous environmental radiation or player dose. */
@SideOnly(Side.CLIENT)
public final class RadiationHudOverlay {

    public static final RadiationHudOverlay INSTANCE = new RadiationHudOverlay();
    private static final int MARGIN = 6;
    private static final int LINE_SPACING = 11;

    private RadiationHudOverlay() {
    }

    @SubscribeEvent
    public void render(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.TEXT) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.player == null || minecraft.gameSettings.showDebugInfo) {
            return;
        }
        double environmental = ClientRadiationData.getEnvironmental();
        double dose = ClientRadiationData.getDose();
        ItemStack bodyarmor = minecraft.player.getItemStackFromSlot(EntityEquipmentSlot.CHEST);
        boolean geiger = MekaSuitRadiationBridge.hasGeiger(bodyarmor);
        boolean dosimeter = MekaSuitRadiationBridge.hasDosimeter(bodyarmor);
        boolean nuclearCraft = ClientRadiationData.isNuclearCraft();
        // NC already has its own ambient HUD. Keep our requested MekaSuit instrument lines.
        boolean hazardous = !nuclearCraft && (environmental >= RadiationManager.MIN_MAGNITUDE || dose >= RadiationManager.MIN_MAGNITUDE);
        if (!geiger && !dosimeter && !hazardous) {
            return;
        }
        String rateText = "Radiation: " + RadiationDisplay.formatDoseRate(environmental, nuclearCraft);
        String doseText = "Dose: " + RadiationDisplay.formatDose(dose, nuclearCraft);
        ScaledResolution resolution = event.getResolution();
        boolean showRate = geiger || !geiger && !dosimeter && hazardous;
        boolean showDose = dosimeter || !geiger && !dosimeter && hazardous;
        FontRenderer font = minecraft.fontRenderer;
        int width = Math.max(showRate ? font.getStringWidth(rateText) : 0, showDose ? font.getStringWidth(doseText) : 0);
        int height = font.FONT_HEIGHT + (showRate && showDose ? LINE_SPACING : 0);
        int screenWidth = resolution.getScaledWidth();
        int x = screenWidth - width - MARGIN;
        int y = MARGIN;
        int wrapWidth = 0;
        Rectangle map = XaeroMinimapCompat.getBounds(resolution.getScaleFactor());
        if (map != null && map.intersects(x - MARGIN, 0, width + 2 * MARGIN, height + 2 * MARGIN)) {
            int right = screenWidth - map.x - map.width;
            int space = Math.max(map.x, right);
            if (map.x >= width + 2 * MARGIN) {
                x = map.x - width - MARGIN;
            } else if (space >= 2 * MARGIN + font.FONT_HEIGHT) {
                // Wrap beside enlarged maps to keep the hotbar and status icons clear.
                int labelWidth = font.getStringWidth(showRate ? "Radiation:" : "Dose:");
                int padding = Math.min(MARGIN, Math.max(1, (space - labelWidth) / 2));
                x = (map.x >= right ? 0 : map.x + map.width) + padding;
                wrapWidth = space - 2 * padding;
            } else {
                // Leave a line for the coordinates under a full-width map.
                y = Math.min(map.y + map.height + LINE_SPACING + MARGIN, resolution.getScaledHeight() - height - MARGIN);
            }
        }
        if (showRate) {
            y = drawReading(font, rateText, x, y, color(environmental), wrapWidth);
        }
        if (showDose) {
            drawReading(font, doseText, x, y, color(dose), wrapWidth);
        }
    }

    private static int drawReading(FontRenderer font, String text, int x, int y, int color, int wrapWidth) {
        if (wrapWidth == 0) {
            font.drawStringWithShadow(text, x, y, color);
            return y + LINE_SPACING;
        }
        for (String line : font.listFormattedStringToWidth(text.replace(": ", ":\n"), wrapWidth)) {
            font.drawStringWithShadow(line, x, y, color);
            y += LINE_SPACING;
        }
        return y;
    }

    private static int color(double magnitude) {
        if (magnitude < RadiationManager.MIN_MAGNITUDE) {
            return 0xAAAAAA;
        } else if (magnitude < 0.001D) {
            return 0xFFFF55;
        } else if (magnitude < 0.1D) {
            return 0xFFAA00;
        } else if (magnitude < 10D) {
            return 0xFF5555;
        }
        return 0xAA0000;
    }
}
