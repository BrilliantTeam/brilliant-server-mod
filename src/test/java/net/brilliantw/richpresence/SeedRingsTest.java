package net.brilliantw.richpresence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import org.junit.jupiter.api.Test;

class SeedRingsTest {
	private static void collect(Identifier tag, Set<String> out) throws Exception {
		try (InputStream in = BiomeTags.class.getResourceAsStream("/data/" + tag.getNamespace() + "/tags/worldgen/biome/" + tag.getPath() + ".json")) {
			for (JsonElement value : JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("values")) {
				String id = value.getAsString();
				if (id.startsWith("#")) {
					collect(Identifier.parse(id.substring(1)), out);
				} else {
					out.add(id);
				}
			}
		}
	}

	private static void bindVanillaTags() throws Exception {
		HolderLookup.RegistryLookup<Biome> biomes = SeedWorld.lookup().lookupOrThrow(Registries.BIOME);
		Map<String, List<TagKey<Biome>>> tags = new HashMap<>();
		for (Field field : BiomeTags.class.getFields()) {
			@SuppressWarnings("unchecked")
			TagKey<Biome> tag = (TagKey<Biome>) field.get(null);
			Set<String> ids = new HashSet<>();
			collect(tag.location(), ids);
			ids.forEach(id -> tags.computeIfAbsent(id, key -> new ArrayList<>()).add(tag));
		}
		biomes.listElements().forEach(ref -> SeedWorld.bindTags(ref, tags.getOrDefault(ref.key().identifier().toString(), List.of())));
	}

	@Test
	void matchesVanillaStrongholds() throws Exception {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		bindVanillaTags();
		Field field = SeedWorld.class.getDeclaredField("state");
		field.setAccessible(true);
		Method vanilla = ChunkGeneratorStructureState.class.getDeclaredMethod("generateRingPositions", Holder.class, ConcentricRingsStructurePlacement.class);
		vanilla.setAccessible(true);
		int checked = 0;
		for (long seed : new long[] { 0L, 123456789L, -4172144997902289642L }) {
			SeedWorld world = new SeedWorld(seed, "minecraft:overworld");
			ChunkGeneratorStructureState state = (ChunkGeneratorStructureState) field.get(world);
			for (Holder<StructureSet> set : state.possibleStructureSets()) {
				if (set.value().placement() instanceof ConcentricRingsStructurePlacement placement) {
					List<ChunkPos> rings = world.rings(placement);
					assertEquals(((CompletableFuture<?>) vanilla.invoke(state, set, placement)).join(), rings);
					assertEquals(128, rings.size());
					checked++;
				}
			}
		}
		assertEquals(3, checked);
	}
}
