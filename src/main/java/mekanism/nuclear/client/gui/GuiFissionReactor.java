package mekanism.nuclear.client.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Arrays;
import java.util.Locale;
import mekanism.api.gas.GasStack;
import mekanism.client.gui.GuiMekanism;
import mekanism.common.util.LangUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.MekanismUtils.ResourceType;
import mekanism.nuclear.common.NuclearChemicals;
import mekanism.nuclear.common.MekanismNuclear;
import mekanism.nuclear.common.content.fission.FissionReactorStatus;
import mekanism.nuclear.common.inventory.ContainerFissionReactor;
import mekanism.nuclear.common.network.PacketFissionReactorControl;
import mekanism.nuclear.common.network.PacketFissionReactorControl.Action;
import mekanism.nuclear.common.tile.TileEntityFissionReactorPort;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.opengl.GL11;

/** Compact controller and stats screen for a formed Fission Reactor. */
@SideOnly(Side.CLIENT)
public class GuiFissionReactor extends GuiMekanism
{
    private static final ResourceLocation RESOURCE =
          MekanismUtils.getResource(ResourceType.GUI, "GuiTall.png");
    private static final int ACTIVATE = 0;
    private static final int SCRAM = 1;
    private static final int RATE_MINUS_ONE = 2;
    private static final int RATE_MINUS_TENTH = 3;
    private static final int RATE_PLUS_TENTH = 4;
    private static final int RATE_PLUS_ONE = 5;
    private static final int TOGGLE_STATS = 6;

    private final TileEntityFissionReactorPort tile;
    private GuiButton activateButton;
    private GuiButton scramButton;
    private boolean stats;

    public GuiFissionReactor(EntityPlayer player,
          TileEntityFissionReactorPort tile)
    {
        super(new ContainerFissionReactor(player, tile));
        this.tile = tile;
    }

    @Override
    public void initGui()
    {
        super.initGui();
        buttonList.add(activateButton = new GuiButton(ACTIVATE,
              guiLeft + 8, guiTop + 80, 78, 20,
              LangUtils.localize("fission.mekanismnuclear.gui.activate")));
        buttonList.add(scramButton = new GuiButton(SCRAM,
              guiLeft + 90, guiTop + 80, 78, 20,
              LangUtils.localize("fission.mekanismnuclear.gui.scram")));
        buttonList.add(new GuiButton(RATE_MINUS_ONE,
              guiLeft + 8, guiTop + 104, 38, 20, "-1"));
        buttonList.add(new GuiButton(RATE_MINUS_TENTH,
              guiLeft + 48, guiTop + 104, 38, 20, "-0.1"));
        buttonList.add(new GuiButton(RATE_PLUS_TENTH,
              guiLeft + 90, guiTop + 104, 38, 20, "+0.1"));
        buttonList.add(new GuiButton(RATE_PLUS_ONE,
              guiLeft + 130, guiTop + 104, 38, 20, "+1"));
        buttonList.add(new GuiButton(TOGGLE_STATS,
              guiLeft + 48, guiTop + 130, 80, 20,
              LangUtils.localize("fission.mekanismnuclear.gui.stats")));
        updateButtons();
    }

    @Override
    public void updateScreen()
    {
        super.updateScreen();
        updateButtons();
    }

    private void updateButtons()
    {
        FissionReactorStatus status = tile.getStatus();
        if (activateButton == null)
        {
            return;
        }
        activateButton.enabled = status.isFormed() && !status.isActive()
              && !status.isForceDisabled();
        scramButton.enabled = status.isFormed() && status.isActive();
        for (Object entry : buttonList)
        {
            GuiButton button = (GuiButton)entry;
            if (button.id >= RATE_MINUS_ONE && button.id <= RATE_PLUS_ONE)
            {
                button.enabled = status.isFormed();
            }
            else if (button.id == TOGGLE_STATS)
            {
                button.displayString = LangUtils.localize(stats
                      ? "fission.mekanismnuclear.gui.status"
                      : "fission.mekanismnuclear.gui.stats");
            }
        }
    }

    @Override
    protected void actionPerformed(GuiButton button)
    {
        FissionReactorStatus status = tile.getStatus();
        switch (button.id)
        {
            case ACTIVATE:
                MekanismNuclear.network.sendToServer(
                      new PacketFissionReactorControl(Action.ACTIVATE));
                break;
            case SCRAM:
                MekanismNuclear.network.sendToServer(
                      new PacketFissionReactorControl(Action.SCRAM));
                break;
            case RATE_MINUS_ONE:
                setBurnRate(status.getBurnRate() - 1D);
                break;
            case RATE_MINUS_TENTH:
                setBurnRate(status.getBurnRate() - 0.1D);
                break;
            case RATE_PLUS_TENTH:
                setBurnRate(status.getBurnRate() + 0.1D);
                break;
            case RATE_PLUS_ONE:
                setBurnRate(status.getBurnRate() + 1D);
                break;
            case TOGGLE_STATS:
                stats = !stats;
                updateButtons();
                break;
            default:
                break;
        }
    }

    private void setBurnRate(double rate)
    {
        MekanismNuclear.network.sendToServer(new PacketFissionReactorControl(
              Action.SET_BURN_RATE, Math.max(0, rate)));
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTick,
          int mouseX, int mouseY)
    {
        mc.renderEngine.bindTexture(RESOURCE);
        GL11.glColor4f(1, 1, 1, 1);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
        FissionReactorStatus status = tile.getStatus();
        drawTank(8, 18, status.getFuel(), status.getFuelCapacity(),
              0xFF459B45);
        drawTank(27, 18, status.getCoolant(), status.getCoolantCapacity(),
              0xFF45AFC7);
        drawTank(141, 18, status.getHeatedCoolant(),
              status.getHeatedCoolantCapacity(), 0xFFD18446);
        drawTank(160, 18, status.getWaste(), status.getWasteCapacity(),
              0xFF574632);
        super.drawGuiContainerBackgroundLayer(partialTick, mouseX, mouseY);
    }

    private void drawTank(int x, int y, long stored, long capacity, int color)
    {
        x += guiLeft;
        y += guiTop;
        drawRect(x, y, x + 9, y + 53, 0xFF303030);
        drawRect(x + 1, y + 1, x + 8, y + 52, 0xFF101010);
        if (stored > 0 && capacity > 0)
        {
            int filled = Math.max(1,
                  (int)Math.min(51, 51D * stored / capacity));
            drawRect(x + 1, y + 52 - filled, x + 8, y + 52, color);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY)
    {
        FissionReactorStatus status = tile.getStatus();
        centeredText(LangUtils.localize("tile.FissionReactorPort.name"),
              5, 0x404040);
        fontRendererObj.drawString("F", 9, 10, 0x404040);
        fontRendererObj.drawString("C", 28, 10, 0x404040);
        fontRendererObj.drawString("H", 142, 10, 0x404040);
        fontRendererObj.drawString("W", 161, 10, 0x404040);
        if (!status.isFormed())
        {
            centeredText(LangUtils.localize(
                  "fission.mekanismnuclear.gui.unformed"), 38, 0xAA2020);
        }
        else if (stats)
        {
            drawStats(status);
        }
        else
        {
            drawStatus(status);
        }
        super.drawGuiContainerForegroundLayer(mouseX, mouseY);
    }

    private void centeredText(String text, int y, int color)
    {
        fontRendererObj.drawString(text,
              (xSize - fontRendererObj.getStringWidth(text)) / 2, y, color);
    }

    private void drawStatus(FissionReactorStatus status)
    {
        int x = 42;
        int y = 18;
        drawLine(x, y, LangUtils.localize("fission.mekanismnuclear.gui.state")
              + ": " + LangUtils.localize(status.isActive()
                    ? "fission.mekanismnuclear.gui.active"
                    : "fission.mekanismnuclear.gui.inactive"));
        drawLine(x, y + 10,
              LangUtils.localize("fission.mekanismnuclear.gui.burn") + ": "
                    + decimal(status.getLastBurnRate()) + " / "
                    + decimal(status.getBurnRate()));
        drawLine(x, y + 20,
              LangUtils.localize("fission.mekanismnuclear.gui.heating") + ": "
                    + number(status.getLastBoilRate()) + " mB/t");
        drawLine(x, y + 30,
              LangUtils.localize("fission.mekanismnuclear.gui.temperature")
                    + ": " + decimal(status.getTemperature()) + " K");
        drawLine(x, y + 40,
              LangUtils.localize("fission.mekanismnuclear.gui.damage") + ": "
                    + decimal(status.getDamage()) + "%");
        drawLine(x, y + 50,
              LangUtils.localize("fission.mekanismnuclear.gui.rate") + ": 0-"
                    + decimal(status.getMaxBurnRate()) + " mB/t");
    }

    private void drawStats(FissionReactorStatus status)
    {
        int x = 42;
        int y = 18;
        drawLine(x, y, status.getWidth() + " x " + status.getHeight()
              + " x " + status.getLength());
        drawLine(x, y + 10,
              LangUtils.localize("fission.mekanismnuclear.gui.assemblies")
                    + ": " + status.getFuelAssemblies());
        drawLine(x, y + 20,
              LangUtils.localize("fission.mekanismnuclear.gui.rods") + ": "
                    + status.getControlRods());
        drawLine(x, y + 30,
              LangUtils.localize("fission.mekanismnuclear.gui.efficiency")
                    + ": " + decimal(status.getBoilEfficiency() * 100D) + "%");
        drawLine(x, y + 40,
              LangUtils.localize("fission.mekanismnuclear.gui.dissipation")
                    + ": " + decimal(status.getEnvironmentLoss()) + " K/t");
        drawLine(x, y + 50,
              LangUtils.localize("fission.mekanismnuclear.gui.coolant") + ": "
                    + coolantName(status));
    }

    private void drawLine(int x, int y, String text)
    {
        renderScaledText(text, x, y, 0x404040, 94);
    }

    private String coolantName(FissionReactorStatus status)
    {
        switch (status.getCoolantType())
        {
            case WATER:
                return LangUtils.localize("tile.water.name");
            case SODIUM:
                return LangUtils.localize("gas.sodium");
            default:
                switch (status.getHeatedCoolantType())
                {
                    case STEAM:
                        return LangUtils.localize("fluid.steam");
                    case SUPERHEATED_SODIUM:
                        return LangUtils.localize("gas.superheated_sodium");
                    default:
                        return LangUtils.localize("gui.empty");
                }
        }
    }

    @Override
    public Object getIngredientAt(int x, int y)
    {
        FissionReactorStatus status = tile.getStatus();
        if (inGauge(x, y, 8, 18, 9, 53))
        {
            return new GasStack(NuclearChemicals.FissileFuel, (int)Math.min(Integer.MAX_VALUE, status.getFuel()));
        }
        if (inGauge(x, y, 160, 18, 9, 53))
        {
            return new GasStack(NuclearChemicals.NuclearWaste, (int)Math.min(Integer.MAX_VALUE, status.getWaste()));
        }
        if (inGauge(x, y, 27, 18, 9, 53))
        {
            int amount = (int)Math.min(Integer.MAX_VALUE, status.getCoolant());
            switch (status.getCoolantType())
            {
                case WATER: return new FluidStack(FluidRegistry.WATER, amount);
                case SODIUM: return new GasStack(NuclearChemicals.Sodium, amount);
            }
        }
        if (inGauge(x, y, 141, 18, 9, 53))
        {
            int amount = (int)Math.min(Integer.MAX_VALUE, status.getHeatedCoolant());
            switch (status.getHeatedCoolantType())
            {
                case STEAM: return FluidRegistry.getFluidStack("steam", amount);
                case SUPERHEATED_SODIUM: return new GasStack(NuclearChemicals.SuperheatedSodium, amount);
            }
        }
        return super.getIngredientAt(x, y);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTick)
    {
        super.drawScreen(mouseX, mouseY, partialTick);
        FissionReactorStatus status = tile.getStatus();
        if (inGauge(mouseX - guiLeft, mouseY - guiTop, 8, 18, 9, 53))
        {
            tooltip("gas.fissile_fuel", status.getFuel(),
                  status.getFuelCapacity(), mouseX, mouseY);
        }
        else if (inGauge(mouseX - guiLeft, mouseY - guiTop, 27, 18, 9, 53))
        {
            tooltip("fission.mekanismnuclear.gui.coolant", status.getCoolant(),
                  status.getCoolantCapacity(), mouseX, mouseY);
        }
        else if (inGauge(mouseX - guiLeft, mouseY - guiTop, 141, 18, 9, 53))
        {
            tooltip("fission.mekanismnuclear.gui.heated_coolant",
                  status.getHeatedCoolant(), status.getHeatedCoolantCapacity(),
                  mouseX, mouseY);
        }
        else if (inGauge(mouseX - guiLeft, mouseY - guiTop, 160, 18, 9, 53))
        {
            tooltip("gas.nuclear_waste", status.getWaste(),
                  status.getWasteCapacity(), mouseX, mouseY);
        }
    }

    private void tooltip(String key, long stored, long capacity,
          int mouseX, int mouseY)
    {
        func_146283_a(Arrays.asList(LangUtils.localize(key),
              number(stored) + " / " + number(capacity) + " mB"),
              mouseX, mouseY);
    }

    private static String decimal(double value)
    {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String number(long value)
    {
        return String.format(Locale.ROOT, "%,d", value);
    }
}
