package mekanism.mekasuit.common.item;

import javax.annotation.Nonnull;
import mekanism.mekasuit.common.tile.TileEntityModificationStation;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class ItemBlockModificationStation extends ItemBlock {

    public ItemBlockModificationStation(Block block) {
        super(block);
    }

    @Override
    public boolean placeBlockAt(@Nonnull ItemStack stack, @Nonnull EntityPlayer player, World world, @Nonnull BlockPos pos,
          EnumFacing side, float hitX, float hitY, float hitZ, @Nonnull IBlockState state) {
        return TileEntityModificationStation.canFormBoundingBlocks(world, pos, player.getHorizontalFacing().getOpposite())
              && super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ, state);
    }
}
