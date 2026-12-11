package defense.common.world;

import java.util.Random;

import cpw.mods.fml.common.IWorldGenerator;
import defense.common.DefenseTechBlocks;
import defense.common.Settings;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.feature.WorldGenMinable;

public class SulfurOreGenerator implements IWorldGenerator
{
    private final WorldGenMinable vein = new WorldGenMinable(DefenseTechBlocks.oreSulfur, 0, 6, Blocks.stone);

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator, IChunkProvider chunkProvider)
    {
        if (!Settings.GENERATE_SULFUR || world.provider.dimensionId != 0)
        {
            return;
        }

        // Forge starts each mod's generator at the same chunk seed.
        random.setSeed(random.nextLong() ^ 0x53554C465552L);
        for (int attempt = 0; attempt < 2; attempt++)
        {
            int x = chunkX * 16 + random.nextInt(16);
            int y = 5 + random.nextInt(44);
            int z = chunkZ * 16 + random.nextInt(16);
            vein.generate(world, random, x, y, z);
        }
    }
}
