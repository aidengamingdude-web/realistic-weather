package com.example.realisticweather.client;

import com.example.realisticweather.Wind;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public class RealisticWeatherClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            ClientLevel level = mc.level;
            if (level == null || mc.player == null || mc.isPaused()) return;
            float rain = level.getRainLevel(1.0f);
            if (rain < 0.1f) return;

            Vec3 wind = Wind.at(level.getGameTime());
            RandomSource rng = level.random;
            BlockPos origin = mc.player.blockPosition();

            // wind-blown droplets just above the ground
            int count = (int) (rain * 10);
            for (int i = 0; i < count; i++) {
                BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
                        origin.offset(rng.nextInt(33) - 16, 0, rng.nextInt(33) - 16));
                if (!level.isRainingAt(p)) continue;
                level.addParticle(ParticleTypes.RAIN,
                        p.getX() + rng.nextDouble(), p.getY() + 0.1, p.getZ() + rng.nextDouble(),
                        wind.x * 0.15, 0.02, wind.z * 0.15);
            }

            // low drifting mist in heavy rain
            if (rain > 0.7f && rng.nextFloat() < 0.15f) {
                BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
                        origin.offset(rng.nextInt(41) - 20, 0, rng.nextInt(41) - 20));
                if (level.isRainingAt(p)) {
                    level.addParticle(ParticleTypes.CLOUD,
                            p.getX() + rng.nextDouble(), p.getY() + 0.2, p.getZ() + rng.nextDouble(),
                            wind.x * 0.04, 0.0, wind.z * 0.04);
                }
            }
        });
    }
}
