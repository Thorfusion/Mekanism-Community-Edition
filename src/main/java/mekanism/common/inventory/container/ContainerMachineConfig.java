package mekanism.common.inventory.container;

import javax.annotation.Nonnull;
import mekanism.common.Mekanism;
import mekanism.common.base.IMachineGui;
import mekanism.common.tile.prefab.TileEntityContainerBlock;
import mekanism.common.util.SecurityUtils;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A machine settings screen with a Back button handled by the open server container. */
public class ContainerMachineConfig extends ContainerNull {

    public static final int BACK = 0;

    public ContainerMachineConfig(EntityPlayer player, TileEntityContainerBlock tile) {
        super(player, tile);
    }

    @Override
    public boolean enchantItem(@Nonnull EntityPlayer player, int button) {
        return handleButton(player, button, tileEntity);
    }

    static boolean handleButton(EntityPlayer player, int button, TileEntityContainerBlock tile) {
        World world = player.world;
        if (button != BACK || !(player instanceof EntityPlayerMP) || tile.getWorld() != world || !tile.isUsableByPlayer(player)) {
            return false;
        }
        BlockPos pos = tile.getPos();
        if (world.getTileEntity(pos) != tile || !SecurityUtils.canAccess(player, tile)) {
            return false;
        }
        Block block = tile.getBlockType();
        Container previous = player.openContainer;
        if (block instanceof IMachineGui) {
            ((IMachineGui) block).openMachineGui(player, world, pos);
        } else {
            if (block.getRegistryName() == null || !Mekanism.MODID.equals(block.getRegistryName().getNamespace())) {
                return false;
            }
            int coreGuiId = Mekanism.proxy.getGuiId(block, tile.getBlockMetadata());
            if (coreGuiId < 0) {
                return false;
            }
            player.openGui(Mekanism.instance, coreGuiId, world, pos.getX(), pos.getY(), pos.getZ());
        }
        if (player.openContainer == previous || player.openContainer == player.inventoryContainer) {
            return false;
        }
        // Forge constructs the new machine container before the old one removes this viewer.
        tile.open(player);
        return true;
    }
}
