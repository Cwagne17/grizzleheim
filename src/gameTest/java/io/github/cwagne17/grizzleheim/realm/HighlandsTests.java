package io.github.cwagne17.grizzleheim.realm;

import io.github.cwagne17.grizzleheim.Grizzleheim;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Grizzleheim.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HighlandsTests {
    @GameTest(template = "combat_arena")
    public static void highlandArrival(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(RealmPreview.KEY);
        helper.assertTrue(level != null && level.getChunkSource().getGenerator() instanceof HighlandGenerator,
                "Missing custom dimension or generator");
        level.getChunk(0, 0);
        var feet = new BlockPos(0, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,0,0),0);
        helper.assertTrue(level.getBlockState(feet.below()).blocksMotion() && level.isEmptyBlock(feet)
                && level.isEmptyBlock(feet.above()), "Arrival path obstructed");
        helper.assertTrue(level.isEmptyBlock(feet.atY(-60)), "Island should float above the void");
        helper.succeed();
    }

    @GameTest(template = "combat_arena", timeoutTicks = 400)
    public static void nordicSites(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(RealmPreview.KEY);
        var gen = (HighlandGenerator)level.getChunkSource().getGenerator();
        var land = new Highlands(719);
        var one = new Landmarks(land);
        var two = new Landmarks(land);
        for (long seed : new long[]{42, 87, -505}) {
            var sites = one.near(seed,0,0);
            helper.assertTrue(!sites.isEmpty(), "No initial landmarks for " + seed);
            helper.assertTrue(sites.equals(two.near(seed,0,0)), "Unstable plan");
            for (var site : sites) {
                for (var other : sites) if (site != other)
                    helper.assertTrue(site.distance(other.x(),other.z())>=52*52, "Site overlap");
                for (int x=-site.w();x<=site.w();x++) for (int z=-site.d();z<=site.d();z++) {
                    var col=land.sample(site.x()+x,site.z()+z);
                    if (site.kind()==Landmarks.Kind.BRIDGE && Math.abs(z)<site.d()) continue;
                    helper.assertTrue(col.water()==Highlands.VOID && Math.abs(col.top()-site.y())<=7,
                            "Unsafe support at "+site);
                }
            }
        }
        helper.assertTrue(!one.near(42,0,0).equals(one.near(87,0,0)), "Seed ignored");
        for (var kind : Landmarks.Kind.values()) {
            var s = gen.landmarks.nearest(level.getSeed(),kind,0,0);
            helper.assertTrue(s!=null,"Missing site "+kind);
            var anchor = new BlockPos(s.x(),s.y(),s.z());
            var expected = switch (kind) {
                case CABIN, HALL -> Blocks.SPRUCE_DOOR;
                case TOWER -> Blocks.LADDER;
                case BRIDGE -> Blocks.SPRUCE_PLANKS;
                case RUIN -> Blocks.LODESTONE;
            };
            var mark = switch (kind) {
                case CABIN, HALL -> anchor.south(s.d()).above();
                case TOWER -> anchor.above();
                case RUIN -> anchor.north().above();
                case BRIDGE -> anchor;
            };
            helper.assertTrue(level.getBlockState(mark).is(expected),"Missing "+expected+" at "+mark);
            if (kind==Landmarks.Kind.CABIN || kind==Landmarks.Kind.HALL) {
                helper.assertTrue(level.getBlockState(mark.above()).is(Blocks.SPRUCE_DOOR)
                        && level.getBlockState(mark.below()).blocksMotion(), "Incomplete doorway at "+mark);
                helper.assertTrue(level.getBlockState(anchor.north(s.d()-2).above(2)).is(Blocks.CAMPFIRE),
                        "Missing hearth across lodge footprint");
            }
            if (kind==Landmarks.Kind.TOWER) {
                for (int y=1;y<=12;y++) helper.assertTrue(level.getBlockState(anchor.above(y)).is(Blocks.LADDER),
                        "Interrupted tower ladder at "+y);
            }
            if (kind==Landmarks.Kind.BRIDGE) for (int i=-s.d()-4;i<=s.d()+4;i++) {
                var deck=anchor.south(i);
                helper.assertTrue(level.getBlockState(deck).blocksMotion() && level.isEmptyBlock(deck.above())
                        && level.isEmptyBlock(deck.above(2)), "Obstructed deck at "+deck);
            }
        }
        helper.succeed();
    }

    @GameTest(template="combat_arena",timeoutTicks=600)
    public static void regionalRoutes(GameTestHelper helper) {
        var level=helper.getLevel().getServer().getLevel(RealmPreview.KEY);
        var land=new Highlands(719);
        for(var c:Chapter.values()) {
            var r=c.region;
            helper.assertTrue(Regions.at(r.x(),r.z())==r,"Unregistered chapter");
            for(var other:Chapter.values()) if(c!=other)
                helper.assertTrue(Math.hypot(r.x()-other.region.x(),r.z()-other.region.z())>1400,"Overlapping regions");
            helper.assertTrue(land.sample(r.x(),r.gateZ()).top()==r.floor(),"Arrival grade");
        }
        for(int x=850;x<3700;x+=16)
            helper.assertTrue(land.sample(x,0).top()==Highlands.VOID,"Land in separation band");
        for(int x=-560;x<=560;x++) {
            int z=(int)Math.round(Highlands.river(x));
            var c=land.sample(x,z);
            helper.assertTrue(c.water()==110 && c.top()<110,"Dry channel "+x);
            for(int i=-22;i<=22;i++)
                helper.assertTrue(Math.abs(land.sample(x,z+i).top()-land.sample(x,z+i+1).top())<=2,
                        "River ledge "+x+" "+(z+i));
        }
        for(int x=-310;x<=250;x++)
            helper.assertTrue(land.sample(x,(int)Math.round(Highlands.track(x))).trail(),"Broken trail "+x);
        for(var site:Northguard.BUILDINGS)
            for(int i=-site.w();i<=site.w();i++) for(int j=-site.d();j<=site.d();j++) {
                var col=land.sample(site.x()+i,site.z()+j);
                helper.assertTrue(col.top()==site.y() && col.water()==Highlands.VOID,"Bad footing "+site);
            }
        helper.assertTrue(Northguard.BUILDINGS.stream().filter(s->s.w()==13).count()==1,"Hall count");
        var player=new net.minecraftforge.common.util.FakePlayer(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Traveler")) {
            @Override public void teleportTo(net.minecraft.server.level.ServerLevel target,double x,double y,
                                             double z,float yaw,float pitch) {
                moveTo(x,y,z,yaw,pitch);
            }
        };
        for(var r:Regions.ACTIVE) {
            var gate=new BlockPos(r.gateX(),r.floor(),r.gateZ());
            level.getChunkAt(gate);
            player.moveTo(gate.getX()+.5,gate.getY()+1,gate.getZ()+.5,0,0);
            helper.assertTrue(Gateways.travel(player),"Gateway refused "+r.id());
            var target=Regions.at(player.getBlockX(),player.getBlockZ());
            helper.assertTrue(target.id().equals(r.route()) && player.blockPosition().equals(Gateways.landing(level,target))
                    && player.isOnPortalCooldown(),"Incorrect landing");
            player.setPortalCooldown(0);
        }
        helper.succeed();
    }

    @GameTest(template="combat_arena", timeoutTicks=400)
    public static void forestAndSentinels(GameTestHelper helper) {
        var level=helper.getLevel().getServer().getLevel(RealmPreview.KEY);
        var land=new Highlands(719);
        int logs=0;
        for(int x=112;x<144;x++) for(int z=-64;z<-32;z++) {
            int ground=land.sample(x,z).top();
            for(int y=ground+1;y<=ground+36;y++) {
                var pos=new BlockPos(x,y,z);
                if(level.getBlockState(pos).is(Blocks.SPRUCE_LOG)) {
                    logs++;
                    var above=level.getBlockState(pos.above());
                    helper.assertTrue(above.is(Blocks.SPRUCE_LOG) || above.is(Blocks.SPRUCE_LEAVES),
                            "Bare trunk tip at "+pos);
                }
            }
        }
        helper.assertTrue(logs>20,"Expected forest sample");
        for(int i=-1;i<=0;i++) level.setChunkForced(i,3,true);
        helper.runAfterDelay(30,()->{
            for(int repeat=0;repeat<3;repeat++)
                for(int i=-1;i<=0;i++) level.getChunk(i,3);
            var sentries=level.getEntitiesOfClass(io.github.cwagne17.grizzleheim.entity.BearGuard.class,
                    new net.minecraft.world.phys.AABB(-16,112,48,16,130,64));
            for(int i=-1;i<=0;i++) level.setChunkForced(i,3,false);
            helper.assertTrue(sentries.size()==4 && sentries.stream().allMatch(g->g.isPersistenceRequired()),
                    "Expected two tower and two entrance sentries, got "+sentries.size());
            helper.succeed();
        });
    }

    @GameTest(template="combat_arena",timeoutTicks=1500)
    public static void regionalStructures(GameTestHelper h) {
        var level=h.getLevel().getServer().getLevel(RealmPreview.KEY);
        for(var c:Chapter.values()) {
            var pad=c.pad();
            h.assertTrue(level.getBlockState(pad).is(Blocks.LODESTONE),"Missing seal "+c);
            h.assertTrue(Gateways.landing(level,c.region)!=null,"Unsafe arrival "+c);
            for(int z=110;z>=-129;z--) {
                int x=(int)Math.round(Highlands.bend(z));
                if(z<=-88 && z>=-95 && c==Chapter.SAVARSTAAD_PASS) x=4;
                var feet=c.pos(x,z);
                h.assertTrue(level.getBlockState(feet.below()).blocksMotion(),"Missing floor "+c+" "+feet);
                h.assertTrue(!level.getBlockState(feet).blocksMotion() && !level.getBlockState(feet.above()).blocksMotion(),
                        "Blocked path "+c+" "+feet+" "+level.getBlockState(feet));
            }
        }
        h.succeed();
    }

    @GameTest(template="combat_arena")
    public static void championPosts(GameTestHelper h) {
        var level=h.getLevel();
        var pop=new Population(new net.minecraft.nbt.CompoundTag());
        for(var c:Chapter.values()) {
            var pos=c.pos(0,-129);
            pop.defer(pos,Long.MAX_VALUE);
            h.assertTrue(!pop.ready(pos,10000),"duplicate reservation");
            pop.defer(pos,1200);
            var saved=new Population(pop.save(new net.minecraft.nbt.CompoundTag()));
            h.assertTrue(!saved.ready(pos,1199) && saved.ready(pos,1200),"cooldown boundary");
            var actor=io.github.cwagne17.grizzleheim.entity.ModEntities.FOLK.get(c.champion).get().create(level);
            float height=actor.getBbHeight();
            actor.role(c.ordinal()+1);
            h.assertTrue(actor.getBbHeight()>height && actor.allegiance().hostile(),"champion scale or faction");
            var tag=actor.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            actor.role(-2);
            h.assertTrue(actor.allegiance().friendly(),"resident faction");
            actor.load(tag);
            h.assertTrue(actor.role()==c.ordinal()+1,"lost champion role");
            h.assertTrue(Rewards.ALL.get(c).seal.isPresent() && Rewards.ALL.get(c).mark.isPresent(),"missing rewards");
        }
        h.succeed();
    }
}
