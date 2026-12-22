package com.bottmc.client;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import java.util.Locale;

public class Menu extends Screen {
    private static final String[] TABS = {"Sizes", "Auction", "HUD", "Glint", "Settings", "Crosshair"};
    private static int tab;
    private boolean binding;
    private String note = "", name = "", price = "", secs = "60";
    private EditBox nameBox, priceBox;
    public Menu() { super(Component.literal("BOTT CLIENT")); }

    private Button button(String text, int x, int y, int w, Runnable run) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> run.run()).bounds(x, y, w, 20).build());
    }

    @Override
    protected void init() {
        int left = (int) (width / zoom()) / 2 - 160, top = (int) (height / zoom()) / 2 - 100, x = left + 100;
        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            button((tab == i ? "> " : "") + TABS[i], left + 8, top + 34 + i * 20, 78, () -> { tab = n; binding = false; note = ""; rebuildWidgets(); });
        }
        button("Ehxy's mod", left + 8, top + 34 + TABS.length * 20, 78, this::openEhxy);
        if (tab == 0) for (int i = 0; i < 4; i++) {
            int n = i;
            addRenderableWidget(new AbstractSliderButton(x, top + 34 + i * 24, 210, 20, Component.empty(), Bott.size[i] / 3.0) {
                { updateMessage(); }
                @Override protected void updateMessage() { setMessage(Component.literal(String.format(Locale.ROOT, "%s: %.2fx", Bott.SIZES[n], Bott.size[n]))); }
                @Override protected void applyValue() { Bott.size[n] = Math.round(value * 300) / 100f; }
            });
        }
        if (tab == 0) addRenderableWidget(new AbstractSliderButton(x, top + 130, 210, 20, Component.empty(), Bott.pop) {
            { updateMessage(); }
            @Override protected void updateMessage() { setMessage(Component.literal(Bott.pop == 0 ? "Totem pop: OFF" : String.format(Locale.ROOT, "Totem pop: %.2fx", Bott.pop))); }
            @Override protected void applyValue() { Bott.pop = Math.round(value * 100) / 100f; }
        });
        if (tab == 1) {
            nameBox = addRenderableWidget(new EditBox(font, x, top + 44, 130, 20, Component.literal("Item")));
            nameBox.setValue(name);
            nameBox.setResponder(s -> name = s);
            button("Held item", x + 134, top + 44, 76, () -> {
                var held = minecraft.player.getMainHandItem();
                if (!held.isEmpty()) nameBox.setValue(held.getHoverName().getString());
            });
            priceBox = addRenderableWidget(new EditBox(font, x, top + 80, 130, 20, Component.literal("Minimum")));
            priceBox.setValue(price);
            priceBox.setResponder(s -> price = s);
            var time = addRenderableWidget(new EditBox(font, x + 134, top + 80, 76, 20, Component.literal("Seconds")));
            time.setValue(secs);
            time.setResponder(s -> secs = s);
            button("Start auction", x, top + 106, 103, this::start);
            button("End auction", x + 107, top + 106, 103, Bott::finish);
        }
        if (tab == 2) {
            button("All info: " + (Bott.hud ? "ON" : "OFF"), x, top + 28, 210, () -> { Bott.hud = !Bott.hud; rebuildWidgets(); });
            for (int i = 0; i < Bott.SHOW.length; i++) {
                int n = i;
                button(Bott.SHOW[i] + ": " + (Bott.show[i] ? "ON" : "OFF"), x + (i % 2) * 107, top + 52 + (i / 2) * 22, 103,
                        () -> { Bott.show[n] = !Bott.show[n]; rebuildWidgets(); });
            }
            button("Payment effects ($1M+): " + (Bott.fx ? "ON" : "OFF"), x, top + 144, 210, () -> { Bott.fx = !Bott.fx; rebuildWidgets(); });
        }
        if (tab == 4) {
            var f = new EditBox(font, x, top + 112, 210, 20, Component.literal("Friends"));
            f.setMaxLength(500);
            f.setValue(Bott.friends);
            f.setResponder(v -> Bott.friends = v);
            addRenderableWidget(f);
        }
        if (tab == 5) {
            int[] c = Bott.cross;
            button("Custom: " + (c[8] == 1 ? "ON" : "OFF"), x, top + 28, 103, () -> { c[8] ^= 1; rebuildWidgets(); });
            button("Outline: " + (c[7] == 1 ? "ON" : "OFF"), x + 107, top + 28, 103, () -> { c[7] ^= 1; rebuildWidgets(); });
            button("Style: " + Bott.STYLES[c[0]], x, top + 48, 210, () -> { c[0] = (c[0] + 1) % Bott.STYLES.length; rebuildWidgets(); });
            String[] names = {"Size", "Gap", "Thickness", "Red", "Green", "Blue"};
            int[] max = {20, 12, 6, 255, 255, 255};
            for (int i = 0; i < 6; i++) {
                int n = i;
                addRenderableWidget(new AbstractSliderButton(x, top + 68 + i * 20, 210, 20, Component.empty(), c[n + 1] / (double) max[n]) {
                    { updateMessage(); }
                    @Override protected void updateMessage() { setMessage(Component.literal(names[n] + ": " + c[n + 1])); }
                    @Override protected void applyValue() { c[n + 1] = (int) Math.round(value * max[n]); }
                });
            }
        }
        if (tab == 3) button("Glint color: " + Bott.GLINTS[Bott.glint], x, top + 34, 210, () -> { Bott.glint = (Bott.glint + 1) % Bott.GLINTS.length; Bott.glintDirty = true; rebuildWidgets(); });
        if (tab == 4) button(binding ? "Press a key..." : "Menu key: " + Bott.key.getTranslatedKeyMessage().getString(), x, top + 34, 210, () -> { binding = true; rebuildWidgets(); });
    }

    private void say(String s) { minecraft.player.connection.sendChat(s.length() > 256 ? s.substring(0, 256) : s); }

    private void start() {
        var m = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)([kKmMbB]?)").matcher(price.trim());
        if (name.isBlank() || !m.matches()) { note = "Enter an item and a minimum like 5m"; return; }
        Bott.item = name.trim(); Bott.min = Bott.amount(m.group(1), m.group(2)); Bott.best = 0; Bott.leader = null; Bott.paid.clear();
        say("AUCTION: " + Bott.item + ", min " + price.trim() + ". Bid with /pay " + minecraft.getUser().getName() + " amount");
        Bott.endAt = secs.trim().matches("[1-9]\\d{0,4}") ? System.currentTimeMillis() + Long.parseLong(secs.trim()) * 1000 : 0;
        note = Bott.endAt == 0 ? "Started, no time limit" : "Started for " + secs.trim() + "s";
    }

    // up to 2x, limited so the whole menu stays on screen
    private float zoom() { return Math.max(1f, Math.min(2f, Math.min(width / 324f, height / 204f))); }

    private net.minecraft.client.input.MouseButtonEvent unzoom(net.minecraft.client.input.MouseButtonEvent e) {
        return new net.minecraft.client.input.MouseButtonEvent(e.x() / zoom(), e.y() / zoom(), e.buttonInfo());
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean doubled) { return super.mouseClicked(unzoom(e), doubled); }
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e) { return super.mouseReleased(unzoom(e)); }
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent e, double dx, double dy) { return super.mouseDragged(unzoom(e), dx / zoom(), dy / zoom()); }

    private void openEhxy() {
        try {
            var ctor = Class.forName("com.donutpay.SettingsScreen").getDeclaredConstructors()[0];
            ctor.setAccessible(true);
            minecraft.gui.setScreen((Screen) ctor.newInstance(this));
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (!binding) return super.keyPressed(e);
        if (e.key() != InputConstants.KEY_ESCAPE) {
            Bott.key.setKey(InputConstants.Type.KEYSYM.getOrCreate(e.key()));
            KeyMapping.resetMapping();
            minecraft.options.save();
        }
        binding = false;
        rebuildWidgets();
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int left = (int) (width / zoom()) / 2 - 160, top = (int) (height / zoom()) / 2 - 100;
        g.pose().pushMatrix();
        g.pose().scale(zoom(), zoom());
        g.fill(left, top, left + 320, top + 200, 0xF0101014);
        g.fill(left, top, left + 92, top + 200, 0xFF18181E);
        g.fill(left, top, left + 320, top + 2, 0xFF2FE6D0);
        super.extractRenderState(g, (int) (mx / zoom()), (int) (my / zoom()), delta);
        String user = minecraft.getUser().getName();
        g.text(font, user, left + 6, top + 176, 0xFFFFFFFF);
        g.text(font, user.equals("BottMC_YT") ? "Owner" : "Member", left + 6, top + 187, 0xFF2FE6D0);
        int bx = left + 9 + font.width(user), by = top + 176;
        if (bx < left + 84) { // small robot icon
            g.fill(bx + 3, by - 1, bx + 4, by + 1, 0xFF3CFF8F);
            g.fill(bx, by + 1, bx + 7, by + 7, 0xFF3CFF8F);
            g.fill(bx + 1, by + 3, bx + 3, by + 5, 0xFF101014);
            g.fill(bx + 4, by + 3, bx + 6, by + 5, 0xFF101014);
        }
        if (tab == 4) {
            g.text(font, "Friends with BOTT (get 🤖)", left + 100, top + 100, 0xFFAAAAAA);
            g.text(font, "CREDITS TO Ehxy for making this.", left + 100, top + 142, 0xFF2FE6D0);
            g.text(font, "I just installed it in this client.", left + 100, top + 153, 0xFF2FE6D0);
        }
        if (tab == 5) Bott.drawCross(g, left + 290, top + 15);
        if (tab == 1) {
            int y = top + 147;
            for (var p : Bott.paid.entrySet()) {
                if (y > top + 188) break;
                long back = p.getValue() - (p.getKey().equals(Bott.leader) ? Bott.best : 0);
                if (back <= 0) continue;
                g.text(font, "Refund " + p.getKey() + ": " + back, left + 100, y, 0xFFFFAA55);
                y += 10;
            }
        }
        g.text(font, "BOTT CLIENT", left + 10, top + 12, 0xFF3CFF8F);
        g.text(font, TABS[tab], left + 100, top + 12, 0xFFFFFFFF);
        if (tab == 1) {
            g.text(font, "Item (any name)", left + 100, top + 33, 0xFFAAAAAA);
            g.text(font, "Minimum bid (500k, 5m)", left + 100, top + 69, 0xFFAAAAAA);
            g.text(font, note, left + 100, top + 134, 0xFF2FE6D0);
        }
        g.pose().popMatrix();
    }

    @Override public void removed() { Bott.save(); }
    @Override public boolean isPauseScreen() { return false; }
}
