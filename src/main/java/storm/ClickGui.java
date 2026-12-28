package storm;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.*;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.List;
import java.util.Random;

public class ClickGui extends Screen {
    private static final Identifier BG = Identifier.of("stormdlc", "background");
    private int imgW, imgH;
    
    public ClickGui() { super(Text.literal("stormDLC")); }

    @Override
    protected void init() {
        var file = FabricLoader.getInstance().getConfigDir().resolve("stormdlc/background.png");
        try {
            Files.createDirectories(file.getParent());
            if (imgW == 0 && Files.exists(file)) try (var in = Files.newInputStream(file)) {
                NativeImage img = NativeImage.read(in);
                imgW = img.getWidth();
                imgH = img.getHeight();
                client.getTextureManager().registerTexture(BG, new NativeImageBackedTexture(img));
            }
        } catch (Exception e) { imgW = 0; }
    }

    private static String cat = "Visual";
    private static Storm.Mod sel;
    private static final String[] CATS = {"Visual", "HUD", "Utility"};
    private int scroll;
    private String typed = "";
    private static final java.nio.file.Path DIR = FabricLoader.getInstance().getConfigDir().resolve("stormdlc/configs");

    private List<String> configs() {
        try (var files = Files.list(DIR)) {
            return files.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(".properties"))
                    .map(n -> n.substring(0, n.length() - 11)).sorted().limit(8).toList();
        } catch (Exception e) { return List.of(); }
    }

    private void saveConfig(String name) {
        try { Files.createDirectories(DIR); } catch (Exception ignored) {}
        Storm.save(DIR.resolve(name + ".properties"));
    }

    @Override
    public boolean charTyped(char ch, int mods) {
        if (cat.equals("Configs") && typed.length() < 20 && (Character.isLetterOrDigit(ch) || ch == '_' || ch == '-')) typed += ch;
        return true;
    }

    private static final int W = 480, H = 270;
    private float k = 1;
    private int px() { return (int) (width / k - W) / 2; }
    private int py() { return (int) (height / k - H) / 2 + 8; }

    private List<Storm.Mod> mods() {
        return Storm.MODS.values().stream().filter(m -> m.cat.equals(cat)).toList();
    }

    private static void round(DrawContext c, int x, int y, int w, int h, int r, int col) {
        for (int i = 0; i < r; i++) {
            int in = r - (int) Math.round(Math.sqrt(r * r - (r - i - 0.5) * (r - i - 0.5)));
            c.fill(x + in, y + i, x + w - in, y + i + 1, col);
            c.fill(x + in, y + h - i - 1, x + w - in, y + h - i, col);
        }
        c.fill(x, y + r, x + w, y + h - r, col);
    }

    private void button(DrawContext c, int x, int y, int w, String text, boolean active, int mx, int my) {
        boolean hover = in(mx, my, x, y, w, 17);
        round(c, x, y, w, 17, 6, active ? Storm.color(0, 150) : hover ? 0x40FFFFFF : 0x20FFFFFF);
        c.drawTextWithShadow(textRenderer, text, x + 7, y + 5, -1);
    }

    private boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(DrawContext c, int rawX, int rawY, float delta) {
        c.fill(0, 0, width, height, 0x70080610);
        if (imgW > 0) {
            int ih = height - 20, iw = ih * imgW / imgH;
            c.drawTexture(RenderLayer::getGuiTextured, BG, width - iw - 10, 20, 0, 0, iw, ih, iw, ih);
        } else if (Storm.val("ClickGUI", "Lightning") == 0) lightning(c);
        k = Math.min(1, Math.min(width / (W + 10f), height / (H + 30f)));
        int mx = (int) (rawX / k), my = (int) (rawY / k), x = px(), y = py();
        c.getMatrices().push();
        c.getMatrices().scale(k, k, 1);
        round(c, x - 1, y - 1, W + 2, H + 2, 15, 0x50FFFFFF);
        round(c, x, y, W, H, 14, 0xE0181420);
        round(c, x + 6, y + 6, 92, H - 12, 10, 0x22FFFFFF);
        c.drawTextWithShadow(textRenderer, "✦ stormDLC", x + 18, y + 16, Storm.color(0, 255));
        for (int i = 0; i < CATS.length; i++) {
            button(c, x + 12, y + 36 + i * 21, 80, CATS[i], CATS[i].equals(cat), mx, my);
        }
        c.drawTextWithShadow(textRenderer, client.getSession().getUsername(), x + 14, y + H - 22, -1);
        c.drawTextWithShadow(textRenderer, "разработано h9lamage & trilew", x + 4, y - 13, Storm.color(3, 255));
        button(c, x + W - 70, y - 19, 70, "Configs", cat.equals("Configs"), mx, my);
        if (cat.equals("Configs")) {
            button(c, x + 108, y + 10, 270, typed.isEmpty() ? "Напиши имя..." : typed + "_", false, mx, my);
            button(c, x + 384, y + 10, 80, "Сохранить", !typed.isEmpty(), mx, my);
            var names = configs();
            for (int i = 0; i < names.size(); i++) {
                int ry = y + 34 + i * 21;
                button(c, x + 108, ry, 176, names.get(i), false, mx, my);
                button(c, x + 288, ry, 70, "Загрузить", false, mx, my);
                button(c, x + 362, ry, 46, "Перез.", false, mx, my);
                button(c, x + 412, ry, 52, "Удалить", false, mx, my);
            }
        } else {
            var list = mods();
            for (int i = scroll; i < Math.min(list.size(), scroll + 16); i++) {
                var m = list.get(i);
                int cx = x + 106 + (i - scroll) % 2 * 106, cy = y + 10 + (i - scroll) / 2 * 32;
                round(c, cx, cy, 102, 28, 8, m == sel ? Storm.color(0, 90) : in(mx, my, cx, cy, 102, 28) ? 0x38FFFFFF : 0x1CFFFFFF);
                c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(m.name, 74), cx + 6, cy + 10, m.on ? -1 : 0xFF9A93A8);
                round(c, cx + 82, cy + 9, 16, 9, 4, m.on ? Storm.color(0, 255) : 0xFF454052);
                round(c, cx + (m.on ? 90 : 83), cy + 10, 7, 7, 3, -1);
            }
            round(c, x + 320, y + 6, 154, H - 12, 10, 0x22FFFFFF);
            if (sel == null) c.drawTextWithShadow(textRenderer, "ПКМ — настройки", x + 330, y + 16, 0xFF9A93A8);
            else {
                c.drawTextWithShadow(textRenderer, sel.name, x + 330, y + 16, Storm.color(1, 255));
                for (int i = 0; i < sel.opts.size(); i++) {
                    var o = sel.opts.get(i);
                    int ry = y + 30 + i * 20;
                    c.drawTextWithShadow(textRenderer, o.name, x + 330, ry + 3, -1);
                    c.drawTextWithShadow(textRenderer, o.text(), x + 464 - textRenderer.getWidth(o.text()), ry + 3, Storm.color(2, 255));
                    round(c, x + 330, ry + 14, 134, 3, 1, 0x40FFFFFF);
                    int fill = o.max > o.min ? (int) (134 * (o.v - o.min) / (o.max - o.min)) : 134;
                    round(c, x + 330, ry + 14, Math.max(3, fill), 3, 1, Storm.color(0, 255));
                }
            }
        }
        c.getMatrices().pop();
    }

    @Override
    public boolean mouseClicked(double rawX, double rawY, int button) {
        double mx = rawX / k, my = rawY / k;
        int x = px(), y = py(), dir = button == 1 ? -1 : 1;
        for (int i = 0; i < CATS.length; i++)
            if (in(mx, my, x + 12, y + 36 + i * 21, 80, 17)) { cat = CATS[i]; scroll = 0; sel = null; return true; }
        if (in(mx, my, x + W - 70, y - 19, 70, 17)) { cat = "Configs"; sel = null; return true; }
        if (cat.equals("Configs")) {
            if (in(mx, my, x + 384, y + 10, 80, 17) && !typed.isEmpty()) { saveConfig(typed); typed = ""; }
            var names = configs();
            for (int i = 0; i < names.size(); i++) {
                int ry = y + 34 + i * 21;
                var file = DIR.resolve(names.get(i) + ".properties");
                if (in(mx, my, x + 288, ry, 70, 17)) { Storm.load(file); Storm.save(); }
                if (in(mx, my, x + 362, ry, 46, 17)) saveConfig(names.get(i));
                if (in(mx, my, x + 412, ry, 52, 17)) try { Files.delete(file); } catch (Exception ignored) {}
            }
            return true;
        }
        var list = mods();
        for (int i = scroll; i < Math.min(list.size(), scroll + 16); i++) {
            if (!in(mx, my, x + 106 + (i - scroll) % 2 * 106, y + 10 + (i - scroll) / 2 * 32, 102, 28)) continue;
            if (button == 1) sel = list.get(i);
            else list.get(i).on = !list.get(i).on;
            Storm.save();
            return true;
        }
        if (sel != null)
            for (int i = 0; i < sel.opts.size(); i++) {
                if (!in(mx, my, x + 330, y + 30 + i * 20, 134, 19)) continue;
                var o = sel.opts.get(i);
                if (o.list != null) o.change(dir);
                else o.v = o.min + Math.round((float) Math.min(1, (mx - x - 330) / 130) * (o.max - o.min) / o.step) * o.step;
                Storm.save();
                return true;
            }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        scroll = Math.max(0, Math.min((mods().size() - 15) / 2 * 2, scroll - (int) Math.signum(v) * 2));
        return true;
    }

    private void lightning(DrawContext c) {
        java.util.Random r = new java.util.Random(System.currentTimeMillis() / 130);
        for (int bolt = 0; bolt < 4; bolt++) {
            int x = r.nextInt(Math.max(1, width));
            for (int y = 0; y < height; y += 3) {
                x += r.nextInt(9) - 4;
                c.fill(x - 2, y, x + 3, y + 3, Storm.color(0, 30));
                c.fill(x, y, x + 1, y + 3, Storm.color(2, 150));
            }
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        if (key == GLFW.GLFW_KEY_BACKSPACE && !typed.isEmpty()) { typed = typed.substring(0, typed.length() - 1); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean shouldPause() { return false; }
}
