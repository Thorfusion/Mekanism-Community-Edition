package mekanism.nuclear.client.gui;

import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;
import java.util.function.ToLongFunction;
import mekanism.api.gas.GasStack;
import mekanism.client.gui.GuiMekanism;
import mekanism.common.util.LangUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.MekanismUtils.ResourceType;
import mekanism.common.util.UnitDisplayUtils.TemperatureUnit;
import mekanism.nuclear.common.MekanismNuclear;
import mekanism.nuclear.common.NuclearChemicals;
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
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class GuiFissionReactor extends GuiMekanism {

    private static final int ACTIVATE = 0;
    private static final int SCRAM = 1;
    private static final int RATE_MINUS_ONE = 2;
    private static final int RATE_MINUS_TENTH = 3;
    private static final int RATE_PLUS_TENTH = 4;
    private static final int RATE_PLUS_ONE = 5;
    private static final int TOGGLE_STATS = 6;
    private static final int TEXT_COLOR = 0x404040;
    private static final int GAUGE_WIDTH = 76;
    private static final int GAUGE_HEIGHT = 15;

    private final TileEntityFissionReactorPort tile;
    private boolean stats;

    public GuiFissionReactor(EntityPlayer player, TileEntityFissionReactorPort tile) {
        super(new ContainerFissionReactor(player, tile));
        this.tile = tile;
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.add(new GuiButton(ACTIVATE, guiLeft + 8, guiTop + 142, 50, 20, label("activate")));
        buttonList.add(new GuiButton(SCRAM, guiLeft + 62, guiTop + 142, 50, 20, label("scram")));
        buttonList.add(new GuiButton(TOGGLE_STATS, guiLeft + 116, guiTop + 142, 52, 20, label("stats")));
        buttonList.add(new GuiButton(RATE_MINUS_ONE, guiLeft + 69, guiTop + 119, 24, 20, "-1"));
        buttonList.add(new GuiButton(RATE_MINUS_TENTH, guiLeft + 94, guiTop + 119, 24, 20, "-0.1"));
        buttonList.add(new GuiButton(RATE_PLUS_TENTH, guiLeft + 119, guiTop + 119, 24, 20, "+0.1"));
        buttonList.add(new GuiButton(RATE_PLUS_ONE, guiLeft + 144, guiTop + 119, 24, 20, "+1"));
        updateButtons();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        updateButtons();
    }

    private void updateButtons() {
        FissionReactorStatus status = tile.getStatus();
        for (GuiButton button : buttonList) {
            switch (button.id) {
                case ACTIVATE:
                    button.enabled = status.isFormed() && !status.isActive() && !status.isForceDisabled();
                    break;
                case SCRAM:
                    button.enabled = status.isFormed() && status.isActive();
                    break;
                case RATE_MINUS_ONE:
                case RATE_MINUS_TENTH:
                    button.enabled = status.isFormed() && status.getBurnRate() > 0;
                    break;
                case RATE_PLUS_TENTH:
                case RATE_PLUS_ONE:
                    button.enabled = status.isFormed() && status.getBurnRate() < status.getMaxBurnRate();
                    break;
                case TOGGLE_STATS:
                    button.displayString = label(stats ? "status" : "stats");
                    break;
            }
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        super.actionPerformed(button);
        FissionReactorStatus status = tile.getStatus();
        switch (button.id) {
            case ACTIVATE:
                MekanismNuclear.network.sendToServer(new PacketFissionReactorControl(Action.ACTIVATE));
                break;
            case SCRAM:
                MekanismNuclear.network.sendToServer(new PacketFissionReactorControl(Action.SCRAM));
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
        }
    }

    private void setBurnRate(double rate) {
        MekanismNuclear.network.sendToServer(new PacketFissionReactorControl(Action.SET_BURN_RATE, Math.max(0, rate)));
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        FissionReactorStatus status = tile.getStatus();
        renderCenteredText(0, xSize, 6, TEXT_COLOR, label("title"));
        drawRect(7, 17, xSize - 7, 81, 0xFF888888);
        drawRect(8, 18, xSize - 8, 80, 0xFFDCDCDC);
        if (!status.isFormed()) {
            renderCenteredText(8, xSize - 16, 45, 0x992020, label("unformed"));
        } else if (stats) {
            drawStats(status);
        } else {
            drawStatus(status);
        }
        for (Tank tank : Tank.ALL) {
            drawTank(tank, status);
        }
        renderScaledText(label("target"), 8, 119, TEXT_COLOR, 58);
        renderScaledText(decimal(status.getBurnRate()) + " mB/t", 8, 130, TEXT_COLOR, 58);
        super.drawGuiContainerForegroundLayer(mouseX, mouseY);
    }

    private void drawStatus(FissionReactorStatus status) {
        String state = status.isForceDisabled() ? "locked" : status.isActive() ? "active" : "inactive";
        drawRow(20, "state", label(state));
        drawRow(30, "burn", decimal(status.getLastBurnRate()) + " mB/t");
        drawRow(40, "heating", number(status.getLastBoilRate()) + " mB/t");
        drawRow(50, "temperature", MekanismUtils.getTemperatureDisplay(status.getTemperature(), TemperatureUnit.KELVIN));
        drawRow(60, "damage", decimal(status.getDamage()) + "%");
        drawRow(70, "rate", decimal(status.getMaxBurnRate()) + " mB/t");
    }

    private void drawStats(FissionReactorStatus status) {
        drawRow(20, "dimensions", status.getWidth() + " x " + status.getHeight() + " x " + status.getLength());
        drawRow(30, "assemblies", number(status.getFuelAssemblies()));
        drawRow(40, "rods", number(status.getControlRods()));
        drawRow(50, "efficiency", decimal(status.getBoilEfficiency() * 100D) + "%");
        drawRow(60, "dissipation", decimal(status.getEnvironmentLoss()) + " K/t");
        drawRow(70, "coolant", coolantName(status));
    }

    private void drawRow(int y, String key, String value) {
        int valueWidth = Math.min(fontRenderer.getStringWidth(value), 82);
        int valueX = xSize - 11 - valueWidth;
        renderScaledText(label(key), 11, y, TEXT_COLOR, valueX - 15);
        renderScaledText(value, valueX, y, TEXT_COLOR, valueWidth);
    }

    private String coolantName(FissionReactorStatus status) {
        switch (status.getCoolantType()) {
            case WATER:
                return LangUtils.localize("tile.water.name");
            case SODIUM:
                return LangUtils.localize("gas.sodium");
            default:
                switch (status.getHeatedCoolantType()) {
                    case STEAM:
                        return LangUtils.localize("fluid.steam");
                    case SUPERHEATED_SODIUM:
                        return LangUtils.localize("gas.superheated_sodium");
                    default:
                        return LangUtils.localize("gui.empty");
                }
        }
    }

    private void drawTank(Tank tank, FissionReactorStatus status) {
        int x = tank.x;
        int y = tank.y;
        renderScaledText(LangUtils.localize(tank.key), x, y, TEXT_COLOR, GAUGE_WIDTH);
        drawRect(x, y + 9, x + GAUGE_WIDTH, y + GAUGE_HEIGHT, 0xFF666666);
        drawRect(x + 1, y + 10, x + GAUGE_WIDTH - 1, y + GAUGE_HEIGHT - 1, 0xFF282828);
        long amount = tank.stored.applyAsLong(status);
        long capacity = tank.capacity.applyAsLong(status);
        if (amount > 0 && capacity > 0) {
            int fill = Math.max(1, (int) ((GAUGE_WIDTH - 2) * Math.min(1D, (double) amount / capacity)));
            drawRect(x + 1, y + 10, x + 1 + fill, y + GAUGE_HEIGHT - 1, tank.color);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        Tank tank = tankAt(mouseX - guiLeft, mouseY - guiTop);
        if (tank != null) {
            FissionReactorStatus status = tile.getStatus();
            drawHoveringText(Arrays.asList(LangUtils.localize(tank.key),
                  number(tank.stored.applyAsLong(status)) + " / " + number(tank.capacity.applyAsLong(status)) + " mB"), mouseX, mouseY);
        }
    }

    private static Tank tankAt(int x, int y) {
        for (Tank tank : Tank.ALL) {
            if (inGauge(x, y, tank.x, tank.y, GAUGE_WIDTH, GAUGE_HEIGHT)) {
                return tank;
            }
        }
        return null;
    }

    @Override
    public Object getIngredientAt(int x, int y) {
        Tank tank = tankAt(x, y);
        if (tank == null) {
            return super.getIngredientAt(x, y);
        }
        FissionReactorStatus status = tile.getStatus();
        int amount = (int) Math.min(Integer.MAX_VALUE, tank.stored.applyAsLong(status));
        if (amount <= 0) {
            return null;
        }
        switch (tank) {
            case FUEL:
                return new GasStack(NuclearChemicals.FissileFuel, amount);
            case WASTE:
                return new GasStack(NuclearChemicals.NuclearWaste, amount);
            case COOLANT:
                switch (status.getCoolantType()) {
                    case WATER: return new FluidStack(FluidRegistry.WATER, amount);
                    case SODIUM: return new GasStack(NuclearChemicals.Sodium, amount);
                    default: return null;
                }
            case HEATED_COOLANT:
                switch (status.getHeatedCoolantType()) {
                    case STEAM: return FluidRegistry.getFluidStack("steam", amount);
                    case SUPERHEATED_SODIUM: return new GasStack(NuclearChemicals.SuperheatedSodium, amount);
                    default: return null;
                }
            default:
                return null;
        }
    }

    private enum Tank {
        FUEL(8, 84, "gas.fissile_fuel", 0xFF65B658, FissionReactorStatus::getFuel, FissionReactorStatus::getFuelCapacity),
        COOLANT(92, 84, "fission.mekanismnuclear.gui.coolant", 0xFF51AEDE, FissionReactorStatus::getCoolant, FissionReactorStatus::getCoolantCapacity),
        HEATED_COOLANT(8, 101, "fission.mekanismnuclear.gui.heated_coolant", 0xFFE39B53,
              FissionReactorStatus::getHeatedCoolant, FissionReactorStatus::getHeatedCoolantCapacity),
        WASTE(92, 101, "gas.nuclear_waste", 0xFFAF9168, FissionReactorStatus::getWaste, FissionReactorStatus::getWasteCapacity);

        private static final Tank[] ALL = values();
        private final int x;
        private final int y;
        private final String key;
        private final int color;
        private final ToLongFunction<FissionReactorStatus> stored;
        private final ToLongFunction<FissionReactorStatus> capacity;

        Tank(int x, int y, String key, int color, ToLongFunction<FissionReactorStatus> stored, ToLongFunction<FissionReactorStatus> capacity) {
            this.x = x;
            this.y = y;
            this.key = key;
            this.color = color;
            this.stored = stored;
            this.capacity = capacity;
        }
    }

    private static String label(String name) {
        return LangUtils.localize("fission.mekanismnuclear.gui." + name);
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String number(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    @Override
    protected ResourceLocation getGuiLocation() {
        return MekanismUtils.getResource(ResourceType.GUI, "GuiTall.png");
    }
}
