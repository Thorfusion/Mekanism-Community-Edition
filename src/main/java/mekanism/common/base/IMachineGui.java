package mekanism.common.base;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/** Opens this block's main screen through its owning module. */
public interface IMachineGui
{
    void openMachineGui(EntityPlayer player, World world, int x, int y, int z);
}
