package mekanism.mekasuit.common.integration;

import cpw.mods.fml.common.Optional;
import ganymedes01.etfuturum.ModEnchantments;
import mekanism.mekasuit.api.gear.ModuleData;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/** Et Futurum's living update reads its registered enchantment from the worn boots. */
public final class EtFuturumFrostWalkerCompat
{
    private static final String GRANT = "MekaSuitFrostWalker";
    private static Enchantment frostWalker;

    private EtFuturumFrostWalkerCompat()
    {
    }

    @Optional.Method(modid = "etfuturum")
    public static void init()
    {
        frostWalker = ModEnchantments.frostWalker;
    }

    public static boolean isAvailable()
    {
        return frostWalker != null;
    }

    public static void synchronize(ItemStack boots, ModuleData module)
    {
        int id = isAvailable() ? frostWalker.effectId : -1;
        int level = id >= 0 && module != null && module.isEnabled() ? module.getInstalledCount() : 0;
        NBTTagCompound tag = boots.getTagCompound();
        boolean hasGrant = tag != null && tag.hasKey(GRANT, 10);
        if (level == 0 && !hasGrant)
        {
            return;
        }
        NBTTagList enchantments = boots.getEnchantmentTagList();
        if (hasGrant)
        {
            NBTTagCompound grant = tag.getCompoundTag(GRANT);
            short original = grant.getShort("original");
            if (grant.getShort("lvl") > 0)
            {
                if (updateGrant(boots, enchantments, grant, id, level))
                {
                    return;
                }
                if (id < 0 && original > 0)
                {
                    // Retain the player's own level until Frost Walker is registered again.
                    grant.setShort("lvl", (short)0);
                    return;
                }
            }
            else if (id < 0)
            {
                return;
            }
            if (original > 0)
            {
                int entry = findEnchantment(enchantments, id, false);
                if (entry < 0)
                {
                    boots.addEnchantment(frostWalker, original);
                    enchantments = boots.getEnchantmentTagList();
                }
                else
                {
                    NBTTagCompound existing = enchantments.getCompoundTagAt(entry);
                    existing.setShort("lvl", (short)Math.max(existing.getShort("lvl"), original));
                }
            }
            tag.removeTag(GRANT);
        }
        if (level == 0)
        {
            return;
        }
        int index = findEnchantment(enchantments, id, false);
        NBTTagCompound entry;
        short original = 0;
        if (index < 0)
        {
            boots.addEnchantment(frostWalker, level);
            enchantments = boots.getEnchantmentTagList();
            entry = enchantments.getCompoundTagAt(enchantments.tagCount() - 1);
        }
        else
        {
            entry = enchantments.getCompoundTagAt(index);
            original = entry.getShort("lvl");
            if (original >= level)
            {
                return;
            }
            entry.setShort("lvl", (short)level);
        }
        // The marker distinguishes our entry if another enchantment takes the old ID.
        entry.setBoolean(GRANT, true);
        NBTTagCompound grant = new NBTTagCompound();
        grant.setShort("id", (short)id);
        grant.setShort("lvl", (short)level);
        grant.setShort("original", original);
        boots.setTagInfo(GRANT, grant);
    }

    /** Updates an active grant and returns true when the current enchantment already matches. */
    private static boolean updateGrant(ItemStack boots, NBTTagList enchantments, NBTTagCompound grant, int id, int level)
    {
        int oldId = grant.getShort("id");
        short applied = grant.getShort("lvl");
        // Anvils rebuild the list and strip entry markers. A reused ID needs positive ownership.
        boolean reassigned = oldId != id && oldId >= 0 && oldId < Enchantment.enchantmentsList.length
              && Enchantment.enchantmentsList[oldId] != null;
        int index = findEnchantment(enchantments, oldId, reassigned);
        if (index < 0)
        {
            return false;
        }
        NBTTagCompound entry = enchantments.getCompoundTagAt(index);
        if (entry.getShort("lvl") != applied)
        {
            entry.removeTag(GRANT);
            return false;
        }
        if (oldId == id && level == applied)
        {
            if (!entry.getBoolean(GRANT))
            {
                entry.setBoolean(GRANT, true);
            }
            return true;
        }
        short original = grant.getShort("original");
        if (oldId == id && original > 0)
        {
            entry.setShort("lvl", original);
            entry.removeTag(GRANT);
        }
        else
        {
            enchantments.removeTag(index);
            if (enchantments.tagCount() == 0)
            {
                boots.getTagCompound().removeTag("ench");
            }
        }
        return false;
    }

    private static int findEnchantment(NBTTagList enchantments, int id, boolean requireMarker)
    {
        for (int i = 0; enchantments != null && i < enchantments.tagCount(); i++)
        {
            NBTTagCompound entry = enchantments.getCompoundTagAt(i);
            if (entry.getShort("id") == id && (!requireMarker || entry.getBoolean(GRANT)))
            {
                return i;
            }
        }
        return -1;
    }
}
