package net.brilliantw.richpresence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.Test;

class SeedCavesTest {
	@Test
	void findsEveryCaveBiome() throws Exception {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		SeedRingsTest.bindVanillaTags();
		for (long seed : new long[] { 6735418391503558335L, -6728685047486952757L, 6501209781496638490L, -8525183193200900131L }) {
			SeedWorld world = new SeedWorld(seed, "minecraft:overworld");
			List<Holder<Biome>> caves = world.biomes().stream().filter(SeedWorld::caveBiome).toList();
			for (Holder<Biome> cave : caves) {
				BlockPos found = world.nearestCave(cave, 0, 0, 12000, 32);
				assertNotNull(found, SeedWorld.path(cave));
				assertSame(cave, world.biome(found.getX(), found.getY(), found.getZ(), false));
				assertEquals(found.getY(), WorldMaps.bandCenter(Math.floorDiv(found.getY(), WorldMaps.BAND)));
			}
		}
	}
}
