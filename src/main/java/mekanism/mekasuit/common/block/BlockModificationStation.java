package mekanism.mekasuit.common.block;

import java.util.List;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import mekanism.api.IMekWrench;
import mekanism.common.Mekanism;
import mekanism.common.block.BlockMekanismContainer;
import mekanism.common.block.states.BlockStateFacing;
import mekanism.common.integration.wrenches.Wrenches;
import mekanism.common.tile.prefab.TileEntityBasicBlock;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.SecurityUtils;
import mekanism.mekasuit.common.MekaSuitBlocks;
import mekanism.mekasuit.common.MekanismMekaSuit;
import mekanism.mekasuit.common.tile.TileEntityModificationStation;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** 1.12 block shell for the stable Modification Station workflow. */
public final class BlockModificationStation extends BlockMekanismContainer {

    private static final AxisAlignedBB NORTH_BOUNDS = new AxisAlignedBB(-1, 0, 0, 1, 2, 1);
    private static final AxisAlignedBB SOUTH_BOUNDS = new AxisAlignedBB(0, 0, 0, 2, 2, 1);
    private static final AxisAlignedBB EAST_BOUNDS = new AxisAlignedBB(0, 0, -1, 1, 2, 1);
    private static final AxisAlignedBB WEST_BOUNDS = new AxisAlignedBB(0, 0, 0, 1, 2, 2);

    public BlockModificationStation() {
        super(Material.IRON);
        setHardness(3.5F);
        setResistance(8F);
        setSoundType(SoundType.METAL);
        setCreativeTab(Mekanism.tabMekanism);
        setDefaultState(blockState.getBaseState().withProperty(BlockStateFacing.facingProperty, EnumFacing.NORTH));
    }

    @Nonnull
    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, BlockStateFacing.facingProperty);
    }

    @Nonnull
    @Override
    @Deprecated
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState();
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }

    @Nonnull
    @Override
    @Deprecated
    public AxisAlignedBB getSelectedBoundingBox(IBlockState state, World world, BlockPos pos) {
        EnumFacing facing = state.getValue(BlockStateFacing.facingProperty);
        TileEntity tile = world == null ? null : world.getTileEntity(pos);
        if (tile instanceof TileEntityModificationStation) {
            facing = ((TileEntityModificationStation) tile).facing;
        }
        return boundsForFacing(facing).offset(pos);
    }

    public static BlockPos[] getBoundingPositions(BlockPos anchor, EnumFacing facing) {
        BlockPos side = anchor.offset(facing.getAxis().isHorizontal() ? facing.rotateYCCW() : EnumFacing.WEST);
        return new BlockPos[] {side, anchor.up(), side.up()};
    }

    static AxisAlignedBB boundsForFacing(EnumFacing facing) {
        switch (facing) {
            case SOUTH:
                return SOUTH_BOUNDS;
            case EAST:
                return EAST_BOUNDS;
            case WEST:
                return WEST_BOUNDS;
            case NORTH:
            default:
                return NORTH_BOUNDS;
        }
    }

    @Nonnull
    @Override
    @Deprecated
    public IBlockState getActualState(@Nonnull IBlockState state, IBlockAccess world, BlockPos pos) {
        TileEntity tile = world.getTileEntity(pos);
        return tile instanceof TileEntityModificationStation
              ? state.withProperty(BlockStateFacing.facingProperty, ((TileEntityModificationStation) tile).facing) : state;
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntityModificationStation) {
            TileEntityModificationStation station = (TileEntityModificationStation) tile;
            station.setFacing(placer.getHorizontalFacing().getOpposite());
            station.redstone = world.getRedstonePowerFromNeighbors(pos) > 0;
            station.onPlace();
        }
    }

    @Override
    @Deprecated
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighborBlock, BlockPos neighborPos) {
        if (!world.isRemote) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileEntityBasicBlock) {
                ((TileEntityBasicBlock) tile).onNeighborChange(neighborBlock);
            }
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
          EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            return true;
        }
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof TileEntityModificationStation)) {
            return false;
        }
        TileEntityModificationStation station = (TileEntityModificationStation) tile;
        ItemStack held = player.getHeldItem(hand);
        if (!held.isEmpty()) {
            IMekWrench wrench = Wrenches.getHandler(held);
            if (wrench != null) {
                RayTraceResult ray = new RayTraceResult(new Vec3d(hitX, hitY, hitZ), side, pos);
                if (wrench.canUseWrench(player, hand, held, ray)) {
                    if (!SecurityUtils.canAccess(player, station)) {
                        SecurityUtils.displayNoAccess(player);
                        return true;
                    }
                    wrench.wrenchUsed(player, hand, held, ray);
                    if (player.isSneaking()) {
                        MekanismUtils.dismantleBlock(this, state, world, pos);
                    } else {
                        station.setFacing(station.facing.rotateY());
                        world.notifyNeighborsOfStateChange(pos, this, true);
                    }
                    return true;
                }
            }
        }
        if (!player.isSneaking()) {
            if (SecurityUtils.canAccess(player, station)) {
                player.openGui(MekanismMekaSuit.instance, 0, world, pos.getX(), pos.getY(), pos.getZ());
            } else {
                SecurityUtils.displayNoAccess(player);
            }
            return true;
        }
        return false;
    }

    @Override
    public TileEntity createNewTileEntity(@Nonnull World world, int meta) {
        return new TileEntityModificationStation();
    }

    @Nonnull
    @Override
    protected ItemStack getDropItem(@Nonnull IBlockState state, @Nonnull IBlockAccess world, @Nonnull BlockPos pos) {
        return new ItemStack(MekaSuitBlocks.ModificationStation);
    }

    @Override
    public void breakBlock(World world, @Nonnull BlockPos pos, @Nonnull IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntityModificationStation) {
            ((TileEntityModificationStation) tile).onBreak();
            InventoryHelper.dropInventoryItems(world, pos, (TileEntityModificationStation) tile);
        }
        super.breakBlock(world, pos, state);
    }

    @Nonnull
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Nonnull
    @Override
    @Deprecated
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(new TextComponentTranslation("tooltip.ModificationStation").getFormattedText());
    }

    @Override
    @Deprecated
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    @Deprecated
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        TileEntity tile = world.getTileEntity(pos);
        return tile instanceof TileEntityModificationStation
              ? ((TileEntityModificationStation) tile).getRedstoneLevel() : 0;
    }
}
