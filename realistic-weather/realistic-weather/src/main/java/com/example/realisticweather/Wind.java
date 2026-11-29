package com.example.realisticweather;

import net.minecraft.world.phys.Vec3;

/** Wind is a pure function of game time, so server and client agree with no networking. */
public final class Wind {
    private Wind() {}

    /** Horizontal wind vector; length is strength in 0..1. */
    public static Vec3 at(long time) {
        double angle = Math.PI * 2 * (0.5 * Math.sin(time / 18000.0)
                + 0.3 * Math.sin(time / 7300.0 + 1.7)
                + 0.2 * Math.sin(time / 2900.0 + 4.1));
        double strength = 0.55 + 0.35 * Math.sin(time / 9500.0 + 0.6)
                + 0.10 * Math.sin(time / 1700.0 + 2.2);
        strength = Math.max(0.0, Math.min(1.0, strength));
        return new Vec3(Math.cos(angle) * strength, 0, Math.sin(angle) * strength);
    }

    public static String compass(Vec3 wind) {
        // direction the wind blows TOWARD -> report where it comes FROM
        double deg = Math.toDegrees(Math.atan2(-wind.x, wind.z)) + 180.0; // 0 = from north (-z)
        String[] names = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        return names[(int) Math.floorMod(Math.round(deg / 45.0), 8L)];
    }
}
