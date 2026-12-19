package mekanism.generators.common.content.turbine;

import javax.annotation.Nullable;
import mekanism.api.Coord4D;
import mekanism.common.config.MekanismConfig;
import mekanism.common.multiblock.SynchronizedData;
import mekanism.common.tile.TileEntityGasTank.GasMode;
import net.minecraftforge.fluids.FluidStack;

public class SynchronizedTurbineData extends SynchronizedData<SynchronizedTurbineData> {

    public static final float ROTATION_THRESHOLD = 0.001F;
    private static final double DEGREES_PER_TICK = 512D / 20D;

    @Nullable
    public FluidStack fluidStored;

    @Nullable
    public FluidStack prevFluid;

    public double electricityStored;

    public GasMode dumpMode = GasMode.IDLE;

    public int blades;
    public int vents;
    public int coils;
    public int condensers;

    public int lowerVolume;

    public Coord4D complex;

    public int lastSteamInput;
    public int newSteamInput;

    public int flowRemaining;

    public int clientDispersers;
    public int clientFlow;
    public float clientRotation;

    // Each blade divides this angle by its layer number before wrapping at 360 degrees.
    private double rotorAngle;
    private double rotorStep;

    public void tickRotor() {
        rotorAngle += rotorStep;
        rotorStep = clientRotation * DEGREES_PER_TICK;
    }

    public double getRotorAngle(float partialTick) {
        return rotorAngle + rotorStep * partialTick;
    }

    public int getDispersers() {
        return (volLength - 2) * (volWidth - 2) - 1;
    }

    /** Same server-side flow limit for simulation and computer monitoring. */
    public double getMaxFlow() {
        return Math.min((double) lowerVolume * getDispersers() * MekanismConfig.current().generators.turbineDisperserGasFlow.val(),
              (double) vents * MekanismConfig.current().generators.turbineVentGasFlow.val());
    }

    public double getEnergyPerSteam() {
        return (MekanismConfig.current().general.maxEnergyPerSteam.val() / TurbineUpdateProtocol.MAX_BLADES)
              * Math.min(blades, coils * MekanismConfig.current().generators.turbineBladesPerCoil.val());
    }

    public int getFluidCapacity() {
        return lowerVolume * TurbineUpdateProtocol.FLUID_PER_TANK;
    }

    public int getCondensateCapacity() {
        return (int) Math.min(Integer.MAX_VALUE, (long) condensers * MekanismConfig.current().generators.condenserRate.val());
    }

    public double getEnergyCapacity() {
        return volume * 16000000D; //16 MJ energy capacity per volume
    }

    public boolean needsRenderUpdate() {
        if ((fluidStored == null && prevFluid != null) || (fluidStored != null && prevFluid == null)) {
            return true;
        }
        if (fluidStored != null) {
            return (fluidStored.getFluid() != prevFluid.getFluid()) || (fluidStored.amount != prevFluid.amount);
        }
        return false;
    }
}
