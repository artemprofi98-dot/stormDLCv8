package storm;

import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import storm.mixin.OverlayAccessor;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.Heightmap;
import java.util.*;

/** Снег на блоках и ледяные осколки при убийстве. */
class Extra {
    record Shard(Vec3d pos, Vec3d vel, long time, double size, double spin) {}
    static final List<Shard> shards = new ArrayList<>();
    static final Map<BlockPos, BlockState> snow = new HashMap<>();
    static Object snowWorld;
    static int cursor, lastColor = 0xB2FF0000;

    static void shatter(LivingEntity e) {
        e.setInvisible(true);
        Random r = new Random();
        double w = e.getWidth(), h = e.getHeight();
        for (int i = 0; i < Storm.val("KillEffect", "Shards"); i++) {
            Vec3d off = new Vec3d((r.nextDouble() - 0.5) * w, r.nextDouble() * h, (r.nextDouble() - 0.5) * w);
            Vec3d vel = new Vec3d(off.x * 5 + r.nextGaussian() * 0.7, 1 + r.nextDouble() * 2.5, off.z * 5 + r.nextGaussian() * 0.7);
            shards.add(new Shard(e.getPos().add(off), vel, System.currentTimeMillis(), 0.05 + r.nextDouble() * 0.12, r.nextDouble() * 6));
        }
        e.playSound(net.minecraft.sound.SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 2, 0.7f);
    }

    static void shards() {
        long now = System.currentTimeMillis();
        shards.removeIf(s -> now - s.time() > 1500);
        for (Shard s : shards) {
            double t = (now - s.time()) / 1000.0, a = s.spin() + t * 7, z = s.size();
            Vec3d c = s.pos().add(s.vel().multiply(t)).add(0, -4.5 * t * t, 0);
            Vec3d x = new Vec3d(Math.cos(a) * z, Math.sin(a) * z, 0), y = new Vec3d(0, Math.cos(a) * z, Math.sin(a) * z);
            int al = (int) (220 * Math.max(0, 1 - t / 1.5));
            int light = al << 24 | 0xE8FAFF, ice = al << 24 | 0x7FD0FF;
            Visuals.quad(c.add(x), light, c.add(y), ice, c.subtract(x.multiply(0.6)), ice, c.subtract(y.multiply(1.4)), light);
        }
    }

    /** Настоящий снег, но только на клиенте: сервер и другие игроки его не видят. */
    static void snow(MinecraftClient mc) {
        if (mc.world != snowWorld) { snowWorld = mc.world; snow.clear(); cursor = 0; }
        if (mc.world == null || mc.player == null) return;
        if (!Storm.on("SnowWorld")) {
            snow.forEach((p, old) -> {
                if (mc.world.getBlockState(p).isOf(Blocks.SNOW)) mc.world.setBlockState(p, old, 18);
            });
            snow.clear();
            cursor = 0;
            return;
        }
        int rad = (int) Storm.val("SnowWorld", "Radius"), side = rad * 2 + 1;
        BlockPos me = mc.player.getBlockPos();
        for (int i = 0; i < 2500; i++) {
            if (cursor >= side * side) cursor = 0;
            int x = me.getX() - rad + cursor % side, z = me.getZ() - rad + cursor / side;
            cursor++;
            if (!mc.world.getChunkManager().isChunkLoaded(x >> 4, z >> 4)) continue;
            BlockPos p = new BlockPos(x, mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z), z);
            BlockState old = mc.world.getBlockState(p), layer = Blocks.SNOW.getDefaultState();
            if (!(old.isAir() || old.isOf(Blocks.SHORT_GRASS) || old.isOf(Blocks.FERN)) || !layer.canPlaceAt(mc.world, p)) continue;
            snow.put(p, old);
            mc.world.setBlockState(p, layer, 18);
        }
    }

    static void hitColor(MinecraftClient mc) {
        int argb = 0xB2FF0000;
        if (Storm.on("HitColor")) {
            Storm.use("HitColor");
            argb = (int) ((1 - Storm.val("HitColor", "Alpha")) * 255) << 24 | Storm.color(0, 0) & 0xFFFFFF;
            if (Storm.pick > 0) argb = argb & 0xFF000000 | Storm.RGB[Storm.pick];
            else argb = argb & 0xFF000000 | Storm.RGB[1 + (int) Storm.val("ClickGUI", "Theme")];
            Storm.pick = 0;
        }
        if (argb == lastColor) return;
        lastColor = argb;
        var tex = ((OverlayAccessor) mc.gameRenderer.getOverlayTexture()).storm$texture();
        for (int y = 0; y < 8; y++)
            for (int x = 0; x < 16; x++) tex.getImage().setColorArgb(x, y, argb);
        tex.upload();
    }
}
