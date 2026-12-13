package defense.common.explosive.blast;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Optional;
import mekanism.api.Pos3D;
import mekanism.nuclear.common.MekanismNuclear;
import mekanism.nuclear.common.NuclearChemicals;
import mekanism.nuclear.common.config.NuclearRadiationConfig;
import mekanism.nuclear.common.radiation.RadiationManager;
import mekanism.nuclear.common.radiation.RadiationPosition;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import defense.common.DefenseTechBlocks;
import defense.common.DefenseUtils;
import defense.common.Settings;
import defense.common.explosive.thread.ThreadLargeExplosion;

/** Creates radiation spawning
 * 
 * @author Calclavia */
public class BlastRot extends Blast
{
    private float explosionEnergy;

    public BlastRot(World world, Entity entity, double x, double y, double z, float size)
    {
        super(world, entity, x, y, z, size);
    }

    public BlastRot(World world, Entity entity, double x, double y, double z, float size, float energy)
    {
        this(world, entity, x, y, z, size);
        explosionEnergy = energy;
    }

    @Override
    public void doPreExplode()
    {
        if (!worldObj.isRemote && Settings.POLLUTIVE_NUCLEAR)
        {
            this.thread = new ThreadLargeExplosion(worldObj, this.position, (int) this.getRadius(), explosionEnergy, this.exploder);

        }
    }

    @Override
    public void doExplode()
    {
        if (!worldObj.isRemote)
        {
            if (thread == null || !Settings.POLLUTIVE_NUCLEAR)
            {
                controller.endExplosion();
                return;
            }
            if (this.thread.isComplete)
            {
                for (Pos3D targetPosition : this.thread.results)
                {
                    int x = (int)targetPosition.xPos;
                    int y = (int)targetPosition.yPos;
                    int z = (int)targetPosition.zPos;
                    if (!worldObj.blockExists(x, y, z))
                    {
                        continue;
                    }
                    Block block = worldObj.getBlock(x, y, z);
                    if (block.isAir(worldObj, x, y, z) || !DefenseUtils.canBreak(worldObj, block, x, y, z))
                    {
                        continue;
                    }

                    if (shouldContaminate(block, x, y, z))
                    {
                        worldObj.setBlock(x, y, z, DefenseTechBlocks.blockRadioactive);
                    }
                    else if (block == Blocks.grass && worldObj.rand.nextBoolean())
                    {
                        worldObj.setBlock(x, y, z, Blocks.cobblestone);
                    }
                    else if (block == Blocks.leaves || block == Blocks.grass)
                    {
                        worldObj.setBlockToAir(x, y, z);
                    }
                    else if (block == Blocks.water || block == Blocks.flowing_water)
                    {
                        Fluid waste = FluidRegistry.getFluid("toxicwaste");
                        if (waste != null && waste.getBlock() != null)
                        {
                            worldObj.setBlock(x, y, z, waste.getBlock());
                        }
                    }
                }

                this.controller.endExplosion();
            }
        }
    }

    private boolean shouldContaminate(Block block, int x, int y, int z)
    {
        if (block == Blocks.farmland)
        {
            return true;
        }
        if (block == Blocks.grass || block == Blocks.sand
                || (block == Blocks.dirt && worldObj.isAirBlock(x, y + 1, z)))
        {
            return worldObj.rand.nextInt(4) == 0;
        }
        if (block == Blocks.stone)
        {
            // Favor visible crater surfaces without increasing buried deposits.
            int roll = worldObj.rand.nextInt(100);
            return roll == 0 || (roll < 10 && worldObj.isAirBlock(x, y + 1, z));
        }
        return false;
    }

    @Override
    public void doPostExplode()
    {
        if (!worldObj.isRemote && thread != null && thread.isComplete && Settings.POLLUTIVE_NUCLEAR
              && Loader.isModLoaded(MekanismNuclear.MODID))
        {
            releaseFallout();
        }
    }

    @Optional.Method(modid = MekanismNuclear.MODID)
    private void releaseFallout()
    {
        if (NuclearRadiationConfig.isRadiationEnabled())
        {
            RadiationPosition center = new RadiationPosition(MathHelper.floor_double(position.xPos),
                  MathHelper.floor_double(position.yPos), MathHelper.floor_double(position.zPos));
            RadiationManager.INSTANCE.release(worldObj, center, NuclearChemicals.NuclearWaste,
                  FluidContainerRegistry.BUCKET_VOLUME, Settings.NUCLEAR_FALLOUT_DAYS * 24_000L);
        }
    }

    @Override
    public int proceduralInterval()
    {
        return 1;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt)
    {
        super.readFromNBT(nbt);
        explosionEnergy = nbt.getFloat("explosionEnergy");
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt)
    {
        super.writeToNBT(nbt);
        nbt.setFloat("explosionEnergy", explosionEnergy);
    }

    @Override
    public long getEnergy()
    {
        return 100;
    }
}
