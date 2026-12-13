package mekanism.common.inventory.container;

import mekanism.common.inventory.slot.SlotEnergy.SlotDischarge;
import mekanism.common.inventory.slot.SlotOutput;
import mekanism.common.tile.TileEntityRotaryCondensentrator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ContainerRotaryCondensentrator extends Container
{
	private TileEntityRotaryCondensentrator tileEntity;

	public ContainerRotaryCondensentrator(InventoryPlayer inventory, TileEntityRotaryCondensentrator tentity)
	{
		tileEntity = tentity;
		addSlotToContainer(inputSlot(0, 5, 25));
		addSlotToContainer(inputSlot(1, 5, 56));
		addSlotToContainer(inputSlot(2, 155, 25));
		addSlotToContainer(new SlotOutput(tentity, 3, 155, 56));
		addSlotToContainer(new SlotDischarge(tentity, 4, 155, 5));

		int slotY;

		for(slotY = 0; slotY < 3; slotY++)
		{
			for(int slotX = 0; slotX < 9; slotX++)
			{
				addSlotToContainer(new Slot(inventory, slotX + slotY * 9 + 9, 8 + slotX * 18, 84 + slotY * 18));
			}
		}

		for(slotY = 0; slotY < 9; slotY++)
		{
			addSlotToContainer(new Slot(inventory, slotY, 8 + slotY * 18, 142));
		}

		tileEntity.open(inventory.player);
		tileEntity.openInventory();
	}

	@Override
	public void onContainerClosed(EntityPlayer entityplayer)
	{
		super.onContainerClosed(entityplayer);

		tileEntity.close(entityplayer);
		tileEntity.closeInventory();
	}

	@Override
	public boolean canInteractWith(EntityPlayer entityplayer)
	{
		return tileEntity.isUseableByPlayer(entityplayer);
	}

	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int slotID)
	{
		ItemStack stack = null;
		Slot currentSlot = (Slot)inventorySlots.get(slotID);

		if(currentSlot != null && currentSlot.getHasStack())
		{
			ItemStack slotStack = currentSlot.getStack();
			stack = slotStack.copy();

			if (slotID < 5) {
				if (!mergeItemStack(slotStack, 5, inventorySlots.size(), true)) {
					return null;
				}
			} else {
				int gasSlot = tileEntity.mode == 0 ? 1 : 0;
				int target = tileEntity.isItemValidForSlot(4, slotStack) ? 4
					  : tileEntity.isItemValidForSlot(gasSlot, slotStack) ? gasSlot
					  : tileEntity.isItemValidForSlot(2, slotStack) ? 2 : -1;
				if (target >= 0) {
					if (!mergeItemStack(slotStack, target, target + 1, false)) {
						return null;
					}
				} else if (slotID < 32 ? !mergeItemStack(slotStack, 32, inventorySlots.size(), false)
					  : !mergeItemStack(slotStack, 5, 32, false)) {
					return null;
				}
			}

			if(slotStack.stackSize == 0)
			{
				currentSlot.putStack((ItemStack)null);
			}
			else {
				currentSlot.onSlotChanged();
			}

			if(slotStack.stackSize == stack.stackSize)
			{
				return null;
			}

			currentSlot.onPickupFromSlot(player, slotStack);
		}

		return stack;
	}

	private Slot inputSlot(int index, int x, int y) {
		return new Slot(tileEntity, index, x, y) {
			@Override
			public boolean isItemValid(ItemStack stack) {
				return tileEntity.isItemValidForSlot(index, stack);
			}
		};
	}
}
