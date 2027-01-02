package mekanism.generators.common.tile;

import io.netty.buffer.ByteBuf;
import javax.annotation.Nonnull;
import mekanism.api.Coord4D;
import mekanism.api.TileNetworkList;
import mekanism.common.Mekanism;
import mekanism.common.Upgrade;
import mekanism.common.base.IRedstoneControl;
import mekanism.common.base.IUpgradeTile;
import mekanism.common.config.GeneratorsConfig;
import mekanism.common.config.MekanismConfig;
import mekanism.common.integration.computer.IComputerIntegration;
import mekanism.common.security.ISecurityTile;
import mekanism.common.tile.component.TileComponentSecurity;
import mekanism.common.tile.component.TileComponentUpgrade;
import mekanism.common.tile.prefab.TileEntityEffectsBlock;
import mekanism.common.util.CableUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.generators.common.block.states.BlockStateGenerator.GeneratorType;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public abstract class TileEntityGenerator extends TileEntityEffectsBlock implements IComputerIntegration, IRedstoneControl, ISecurityTile, IUpgradeTile {

    /**
     * Output per tick this generator can transfer.
     */
    public double output;

    /**
     * This machine's current RedstoneControl type.
     */
    public RedstoneControl controlType;

    public TileComponentSecurity securityComponent = new TileComponentSecurity(this);
    private final TileComponentUpgrade upgradeComponent;
    private final Upgrade generatorUpgrade;
    private int cachedUpgradeModifier;
    protected double upgradeMultiplier = 1;
    private double burnRemainder;

    /**
     * Generator -- a block that produces energy. It has a certain amount of fuel it can store as well as an output rate.
     *
     * @param name      - full name of this generator
     * @param maxEnergy - how much energy this generator can store
     */
    public TileEntityGenerator(String soundPath, String name, double maxEnergy, double out, Upgrade upgrade) {
        super("gen." + soundPath, name, maxEnergy);
        // Keep existing charge and fuel slots in place when loading old generators.
        int upgradeSlot = upgrade == Upgrade.ENERGY ? 1 : 2;
        inventory = NonNullList.withSize(upgradeSlot + 1, ItemStack.EMPTY);
        upgradeComponent = new TileComponentUpgrade(this, upgradeSlot);
        upgradeComponent.clearSupportedTypes();
        generatorUpgrade = upgrade;
        refreshUpgradeSettings();
        output = out;
        controlType = RedstoneControl.DISABLED;
    }

    // Zero disables installation. A modifier of one still allows upgrades with no bonus.
    private static int configuredUpgradeModifier() {
        GeneratorsConfig config = MekanismConfig.current().generators;
        return config.enableGeneratorUpgrades.val() ? Math.max(1, config.generatorUpgradeModifier.val()) : 0;
    }

    @Override
    public int getUpgradeModifier() {
        return Math.max(1, configuredUpgradeModifier());
    }

    private void refreshUpgradeSettings() {
        int modifier = configuredUpgradeModifier();
        if (cachedUpgradeModifier != modifier) {
            cachedUpgradeModifier = modifier;
            upgradeComponent.setSupported(generatorUpgrade, modifier > 0);
            recalculateUpgradables(generatorUpgrade);
        }
    }

    @Override
    public TileComponentUpgrade getComponent() {
        return upgradeComponent;
    }

    @Override
    public boolean isItemValidForSlot(int slot, @Nonnull ItemStack stack) {
        return slot == upgradeComponent.getUpgradeSlot() && upgradeComponent.supportsItem(stack);
    }

    @Override
    public void recalculateUpgradables(Upgrade upgrade) {
        if (upgrade == generatorUpgrade) {
            upgradeMultiplier = getUpgradeMultiplier(upgrade, upgradeComponent.getUpgrades(upgrade));
            maxEnergy = BASE_MAX_ENERGY * upgradeMultiplier;
        }
    }

    public static double getUpgradeMultiplier(Upgrade upgrade, int count) {
        return Math.pow(Math.max(1, configuredUpgradeModifier()), (float) count / upgrade.getMax());
    }

    // Only carry the fractional rate. Blocked generators must not bank unused work.
    protected int getBurnTicks(int rate, long fuelTicks, double energyPerTick, boolean consume) {
        double space = getMaxEnergy() - getEnergy();
        if (fuelTicks <= 0 || space < energyPerTick) {
            return 0;
        }
        double requested = rate * upgradeMultiplier + burnRemainder;
        if (consume) {
            burnRemainder = requested - Math.floor(requested);
        }
        double ticks = Math.min(fuelTicks, requested);
        return (int) (ticks * energyPerTick > space ? space / energyPerTick : ticks);
    }

    @Override
    public void onUpdate() {
        refreshUpgradeSettings();
        super.onUpdate();
        if (!world.isRemote) {
            if (MekanismConfig.current().general.destroyDisabledBlocks.val()) {
                GeneratorType type = GeneratorType.get(getBlockType(), getBlockMetadata());
                if (type != null && !type.isEnabled()) {
                    Mekanism.logger.info("Destroying generator of type '" + type.getBlockName() + "' at coords " + Coord4D.get(this) + " as according to config.");
                    world.setBlockToAir(getPos());
                    return;
                }
            }
            if (MekanismUtils.canFunction(this)) {
                CableUtils.emit(this);
            }
        }
    }

    @Override
    public double getMaxEnergy() {
        // After removing upgrades, let existing charge drain without refilling the excess.
        return Math.max(maxEnergy, getEnergy());
    }

    @Override
    public double getMaxOutput() {
        return output * upgradeMultiplier;
    }

    @Override
    public boolean sideIsConsumer(EnumFacing side) {
        return false;
    }

    @Override
    public boolean sideIsOutput(EnumFacing side) {
        return side == facing;
    }

    /**
     * Whether or not this generator can operate.
     *
     * @return if the generator can operate
     */
    public abstract boolean canOperate();

    @Override
    public boolean canSetFacing(@Nonnull EnumFacing facing) {
        return facing != EnumFacing.DOWN && facing != EnumFacing.UP;
    }

    @Override
    public void handlePacketData(ByteBuf dataStream) {
        super.handlePacketData(dataStream);

        if (FMLCommonHandler.instance().getEffectiveSide().isClient()) {
            controlType = RedstoneControl.values()[dataStream.readInt()];
        }
    }

    @Override
    public TileNetworkList getNetworkedData(TileNetworkList data) {
        super.getNetworkedData(data);
        data.add(controlType.ordinal());
        return data;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbtTags) {
        super.readFromNBT(nbtTags);
        controlType = RedstoneControl.values()[nbtTags.getInteger("controlType")];
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbtTags) {
        super.writeToNBT(nbtTags);
        nbtTags.setInteger("controlType", controlType.ordinal());
        return nbtTags;
    }

    @Nonnull
    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    @Override
    public boolean renderUpdate() {
        return true;
    }

    @Override
    public boolean lightUpdate() {
        return true;
    }

    @Override
    public RedstoneControl getControlType() {
        return controlType;
    }

    @Override
    public void setControlType(RedstoneControl type) {
        controlType = type;
        MekanismUtils.saveChunk(this);
    }

    @Override
    public boolean canPulse() {
        return false;
    }

    @Override
    public TileComponentSecurity getSecurity() {
        return securityComponent;
    }
}