package mekanism.common.inventory.container;

import mekanism.common.Mekanism;
import mekanism.common.base.IMachineGui;
import mekanism.common.tile.TileEntityContainerBlock;
import mekanism.common.util.SecurityUtils;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.world.World;

public class ContainerMachineConfig extends ContainerNull
{
    public static final int BACK = 0;

    public ContainerMachineConfig(EntityPlayer player, TileEntityContainerBlock tile)
    {
        super(player, tile);
    }

    @Override
    public boolean enchantItem(EntityPlayer player, int button)
    {
        return handleButton(player, button, tileEntity);
    }

    static boolean handleButton(EntityPlayer player, int button, TileEntityContainerBlock tile)
    {
        World world = player.worldObj;
        if (button != BACK || !(player instanceof EntityPlayerMP) || tile.getWorldObj() != world
              || world.getTileEntity(tile.xCoord, tile.yCoord, tile.zCoord) != tile
              || !tile.isUseableByPlayer(player) || !SecurityUtils.canAccess(player, tile))
        {
            return false;
        }

        Block block = tile.getBlockType();
        Container previous = player.openContainer;
        if (block instanceof IMachineGui)
        {
            ((IMachineGui) block).openMachineGui(player, world, tile.xCoord, tile.yCoord, tile.zCoord);
        }
        else
        {
            int id = Mekanism.proxy.getGuiId(tile);
            if (id < 0)
            {
                return false;
            }
            player.openGui(Mekanism.instance, id, world, tile.xCoord, tile.yCoord, tile.zCoord);
        }
        if (player.openContainer == previous || player.openContainer == player.inventoryContainer)
        {
            return false;
        }
        // Forge closes the settings container after constructing the destination container.
        tile.open(player);
        return true;
    }
}
