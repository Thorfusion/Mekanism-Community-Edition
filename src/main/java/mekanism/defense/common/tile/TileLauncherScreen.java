package defense.common.tile;

import io.netty.buffer.ByteBuf;

import java.util.ArrayList;

import mekanism.api.Pos3D;
import mekanism.common.util.LangUtils;
import mekanism.common.util.MekanismUtils;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import defense.api.IMissile;
import defense.api.ITier;
import defense.common.DefenseTech;
import defense.common.base.IBlockActivate;
import defense.common.block.LauncherStructure;
import mekanism.common.Tier.BaseTier;

/** This tile entity is for the screen of the missile launcher
 * 
 * @author Calclavia */
public class TileLauncherScreen extends TileLauncherPrefab implements IBlockActivate, ITier
{
    // The tier of this screen
    private int tier = 0;

    // The missile launcher base in which this
    // screen is connected with
    public TileLauncherBase launcherBase = null;

    public short launchHeight = 3;

    private enum LaunchStatus
    {
        DISCONNECTED("statusMissing"), NO_POWER("statusNoPower"), EMPTY("statusEmpty"),
        WRONG_TIER("statusTier"), MISSING_FRAME("statusFrame"), INVALID_TARGET("statusInvalid"),
        TOO_CLOSE("statusClose"), TOO_FAR("statusFar"), READY("statusReady");

        private final String translationKey;

        LaunchStatus(String key)
        {
            translationKey = "gui.launcherScreen." + key;
        }
    }

    private static final LaunchStatus[] STATUSES = LaunchStatus.values();
    private LaunchStatus clientStatus = LaunchStatus.DISCONNECTED;

    public TileLauncherScreen()
    {
    	super("LauncherScreen", 10000000);
    }

    @Override
    public void onUpdate()
    {
        super.onUpdate();

        if (ticker % 10 == 0)
        {
            ForgeDirection connectedSide = ForgeDirection.getOrientation(facing).getOpposite();
            if (launcherBase == null || launcherBase.isInvalid() || getAdjacentBase(connectedSide) != launcherBase)
            {
                launcherBase = null;
                for (ForgeDirection side : MekanismUtils.SIDE_DIRS)
                {
                    launcherBase = getAdjacentBase(side);
                    if (launcherBase != null)
                    {
                        setFacing((short)side.getOpposite().ordinal());
                        break;
                    }
                }
            }
        }

        if(!worldObj.isRemote)
        {
	        if(ticker % 40 == 0 && worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord))
	        {
	            launch();
	        }
        }

        if(!worldObj.isRemote)
        {
            if(ticker % 3 == 0)
            {
                if(targetPos == null)
                {
                    targetPos = new Pos3D(xCoord, 0, zCoord);
                }
            }

            if(ticker % 600 == 0)
            {
                worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
            }
        }
    }

    private TileLauncherBase getAdjacentBase(ForgeDirection side)
    {
        int x = xCoord + side.offsetX, z = zCoord + side.offsetZ;
        TileEntity adjacent = LauncherStructure.owner(worldObj, x, yCoord, z);
        if (adjacent instanceof TileLauncherBase)
        {
            TileLauncherBase base = (TileLauncherBase)adjacent;
            if (base.getTier() == BaseTier.ULTIMATE.ordinal() || (base.xCoord == x && base.zCoord == z))
            {
                return base;
            }
        }
        return null;
    }
    
    @Override
	public void handlePacketData(ByteBuf dataStream)
	{
    	if(!worldObj.isRemote)
    	{
    		int packetType = dataStream.readInt();
    		
    		if(packetType == 1)
    		{
    			setFrequency(dataStream.readInt());
    		}
    		else if(packetType == 2)
    		{
    			targetPos = new Pos3D(dataStream.readInt(), dataStream.readInt(), dataStream.readInt());

                if(getTier() < 2)
                {
                    targetPos.yPos = 0;
                }
    		}
    		else if(packetType == 3)
    		{
    			launchHeight = (short)Math.max(Math.min(dataStream.readShort(), Short.MAX_VALUE), 3);
    		}
    		
    		return;
    	}
    	
		super.handlePacketData(dataStream);
		
		if(worldObj.isRemote)
		{
	        tier = dataStream.readInt();
	        launchHeight = dataStream.readShort();
	        clientStatus = STATUSES[dataStream.readUnsignedByte()];
		}
	}

	@Override
	public ArrayList getNetworkedData(ArrayList data)
	{
		super.getNetworkedData(data);
		
		data.add(tier);
		data.add(launchHeight);
		data.add((byte)getLaunchStatus().ordinal());
		
		return data;
	}

    @Override
    public void placeMissile(ItemStack itemStack)
    {
        if(launcherBase != null)
        {
            if(!launcherBase.isInvalid() && (itemStack == null || launcherBase.isItemValidForSlot(0, itemStack)))
            {
                launcherBase.setInventorySlotContents(0, itemStack);
            }
        }
    }

    // Checks if the missile is launchable
    @Override
    public boolean canLaunch()
    {
        return getLaunchStatus() == LaunchStatus.READY;
    }

    /** Calls the missile launcher base to launch it's missile towards a targeted location */
    @Override
    public void launch()
    {
        if(!worldObj.isRemote && canLaunch())
        {
            setEnergy(getEnergy()-getLaunchCost());
            launcherBase.launchMissile(targetPos.clone(), launchHeight);
        }
    }

    /** Gets the display status of the missile launcher
     * 
     * @return The string to be displayed */
    @Override
    public String getStatus()
    {
        LaunchStatus status = getLaunchStatus();
        return (status == LaunchStatus.READY ? "\u00a72" : "\u00a74") + LangUtils.localize(status.translationKey);
    }

    private LaunchStatus getLaunchStatus()
    {
        if(worldObj != null && worldObj.isRemote)
        {
            return clientStatus;
        }
        if(launcherBase == null || launcherBase.isInvalid()
                || !worldObj.blockExists(launcherBase.xCoord, launcherBase.yCoord, launcherBase.zCoord))
        {
            return LaunchStatus.DISCONNECTED;
        }
        if(getEnergy() < getLaunchCost())
        {
            return LaunchStatus.NO_POWER;
        }
        if(!launcherBase.hasLoadedMissile())
        {
            return LaunchStatus.EMPTY;
        }
        if(launcherBase.missile.getExplosiveType().getTier() > getTier() + 1)
        {
            return LaunchStatus.WRONG_TIER;
        }
        if(!launcherBase.hasRequiredFrame())
        {
            return LaunchStatus.MISSING_FRAME;
        }
        if(targetPos == null)
        {
            return LaunchStatus.INVALID_TARGET;
        }
        if(launcherBase.isTargetTooClose(targetPos))
        {
            return LaunchStatus.TOO_CLOSE;
        }
        if(launcherBase.isTargetTooFar(targetPos))
        {
            return LaunchStatus.TOO_FAR;
        }
        return LaunchStatus.READY;
    }

    /** Reads a tile entity from NBT. */
    @Override
    public void readFromNBT(NBTTagCompound par1NBTTagCompound)
    {
        super.readFromNBT(par1NBTTagCompound);

        tier = par1NBTTagCompound.getInteger("tier");
        launchHeight = par1NBTTagCompound.getShort("launchHeight");
    }

    /** Writes a tile entity to NBT. */
    @Override
    public void writeToNBT(NBTTagCompound par1NBTTagCompound)
    {
        super.writeToNBT(par1NBTTagCompound);

        par1NBTTagCompound.setInteger("tier", tier);
        par1NBTTagCompound.setShort("launchHeight", launchHeight);
    }
    
    @Override
    public boolean canSetFacing(int facing)
    {
    	return facing != 0 && facing != 1;
    }

    @Override
    public int getTier()
    {
        return tier;
    }

    @Override
    public void setTier(int t)
    {
        tier = t;
    }

    public long getLaunchCost()
    {
        switch(getTier())
        {
            case 0:
                return 50000;
            case 1:
                return 80000;
        }

        return 100000;
    }

    @Override
    public boolean onActivated(EntityPlayer entityPlayer)
    {
    	if(!worldObj.isRemote)
    	{
    		entityPlayer.openGui(DefenseTech.INSTANCE, 0, worldObj, xCoord, yCoord, zCoord);
    	}
    	
        return true;
    }

    @Override
    public LauncherType getLauncherType()
    {
        return LauncherType.TRADITIONAL;
    }

    @Override
    public IMissile getMissile()
    {
        if(launcherBase != null)
        {
            return launcherBase.missile;
        }

        return null;
    }
}
