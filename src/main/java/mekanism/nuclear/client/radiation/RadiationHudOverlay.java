package mekanism.nuclear.client.radiation;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.awt.Rectangle;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import mekanism.nuclear.common.radiation.MekaSuitRadiationBridge;
import mekanism.nuclear.common.radiation.RadiationDisplay;
import mekanism.nuclear.common.radiation.RadiationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

/** Compact warning overlay for hazardous environmental radiation or dose. */
@SideOnly(Side.CLIENT)
public final class RadiationHudOverlay
{
    public static final RadiationHudOverlay INSTANCE = new RadiationHudOverlay();
    private static final int MARGIN = 6;
    private static final int LINE_SPACING = 11;


    private static final String VOXEL_MAP = "com.thevoxelbox.voxelmap.";
    private final boolean voxelMapLoaded = getClass().getClassLoader()
          .getResource(VOXEL_MAP.replace('.', '/') + "interfaces/AbstractVoxelMap.class") != null;
    private boolean mapAtTopRight;
    private int mapSize;

    private RadiationHudOverlay()
    {
        if (voxelMapLoaded)
        {
            readMapSettings();
        }
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event)
    {
        GuiScreen previous = Minecraft.getMinecraft().currentScreen;
        if (voxelMapLoaded && previous != null && previous.getClass().getName().startsWith(VOXEL_MAP))
        {
            readMapSettings();
        }
    }

    // VoxelMap scales independently of the GUI. Read its settings outside the render loop.
    private void readMapSettings()
    {
        mapAtTopRight = true;
        mapSize = 0;
        Path settings = Minecraft.getMinecraft().mcDataDir.toPath().resolve("mods/VoxelMods/voxelmap.properties");
        if (!Files.isRegularFile(settings))
        {
            return;
        }
        try
        {
            for (String line : Files.readAllLines(settings))
            {
                if (line.equals("Hide Minimap:true"))
                {
                    mapAtTopRight = false;
                    return;
                }
                if (line.startsWith("Map Corner:"))
                {
                    mapAtTopRight = line.equals("Map Corner:1");
                }
                else if (line.startsWith("Map Size:"))
                {
                    mapSize = Integer.parseInt(line.substring("Map Size:".length()).trim());
                }
            }
        }
        catch (IOException | NumberFormatException ignored)
        {
            // Keep the defaults with an unreadable or older settings file.
        }
    }

    @SubscribeEvent
    public void render(RenderGameOverlayEvent.Post event)
    {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT)
        {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.thePlayer == null || minecraft.gameSettings.showDebugInfo || minecraft.currentScreen != null)
        {
            return;
        }
        double environmental = ClientRadiationData.getEnvironmental();
        double dose = ClientRadiationData.getDose();
        ItemStack bodyArmor = minecraft.thePlayer.getCurrentArmor(2);
        boolean geiger = MekaSuitRadiationBridge.hasGeiger(bodyArmor);
        boolean dosimeter = MekaSuitRadiationBridge.hasDosimeter(bodyArmor);
        boolean hazardous = environmental >= RadiationManager.MIN_MAGNITUDE
              || dose >= RadiationManager.MIN_MAGNITUDE;
        if (!geiger && !dosimeter && !hazardous)
        {
            return;
        }
        String rateText = "Radiation: "
              + RadiationDisplay.formatDoseRate(environmental);
        String doseText = "Dose: " + RadiationDisplay.formatDose(dose);
        boolean showRate = geiger || !geiger && !dosimeter && hazardous;
        boolean showDose = dosimeter || !geiger && !dosimeter && hazardous;
        FontRenderer font = minecraft.fontRenderer;
        int width = Math.max(showRate ? font.getStringWidth(rateText) : 0, showDose ? font.getStringWidth(doseText) : 0);
        int height = font.FONT_HEIGHT + (showRate && showDose ? LINE_SPACING : 0);
        int screenWidth = event.resolution.getScaledWidth();
        int x = screenWidth - width - MARGIN;
        int y = MARGIN;
        int wrapWidth = 0;
        Rectangle map = XaeroMinimapCompat.getBounds(event.resolution.getScaleFactor());
        if (map == null && mapAtTopRight)
        {
            int scale = Math.min(minecraft.displayWidth / 320, minecraft.displayHeight / 240);
            int size = 74 * Math.max(1, scale + mapSize) / event.resolution.getScaleFactor();
            map = new Rectangle(screenWidth - size, 0, size, size);
        }
        if (map != null && map.intersects(x - MARGIN, 0, width + 2 * MARGIN, height + 2 * MARGIN))
        {
            int right = screenWidth - map.x - map.width;
            int space = Math.max(map.x, right);
            if (map.x >= width + 2 * MARGIN)
            {
                x = map.x - width - MARGIN;
            }
            else if (space >= 2 * MARGIN + font.FONT_HEIGHT)
            {
                // Wrap beside enlarged maps to keep the hotbar and status icons clear.
                int labelWidth = font.getStringWidth(showRate ? "Radiation:" : "Dose:");
                int padding = Math.min(MARGIN, Math.max(1, (space - labelWidth) / 2));
                x = (map.x >= right ? 0 : map.x + map.width) + padding;
                wrapWidth = space - 2 * padding;
            }
            else
            {
                // Leave a line for the coordinates under a full-width map.
                y = Math.min(map.y + map.height + LINE_SPACING + MARGIN,
                      event.resolution.getScaledHeight() - height - MARGIN);
            }
        }
        if (showRate)
        {
            y = drawReading(font, rateText, x, y, color(environmental), wrapWidth);
        }
        if (showDose)
        {
            drawReading(font, doseText, x, y, color(dose), wrapWidth);
        }
    }

    private static int drawReading(FontRenderer font, String text, int x, int y, int color, int wrapWidth)
    {
        if (wrapWidth == 0)
        {
            font.drawStringWithShadow(text, x, y, color);
            return y + LINE_SPACING;
        }
        for (Object line : font.listFormattedStringToWidth(text.replace(": ", ":\n"), wrapWidth))
        {
            font.drawStringWithShadow((String)line, x, y, color);
            y += LINE_SPACING;
        }
        return y;
    }

    private static int color(double magnitude)
    {
        if (magnitude < RadiationManager.MIN_MAGNITUDE)
        {
            return 0xAAAAAA;
        }
        else if (magnitude < 0.001D)
        {
            return 0xFFFF55;
        }
        else if (magnitude < 0.1D)
        {
            return 0xFFAA00;
        }
        else if (magnitude < 10D)
        {
            return 0xFF5555;
        }
        return 0xAA0000;
    }
}
