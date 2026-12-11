package defense.common.explosive.blast;

import ic2.api.item.ISpecialElectricItem;
import ic2.api.tile.IEnergyStorage;

import java.util.List;

import mekanism.api.Pos3D;
import mekanism.api.energy.IEnergizedItem;
import mekanism.api.energy.IStrictEnergyStorage;
import mekanism.common.util.MekanismUtils;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import cofh.api.energy.IEnergyContainerItem;
import cofh.api.energy.IEnergyHandler;
import defense.api.IEMPBlock;
import defense.api.IEMPItem;
import defense.api.IMissile;
import defense.api.RadarRegistry;
import defense.common.DefenseTech;
import defense.common.Reference;
import defense.common.Vector2;
import defense.common.entity.EntityExplosive;

public class BlastEMP extends Blast
{
    private boolean effectEntities = false;
    private boolean effectMissiles = false;
    private boolean effectBlocks = false;
    private boolean effectEquipment = false;
    private TileEntity emitter;

    public BlastEMP(World world, Entity entity, double x, double y, double z, float size)
    {
        super(world, entity, x, y, z, size);
    }

    public BlastEMP(TileEntity emitter, float size)
    {
        this(emitter.getWorldObj(), null, emitter.xCoord, emitter.yCoord, emitter.zCoord, size);
        this.emitter = emitter;
    }

    public BlastEMP setEffectEquipment()
    {
        effectEquipment = true;
        return this;
    }

    public BlastEMP setEffectBlocks()
    {
        effectBlocks = true;
        return this;
    }

    public BlastEMP setEffectEntities()
    {
        effectEntities = true;
        return setEffectEquipment().setEffectMissiles();
    }

    public BlastEMP setEffectMissiles()
    {
        effectMissiles = true;
        return this;
    }

    @Override
    public void doExplode()
    {
        if(effectBlocks)
        {
            int centerX = MathHelper.floor_double(position.xPos);
            int centerY = MathHelper.floor_double(position.yPos);
            int centerZ = MathHelper.floor_double(position.zPos);
            int range = MathHelper.floor_float(getRadius());
            int smokeSpacing = Math.max(1, range / 6);
            double radiusSquared = getRadius() * getRadius();
            for (int dx = -range; dx <= range; dx++)
            {
                for (int dy = -range; dy <= range; dy++)
                {
                    for (int dz = -range; dz <= range; dz++)
                    {
                        int x = centerX + dx, y = centerY + dy, z = centerZ + dz;
                        if (dx * dx + dy * dy + dz * dz > radiusSquared || !worldObj.blockExists(x, y, z))
                        {
                            continue;
                        }
                        if (worldObj.isRemote && dy == 0 && dx % smokeSpacing == 0 && dz % smokeSpacing == 0)
                        {
                            worldObj.spawnParticle("largesmoke", x, y, z, 0, 0, 0);
                        }
                        Block block = worldObj.getBlock(x, y, z);
                        if (block instanceof IEMPBlock)
                        {
                            ((IEMPBlock) block).onEMP(worldObj, x, y, z, this);
                        }
                        if (!worldObj.isRemote && block.hasTileEntity(worldObj.getBlockMetadata(x, y, z)))
                        {
                            TileEntity tile = worldObj.getTileEntity(x, y, z);
                            if (tile != null && tile != emitter)
                            {
                                dischargeTile(tile);
                            }
                        }
                    }
                }
            }
        }
        if (effectMissiles && !worldObj.isRemote)
        {
            List<Entity> entitiesNearby = RadarRegistry.getEntitiesWithinRadius(worldObj, new Vector2(position), (int) getRadius());

            for(Entity entity : entitiesNearby)
            {
                if(entity instanceof IMissile && !entity.isEntityEqual(controller))
                {
                    if(((IMissile)entity).getTicksInAir() > -1)
                    {
                        ((IMissile)entity).dropMissileAsItem();
                    }
                }
            }
        }

        if (effectEquipment)
        {
            int maxFx = 10;
            double radius = getRadius();
            AxisAlignedBB bounds = AxisAlignedBB.getBoundingBox(position.xPos - radius, position.yPos - radius, position.zPos - radius, position.xPos + radius, position.yPos + radius, position.zPos + radius);
            List<Entity> entities = worldObj.getEntitiesWithinAABB(Entity.class, bounds);
            for (Entity entity : entities)
            {
                if (entity.getDistanceSq(position.xPos, position.yPos, position.zPos) > radius * radius)
                {
                    continue;
                }
                if (worldObj.isRemote)
                {
                    if (entity instanceof EntityLivingBase && maxFx > 0)
                    {
                        DefenseTech.proxy.spawnShock(worldObj, position, new Pos3D(entity), 20);
                        maxFx--;
                    }
                    continue;
                }
                dischargeEquipment(entity);
                if (effectEntities && entity instanceof EntityCreeper)
                {
                    entity.getDataWatcher().updateObject(17, (byte) 1);
                }
                else if (effectEntities && entity instanceof EntityExplosive)
                {
                    entity.setDead();
                }
            }
        }
        DefenseTech.proxy.spawnParticle("shockwave", worldObj, position, 0, 0, 0, 0, 0, 255, 10, 3);
        worldObj.playSoundEffect(position.xPos, position.yPos, position.zPos, Reference.PREFIX + "emp", 4.0F, (1.0F + (worldObj.rand.nextFloat() - worldObj.rand.nextFloat()) * 0.2F) * 0.7F);
    }

    private void dischargeEquipment(Entity entity)
    {
        if (entity instanceof EntityPlayer)
        {
            IInventory inventory = ((EntityPlayer) entity).inventory;
            // The player inventory includes the four equipped armor slots.
            for (int i = 0; i < inventory.getSizeInventory(); i++)
            {
                dischargeItem(inventory.getStackInSlot(i), entity);
            }
        }
        else if (entity instanceof EntityLivingBase)
        {
            EntityLivingBase living = (EntityLivingBase) entity;
            for (int slot = 0; slot <= 4; slot++)
            {
                dischargeItem(living.getEquipmentInSlot(slot), entity);
            }
        }
        else if (entity instanceof EntityItem)
        {
            EntityItem dropped = (EntityItem) entity;
            ItemStack stack = dropped.getEntityItem();
            if (dischargeItem(stack, entity))
            {
                dropped.setEntityItemStack(stack);
            }
        }
    }

    private boolean dischargeItem(ItemStack stack, Entity owner)
    {
        if (stack == null)
        {
            return false;
        }
        Item item = stack.getItem();
        try
        {
            if (item instanceof IEMPItem)
            {
                ((IEMPItem) item).onEMP(stack, owner, this);
            }
            else if (item instanceof IEnergizedItem)
            {
                IEnergizedItem energized = (IEnergizedItem) item;
                if (energized.getEnergy(stack) <= 0)
                {
                    return false;
                }
                energized.setEnergy(stack, 0);
            }
            else if (MekanismUtils.useRF() && item instanceof IEnergyContainerItem)
            {
                IEnergyContainerItem container = (IEnergyContainerItem) item;
                container.extractEnergy(stack, container.getEnergyStored(stack), false);
            }
            else if (MekanismUtils.useIC2() && item instanceof ISpecialElectricItem)
            {
                ISpecialElectricItem electric = (ISpecialElectricItem) item;
                electric.getManager(stack).discharge(stack, electric.getMaxCharge(stack), 0, true, false, false);
            }
            else
            {
                return false;
            }
            return true;
        }
        catch (Exception ignored)
        {
            // A third-party item's discharge hook must not interrupt the rest of the pulse.
            return false;
        }
    }

    private void dischargeTile(TileEntity tile)
    {
        try
        {
            if (tile instanceof IStrictEnergyStorage)
            {
                ((IStrictEnergyStorage) tile).setEnergy(0);
            }
            else if (MekanismUtils.useIC2() && tile instanceof IEnergyStorage)
            {
                ((IEnergyStorage) tile).setStored(0);
            }
            else if (MekanismUtils.useRF() && tile instanceof IEnergyHandler)
            {
                ((IEnergyHandler) tile).extractEnergy(ForgeDirection.UNKNOWN, Integer.MAX_VALUE, false);
            }
        }
        catch (Exception ignored)
        {
            // Some third-party energy handlers only accept requests on specific sides.
        }
    }

    @Override
    public long getEnergy()
    {
        return 3000;
    }
}
