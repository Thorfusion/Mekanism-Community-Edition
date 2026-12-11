package defense.common.explosive.blast;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Optional;
import mekanism.api.Coord4D;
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
    private ThreadLargeExplosion thread;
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
            this.thread.start();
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
                    /** Decay the blocks. */
                    Block block = new Coord4D((int)targetPosition.xPos, (int)targetPosition.yPos, (int)targetPosition.zPos).getBlock(worldObj);

                    if(!DefenseUtils.canBreak(worldObj, block, targetPosition.xPos, targetPosition.yPos, targetPosition.zPos))
                    {
                    	continue;
                    }
                    
                    if (!worldObj.isAirBlock((int)targetPosition.xPos, (int)targetPosition.yPos, (int)targetPosition.zPos))
                    {
                        if (block == Blocks.grass || block == Blocks.sand)
                        {
                            if (worldObj.rand.nextFloat() > 0.96)
                            {
                            	worldObj.setBlock((int)targetPosition.xPos, (int)targetPosition.yPos, (int)targetPosition.zPos, DefenseTechBlocks.blockRadioactive);
                            }
                        }

                        if (block == Blocks.stone)
                        {
                            if (worldObj.rand.nextFloat() > 0.99)
                            {
                            	worldObj.setBlock((int)targetPosition.xPos, (int)targetPosition.yPos, (int)targetPosition.zPos, DefenseTechBlocks.blockRadioactive);
                            }
                        }

                        else if (block == Blocks.leaves)
                        {
                        	worldObj.setBlockToAir((int)targetPosition.xPos, (int)targetPosition.yPos, (int)targetPosition.zPos);
                        }
                        else if (block == Blocks.grass)
                        {
                            if (Math.random() * 100 > 50)
                            {
                            	worldObj.setBlock((int)targetPosition.xPos, (int)targetPosition.yPos, (int)targetPosition.zPos, Blocks.cobblestone);
                            }
                            else
                            {
                            	worldObj.setBlockToAir((int)targetPosition.xPos, (int)targetPosition.yPos, (int)targetPosition.zPos);
                            }
                        }
                        else if (block == Blocks.farmland)
                        {
                        	worldObj.setBlock((int)targetPosition.xPos, (int)targetPosition.yPos, (int)targetPosition.zPos, DefenseTechBlocks.blockRadioactive);
                        }
                        else if (block == Blocks.water || block == Blocks.flowing_water)
                        {
                            if (FluidRegistry.getFluid("toxicwaste") != null)
                            {
                            	worldObj.setBlock((int)targetPosition.xPos, (int)targetPosition.yPos, (int)targetPosition.zPos, FluidRegistry.getFluid("toxicwaste").getBlock());
                            }
                        }
                    }
                }

                this.controller.endExplosion();
            }
        }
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
                  FluidContainerRegistry.BUCKET_VOLUME);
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
