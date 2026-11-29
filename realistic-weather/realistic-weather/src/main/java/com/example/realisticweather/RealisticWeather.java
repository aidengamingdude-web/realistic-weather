package com.example.realisticweather;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public class RealisticWeather implements ModInitializer {
    // ---- tweak these ----
    static final double WIND_PUSH = 0.02;           // airborne push per 2 ticks at full storm
    static final int EXTRA_LIGHTNING_CHANCE = 400;  // 1-in-N per player per tick while thundering
    static final int CROP_TICKS_PER_PLAYER = 3;     // bonus random-tick attempts per tick in rain
    static final int CROP_RADIUS = 48;
    static final float COLD_BIOME_TEMP = 0.3f;      // rain chills players in biomes colder than this

    @Override
    public void onInitialize() {
        ServerTickEvents.END_WORLD_TICK.register(RealisticWeather::tickWorld);

        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) ->
                dispatcher.register(Commands.literal("wind").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    Vec3 w = Wind.at(level.getGameTime());
                    String msg = String.format("Wind from the %s at %.0f%% strength%s",
                            Wind.compass(w), w.length() * 100,
                            level.isThundering() ? " (thunderstorm)" : level.isRaining() ? " (rain)" : "");
                    ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                    return 1;
                })));
    }

    private static void tickWorld(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) return;
        float rain = level.getRainLevel(1.0f);
        if (rain < 0.05f) return;
        float thunder = level.getThunderLevel(1.0f);
        Vec3 wind = Wind.at(level.getGameTime());
        var rng = level.random;

        for (ServerPlayer player : level.players()) {
            BlockPos pos = player.blockPosition();
            boolean exposed = level.canSeeSky(pos);

            // 1) Wind shoves airborne, exposed players (jumping, falling, gliding) in storms
            if (exposed && !player.onGround() && !player.isShiftKeyDown()
                    && level.getGameTime() % 2 == 0) {
                double k = WIND_PUSH * wind.length() * (0.4 * rain + 0.6 * thunder);
                player.setDeltaMovement(player.getDeltaMovement().add(wind.x * k, 0, wind.z * k));
                player.hurtMarked = true;
            }

            // 2) Cold rain slowly chills exposed players in cold biomes (never to the damage stage)
            Biome biome = level.getBiome(pos).value();
            if (exposed && biome.hasPrecipitation() && biome.getBaseTemperature() < COLD_BIOME_TEMP) {
                int cap = (int) (player.getTicksRequiredToFreeze() * 0.7);
                if (player.getTicksFrozen() < cap) {
                    // vanilla removes 2/tick outside powder snow, so +3 nets +1
                    player.setTicksFrozen(Math.min(cap, player.getTicksFrozen() + 3));
                }
            }

            // 3) Extra lightning during thunderstorms
            if (thunder > 0.8f && rng.nextInt(EXTRA_LIGHTNING_CHANCE) == 0) {
                BlockPos target = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
                        pos.offset(rng.nextInt(129) - 64, 0, rng.nextInt(129) - 64));
                if (level.hasChunkAt(target)) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                    if (bolt != null) {
                        bolt.moveTo(Vec3.atBottomCenterOf(target));
                        level.addFreshEntity(bolt);
                    }
                }
            }

            // 4) Rain feeds crops: bonus random ticks on crops that are actually rained on
            int tries = Math.round(CROP_TICKS_PER_PLAYER * rain);
            for (int i = 0; i < tries; i++) {
                BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
                        pos.offset(rng.nextInt(CROP_RADIUS * 2 + 1) - CROP_RADIUS, 0,
                                   rng.nextInt(CROP_RADIUS * 2 + 1) - CROP_RADIUS));
                if (!level.hasChunkAt(p) || !level.isRainingAt(p)) continue;
                BlockState state = level.getBlockState(p);
                if (state.getBlock() instanceof CropBlock && state.isRandomlyTicking()) {
                    state.randomTick(level, p, rng);
                }
            }
        }
    }
}
