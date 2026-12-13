package mekanism.common.inventory.container;

import javax.annotation.Nonnull;
import mekanism.common.inventory.slot.SlotEnergy.SlotDischarge;
import mekanism.common.inventory.slot.SlotOutput;
import mekanism.common.tile.TileEntityRotaryCondensentrator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ContainerRotaryCondensentrator extends ContainerMekanism<TileEntityRotaryCondensentrator> {

    public ContainerRotaryCondensentrator(InventoryPlayer inventory, TileEntityRotaryCondensentrator tile) {
        super(tile, inventory);
    }

    @Nonnull
    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int slotID) {
        ItemStack stack = ItemStack.EMPTY;
        Slot currentSlot = inventorySlots.get(slotID);
        if (currentSlot != null && currentSlot.getHasStack()) {
            ItemStack slotStack = currentSlot.getStack();
            stack = slotStack.copy();
            if (slotID < 5) {
                if (!mergeItemStack(slotStack, 5, inventorySlots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                int gasSlot = tileEntity.mode == 0 ? 1 : 0;
                int target = tileEntity.isItemValidForSlot(4, slotStack) ? 4
                      : tileEntity.isItemValidForSlot(gasSlot, slotStack) ? gasSlot
                      : tileEntity.isItemValidForSlot(2, slotStack) ? 2 : -1;
                if (target >= 0) {
                    if (!mergeItemStack(slotStack, target, target + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (slotID < 32 ? !mergeItemStack(slotStack, 32, inventorySlots.size(), false)
                      : !mergeItemStack(slotStack, 5, 32, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (slotStack.getCount() == 0) {
                currentSlot.putStack(ItemStack.EMPTY);
            } else {
                currentSlot.onSlotChanged();
            }
            if (slotStack.getCount() == stack.getCount()) {
                return ItemStack.EMPTY;
            }
            currentSlot.onTake(player, slotStack);
        }
        return stack;
    }

    @Override
    protected void addSlots() {
        addSlotToContainer(inputSlot(0, 5, 25));
        addSlotToContainer(inputSlot(1, 5, 56));
        addSlotToContainer(inputSlot(2, 155, 25));
        addSlotToContainer(new SlotOutput(tileEntity, 3, 155, 56));
        addSlotToContainer(new SlotDischarge(tileEntity, 4, 155, 5));
    }

    private Slot inputSlot(int index, int x, int y) {
        return new Slot(tileEntity, index, x, y) {
            @Override
            public boolean isItemValid(@Nonnull ItemStack stack) {
                return tileEntity.isItemValidForSlot(index, stack);
            }
        };
    }
}
