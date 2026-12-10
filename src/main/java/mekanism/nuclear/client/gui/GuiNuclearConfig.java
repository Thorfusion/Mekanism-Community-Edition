package mekanism.nuclear.client.gui;

import java.util.ArrayList;
import java.util.List;
import mekanism.nuclear.common.MekanismNuclear;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.IConfigElement;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class GuiNuclearConfig extends GuiConfig {

    public GuiNuclearConfig(GuiScreen parent) {
        super(parent, categories(), MekanismNuclear.MODID, false, false,
              "Mekanism Nuclear");
    }

    private static List<IConfigElement> categories() {
        List<IConfigElement> categories = new ArrayList<>();
        categories.add(new ConfigElement(MekanismNuclear.configuration.getCategory("fission_reactor")
              .setLanguageKey("mekanismnuclear.configgui.ctgy.fission_reactor")));
        categories.add(new ConfigElement(MekanismNuclear.configuration.getCategory("radiation")
              .setLanguageKey("mekanismnuclear.configgui.ctgy.radiation")));
        categories.add(new ConfigElement(MekanismNuclear.configuration.getCategory("sps")
              .setLanguageKey("mekanismnuclear.configgui.ctgy.sps")));
        categories.add(new ConfigElement(MekanismNuclear.configuration.getCategory("worldgen")
              .setLanguageKey("mekanismnuclear.configgui.ctgy.worldgen")));
        return categories;
    }
}
