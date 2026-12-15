package mekanism.client.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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
    private static List<MachineGuide> generators = Collections.emptyList();

    public static void setGeneratorGuides(List<MachineGuide> guides) {
        generators = guides;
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
        if (isFluidLookup(id) && results.length == 1 && results[0] instanceof FluidStack) {
            MachineGuide guide = MachineGuide.heavyWater();
            if (guide.output != null && guide.output.isFluidEqual((FluidStack)results[0])) {
                arecipes.add(new Entry(guide));
            }
        } else {
            super.loadCraftingRecipes(id, results);
        }
    }

    @Override
    public void loadUsageRecipes(String id, Object... inputs) {
        if (inputs.length == 1 && ("gas".equals(id) || "item".equals(id) || isFluidLookup(id))) {
            addIfUsed(MachineGuide.heavyWater(), inputs[0]);
            for (MachineGuide guide : generators) {
                if (guide.enabled.getAsBoolean()) {
                    addIfUsed(guide, inputs[0]);
                }
            }
        }
        super.loadUsageRecipes(id, inputs);
    }

    private void addIfUsed(MachineGuide guide, Object input) {
        if (input instanceof ItemStack) {
            ItemStack item = (ItemStack)input;
            if (guide.machine.isItemEqual(item) || guide.part != null && guide.part.isItemEqual(item)) {
                arecipes.add(new Entry(guide));
            }
        } else if (input instanceof GasStack) {
            GasStack gas = (GasStack)input;
            if (gas.isGasEqual(guide.gas) || gas.isGasEqual(guide.secondGas)) {
                arecipes.add(new Entry(guide));
            }
        } else if (input instanceof FluidStack && guide.fluid != null && guide.fluid.isFluidEqual((FluidStack)input)) {
            arecipes.add(new Entry(guide));
        }
    }

    @Override
    protected void findGauge(int recipe, GaugeHit hit) {
        MachineGuide guide = ((Entry)arecipes.get(recipe)).guide;
        hit.gas(53, 3, 16, guide.gas);
        hit.gas(76, 3, 16, guide.secondGas);
        hit.fluid(53, 3, 16, guide.fluid);
        hit.fluid(125, 3, 16, guide.output);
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
        if (guide.output != null) {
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
