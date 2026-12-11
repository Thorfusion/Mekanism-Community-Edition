package defense.common.tile;

import io.netty.buffer.ByteBuf;

import java.util.ArrayList;

import mekanism.api.Coord4D;
import mekanism.api.Pos3D;
import mekanism.api.Range4D;
import mekanism.common.Mekanism;
import mekanism.common.Tier.BaseTier;
import mekanism.common.base.IBoundingBlock;
import mekanism.common.network.PacketTileEntity.TileEntityMessage;
import mekanism.common.tile.TileEntityContainerBlock;
import mekanism.common.util.LangUtils;
import mekanism.common.util.MekanismUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import defense.api.ExplosionEvent.ExplosivePreDetonationEvent;
import defense.api.ExplosiveType;
import defense.api.ILauncherContainer;
import defense.api.ILauncherController;
import defense.api.IMissile;
import defense.api.ITier;
import defense.common.Settings;
import defense.common.base.IBlockActivate;
import defense.common.block.BlockMachine.MachineData;
import defense.common.block.LauncherStructure;
import defense.common.entity.EntityMissile;
import defense.common.explosion.Explosion;
import defense.common.explosive.Explosive;
import defense.common.explosive.ExplosiveRegistry;
import defense.common.item.ItemMissile;

/** This tile entity is for the base of the missile launcher
 * 
 * @author Calclavia */
public class TileLauncherBase extends TileEntityContainerBlock implements ILauncherContainer, ITier, IBoundingBlock, IBlockActivate
{
    // The missile that this launcher is holding
    public IMissile missile = null;

    // The connected missile launcher frame
    public TileLauncherFrame supportFrame = null;

    // The tier of this launcher base
    private int tier = 0;

    private boolean packetGengXin = true;
    
    public TileLauncherBase()
    {
    	super("LauncherBase");
    	inventory = new ItemStack[1];
    }

    /** Returns the name of the inventory. */
    @Override
    public String getInventoryName()
    {
        return LangUtils.localize("gui.launcherBase.name");
    }

    /** Allows the entity to update its state. Overridden in most subclasses, e.g. the mob spawner
     * uses this to count ticks and creates a new spawn inside its implementation. */
    @Override
    public void onUpdate()
    {
        if ((supportFrame == null || supportFrame.isInvalid()) && ticker % 10 == 0)
        {
            supportFrame = null;
            for (ForgeDirection side : MekanismUtils.SIDE_DIRS)
            {
                supportFrame = findNeighbor(side, TileLauncherFrame.class);
                if (supportFrame != null)
                {
                    supportFrame.setFacing((short)MekanismUtils.getBaseOrientation(ForgeDirection.NORTH.ordinal(), side.ordinal()));
                    break;
                }
            }
        }

        if (!this.worldObj.isRemote)
        {
            this.setMissile();

            if (this.packetGengXin || this.ticker % (20 * 30) == 0)
            {
            	Mekanism.packetHandler.sendToReceivers(new TileEntityMessage(Coord4D.get(this), getNetworkedData(new ArrayList())), new Range4D(Coord4D.get(this)));
                this.packetGengXin = false;
            }
        }
    }
    
    @Override
	public void handlePacketData(ByteBuf dataStream)
	{
    	super.handlePacketData(dataStream);
    	
    	if(worldObj.isRemote)
    	{
    		tier = dataStream.readInt();
    	}
	}

	@Override
	public ArrayList getNetworkedData(ArrayList data)
	{
		super.getNetworkedData(data);
		
		data.add(tier);
		
		return data;
	}

    public void setMissile()
    {
        if (worldObj.isRemote)
        {
            return;
        }
        ItemStack stack = getStackInSlot(0);
        Explosion payload = isItemValidForSlot(0, stack) ? (Explosion)ExplosiveRegistry.get(stack.getItemDamage()) : null;
        if (missile != null && !((Entity)missile).isDead && payload != null && missile.getExplosiveType() == payload)
        {
            return;
        }
        if (missile != null)
        {
            ((Entity)missile).setDead();
            missile = null;
        }
        if (payload != null && !MinecraftForge.EVENT_BUS.post(new ExplosivePreDetonationEvent(
              worldObj, xCoord, yCoord, zCoord, ExplosiveType.AIR, payload)))
        {
            Pos3D start = new Pos3D(getLaunchCenterX(), getLoadedMissileY(payload.getTier()), getLaunchCenterZ());
            EntityMissile entity = new EntityMissile(worldObj, start, new Pos3D(this), payload.getID());
            if (worldObj.spawnEntityInWorld(entity))
            {
                missile = entity;
            }
        }
    }

    public double getLaunchCenterX()
    {
        return xCoord + (tier == BaseTier.ULTIMATE.ordinal() ? 1D : 0.5D);
    }

    public double getLaunchCenterZ()
    {
        return zCoord + (tier == BaseTier.ULTIMATE.ordinal() ? 1D : 0.5D);
    }

    public double getLoadedMissileY(int missileTier)
    {
        if (tier != BaseTier.ULTIMATE.ordinal())
        {
            return yCoord + 1.8D;
        }
        // The visible Ultimate deck is half a block above the anchor.
        return yCoord + 0.5D + EntityMissile.NOZZLE_OFFSET * (missileTier == 4 ? 2 : 1);
    }

    /** Launches the missile
     * 
     * @param target - The target in which the missile will land in */
    public void launchMissile(Pos3D target, int launchHeight)
    {
        if (!hasLoadedMissile() || !hasRequiredFrame())
        {
            return;
        }
        // Apply inaccuracy
        float inaccuracy;

        if(supportFrame != null)
        {
            inaccuracy = this.supportFrame.getInaccuracy();
        }
        else  {
            inaccuracy = 30f;
        }

        inaccuracy *= (float) Math.random() * 2 - 1;

        target.xPos += inaccuracy;
        target.zPos += inaccuracy;

        decrStackSize(0, 1);
        missile.launch(target, launchHeight);
        missile = null;
    }

    // Checks if the missile target is in range
    public boolean isInRange(Pos3D target)
    {
        if(target != null)
        {
            return !isTargetTooFar(target) && !isTargetTooClose(target);
        }

        return false;
    }

    /** Checks to see if the target is too close.
     * 
     * @param target
     * @return */
    public boolean isTargetTooClose(Pos3D target)
    {
        // Check if it is greater than the minimum range
        if (new Pos3D(this.xCoord, 0, this.zCoord).distance(new Pos3D(target.xPos, 0, target.zPos)) < 10)
        {
            return true;
        }

        return false;
    }

    // Is the target too far?
    public boolean isTargetTooFar(Pos3D target)
    {
        // Checks if it is greater than the maximum range for the launcher base
        if (this.tier == 0)
        {
            if (new Pos3D(this.xCoord, 0, this.zCoord).distance(new Pos3D(target.xPos, 0, target.zPos)) < Settings.MAX_MISSILE_DISTANCE / 10)
            {
                return false;
            }
        }
        else if (this.tier == 1)
        {
            if (new Pos3D(this.xCoord, 0, this.zCoord).distance(new Pos3D(target.xPos, 0, target.zPos)) < Settings.MAX_MISSILE_DISTANCE / 5)
            {
                return false;
            }
        }
        else if (this.tier == BaseTier.ELITE.ordinal() || this.tier == BaseTier.ULTIMATE.ordinal())
        {
            if (new Pos3D(this.xCoord, 0, this.zCoord).distance(new Pos3D(target.xPos, 0, target.zPos)) < Settings.MAX_MISSILE_DISTANCE)
            {
                return false;
            }
        }

        return true;
    }

    /** Reads a tile entity from NBT. */
    @Override
    public void readFromNBT(NBTTagCompound nbt)
    {
        super.readFromNBT(nbt);
        this.tier = nbt.getInteger("tier");
    }

    /** Writes a tile entity to NBT. */
    @Override
    public void writeToNBT(NBTTagCompound nbt)
    {
        super.writeToNBT(nbt);
        nbt.setInteger("tier", this.tier);
    }

    @Override
    public int getTier()
    {
        return this.tier;
    }

    @Override
    public void setTier(int tier)
    {
        this.tier = tier;
    }

    @Override
    public boolean onActivated(EntityPlayer player)
    {
        if (player.inventory.getCurrentItem() != null)
        {
            if (isItemValidForSlot(0, player.inventory.getCurrentItem()))
            {
                if (this.getStackInSlot(0) == null)
                {

                    this.setInventorySlotContents(0, player.inventory.getCurrentItem());
                    if (!player.capabilities.isCreativeMode)
                        player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                    return true;
                }
                else
                {
                    ItemStack player_held = player.inventory.getCurrentItem();
                    if (!player.capabilities.isCreativeMode)
                        player.inventory.setInventorySlotContents(player.inventory.currentItem, this.getStackInSlot(0));
                    this.setInventorySlotContents(0, player_held);
                    return true;
                }
            }
        }
        else if (this.getStackInSlot(0) != null)
        {
            player.inventory.setInventorySlotContents(player.inventory.currentItem, this.getStackInSlot(0));
            this.setInventorySlotContents(0, null);
            return true;
        }

        return true;
    }

    @Override
    public void invalidate()
    {
        if (this.missile != null)
        {
            ((Entity) this.missile).setDead();
        }

        super.invalidate();
    }
    
    @Override
    public boolean canSetFacing(int facing)
    {
    	return facing != 0 && facing != 1;
    }
    
    @Override
	public void onPlace()
	{
        structure().place(this);
	}

	@Override
	public void onBreak()
	{
        structure().remove(this);
	}

    public Coord4D[] getMultiBlockVectors()
    {
        return structure().offsets();
    }

    private LauncherStructure structure()
    {
        return LauncherStructure.of(MachineData.LauncherBase, tier, facing);
    }

    @Override
    public void setFacing(short direction)
    {
        LauncherStructure oldShape = structure();
        LauncherStructure newShape = LauncherStructure.of(MachineData.LauncherBase, tier, direction);
        boolean rebuild = canSetFacing(direction) && oldShape != newShape && !worldObj.isRemote && oldShape.hasParts(this);
        if (rebuild && !newShape.hasSpace(worldObj, xCoord, yCoord, zCoord, this))
        {
            return;
        }
        if (rebuild)
        {
            oldShape.remove(this);
            supportFrame = null;
        }
        super.setFacing(direction);
        if (rebuild)
        {
            newShape.place(this);
        }
    }

    private <T> T findNeighbor(ForgeDirection side, Class<T> type)
    {
        if (tier == BaseTier.ULTIMATE.ordinal())
        {
            return structure().findNeighbor(this, side, type);
        }
        TileEntity tile = worldObj.getTileEntity(xCoord + side.offsetX, yCoord, zCoord + side.offsetZ);
        return type.isInstance(tile) ? type.cast(tile) : null;
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox()
    {
        return INFINITE_EXTENT_AABB;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack)
    {
        if (slot != 0 || stack == null || !(stack.getItem() instanceof ItemMissile))
        {
            return false;
        }
        Explosive payload = ExplosiveRegistry.get(stack.getItemDamage());
        return payload instanceof Explosion && payload.hasMissileForm() && payload.getTier() <= getTier() + 1;
    }

    public boolean hasLoadedMissile()
    {
        ItemStack stack = getStackInSlot(0);
        return isItemValidForSlot(0, stack) && missile != null
              && missile.getExplosiveType() == ExplosiveRegistry.get(stack.getItemDamage());
    }

    public boolean hasRequiredFrame()
    {
        return missile != null && missile.getExplosiveType() != null
              && (missile.getExplosiveType().getTier() < 4 || (supportFrame != null && !supportFrame.isInvalid()
                    && supportFrame.getTier() == BaseTier.ULTIMATE.ordinal()));
    }
    
    @Override
	public int[] getAccessibleSlotsFromSide(int side)
	{
    	return new int[] {0};
	}

    @Override
    public void setContainingMissile(IMissile missile)
    {
        this.missile = missile;
    }

    @Override
    public ILauncherController getController()
    {
        for (ForgeDirection side : MekanismUtils.SIDE_DIRS)
        {
            ILauncherController controller = findNeighbor(side, ILauncherController.class);
            if (controller != null)
            {
                return controller;
            }
        }

        return null;
    }
}
