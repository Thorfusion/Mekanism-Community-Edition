package mekanism.ultimate.api;

import java.util.Objects;
import javax.annotation.Nullable;
import mekanism.ultimate.api.chemical.IChemicalHandlerCE;
import mekanism.ultimate.api.chemical.IChemicalStackCE;
import mekanism.ultimate.api.chemical.IChemicalTypeCE;
import mekanism.ultimate.api.chemical.IChemicalTypeResolverCE;
import mekanism.ultimate.api.recipe.IPigmentRecipes;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Ultimate's live chemical and pigment services. Use during post-initialization
 * on both sides, before any worlds load. Do not bundle the API in an add-on.
 */
public abstract class UltimateAPI implements IChemicalTypeResolverCE {
    private static volatile UltimateAPI instance;

    /** Called by Ultimate once its built-in recipes are available. */
    public static synchronized void install(UltimateAPI service) {
        if (instance != null && instance != service) {
            throw new IllegalStateException("Ultimate API already installed");
        }
        instance = Objects.requireNonNull(service, "service");
    }

    public static UltimateAPI get() {
        if (instance == null) {
            throw new IllegalStateException("Wait for Ultimate initialization before using its API");
        }
        return instance;
    }

    /**
     * Register a stable, immutable type. Use a unique modid:name for saved data.
     * Register gases with GasRegistry and look them up through resolve instead.
     */
    public abstract <T extends IChemicalTypeCE> T register(T type);

    /** Construct an immutable stack using the registered identity. */
    public abstract IChemicalStackCE stack(IChemicalTypeCE type, long amount);

    /** Find a live handler for a single portable container, or null if unavailable. */
    @Nullable
    public abstract IChemicalHandlerCE itemHandler(ItemStack stack);

    /** Look up a loaded tile without loading chunks. Use the connected face for automation. */
    @Nullable
    public abstract IChemicalHandlerCE tileHandler(TileEntity tile, @Nullable ForgeDirection side);

    public abstract IPigmentRecipes pigments();
}
