package mekanism.common.base;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Opens a block's main screen using its module's Forge GUI handler. */
public interface IMachineGui {

    void openMachineGui(EntityPlayer player, World world, BlockPos pos);
}
