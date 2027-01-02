package mekanism.client.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mekanism.api.gas.GasStack;
import mekanism.client.render.MekanismRenderer;
import mekanism.common.util.LangUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.opengl.GL11;

/** Searchable in NEI even in packs that hide prefilled gas tanks. */
public class MachineGuideRecipeHandler extends BaseRecipeHandler {
    private static final Map<String, List<MachineGuide>> modules = new LinkedHashMap<>();

    public static void setGuides(String module, List<MachineGuide> guides) {
        modules.put(module, guides);
    }

    @Override
    public void addGuiElements() {}

    @Override
    public String getGuiTexture() {
        return "mekanism:gui/GuiElectrolyticSeparator.png";
    }

    @Override
    public String getRecipeName() {
        return LangUtils.localize("guide.mekanism.title");
    }

    @Override
    public void loadCraftingRecipes(String id, Object... results) {
        if (results.length == 1 && (isFluidLookup(id) || "gas".equals(id))) {
            findGuides(id, results, false);
        } else {
            super.loadCraftingRecipes(id, results);
        }
    }

    @Override
    public void loadUsageRecipes(String id, Object... inputs) {
        if (inputs.length == 1 && ("gas".equals(id) || "item".equals(id) || isFluidLookup(id))) {
            if (inputs[0] instanceof ItemStack) {
                MachineGuide storage = MachineGuide.storage((ItemStack)inputs[0]);
                if (storage != null) {
                    arecipes.add(new Entry(storage));
                }
            }
            findGuides(id, inputs, true);
        }
        super.loadUsageRecipes(id, inputs);
    }

    private void findGuides(String id, Object[] stacks, boolean usage) {
        ItemStack item = stacks[0] instanceof ItemStack ? (ItemStack)stacks[0] : null;
        GasStack gas = lookupGas(id, stacks);
        FluidStack fluid = lookupFluid(id, stacks);
        addIfMatching(MachineGuide.heavyWater(), item, gas, fluid, usage);
        addIfMatching(MachineGuide.boiler(), item, gas, fluid, usage);
        for (List<MachineGuide> guides : modules.values()) {
            for (MachineGuide guide : guides) {
                if (guide.enabled.getAsBoolean()) {
                    addIfMatching(guide, item, gas, fluid, usage);
                }
            }
        }
    }

    private void addIfMatching(MachineGuide guide, ItemStack item, GasStack gas, FluidStack fluid, boolean usage) {
        boolean matches = item != null && usage && (guide.machine.isItemEqual(item) || guide.part != null && guide.part.isItemEqual(item));
        if (gas != null) {
            matches |= usage ? gas.isGasEqual(guide.gas) || gas.isGasEqual(guide.secondGas) : gas.isGasEqual(guide.gasOutput);
        }
        if (fluid != null) {
            FluidStack target = usage ? guide.fluid : guide.output;
            matches |= target != null && fluid.isFluidEqual(target);
        }
        if (matches) {
            arecipes.add(new Entry(guide));
        }
    }

    @Override
    protected void findGauge(int recipe, GaugeHit hit) {
        MachineGuide guide = ((Entry)arecipes.get(recipe)).guide;
        hit.gas(53, 3, 16, guide.displayedGas());
        hit.gas(76, 3, 16, guide.secondGas);
        hit.fluid(53, 3, 16, guide.fluid);
        hit.fluid(125, 3, 16, guide.output);
        hit.gas(125, 3, 16, guide.gasOutput);
    }

    @Override
    public void drawBackground(int recipe) {
        MachineGuide guide = ((Entry)arecipes.get(recipe)).guide;
        slot(5, null);
        if (guide.part != null) {
            slot(28, null);
        }
        if (guide.gas != null) {
            slot(53, guide.gas.getGas().getIcon());
        }
        if (guide.secondGas != null) {
            slot(76, guide.secondGas.getGas().getIcon());
        }
        if (guide.fluid != null) {
            slot(53, guide.fluid.getFluid().getIcon());
        }
        if (guide.output != null) {
            slot(125, guide.output.getFluid().getIcon());
        } else if (guide.gasOutput != null) {
            slot(125, guide.gasOutput.getGas().getIcon());
        }
    }

    private void slot(int x, IIcon icon) {
        GuiDraw.drawRect(x - 1, 2, 18, 18, 0xFF747474);
        if (icon != null) {
            GL11.glColor4f(1, 1, 1, 1);
            GuiDraw.changeTexture(MekanismRenderer.getBlocksTexture());
            GuiDraw.gui.drawTexturedModelRectFromIcon(x, 3, icon, 16, 16);
        }
    }

    @Override
    public void drawExtras(int recipe) {
        MachineGuide guide = ((Entry)arecipes.get(recipe)).guide;
        if (guide.output != null || guide.gasOutput != null) {
            GuiDraw.drawString("->", 91, 7, 0x404040, false);
        }
        Minecraft.getMinecraft().fontRenderer.drawSplitString(guide.text(), 5, 24, 156, 0x404040);
    }

    private final class Entry extends CachedRecipe {
        private final MachineGuide guide;
        private final List<PositionedStack> items = new ArrayList<>();

        Entry(MachineGuide guide) {
            this.guide = guide;
            items.add(new PositionedStack(guide.machine.copy(), 5, 3));
            if (guide.part != null) {
                items.add(new PositionedStack(guide.part.copy(), 28, 3));
            }
        }

        @Override
        public List<PositionedStack> getIngredients() {
            return items;
        }

        @Override
        public PositionedStack getResult() {
            return null;
        }
    }
}
