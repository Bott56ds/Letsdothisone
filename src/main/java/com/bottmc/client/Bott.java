package com.bottmc.client;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class Bott implements ClientModInitializer {
    public static final String[] SIZES = {"Totem", "Golden apple", "Ender pearl", "End crystal"};
    public static final float[] size = {1, 1, 1, 1};
    public static boolean hud = true;
    public static KeyMapping key;
    public static String item, leader;
    public static long min, best, endAt;
    public static String friends = "";
    public static final String[] SHOW = {"FPS", "Ping", "Coords", "Totems", "Crystals", "Armor", "Auction", "Own nametag"};
    public static final boolean[] show = {true, true, true, true, true, true, true, false};
    private static final Path SHOWFILE = FabricLoader.getInstance().getConfigDir().resolve("bottshow.txt");
    // style, size, gap, thickness, red, green, blue, outline, custom on
    public static final int[] cross = {0, 5, 2, 1, 47, 230, 208, 1, 0};
    public static final String[] STYLES = {"Cross", "T shape", "X shape", "Dot", "Circle", "Square"};
    private static final Path CROSS = FabricLoader.getInstance().getConfigDir().resolve("bottcross.txt");
    private static final Path FRIENDS = FabricLoader.getInstance().getConfigDir().resolve("bottfriends.txt");
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bottclient.txt");
    // Whole-line match on server messages only, so player chat can't fake a payment
    // Payment patterns adapted from Ehxy's DonutSMP Mod (MIT)
    private static final String AMT = "\\$\\s?(\\d[\\d,]*(?:\\.\\d+)?)\\s?([kmbt]?)(?![a-z0-9])";
    private static final Pattern PAID = Pattern.compile("^(?:[^:»>]*?\\s)??([.\\w]{1,32}) (?:has )?paid you " + AMT, Pattern.CASE_INSENSITIVE);
    private static final Pattern SENT = Pattern.compile("^You paid [.\\w]{1,32} " + AMT, Pattern.CASE_INSENSITIVE);
    private static final Map<String, Long> recent = new HashMap<>();
    public static boolean fx = true;
    public static long profit, fxAmount, fxStart;
    public static String fxName = "";
    public static final Map<String, Long> paid = new LinkedHashMap<>();
    public static float pop = 1;
    public static int glint = 0;
    public static boolean glintDirty = true;
    public static final String[] GLINTS = {"Default", "Red", "Green", "Cyan", "Yellow", "Pink", "White"};
    private static final int[] RGB = {0, 0xFF3030, 0x30FF60, 0x30E8FF, 0xFFD830, 0xFF50C0, 0xFFFFFF};

    public static float scale(Item i) {
        int n = i == Items.TOTEM_OF_UNDYING ? 0 : i == Items.GOLDEN_APPLE || i == Items.ENCHANTED_GOLDEN_APPLE ? 1
                : i == Items.ENDER_PEARL ? 2 : i == Items.END_CRYSTAL ? 3 : -1;
        return n < 0 ? 1 : Math.max(size[n], 0.001f);
    }

    public static long amount(String num, String suffix) {
        long m = switch (suffix.toLowerCase(Locale.ROOT)) { case "k" -> 1_000L; case "m" -> 1_000_000L; case "b" -> 1_000_000_000L; case "t" -> 1_000_000_000_000L; default -> 1L; };
        try { return Math.round(Double.parseDouble(num) * m); } catch (NumberFormatException e) { return -1; }
    }

    private static void chat(String text) {
        String line = net.minecraft.ChatFormatting.stripFormatting(text).replace('\u00a0', ' ').strip();
        if (line.contains("$")) System.out.println("[BOTT] money line: " + line);
        Matcher sent = SENT.matcher(line), m = PAID.matcher(line);
        boolean out = sent.find();
        if (!out && !m.find()) return;
        long v = out ? amount(sent.group(1).replace(",", ""), sent.group(2)) : amount(m.group(2).replace(",", ""), m.group(3));
        if (v <= 0) return;
        // the raw and the restyled message of one payment arrive together: count it once
        String id = out ? "out " + v : m.group(1) + " " + v;
        long now = System.currentTimeMillis();
        Long last = recent.put(id, now);
        if (last != null && now - last < 500) return;
        if (out) { profit -= v; return; }
        profit += v;
        if (fx && v >= 1_000_000L) { fxName = m.group(1); fxAmount = v; fxStart = now; }
        if (item == null) return;
        paid.merge(m.group(1), v, Long::sum);
        if (v >= min && v > best) { best = v; leader = m.group(1); }
    }

    public static String money(long v) {
        long a = Math.abs(v);
        String sign = v < 0 ? "-$" : "$";
        if (a >= 1_000_000_000L) return sign + String.format(Locale.ROOT, "%.2fB", a / 1e9);
        if (a >= 1_000_000L) return sign + String.format(Locale.ROOT, "%.2fM", a / 1e6);
        return sign + a;
    }

    private static void applyGlint(Minecraft c) {
        for (String n : new String[]{"item", "armor"}) {
            Identifier id = Identifier.withDefaultNamespace("textures/misc/enchanted_glint_" + n + ".png");
            c.getTextureManager().release(id);
            if (glint == 0) continue;
            try (var in = c.getResourceManager().open(id)) {
                var img = com.mojang.blaze3d.platform.NativeImage.read(in);
                for (int x = 0; x < img.getWidth(); x++) for (int y = 0; y < img.getHeight(); y++) {
                    int p = img.getPixel(x, y);
                    int l = Math.max((p >> 16) & 255, Math.max((p >> 8) & 255, p & 255));
                    int rgb = RGB[glint];
                    img.setPixel(x, y, (p & 0xFF000000) | (((rgb >> 16 & 255) * l / 255) << 16) | (((rgb >> 8 & 255) * l / 255) << 8) | ((rgb & 255) * l / 255));
                }
                c.getTextureManager().register(id, new net.minecraft.client.renderer.texture.DynamicTexture(() -> "bott_glint", img));
            } catch (Exception e) { e.printStackTrace(); }
        }
    }

    public static void finish() {
        var p = Minecraft.getInstance().player;
        if (item == null || p == null) return;
        String s = leader == null ? "Auction over: no bids for " + item : "Auction over: " + leader + " wins " + item + " at " + money(best);
        p.connection.sendChat(s.length() > 256 ? s.substring(0, 256) : s);
        item = null;
        endAt = 0;
    }

    public static boolean isFriend(String name) {
        for (String f : friends.split("[ ,]+")) if (f.equalsIgnoreCase(name)) return true;
        return false;
    }

    private static void box(net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, int w, int h) {
        int color = 0xFF000000 | cross[4] << 16 | cross[5] << 8 | cross[6];
        if (cross[7] == 1) g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF000000);
        g.fill(x, y, x + w, y + h, color);
    }

    public static void drawCross(net.minecraft.client.gui.GuiGraphicsExtractor g, int cx, int cy) {
        int st = cross[0], len = cross[1], gap = cross[2], t = Math.max(cross[3], 1), h = t / 2;
        if (st == 3) box(g, cx - h, cy - h, t, t);
        else if (st == 4) for (int a = 0; a < 360; a += 6)
            box(g, cx + (int) Math.round(Math.cos(Math.toRadians(a)) * (len + gap)) - h, cy + (int) Math.round(Math.sin(Math.toRadians(a)) * (len + gap)) - h, t, t);
        else if (st == 2) for (int i = gap; i < gap + len; i++)
            for (int dx : new int[]{-1, 1}) for (int dy : new int[]{-1, 1}) box(g, cx + dx * i - h, cy + dy * i - h, t, t);
        else if (st == 5) {
            int r = len + gap;
            box(g, cx - r, cy - r, r * 2 + t, t);
            box(g, cx - r, cy + r, r * 2 + t, t);
            box(g, cx - r, cy - r, t, r * 2 + t);
            box(g, cx + r, cy - r, t, r * 2 + t);
        } else {
            box(g, cx - gap - len, cy - h, len, t);
            box(g, cx + gap + 1, cy - h, len, t);
            box(g, cx - h, cy + gap + 1, t, len);
            if (st == 0) box(g, cx - h, cy - gap - len, t, len);
        }
    }

    public static void save() {
        try {
            StringBuilder b = new StringBuilder();
            for (int v : cross) b.append(v).append(' ');
            Files.writeString(CROSS, b.toString());
            Files.writeString(FRIENDS, friends);
            StringBuilder f = new StringBuilder();
            for (boolean v : show) f.append(v ? '1' : '0');
            Files.writeString(SHOWFILE, f.toString());
        } catch (Exception ignored) {}
        try { Files.writeString(FILE, size[0] + " " + size[1] + " " + size[2] + " " + size[3] + " " + hud + " " + pop + " " + glint + " " + fx); } catch (Exception ignored) {}
    }

    @Override
    public void onInitializeClient() {
        try {
            String[] p = Files.readString(FILE).trim().split(" ");
            for (int i = 0; i < 4; i++) size[i] = Float.parseFloat(p[i]);
            hud = Boolean.parseBoolean(p[4]);
            pop = Float.parseFloat(p[5]);
            glint = Math.floorMod(Integer.parseInt(p[6]), GLINTS.length);
            fx = Boolean.parseBoolean(p[7]);
        } catch (Exception ignored) {}
        try {
            String[] p = Files.readString(CROSS).trim().split(" ");
            for (int i = 0; i < cross.length; i++) cross[i] = Integer.parseInt(p[i]);
        } catch (Exception ignored) {}
        try {
            String f = Files.readString(SHOWFILE).trim();
            for (int i = 0; i < show.length && i < f.length(); i++) show[i] = f.charAt(i) == '1';
        } catch (Exception ignored) {}
        try { friends = Files.readString(FRIENDS).trim(); } catch (Exception ignored) {}
        ClientTickEvents.END_CLIENT_TICK.register(c -> { if (item != null && endAt > 0 && System.currentTimeMillis() >= endAt) finish(); });
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.replaceElement(
                net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CROSSHAIR, vanilla -> (g, delta) -> {
            if (cross[8] == 0) vanilla.extractRenderState(g, delta);
            else if (Minecraft.getInstance().options.getCameraType().isFirstPerson()) drawCross(g, g.guiWidth() / 2, g.guiHeight() / 2);
        });
        key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bottclient.menu", InputConstants.Type.KEYSYM,
                InputConstants.KEY_RSHIFT, KeyMapping.Category.register(Identifier.fromNamespaceAndPath("bottclient", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(c -> { while (key.consumeClick()) c.gui.setScreen(new Menu()); });
        ClientReceiveMessageEvents.ALLOW_GAME.register((msg, overlay) -> { chat(msg.getString()); return true; });
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> chat(msg.getString()));
        ClientTickEvents.END_CLIENT_TICK.register(c -> { if (glintDirty && c.player != null) { glintDirty = false; applyGlint(c); } });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("bottclient", "hud"), (g, delta) -> {
            Minecraft c = Minecraft.getInstance();
            if (c.player == null) return;
            List<String> lines = new ArrayList<>();
            if (hud) {
                var info = c.player.connection.getPlayerInfo(c.player.getUUID());
                if (show[0]) lines.add("FPS " + c.getFps());
                if (show[1]) lines.add("Ping " + (info == null ? "?" : info.getLatency()) + " ms");
                if (show[2]) lines.add("XYZ " + c.player.getBlockX() + " " + c.player.getBlockY() + " " + c.player.getBlockZ());
                int totems = 0, crystals = 0;
                var inv = c.player.getInventory();
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    ItemStack s = inv.getItem(i);
                    if (s.is(Items.TOTEM_OF_UNDYING)) totems += s.getCount();
                    if (s.is(Items.END_CRYSTAL)) crystals += s.getCount();
                }
                if (show[3]) lines.add("Totems " + totems);
                if (show[4]) lines.add("Crystals " + crystals);
                for (var slot : new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
                    ItemStack a = c.player.getItemBySlot(slot);
                    if (show[5] && a.isDamageableItem()) lines.add(a.getHoverName().getString() + " " + (a.getMaxDamage() - a.getDamageValue()));
                }
            }
            if (item != null && show[6]) {
                lines.add("AUCTION: " + item + " (min " + money(min) + ")");
                if (endAt > 0) lines.add("Time left: " + Math.max(0, (endAt - System.currentTimeMillis() + 999) / 1000) + "s");
                lines.add(leader == null ? "No bids yet" : "Leader: " + leader + " - " + best);
            }
            int y = 6;
            for (String l : lines) {
                g.fill(4, y - 2, 10 + c.font.width(l), y + 10, 0xA0101014);
                g.text(c.font, l, 7, y, 0xFF2FE6D0);
                y += 12;
            }
            long age = System.currentTimeMillis() - fxStart;
            if (fx && age < 4000) {
                int w = g.guiWidth(), h = g.guiHeight();
                int color = fxAmount >= 100_000_000L ? 0xFFFFD830 : 0xFF2FE6D0;
                int count = fxAmount >= 100_000_000L ? 140 : 60;
                for (int i = 0; i < count; i++) {
                    int x = (i * 97) % w;
                    int fall = (int) ((age * (60 + i % 7 * 15) / 1000 + i * 53) % h);
                    g.fill(x, fall, x + 3, fall + 5, i % 2 == 0 ? color : 0xFF3CFF8F);
                }
                String big = "+" + money(fxAmount);
                g.pose().pushMatrix();
                g.pose().translate(w / 2f, h / 4f);
                g.pose().scale(3, 3);
                g.text(c.font, big, -c.font.width(big) / 2, 0, color);
                g.pose().popMatrix();
                String from = "from " + fxName;
                g.text(c.font, from, (w - c.font.width(from)) / 2, h / 4 + 32, 0xFFFFFFFF);
            }
        });
    }
}
