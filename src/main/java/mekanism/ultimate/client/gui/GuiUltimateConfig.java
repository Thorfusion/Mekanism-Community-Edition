package mekanism.ultimate.client.gui;

import java.util.ArrayList;
import java.util.List;
import mekanism.common.Mekanism;
import mekanism.ultimate.common.MekanismUltimate;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.IConfigElement;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class GuiUltimateConfig extends GuiConfig {

    public GuiUltimateConfig(GuiScreen parent) {
        super(parent, getConfigElements(),
              MekanismUltimate.MODID, false, false, "Mekanism Ultimate");
    }

    private static List<IConfigElement> getConfigElements() {
        List<IConfigElement> categories = new ArrayList<>();
        categories.add(new ConfigElement(Mekanism.configurationultimate.getCategory("ultimate")
              .setLanguageKey("mekanism.configgui.ctgy.ultimate.ultimate")));
        categories.add(new ConfigElement(Mekanism.configurationultimate.getCategory("nutrition")
              .setLanguageKey("mekanism.configgui.ctgy.ultimate.nutrition")));
        categories.add(new ConfigElement(Mekanism.configurationultimate.getCategory("chemical_tanks")
              .setLanguageKey("mekanism.configgui.ctgy.ultimate.chemical_tanks")));
        categories.add(new ConfigElement(Mekanism.configurationultimate.getCategory("armored_free_runners")
              .setLanguageKey("mekanism.configgui.ctgy.ultimate.armored_free_runners")));
        categories.add(new ConfigElement(Mekanism.configurationultimate.getCategory("machines")
              .setLanguageKey("mekanism.configgui.ctgy.ultimate.machines")));
        categories.add(new ConfigElement(Mekanism.configurationultimate.getCategory("usage")
              .setLanguageKey("mekanism.configgui.ctgy.ultimate.usage")));
        categories.add(new ConfigElement(Mekanism.configurationultimate.getCategory("recipes")
              .setLanguageKey("mekanism.configgui.ctgy.ultimate.recipes")));
        return categories;
    }
}
