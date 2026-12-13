package io.github.cwagne17.grizzleheim.realm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.cwagne17.grizzleheim.Grizzleheim;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class HighlandGenerator extends ChunkGenerator {
    private static final Codec<HighlandGenerator> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(HighlandGenerator::getBiomeSource),
            Codec.LONG.fieldOf("landscape_seed").forGetter(g -> g.hills.seed())
    ).apply(instance, HighlandGenerator::new));

    public static void register(IEventBus bus) {
        var generators = DeferredRegister.create(Registries.CHUNK_GENERATOR, Grizzleheim.MOD_ID);
        generators.register("highlands", () -> CODEC);
        generators.register(bus);
    }

    private final Highlands hills;
    final Landmarks landmarks;

    private HighlandGenerator(BiomeSource biomes, long seed) {
        super(biomes);
        hills = new Highlands(seed);
        landmarks = new Landmarks(hills);
    }

    @Override protected Codec<? extends ChunkGenerator> codec() { return CODEC; }
    @Override public int getGenDepth() { return 384; }
    @Override public int getMinY() { return -64; }
    @Override public int getSeaLevel() { return -64; }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState state,
                                                         StructureManager structures, ChunkAccess chunk) {
        var pos = new BlockPos.MutableBlockPos();
        var trees = new Pines(chunk,hills);
        for (int x=chunk.getPos().getMinBlockX(); x<=chunk.getPos().getMaxBlockX(); x++) {
            for (int z=chunk.getPos().getMinBlockZ(); z<=chunk.getPos().getMaxBlockZ(); z++) {
                var column = hills.sample(x,z);
                for (int y=Math.max(getMinY(),column.bottom()); y<=column.high(); y++) {
                    chunk.setBlockState(pos.set(x,y,z),column.state(y,x,z),false);
                }
                if (column.cap()==Blocks.GRASS_BLOCK) trees.understory(x,column.top()+1,z);
            }
        }

        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState state) {
        var column = hills.sample(x,z);
        return (type == Heightmap.Types.OCEAN_FLOOR_WG || type == Heightmap.Types.OCEAN_FLOOR
                ? column.top() : column.high()) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState state) {
        var column = hills.sample(x,z);
        BlockState[] blocks = new BlockState[getGenDepth()];
        for (int i=0; i<blocks.length; i++) blocks[i] = column.state(i+getMinY(),x,z);
        return new NoiseColumn(getMinY(),blocks);
    }

    @Override public void applyCarvers(WorldGenRegion region, long seed, RandomState state, BiomeManager biomes,
                                        StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {}
    @Override public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState state, ChunkAccess chunk) {
        var sites = landmarks.near(region.getSeed(), chunk.getPos().getMinBlockX(), chunk.getPos().getMinBlockZ());
        new Pines(chunk,hills).grow(sites);
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        super.applyBiomeDecoration(level,chunk,structures);
        var pos = chunk.getPos();
        if (Math.abs(pos.getMiddleBlockX())<112 && Math.abs(pos.getMiddleBlockZ())<116) {
            for (var site:Northguard.BUILDINGS)
                if (Math.abs(pos.getMiddleBlockX()-site.x())<=site.w()+16
                        && Math.abs(pos.getMiddleBlockZ()-site.z())<=site.d()+16)
                    new NordicWorks(level,pos,site,hills).build();
            new NordicWorks(level,pos,Northguard.origin(0,0,112),hills).town();
        }
        Chapter c=Chapter.at(pos.getMiddleBlockX(),pos.getMiddleBlockZ());
        if(c!=null) {
            var r=c.region;
            int u=pos.getMiddleBlockX()-r.x(),v=pos.getMiddleBlockZ()-r.z();
            if(Math.abs(u)<90 && v>=-190 && v<=140) {
                new LairWorks(level,pos,c,hills).build(u,v);
                if(Math.abs(u)<23 && Math.abs(v-112)<23)
                    new NordicWorks(level,pos,Northguard.origin(r.x(),r.gateZ(),r.floor()),hills).gateway();
            }
        }
        for (var r:Regions.ACTIVE)
            if (Math.abs(pos.getMiddleBlockX()-r.gateX())<28 && Math.abs(pos.getMiddleBlockZ()-r.gateZ())<28)
                new NordicWorks(level,pos,Northguard.origin(r.gateX(),r.gateZ(),r.floor()),hills).gateway();
        for (var site : landmarks.near(level.getSeed(),pos.getMinBlockX(),pos.getMinBlockZ())) {
            if (Math.abs(pos.getMiddleBlockX()-site.x()) <= site.w()+16
                    && Math.abs(pos.getMiddleBlockZ()-site.z()) <= site.d()+16)
                new NordicWorks(level,pos,site,hills).build();
        }
    }
    @Override public void spawnOriginalMobs(WorldGenRegion region) {
        Northguard.populate(region);
    }
    @Override public void addDebugScreenInfo(List<String> lines, RandomState state, BlockPos pos) {
        lines.add("Highlands " + hills.sample(pos.getX(),pos.getZ()));
    }
}
