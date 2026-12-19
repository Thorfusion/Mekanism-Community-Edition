package mekanism.common.integration;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import mekanism.api.IHeatTransfer;
import mekanism.api.MekanismConfig.general;
import mekanism.api.energy.IStrictEnergyStorage;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasNetwork;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.GasTankInfo;
import mekanism.api.transmitters.DynamicNetwork;
import mekanism.api.transmitters.IGridTransmitter;
import mekanism.api.transmitters.ITransmitterTile;
import mekanism.api.transmitters.TransmissionType;
import mekanism.api.util.UnitDisplayUtils;
import mekanism.api.util.UnitDisplayUtils.TemperatureUnit;
import mekanism.common.EnergyNetwork;
import mekanism.common.FluidNetwork;
import mekanism.common.HeatNetwork;
import mekanism.common.content.boiler.BoilerUpdateProtocol;
import mekanism.common.content.boiler.SynchronizedBoilerData;
import mekanism.common.content.tank.DynamicTankChemicalHooks;
import mekanism.common.content.tank.DynamicTankChemicalStack;
import mekanism.common.content.tank.SynchronizedTankData;
import mekanism.common.content.tank.TankUpdateProtocol;
import mekanism.common.tile.TileEntityBoilerCasing;
import mekanism.common.tile.TileEntityDynamicTank;
import mekanism.common.tile.TileEntityEnergyCube;
import mekanism.common.tile.TileEntityFluidTank;
import mekanism.common.tile.TileEntityGasTank;
import mekanism.common.util.LangUtils;
import mekanism.common.util.MekanismUtils;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/** Only the values needed for the current tooltip. Names and units are resolved on the client. */
public final class WailaData
{
    // Each module contributes only its own block types. Core can run without any of the modules.
    private static final Map<Class<?>, BiConsumer<WailaData, TileEntity>> READERS = new LinkedHashMap<>();

    static
    {
        register(ITransmitterTile.class, WailaData::network);
        register(TileEntityEnergyCube.class, WailaData::energy);
        register(TileEntityFluidTank.class, (data, tile) -> data.fluid(tile.fluidTank));
        register(TileEntityGasTank.class, (data, tile) -> data.gas(tile.gasTank));
        register(TileEntityDynamicTank.class, (data, tile) -> data.dynamicTank(tile.structure));
        register(TileEntityBoilerCasing.class, (data, tile) -> data.boiler(tile.structure));
    }

    public static <T> void register(Class<T> type, BiConsumer<WailaData, T> reader)
    {
        READERS.put(type, (data, tile) -> reader.accept(data, type.cast(tile)));
    }

    static Set<Class<?>> types()
    {
        return READERS.keySet();
    }

    private final NBTTagCompound values = new NBTTagCompound();
    private final NBTTagList tanks = new NBTTagList();

    static NBTTagCompound collect(TileEntity tile)
    {
        WailaData data = new WailaData();
        for (Map.Entry<Class<?>, BiConsumer<WailaData, TileEntity>> entry : READERS.entrySet())
        {
            if (entry.getKey().isInstance(tile))
            {
                entry.getValue().accept(data, tile);
                break;
            }
        }
        if (data.tanks.tagCount() > 0)
        {
            data.values.setTag("tanks", data.tanks);
        }
        return data.values;
    }

    private void dynamicTank(SynchronizedTankData tank)
    {
        if (tank != null)
        {
            if (tank.chemicalStored != null)
            {
                chemical(tank.chemicalStored, DynamicTankChemicalHooks.getCapacity(tank.volume));
            }
            else
            {
                fluid(tank.fluidStored, (long)tank.volume * TankUpdateProtocol.FLUID_PER_TANK);
            }
        }
    }

    private void boiler(SynchronizedBoilerData boiler)
    {
        if (boiler != null)
        {
            if (boiler.waterStored != null)
            {
                fluid(boiler.waterStored, (long)boiler.waterVolume * BoilerUpdateProtocol.WATER_PER_TANK);
            }
            if (boiler.steamStored != null)
            {
                fluid(boiler.steamStored, (long)boiler.steamVolume * BoilerUpdateProtocol.STEAM_PER_TANK);
            }
            gas(boiler.superheatedCoolantTank, boiler.cooledCoolantTank);
            flow(boiler.lastBoilRate);
        }
    }

    private void network(ITransmitterTile<?, ?> tile)
    {
        IGridTransmitter<?, ?> transmitter = tile.getTransmitter();
        if (transmitter == null)
        {
            return;
        }
        if (tile instanceof IHeatTransfer && transmitter.getTransmissionType() == TransmissionType.HEAT)
        {
            values.setDouble("temperature", ((IHeatTransfer)tile).getTemp());
        }
        if (!transmitter.hasTransmitterNetwork())
        {
            return;
        }
        DynamicNetwork<?, ?> network = transmitter.getTransmitterNetwork();
        if (network instanceof FluidNetwork)
        {
            FluidNetwork pipes = (FluidNetwork)network;
            fluid(pipes.buffer, pipes.getCapacity());
            flow(pipes.prevTransferAmount);
        }
        else if (network instanceof GasNetwork)
        {
            GasNetwork tubes = (GasNetwork)network;
            GasStack stored = tubes.buffer;
            if (stored == null || stored.amount == 0)
            {
                empty(tubes.getCapacity());
            }
            else
            {
                gas(stored.getGas(), stored.amount, tubes.getCapacity());
            }
            flow(tubes.prevTransferAmount);
        }
        else if (network instanceof EnergyNetwork)
        {
            EnergyNetwork cables = (EnergyNetwork)network;
            energy(cables.buffer.amount, cables.getCapacityAsDouble());
            values.setDouble("transfer", cables.getLastTransfer());
        }
        else if (network instanceof HeatNetwork)
        {
            HeatNetwork heat = (HeatNetwork)network;
            if (heat.heatTransferred > 0 || heat.heatLost > 0)
            {
                values.setDouble("heatTransferred", heat.heatTransferred);
                values.setDouble("heatLost", heat.heatLost);
            }
        }
    }

    public void energy(IStrictEnergyStorage storage)
    {
        energy(storage.getEnergy(), storage.getMaxEnergy());
    }

    private void energy(double stored, double capacity)
    {
        if (capacity > 0)
        {
            values.setDouble("energy", stored);
            values.setDouble("maxEnergy", capacity);
        }
    }

    public void production(double amount)
    {
        values.setDouble("production", Math.max(0, amount));
    }

    public void flow(int amount)
    {
        values.setInteger("flow", amount);
    }

    private NBTTagCompound tank(long amount, long capacity)
    {
        NBTTagCompound tank = new NBTTagCompound();
        tank.setLong("amount", amount);
        tank.setLong("capacity", capacity);
        tanks.appendTag(tank);
        return tank;
    }

    public void empty(long capacity)
    {
        if (capacity > 0)
        {
            tank(0, capacity);
        }
    }

    public void fluid(FluidTank tank)
    {
        fluid(tank.getFluid(), tank.getCapacity());
    }

    public void fluid(FluidStack stack, long capacity)
    {
        fluid(stack == null ? null : stack.getFluid(), stack == null ? 0 : stack.amount, capacity);
    }

    public void fluid(Fluid fluid, long amount, long capacity)
    {
        if (fluid != null && amount > 0)
        {
            tank(amount, capacity).setString("fluid", fluid.getName());
        }
        else
        {
            empty(capacity);
        }
    }

    public void gas(GasTankInfo... sources)
    {
        for (GasTankInfo source : sources)
        {
            GasStack stack = source.getGas();
            if (stack != null && stack.amount > 0)
            {
                gas(stack.getGas(), stack.amount, source.getMaxGas());
            }
            else if (sources.length == 1)
            {
                empty(source.getMaxGas());
            }
        }
    }

    public void gas(Gas gas, long amount, long capacity)
    {
        if (gas != null && amount > 0)
        {
            tank(amount, capacity).setString("gas", gas.getName());
        }
    }

    public void chemical(DynamicTankChemicalStack stack, long capacity)
    {
        tank(stack.amount, capacity).setTag("chemical", stack.write(new NBTTagCompound()));
    }

    static void append(NBTTagCompound values, List<String> tip, boolean showTanks, boolean showEnergy)
    {
        if (showTanks)
        {
            NBTTagList tanks = values.getTagList("tanks", 10);
            for (int i = 0; i < tanks.tagCount(); i++)
            {
                NBTTagCompound tank = tanks.getCompoundTagAt(i);
                String name = name(tank);
                if (name != null)
                {
                    tip.add(name + ": " + tank.getLong("amount") + " / " + tank.getLong("capacity") + " mB");
                }
            }
            if (values.hasKey("flow"))
            {
                tip.add(LangUtils.localize("gui.flowRate") + ": " + values.getInteger("flow") + " mB/t");
            }
        }
        if (showEnergy)
        {
            if (values.hasKey("energy"))
            {
                tip.add(LangUtils.localize("gui.energy") + ": " + MekanismUtils.getEnergyDisplay(values.getDouble("energy"))
                      + " / " + MekanismUtils.getEnergyDisplay(values.getDouble("maxEnergy")));
            }
            if (values.hasKey("production"))
            {
                tip.add(LangUtils.localize("gui.producing") + ": " + MekanismUtils.getEnergyDisplay(values.getDouble("production")) + "/t");
            }
            if (values.hasKey("transfer"))
            {
                tip.add(LangUtils.localize("gui.flowRate") + ": " + MekanismUtils.getEnergyDisplay(values.getDouble("transfer")) + "/t");
            }
            if (values.hasKey("temperature"))
            {
                tip.add(LangUtils.localize("gui.temp") + ": "
                      + MekanismUtils.getTemperatureDisplay(values.getDouble("temperature"), TemperatureUnit.AMBIENT));
            }
            if (values.hasKey("heatTransferred"))
            {
                TemperatureUnit unit = TemperatureUnit.values()[general.tempUnit.ordinal()];
                tip.add(LangUtils.localize("gui.networkHeatTransfer") + ": "
                      + UnitDisplayUtils.getDisplayShort(values.getDouble("heatTransferred"), false, unit) + "/t");
                tip.add(LangUtils.localize("gui.networkHeatLoss") + ": "
                      + UnitDisplayUtils.getDisplayShort(values.getDouble("heatLost"), false, unit) + "/t");
            }
        }
    }

    private static String name(NBTTagCompound tank)
    {
        if (tank.hasKey("fluid"))
        {
            FluidStack fluid = FluidRegistry.getFluidStack(tank.getString("fluid"), 1);
            return fluid == null ? null : LangUtils.localizeFluidStack(fluid);
        }
        if (tank.hasKey("gas"))
        {
            Gas gas = GasRegistry.getGas(tank.getString("gas"));
            return gas == null ? null : gas.getLocalizedName();
        }
        if (tank.hasKey("chemical"))
        {
            DynamicTankChemicalStack chemical = DynamicTankChemicalStack.read(tank.getCompoundTag("chemical"));
            return chemical == null ? null : DynamicTankChemicalHooks.getDisplayName(chemical);
        }
        return LangUtils.localize("gui.empty");
    }
}
