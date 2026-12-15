package mekanism.ultimate.common.content.chemical;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import mekanism.ultimate.api.Action;
import mekanism.ultimate.api.chemical.IChemicalStackCE;
import mekanism.ultimate.api.chemical.IChemicalTypeResolverCE;
import net.minecraft.nbt.NBTTagCompound;

/** Long-backed storage with the stable Creative Chemical Tank semantics. */
public final class TieredChemicalTank extends LongChemicalTank
{
    private final BooleanSupplier canTransfer;
    private boolean creative;

    public TieredChemicalTank(long capacity, boolean creative)
    {
        this(capacity, creative, () -> {});
    }

    public TieredChemicalTank(long capacity, boolean creative, Runnable contentsChanged) {
        this(capacity, creative, contentsChanged, null);
    }

    public TieredChemicalTank(long capacity, boolean creative, Runnable contentsChanged,
          @Nullable IChemicalTypeResolverCE resolver) {
        this(capacity, creative, contentsChanged, resolver, () -> true);
    }

    public TieredChemicalTank(long capacity, boolean creative, Runnable contentsChanged,
          @Nullable IChemicalTypeResolverCE resolver, BooleanSupplier canTransfer) {
        super(capacity, contentsChanged, resolver);
        this.canTransfer = Objects.requireNonNull(canTransfer, "canTransfer");
        this.creative = creative;
    }

    public void configure(long capacity, boolean creative)
    {
        setCapacity(capacity);
        this.creative = creative;
        normalizeCreativeContents();
    }

    public boolean isCreative()
    {
        return creative;
    }

    @Override
    public long insert(IChemicalStackCE stack, Action action)
    {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(action, "action");
        if (!canTransfer.getAsBoolean())
        {
            return 0;
        }
        if (!creative)
        {
            return super.insert(stack, action);
        }
        if (stack.getAmount() < 0)
        {
            throw new IllegalArgumentException(
                  "Chemical amount cannot be negative: " + stack.getAmount());
        }
        IChemicalStackCE stored = getStack();
        if (stack.isEmpty() || stored != null
              && !isSameType(stored.getType(), stack.getType()))
        {
            return 0;
        }
        if (stored == null && super.insert(new ChemicalStackCE(stack.getType(), Long.MAX_VALUE), action) == 0) {
            return 0;
        }
        return stack.getAmount();
    }

    @Nullable
    @Override
    public ChemicalStackCE extract(long amount, Action action)
    {
        Objects.requireNonNull(action, "action");
        if (amount < 0)
        {
            throw new IllegalArgumentException(
                  "Chemical amount cannot be negative: " + amount);
        }
        if (!canTransfer.getAsBoolean())
        {
            return null;
        }
        if (!creative)
        {
            IChemicalStackCE extracted = super.extract(amount, action);
            return extracted == null ? null
                  : new ChemicalStackCE(extracted.getType(),
                        extracted.getAmount());
        }
        IChemicalStackCE stored = getStack();
        if (amount == 0 || stored == null)
        {
            return null;
        }
        return new ChemicalStackCE(stored.getType(),
              Math.min(amount, stored.getAmount()));
    }

    @Override
    public void readFromNBT(NBTTagCompound data,
          IChemicalTypeResolverCE resolver)
    {
        super.readFromNBT(data, resolver);
        normalizeCreativeContents();
    }

    private void normalizeCreativeContents()
    {
        IChemicalStackCE stored = getStack();
        if (creative && stored != null
              && stored.getAmount() != Long.MAX_VALUE)
        {
            clear();
            super.insert(new ChemicalStackCE(stored.getType(),
                  Long.MAX_VALUE), Action.EXECUTE);
        }
    }
}
