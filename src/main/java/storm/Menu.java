package storm;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.*;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class Menu extends Screen {
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("stormdlc/menu");
    private static final String[] BUILT = {"Закат", "Туманное поле", "Облака"};
    private static final String[] TIPS = {"Одиночная игра", "Сетевая игра", "Настройки", "Выйти"};
    // значки 7x7
    private static final int[][] ICONS = {{28,28,28,8,62,127,127}, {28,42,73,127,73,42,28}, {42,62,99,34,99,62,42}, {8,42,73,73,65,34,28}};
    private static boolean unlocked;
    private static final Map<Path, int[]> SIZES = new HashMap<>();
    private float anim = unlocked ? 1 : 0;
    private long last = System.currentTimeMillis();
    private List<Path> files = List.of();

    public Menu() { super(Text.literal("stormDLC")); }

    @Override
    protected void init() {
        try {
            Files.createDirectories(DIR);
            try (var s = Files.list(DIR)) {
                files = s.filter(f -> f.toString().toLowerCase().matches(".*\\.(png|jpg|jpeg)")).sorted().limit(20).toList();
            }
        } catch (Exception e) { files = List.of(); }
    }

    private int bg() { return (int) Storm.val("MainMenu", "Background") % (BUILT.length + files.size()); }

    private Identifier id(int i) { return Identifier.of("stormdlc", "menu" + i); }

    /** Картинка пользователя из папки: заполняет экран с обрезкой по краям. */
    private boolean picture(DrawContext c, int i, float px, float py) {
        Path f = files.get(i);
        int[] size = SIZES.computeIfAbsent(f, path -> {
            try {
                var img = javax.imageio.ImageIO.read(path.toFile());
                var out = new ByteArrayOutputStream();
                javax.imageio.ImageIO.write(img, "png", out);
                var nat = NativeImage.read(new ByteArrayInputStream(out.toByteArray()));
                client.getTextureManager().registerTexture(id(i), new NativeImageBackedTexture(nat));
                return new int[]{nat.getWidth(), nat.getHeight()};
            } catch (Exception e) { return new int[]{0, 0}; }
        });
        if (size[0] == 0) return false;
        float k = Math.max((float) width / size[0], (float) height / size[1]) * 1.04f;
        int w = (int) (size[0] * k), h = (int) (size[1] * k);
        c.drawTexture(RenderLayer::getGuiTextured, id(i), (int) ((width - w) / 2 - px * 10), (int) ((height - h) / 2 - py * 8), 0, 0, w, h, w, h);
        return true;
    }

    private void scene(DrawContext c, int n, float px, float py) {
        long now = System.currentTimeMillis();
        int horizon = height * 2 / 3;
        if (n == 0) {
            c.fillGradient(0, 0, width, horizon / 2, 0xFF3B2A6B, 0xFFD9567A);
            c.fillGradient(0, horizon / 2, width, horizon, 0xFFD9567A, 0xFFFFC15A);
            c.fillGradient(0, horizon, width, height, 0xFFE8874A, 0xFF2A1B45);
            int sx = (int) (width * 0.68 - px * 8), sy = horizon - height / 5;
            for (int g = 4; g > 0; g--) c.fill(sx - 10 - g * 6, sy - 10 - g * 6, sx + 10 + g * 6, sy + 10 + g * 6, 0x18FFE9A0);
            c.fill(sx - 12, sy - 12, sx + 12, sy + 12, 0xFFFFF2B0);
            for (int layer = 0; layer < 2; layer++)
                for (int x = 0; x < width; x += 4) {
                    double v = Sky.noise((x + px * (8 + layer * 14)) / (60.0 - layer * 20), layer * 9);
                    int top = horizon - (int) (v * height * (0.34 - layer * 0.18)) - 4;
                    if (layer == 0 && Math.abs(x - sx) < 50) top = horizon - 8;
                    c.fill(x, top, x + 4, horizon, layer == 0 ? 0xFF7A3F6E : 0xFF3D2448);
                }
            for (int i = 0; i < 40; i++) {
                int y = horizon + 3 + i * 3, w = 6 + (int) (Sky.noise(i, now / 600.0) * 34);
                if (y < height) c.fill(sx - w, y, sx + w, y + 1, 0x80FFD98A);
            }
        } else if (n == 1) {
            c.fillGradient(0, 0, width, height / 2, 0xFF80868A, 0xFFA2A8A8);
            c.fillGradient(0, height / 2 - 10, width, height, 0xFF6F7A6E, 0xFF0C140E);
            Random r = new Random(3);
            for (int i = 0; i < 700; i++) {
                double d = i / 700.0;
                int x = r.nextInt(width + 40) - 20, y = height / 2 + (int) (d * height / 2) + r.nextInt(12);
                int len = 8 + (int) (d * 34), col = 0xFF000000 | (int) (70 - d * 50) << 16 | (int) (100 - d * 65) << 8 | (int) (70 - d * 50);
                double sway = Math.sin(now / 900.0 + x / 50.0) * 6 * d - px * 12 * d;
                for (int s = 0; s < len; s += 2) {
                    int bx = x + (int) (sway * s * s / (len * len));
                    c.fill(bx, y - s, bx + 1, y - s + 2, col);
                }
            }
        } else {
            for (int x = 0; x < width; x += 5)
                for (int y = 0; y < height; y += 5) {
                    double u = x / 90.0 + now / 30000.0 + px * 0.1, v = y / 55.0 + py * 0.1;
                    double f = Sky.noise(u, v) * 0.55 + Sky.noise(u * 2.3, v * 2.3) * 0.3 + Sky.noise(u * 5, v * 5) * 0.15;
                    int cloud = Sky.mix(0x5E6670, 0xF4F7FA, (f - 0.45) * 3);
                    c.fill(x, y, x + 5, y + 5, Sky.mix(0x4F9BE8, cloud, (f - 0.33) * 7));
                }
            var m = c.getMatrices();
            for (int i = 0; i < 6; i++) {
                m.push();
                m.translate(width * 0.7f, -10, 0);
                m.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(-10 + i * 13 + (float) Math.sin(now / 2000.0 + i) * 3));
                c.fillGradient(-6 - i, 0, 6 + i, height, 0x45FFFFFF, 0x00FFFFFF);
                m.pop();
            }
        }
    }

    private void text(DrawContext c, String s, float x, float y, float scale, int color) {
        var m = c.getMatrices();
        m.push();
        m.translate(x, y, 0);
        m.scale(scale, scale, 1);
        c.drawCenteredTextWithShadow(textRenderer, s, 0, 0, color);
        m.pop();
    }

    private void circle(DrawContext c, int cx, int cy, int r, int col) {
        for (int y = -r; y <= r; y++) {
            int w = (int) Math.sqrt(r * r - y * y);
            c.fill(cx - w, cy + y, cx + w, cy + y + 1, col);
        }
    }

    private int bx(int i) { return width / 2 + (i * 2 - 3) * 21; }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        long now = System.currentTimeMillis();
        anim = Math.min(1, anim + (unlocked ? (now - last) / 600f : 0));
        last = now;
        float e = 1 - (float) Math.pow(1 - anim, 3);
        float px = (mx - width / 2f) / width, py = (my - height / 2f) / height;
        int n = bg();
        if (n < BUILT.length || !picture(c, n - BUILT.length, px, py)) scene(c, Math.min(n, 2), px, py);
        c.fill(0, 0, width, height, (int) (e * 60) << 24);

        float ty = height * 0.42f - e * height * 0.24f;
        var date = LocalDateTime.now();
        text(c, date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("ru"))), width / 2f, ty - 14, 1, -1);
        text(c, date.format(DateTimeFormatter.ofPattern("HH:mm")), width / 2f, ty, 5, -1);
        text(c, "stormDLC", width / 2f, ty + 46, 1.3f, Storm.color(0, 255));

        if (anim == 0) {
            int al = (int) (150 + 100 * Math.sin(now / 500.0));
            text(c, "Нажмите, чтобы разблокировать", width / 2f, height - 30, 1, al << 24 | 0xFFFFFF);
            c.fill(width / 2 - 40, height - 12, width / 2 + 40, height - 10, 0xC0FFFFFF);
        } else {
            int cy = height / 2 + 20 + (int) ((1 - e) * 50), al = (int) (e * 110);
            Hud.box(c, width / 2 - 88, cy - 22, 176, 44, al << 24 | 0x101018);
            for (int i = 0; i < 4; i++) {
                boolean over = Math.hypot(mx - bx(i), my - cy) < 17;
                int y = cy - (over ? 3 : 0);
                circle(c, bx(i), y, over ? 18 : 16, over ? Storm.color(i, (int) (e * 210)) : (int) (e * 120) << 24 | 0xFFFFFF);
                for (int row = 0; row < 7; row++)
                    for (int col = 0; col < 7; col++)
                        if ((ICONS[i][row] & (64 >> col)) != 0)
                            c.fill(bx(i) - 7 + col * 2, y - 7 + row * 2, bx(i) - 5 + col * 2, y - 5 + row * 2, (int) (e * 250 + 5) << 24 | 0xFFFFFF);
                if (over) text(c, TIPS[i], width / 2f, cy + 30, 1, -1);
            }
        }
        String name = n < BUILT.length ? BUILT[n] : files.get(n - BUILT.length).getFileName().toString();
        if (name.length() > 16) name = name.substring(0, 16);
        Hud.box(c, width - 126, 6, 120, 16, 0x80101018);
        text(c, "‹ " + name + " ›", width - 66, 10, 1, -1);
        Hud.box(c, width - 126, 25, 120, 16, 0x80101018);
        text(c, "+ свои фото", width - 66, 29, 1, -1);
        c.drawTextWithShadow(textRenderer, "разработано h9lamage & trilew", 6, height - 12, 0xC0FFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (mx > width - 126 && my < 22) {
            var o = Storm.MODS.get("MainMenu").opts.get(0);
            int total = BUILT.length + files.size();
            o.v = Math.floorMod(bg() + (button == 1 ? -1 : 1), total);
            Storm.save();
            return true;
        }
        if (mx > width - 126 && my < 42) {
            Util.getOperatingSystem().open(DIR.toFile());
            return true;
        }
        if (!unlocked) { unlocked = true; return true; }
        int cy = height / 2 + 20;
        for (int i = 0; i < 4; i++) {
            if (Math.hypot(mx - bx(i), my - cy) >= 18) continue;
            switch (i) {
                case 0 -> client.setScreen(new SelectWorldScreen(this));
                case 1 -> client.setScreen(new MultiplayerScreen(this));
                case 2 -> client.setScreen(new OptionsScreen(this, client.options));
                default -> client.scheduleStop();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
