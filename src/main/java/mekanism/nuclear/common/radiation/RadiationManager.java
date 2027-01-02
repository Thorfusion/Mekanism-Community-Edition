package mekanism.nuclear.common.radiation;

import mekanism.api.gas.Gas;
import mekanism.api.radiation.RadiationAPI;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import mekanism.nuclear.common.NuclearChemicals;
import mekanism.nuclear.common.config.NuclearRadiationConfig;
import net.minecraft.world.World;

/** Entry point for persisted environmental radiation in the Nuclear module. */
public final class RadiationManager implements RadiationAPI.Provider
{
    public static final RadiationManager INSTANCE = new RadiationManager();
    public static final double BASELINE = 0.000000100D;
    public static final double MIN_MAGNITUDE = 0.000010D;

    private RadiationManager()
    {
    }

    public void release(World world, RadiationPosition position, Gas gas, long amount)
    {
        release(world, position, gas, amount, 0);
    }

    /** Delay only this release's decay. Exposure begins immediately. */
    public void release(World world, RadiationPosition position, Gas gas, long amount,
          long decayDelayTicks)
    {
        if (position != null && gas != null && amount > 0) {
            release(world, position.getX(), position.getY(), position.getZ(), radioactivity(gas.getName()) * amount, decayDelayTicks);
        }
    }

    @Override
    public RadiationAPI.Backend getBackend() {
        return NuclearRadiationConfig.isRadiationEnabled() ? RadiationAPI.Backend.MEKANISM : RadiationAPI.Backend.DISABLED;
    }

    @Override
    public double level(World world, int x, int y, int z) {
        return getRadiationLevel(world, new RadiationPosition(x, y, z));
    }

    @Override
    public double dose(EntityPlayer player) {
        IRadiationExposure exposure = PlayerRadiationHandler.getExposure(player);
        return exposure == null ? BASELINE : exposure.getRadiation();
    }

    @Override
    public double shielding(EntityLivingBase entity) {
        return RadiationShielding.getResistance(entity);
    }

    @Override
    public double radioactivity(String gasName) {
        return NuclearChemicals.getRadioactivityPerMb(gasName);
    }

    @Override
    public boolean release(World world, int x, int y, int z, double magnitude, long holdTicks) {
        if (world == null || world.isRemote || !NuclearRadiationConfig.isRadiationEnabled()
              || !Double.isFinite(magnitude) || magnitude <= 0 || holdTicks < 0) {
            return false;
        }
        RadiationPosition position = new RadiationPosition(x, y, z);
        getOrCreateData(world).radiate(position, magnitude, world.getTotalWorldTime(),
              NuclearRadiationConfig.getSourceDecayRate(), MIN_MAGNITUDE, holdTicks);
        return true;
    }

    public double getRadiationLevel(World world, RadiationPosition position)
    {
        return getReading(world, position).getLevel();
    }

    public RadiationLevelData.Reading getReading(World world, RadiationPosition position)
    {
        if (world == null || world.isRemote
              || !NuclearRadiationConfig.isRadiationEnabled())
        {
            return new RadiationLevelData.Reading(BASELINE);
        }
        RadiationLevelData data = getData(world);
        return data == null ? new RadiationLevelData.Reading(BASELINE) : data.getReading(position,
              world.getTotalWorldTime(),
              NuclearRadiationConfig.getRadiationChunkCheckRadius(),
              NuclearRadiationConfig.getSourceDecayRate(), MIN_MAGNITUDE, BASELINE);
    }

    public double getSourceMagnitude(World world, RadiationPosition position)
    {
        if (world == null || world.isRemote)
        {
            return 0;
        }
        RadiationLevelData data = getData(world);
        return data == null ? 0 : data.getSourceMagnitude(position,
              world.getTotalWorldTime(), NuclearRadiationConfig.getSourceDecayRate(),
              MIN_MAGNITUDE);
    }

    private static RadiationLevelData getData(World world)
    {
        return (RadiationLevelData)world.perWorldStorage.loadData(
              RadiationLevelData.class, RadiationLevelData.DATA_NAME);
    }

    private static RadiationLevelData getOrCreateData(World world)
    {
        RadiationLevelData data = getData(world);
        if (data == null)
        {
            data = new RadiationLevelData(RadiationLevelData.DATA_NAME);
            world.perWorldStorage.setData(RadiationLevelData.DATA_NAME, data);
        }
        return data;
    }
}
