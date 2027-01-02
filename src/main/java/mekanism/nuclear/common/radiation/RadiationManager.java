package mekanism.nuclear.common.radiation;

import mekanism.api.gas.Gas;
import mekanism.api.radiation.RadiationAPI;
import mekanism.common.integration.NuclearCraftRadiation;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import mekanism.nuclear.common.NuclearChemicals;
import mekanism.nuclear.common.config.NuclearRadiationConfig;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Entry point for persisted environmental radiation in the Nuclear module. */
public final class RadiationManager implements RadiationAPI.Provider {

    public static final RadiationManager INSTANCE = new RadiationManager();
    public static final double BASELINE = 0.000_000_100D;
    public static final double MIN_MAGNITUDE = 0.000_010D;

    private RadiationManager() {
    }

    public void release(World world, BlockPos position, Gas gas, long amount) {
        if (position != null && gas != null && amount > 0) {
            release(world, position.getX(), position.getY(), position.getZ(), radioactivity(gas.getName()) * amount, 0);
        }
    }

    private NuclearCraftRadiation nuclearCraft() {
        return NuclearRadiationConfig.useNuclearCraftRadiation() ? NuclearCraftRadiation.active() : null;
    }

    @Override
    public RadiationAPI.Backend getBackend() {
        if (nuclearCraft() != null) {
            return RadiationAPI.Backend.NUCLEARCRAFT;
        }
        return NuclearRadiationConfig.isRadiationEnabled() ? RadiationAPI.Backend.MEKANISM : RadiationAPI.Backend.DISABLED;
    }

    @Override
    public double level(World world, int x, int y, int z) {
        return getRadiationLevel(world, new BlockPos(x, y, z));
    }

    @Override
    public double dose(EntityPlayer player) {
        NuclearCraftRadiation integration = nuclearCraft();
        if (integration != null) {
            return integration.getDose(player);
        }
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
              || !Double.isFinite(magnitude) || magnitude <= 0 || holdTicks != 0) {
            return false;
        }
        NuclearCraftRadiation integration = nuclearCraft();
        if (integration != null) {
            return integration.release(world.getChunkProvider().getLoadedChunk(x >> 4, z >> 4),
                  magnitude * NuclearRadiationConfig.getNuclearCraftSourceScale());
        }
        BlockPos position = new BlockPos(x, y, z);
        getOrCreateData(world).radiate(position, magnitude, world.getTotalWorldTime(),
              NuclearRadiationConfig.getSourceDecayRate(), MIN_MAGNITUDE);
        return true;
    }

    public double getRadiationLevel(World world, BlockPos position) {
        if (world == null || world.isRemote || !NuclearRadiationConfig.isRadiationEnabled()) {
            return BASELINE;
        }
        NuclearCraftRadiation integration = nuclearCraft();
        if (integration != null) {
            return integration.getLevel(world.getChunkProvider().getLoadedChunk(position.getX() >> 4, position.getZ() >> 4));
        }
        RadiationLevelData data = getData(world);
        return data == null ? BASELINE : data.getRadiationLevel(position, world.getTotalWorldTime(),
              NuclearRadiationConfig.getRadiationChunkCheckRadius(),
              NuclearRadiationConfig.getSourceDecayRate(), MIN_MAGNITUDE, BASELINE);
    }

    public double getSourceMagnitude(World world, BlockPos position) {
        if (world == null || world.isRemote) {
            return 0;
        }
        if (nuclearCraft() != null) {
            return getRadiationLevel(world, position);
        }
        RadiationLevelData data = getData(world);
        return data == null ? 0 : data.getSourceMagnitude(position, world.getTotalWorldTime(),
              NuclearRadiationConfig.getSourceDecayRate(), MIN_MAGNITUDE);
    }

    private static RadiationLevelData getData(World world) {
        return (RadiationLevelData) world.getPerWorldStorage().getOrLoadData(
              RadiationLevelData.class, RadiationLevelData.DATA_NAME);
    }

    private static RadiationLevelData getOrCreateData(World world) {
        RadiationLevelData data = getData(world);
        if (data == null) {
            data = new RadiationLevelData(RadiationLevelData.DATA_NAME);
            world.getPerWorldStorage().setData(RadiationLevelData.DATA_NAME, data);
        }
        return data;
    }
}
