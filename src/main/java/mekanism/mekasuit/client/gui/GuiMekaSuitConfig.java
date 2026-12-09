package mekanism.mekasuit.client.gui;

import java.util.ArrayList;
import java.util.List;
import mekanism.mekasuit.common.MekanismMekaSuit;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.IConfigElement;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class GuiMekaSuitConfig extends GuiConfig {

    public GuiMekaSuitConfig(GuiScreen parent) {
        super(parent, categories(), MekanismMekaSuit.MODID, false, false,
              "Mekanism MekaSuit");
    }

    private static List<IConfigElement> categories() {
        List<IConfigElement> categories = new ArrayList<>();
        categories.add(new ConfigElement(MekanismMekaSuit.configuration.getCategory("meka_tool")
              .setLanguageKey("mekanismmekasuit.configgui.ctgy.meka_tool")));
        categories.add(new ConfigElement(MekanismMekaSuit.configuration.getCategory("mekasuit")
              .setLanguageKey("mekanismmekasuit.configgui.ctgy.mekasuit")));
        categories.add(new ConfigElement(MekanismMekaSuit.configuration.getCategory("modification_station")
              .setLanguageKey("mekanismmekasuit.configgui.ctgy.modification_station")));
        return categories;
    }
}
