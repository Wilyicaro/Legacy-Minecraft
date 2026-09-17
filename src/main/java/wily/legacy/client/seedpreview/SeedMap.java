package wily.legacy.client.seedpreview;

import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.densityfunction.DensityBufferPool;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;

public record SeedMap(int chunkX, int chunkZ, List<Holder<Biome>> biomes, int[] heights, List<SeedMapMarker> markers) {
    public static final int VIEW_SIZE = 128;
    public static final int PADDING = 32;
    public static final int SIZE = VIEW_SIZE + PADDING * 2;
    public static final int BLOCKS_PER_PIXEL = 16;
    public static final int MAX_CENTER = (int) WorldBorder.MAX_CENTER_COORDINATE / BLOCKS_PER_PIXEL - VIEW_SIZE / 2;
    public static final int MAX_SAMPLE_CENTER = MAX_CENTER - PADDING;

    public SeedMap {
        if (biomes.size() != SIZE * SIZE) throw new IllegalArgumentException("Biome count must match the map size");
        if (heights.length != SIZE * SIZE) throw new IllegalArgumentException("Height count must match the map size");
        biomes = List.copyOf(biomes);
        markers = List.copyOf(markers);
    }

    public static SeedMap generate(WorldCreationContext context, RandomState random, int chunkX, int chunkZ, SeedMap previous, BooleanSupplier cancelled) {
        checkCancelled(cancelled);
        if (previous != null && previous.chunkX == chunkX && previous.chunkZ == chunkZ) return previous;
        LevelStem dimension = context.selectedDimensions().bake(context.datapackDimensions()).dimensions().getValueOrThrow(LevelStem.OVERWORLD);
        ChunkGenerator generator = dimension.generator();
        int[] heights = new int[SIZE * SIZE];
        if (generator.getBiomeSource() instanceof FixedBiomeSource fixed && !(generator instanceof NoiseBasedChunkGenerator)) {
            return new SeedMap(chunkX, chunkZ, Collections.nCopies(SIZE * SIZE, fixed.getNoiseBiome(0, 0, 0)), heights, List.of());
        }
        if (!(generator instanceof NoiseBasedChunkGenerator)) {
            throw new UnsupportedOperationException("Unsupported preview generator: " + generator.getClass().getName());
        }
        long seed = context.options().seed();
        DensityBufferPool bufferPool = random.acquireDensityBufferPool();
        DensitySampler.Bound boundSampler = random.getSampler(random.surfaceSystem().preliminarySurfaceFunction()).bind(SamplerContext.builder().enableCaches().useBufferArena(bufferPool).build());
        BiomeResolver biomeResolver = generator.getBiomeSource().createCachingResolver(random);
        BiomeManager biomes = new BiomeManager((x, y, z) -> biomeResolver.getNoiseBiome(x, y, z), BiomeManager.obfuscateSeed(seed));
        int minY = dimension.type().value().minY();
        int maxY = minY + dimension.type().value().height() - 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        List<Holder<Biome>> samples = new ArrayList<>(SIZE * SIZE);
        int offsetX = previous == null ? SIZE : chunkX - previous.chunkX;
        int offsetZ = previous == null ? SIZE : chunkZ - previous.chunkZ;
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                checkCancelled(cancelled);
                int oldX = x + offsetX;
                int oldZ = z + offsetZ;
                if (previous != null && oldX >= 0 && oldX < SIZE && oldZ >= 0 && oldZ < SIZE) {
                    samples.add(previous.biomes.get(oldZ * SIZE + oldX));
                    heights[z * SIZE + x] = previous.heights[oldZ * SIZE + oldX];
                    continue;
                }
                int blockX = blockCoordinate(chunkX, x);
                int blockZ = blockCoordinate(chunkZ, z);
                int surface = Mth.floor(boundSampler.sampleValue(blockX, 0, blockZ));
                surface = Mth.clamp(Math.max(generator.getSeaLevel() - 1, surface), minY, maxY);
                samples.add(biomes.getBiome(pos.set(blockX, surface, blockZ)));
                heights[z * SIZE + x] = surface;
            }
        }
        random.releaseDensityBufferPool(bufferPool);
        return new SeedMap(chunkX, chunkZ, samples, heights, List.of());
    }

    static void checkCancelled(BooleanSupplier cancelled) {
        if (cancelled.getAsBoolean()) throw new CancellationException();
    }

    public boolean contains(ChunkPos chunk) {
        int x = chunk.x() - chunkX + SIZE / 2;
        int z = chunk.z() - chunkZ + SIZE / 2;
        return x >= 0 && z >= 0 && x < SIZE && z < SIZE;
    }

    public Holder<Biome> biomeAt(ChunkPos chunk) {
        return biomes.get((chunk.z() - chunkZ + SIZE / 2) * SIZE + chunk.x() - chunkX + SIZE / 2);
    }

    public int heightAt(int x, int z) {
        return heights[Mth.clamp(z, 0, SIZE - 1) * SIZE + Mth.clamp(x, 0, SIZE - 1)];
    }

    public static int blockCoordinate(int chunk, int pixel) {
        return (chunk + pixel - SIZE / 2) * BLOCKS_PER_PIXEL + BLOCKS_PER_PIXEL / 2;
    }
}
