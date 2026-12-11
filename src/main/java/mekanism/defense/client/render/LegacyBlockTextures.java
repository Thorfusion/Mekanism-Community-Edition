package defense.client.render;

import java.util.List;

import defense.common.Reference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.util.ResourceLocation;

/** Legacy packs may provide one texture per tier instead of one per explosive face. */
public final class LegacyBlockTextures
{
    private LegacyBlockTextures() {}

    public static String select(String face, String tier)
    {
        ResourcePackRepository packs = Minecraft.getMinecraft().getResourcePackRepository();
        ResourceLocation faceTexture = new ResourceLocation(Reference.DOMAIN, Reference.BLOCK_PATH + face + ".png");
        ResourceLocation tierTexture = new ResourceLocation(Reference.DOMAIN, Reference.BLOCK_PATH + tier + ".png");
        List<ResourcePackRepository.Entry> selected = packs.getRepositoryEntries();
        // A server pack has priority, followed by selected packs from highest to lowest.
        for (int i = selected.size(); i >= 0; i--)
        {
            IResourcePack pack = i == selected.size() ? packs.func_148530_e() : selected.get(i).getResourcePack();
            if (pack != null)
            {
                if (pack.resourceExists(faceTexture)) return face;
                if (pack.resourceExists(tierTexture)) return tier;
            }
        }
        return face;
    }
}
