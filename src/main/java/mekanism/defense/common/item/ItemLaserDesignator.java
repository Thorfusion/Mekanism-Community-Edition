package defense.common.item;

import io.netty.buffer.ByteBuf;

import java.util.ArrayList;
import java.util.List;

import mekanism.api.Coord4D;
import mekanism.api.EnumColor;
import mekanism.api.Pos3D;
import mekanism.common.item.ItemEnergized;
import mekanism.common.util.LangUtils;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants.NBT;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import defense.api.FrequencyGrid;
import defense.api.IBlockFrequency;
import defense.api.IItemFrequency;
import defense.common.CreativeTabHandler;
import defense.common.DefenseTech;
import defense.common.DefenseTechBlocks;
import defense.common.Reference;
import defense.common.Settings;
import defense.common.base.IItemPacket;
import defense.common.entity.EntityLightBeam;
import defense.common.network.PacketItem.ItemMessage;
import defense.common.tile.TileLauncherPrefab;
import defense.common.tile.TileLauncherScreen;

public class ItemLaserDesignator extends ItemEnergized implements IItemFrequency, IItemPacket
{
    public static final int YONG_DIAN_LIANG = 8000;
    private static final String PENDING_LAUNCHERS = "pendingLaunchers";

    public ItemLaserDesignator()
    {
        super(100000);
        
        this.setUnlocalizedName("laserDesignator");
        this.setCreativeTab(CreativeTabHandler.INSTANCE);
        this.setTextureName(Reference.PREFIX + "laserDesignator");
    }
    
    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg)
    {
       itemIcon = reg.registerIcon(getIconString());
    }

    /** Allows items to add custom lines of information to the mouseover description */
    @Override
    public void addInformation(ItemStack itemStack, EntityPlayer par2EntityPlayer, List par3List, boolean par4)
    {
        super.addInformation(itemStack, par2EntityPlayer, par3List, par4);

        if (this.getFrequency(itemStack) > 0)
        {
            par3List.add(LangUtils.localize("info.misc.freq") + " " + getFrequency(itemStack));
        }
        else
        {
            par3List.add(LangUtils.localize("info.designator.noFreq"));
        }
    }

    @Override
    public int getFrequency(ItemStack itemStack)
    {
        if (itemStack.stackTagCompound == null)
        {
            return 0;
        }
        return itemStack.stackTagCompound.getInteger("frequency");
    }

    @Override
    public void setFrequency(int frequency, ItemStack itemStack)
    {
        if (itemStack.stackTagCompound == null)
        {
            itemStack.setTagCompound(new NBTTagCompound());
        }

        itemStack.stackTagCompound.setInteger("frequency", frequency);
    }

    public int getLauncherCountDown(ItemStack par1ItemStack)
    {
        if (par1ItemStack.stackTagCompound == null)
        {
            return -1;
        }

        return par1ItemStack.stackTagCompound.getInteger("countDown");
    }

    public void setLauncherCountDown(ItemStack par1ItemStack, int value)
    {
        if (par1ItemStack.stackTagCompound == null)
        {
            par1ItemStack.setTagCompound(new NBTTagCompound());
        }

        par1ItemStack.stackTagCompound.setInteger("countDown", value);
    }

    public int getLauncherCount(ItemStack par1ItemStack)
    {
        if (par1ItemStack.stackTagCompound == null)
        {
            return 0;
        }
        return par1ItemStack.stackTagCompound.getInteger("launcherCount");
    }

    public void setLauncherCount(ItemStack par1ItemStack, int value)
    {
        if (par1ItemStack.stackTagCompound == null)
        {
            par1ItemStack.setTagCompound(new NBTTagCompound());
        }

        par1ItemStack.stackTagCompound.setInteger("launcherCount", value);
    }

    public int getLauncherDelay(ItemStack par1ItemStack)
    {
        if (par1ItemStack.stackTagCompound == null)
        {
            return 0;
        }
        return par1ItemStack.stackTagCompound.getInteger("launcherDelay");
    }

    public void setLauncherDelay(ItemStack par1ItemStack, int value)
    {
        if (par1ItemStack.stackTagCompound == null)
        {
            par1ItemStack.setTagCompound(new NBTTagCompound());
        }

        par1ItemStack.stackTagCompound.setInteger("launcherDelay", value);
    }

    private boolean isBusy(ItemStack stack)
    {
        return getLauncherCountDown(stack) > 0 || getLauncherCount(stack) > 0;
    }

    private void message(EntityPlayer player, String key)
    {
        player.addChatMessage(new ChatComponentText(Reference.CHAT_DESC + EnumColor.GREY + " " + LangUtils.localize("message.designator." + key)));
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean held)
    {
        super.onUpdate(stack, world, entity, slot, held);
        if (world.isRemote || !(entity instanceof EntityPlayer) || !isBusy(stack))
        {
            return;
        }

        EntityPlayer player = (EntityPlayer)entity;
        NBTTagList pending = stack.getTagCompound().getTagList(PENDING_LAUNCHERS, NBT.TAG_COMPOUND);
        int countdown = getLauncherCountDown(stack);

        // Only use controllers that accepted this click, even if another chunk loads during the countdown.
        int requested = pending.tagCount();
        TileLauncherPrefab launcher = null;
        while (pending.tagCount() > 0)
        {
            int index = pending.tagCount() - 1;
            launcher = getPendingLauncher(player, stack, pending.getCompoundTagAt(index));
            if (launcher != null)
            {
                break;
            }
            pending.removeTag(index);
        }
        int remaining = pending.tagCount();
        if (remaining < requested)
        {
            message(player, "unavailable");
            if (countdown == 0)
            {
                setLauncherCount(stack, remaining);
            }
        }
        if (launcher == null)
        {
            clearRequest(stack);
            return;
        }

        if (countdown > 0)
        {
            if (countdown % 20 == 0)
            {
                player.addChatMessage(new ChatComponentText(Reference.CHAT_DESC + EnumColor.GREY + " " + LangUtils.localize("message.designator.callTime") + " " + countdown / 20));
            }
            setLauncherCountDown(stack, countdown - 1);
            if (countdown > 1)
            {
                return;
            }
        }
        else if (getLauncherDelay(stack) > 0)
        {
            setLauncherDelay(stack, getLauncherDelay(stack) - 1);
            return;
        }

        if (launcher.canLaunch())
        {
            if (countdown == 1)
            {
                message(player, "blast");
            }
            launcher.launch();
        }
        else
        {
            player.addChatMessage(new ChatComponentText(Reference.CHAT_DESC + " " + launcher.getStatus()));
        }

        if (remaining == 1)
        {
            clearRequest(stack);
        }
        else
        {
            pending.removeTag(remaining - 1);
            setLauncherCount(stack, remaining - 1);
            setLauncherDelay(stack, 39);
        }
    }

    private TileLauncherPrefab getPendingLauncher(EntityPlayer player, ItemStack stack, NBTTagCompound entry)
    {
        World world = player.worldObj;
        int x = entry.getInteger("x"), y = entry.getInteger("y"), z = entry.getInteger("z");
        if (entry.getInteger("dimensionId") != world.provider.dimensionId || !world.blockExists(x, y, z))
        {
            return null;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileLauncherPrefab) || tile.isInvalid())
        {
            return null;
        }
        TileLauncherPrefab launcher = (TileLauncherPrefab)tile;
        if (launcher.getFrequency() != getFrequency(stack) || player.getDistance(x, y, z) > Settings.MAX_MISSILE_DISTANCE
              || !launcher.getTarget().equals(Pos3D.read(entry.getCompoundTag("target"))))
        {
            return null;
        }
        return launcher;
    }

    private void clearRequest(ItemStack stack)
    {
        setLauncherCountDown(stack, 0);
        setLauncherCount(stack, 0);
        setLauncherDelay(stack, 0);
        stack.getTagCompound().removeTag(PENDING_LAUNCHERS);
    }

    /** Callback for item usage. If the item does something special on right clicking, he will have
     * one of those. Return True if something happen and false if it don't. This is for ITEMS, not
     * BLOCKS ! */
    @Override
    public boolean onItemUse(ItemStack par1ItemStack, EntityPlayer par2EntityPlayer, World par3World, int x, int y, int z, int par7, float par8, float par9, float par10)
    {
        if(!par3World.isRemote)
        {
            // SET FREQUENCY OF REMOTE
            TileEntity tileEntity = par3World.getTileEntity(x, y, z);

            if(tileEntity != null)
            {
                if(tileEntity instanceof TileLauncherPrefab)
                {
                    TileLauncherPrefab missileLauncher = (TileLauncherPrefab)tileEntity;

                    if(missileLauncher.getFrequency() > 0)
                    {
                        setFrequency(missileLauncher.getFrequency(), par1ItemStack);
                        par2EntityPlayer.addChatMessage(new ChatComponentText(Reference.CHAT_DESC + EnumColor.GREY + " " + LangUtils.localize("message.designator.setFreq") + " " + EnumColor.DARK_GREY + getFrequency(par1ItemStack)));
                    }
                    else {
                        par2EntityPlayer.addChatMessage(new ChatComponentText(Reference.CHAT_DESC + EnumColor.GREY + " " + LangUtils.localize("message.designator.failFreq")));
                    }
                }
            }
        }

        return false;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player)
    {
        if (world.isRemote && !isBusy(stack))
        {
            MovingObjectPosition hit = player.rayTrace(Settings.MAX_MISSILE_DISTANCE * 2D, 1);
            if (hit != null && hit.typeOfHit == MovingObjectType.BLOCK
                  && world.getBlock(hit.blockX, hit.blockY, hit.blockZ) != DefenseTechBlocks.blockMachine)
            {
                // The client may have an old GUI status or no copy of the controller's chunk.
                ArrayList<Integer> data = new ArrayList<>(3);
                data.add(hit.blockX);
                data.add(hit.blockY);
                data.add(hit.blockZ);
                DefenseTech.netHandler.sendToServer(new ItemMessage(data));
            }
        }
        return stack;
    }

    @Override
    public void handlePacket(EntityPlayer player, ByteBuf data)
    {
        ItemStack stack = player.getCurrentEquippedItem();
        World world = player.worldObj;
        if (world.isRemote || stack == null || stack.getItem() != this || isBusy(stack) || data.readableBytes() != 12)
        {
            return;
        }
        int frequency = getFrequency(stack);
        if (frequency <= 0)
        {
            message(player, "noFreq");
            return;
        }
        if (getEnergy(stack) < YONG_DIAN_LIANG)
        {
            message(player, "nopower");
            return;
        }

        int x = data.readInt(), y = data.readInt(), z = data.readInt();
        if (!world.blockExists(x, y, z) || player.getDistance(x, y, z) > Settings.MAX_MISSILE_DISTANCE * 2D
              || world.getBlock(x, y, z) == DefenseTechBlocks.blockMachine)
        {
            return;
        }

        NBTTagList pending = new NBTTagList();
        boolean found = false;
        for (IBlockFrequency block : FrequencyGrid.instance().get(world, new Pos3D(player), Settings.MAX_MISSILE_DISTANCE, frequency))
        {
            if (!(block instanceof TileLauncherPrefab))
            {
                continue;
            }
            TileLauncherPrefab launcher = (TileLauncherPrefab)block;
            found = true;
            Pos3D previous = launcher.getTarget();
            double targetY = y;
            if (launcher instanceof TileLauncherScreen)
            {
                targetY = ((TileLauncherScreen)launcher).getTier() < 2 ? 0 : previous.yPos;
            }
            launcher.setTarget(new Pos3D(x, targetY, z));
            if (!launcher.canLaunch())
            {
                player.addChatMessage(new ChatComponentText(Reference.CHAT_DESC + " " + launcher.getStatus()));
                launcher.setTarget(previous);
                continue;
            }

            launcher.markDirty();
            NBTTagCompound entry = Coord4D.get(launcher).write(new NBTTagCompound());
            entry.setTag("target", launcher.getTarget().write(new NBTTagCompound()));
            pending.appendTag(entry);
        }
        if (!found)
        {
            message(player, "noLauncher");
        }
        if (pending.tagCount() == 0)
        {
            return;
        }

        stack.getTagCompound().setTag(PENDING_LAUNCHERS, pending);
        setLauncherCountDown(stack, 119);
        setEnergy(stack, getEnergy(stack) - ItemRadarGun.YONG_DIAN_LIANG);
        message(player, "callBlast");
        world.playSoundEffect(x, world.getHeightValue(x, z), z, Reference.PREFIX + "airstrike", 5.0F, (1.0F + (world.rand.nextFloat() - world.rand.nextFloat()) * 0.2F) * 0.7F);
        world.spawnEntityInWorld(new EntityLightBeam(world, new Pos3D(x, y, z), 5 * 20, 0F, 1F, 0F));
    }
}
