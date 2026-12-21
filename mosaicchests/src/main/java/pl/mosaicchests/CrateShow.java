package pl.mosaicchests;

import org.bukkit.*;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

final class CrateShow {
    record Stage(Location center, double scale, double viewDistance) {}

    enum Event { NONE, TICK, REVEAL, FINISH }

    static final int STEP = 2;

    final UUID owner, crate;
    final CrateFiles.Config config;
    final ItemStack winner;
    final double weight;
    final Wyglad.Kolory kolory;
    final RouletteMath.Completion completion = new RouletteMath.Completion();
    final List<ItemStack> ring;
    private final Stage stage;
    private final Wyglad.Animacja a;
    private final int spin;
    private final double facing;
    private final List<ItemDisplay> displays = new ArrayList<>();

    private final List<Component> labelTexts;
    private final List<TextDisplay> labels = new ArrayList<>();
    private Vector3f flightStart;
    private int elapsed, lastIndex = Integer.MIN_VALUE;
    private boolean spawned, revealed;
    String playerName = "";
    BukkitTask task;
    boolean credited;


    CrateShow(UUID owner, CrateFiles.Config config, ItemStack winner, double weight, List<ItemStack> others,
              Stage stage, Wyglad.Animacja a, int spinTicks, Location viewer, List<Component> labelTexts) {
        this.labelTexts = new ArrayList<>(labelTexts);
        this.owner = owner;
        this.crate = config.placement();
        this.config = config;
        this.winner = winner.clone();
        this.weight = weight;
        this.kolory = Wyglad.kolory(config.category());
        this.stage = stage;
        this.a = a;
        this.spin = Math.max(STEP, spinTicks);
        List<ItemStack> r = new ArrayList<>();
        r.add(this.winner.clone());
        for (var o : others) r.add(o.clone());
        this.ring = List.copyOf(r);
        this.facing = facing(stage.center(), viewer);
    }

    static double facing(Location center, Location viewer) {
        if (center == null || viewer == null || viewer.getWorld() != center.getWorld()) return 0;
        double dx = viewer.getX() - center.getX(), dz = viewer.getZ() - center.getZ();
        return dx * dx + dz * dz < 1e-6 ? 0 : Math.atan2(dz, dx);
    }

    static double ringAngle(double target, double turns, int elapsed, int total) {
        double u = total <= 0 ? 1 : Math.max(0, Math.min(1, (double) elapsed / total));
        double eased = 1 - Math.pow(1 - u, 3);
        return target - turns * 2 * Math.PI * (1 - eased);
    }

    static float faceYaw(double angle) {
        return (float) Math.atan2(-Math.cos(angle), -Math.sin(angle));
    }

    static double easeOut(double v) { v = Math.max(0, Math.min(1, v)); return 1 - Math.pow(1 - v, 3); }

    static double smooth(double v) { v = Math.max(0, Math.min(1, v)); return v * v * (3 - 2 * v); }

    int total() { return a.wylot() + spin + a.pokaz() + a.odlot(); }

    int revealAt() { return a.wylot() + spin; }

    int elapsed() { return elapsed; }

    boolean revealed() { return revealed; }

    List<ItemDisplay> displays() { return List.copyOf(displays); }

    List<TextDisplay> labels() { return labels.stream().filter(Objects::nonNull).toList(); }

    Location center() { return stage.center().clone(); }

    void spawn() {
        if (spawned) return;
        spawned = true;
        World world = Objects.requireNonNull(stage.center().getWorld());
        try {
            for (int i = 0; i < ring.size(); i++) {
                var item = ring.get(i).clone();
                var display = world.spawn(stage.center(), ItemDisplay.class, it -> {
                    it.setPersistent(false);
                    it.setGravity(false);
                    it.setInvulnerable(true);
                    it.setSilent(true);
                    it.setItemStack(item);
                    it.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                    it.setBillboard(Display.Billboard.FIXED);
                    it.setBrightness(new Display.Brightness(15, 15));
                    it.setShadowRadius(0);
                    it.setShadowStrength(0);
                    it.setViewRange((float) (stage.viewDistance() / 64));
                    it.setInterpolationDelay(0);
                    it.setInterpolationDuration(0);
                    it.setTransformation(pose(new Vector3f(0, (float) (stage.scale() * .2), 0), 0, 0));
                });
                if (display != null) displays.add(display);
            }
            for (int i = 0; i < displays.size(); i++) {
                Component text = i < labelTexts.size() ? labelTexts.get(i) : null;
                labels.add(text == null || !a.etykieta(i) ? null : spawnLabel(world, text));
            }
        } catch (RuntimeException e) {
            remove();
            throw e;
        }
    }

    private TextDisplay spawnLabel(World world, Component text) {
        return world.spawn(stage.center(), TextDisplay.class, it -> {
            it.setPersistent(false);
            it.setGravity(false);
            it.setInvulnerable(true);
            it.setSilent(true);
            it.text(text);
            it.setBillboard(Display.Billboard.CENTER);
            it.setAlignment(TextDisplay.TextAlignment.CENTER);
            it.setShadowed(true);
            it.setSeeThrough(false);
            if (!a.etykietaTlo()) it.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            it.setBrightness(new Display.Brightness(15, 15));
            it.setViewRange((float) (stage.viewDistance() / 64));
            it.setTeleportDuration(STEP);
            it.setInterpolationDelay(0);
            it.setInterpolationDuration(0);
            it.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0), new Quaternionf()));
        });
    }

    private void label(int index, Vector3f itemAt, float itemSize, float scale) {
        if (index >= labels.size()) return;
        var l = labels.get(index);
        if (l == null) return;
        var at = stage.center().clone().add(itemAt.x(), itemAt.y() + itemSize * .55 + .18, itemAt.z());
        l.teleport(at);
        var t = new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(Math.max(0, scale)), new Quaternionf());
        var current = l.getTransformation();
        if (current == null || !DisplayUpdates.same(current, t)) {
            if (l.getInterpolationDuration() != STEP) l.setInterpolationDuration(STEP);
            l.setInterpolationDelay(0);
            l.setTransformation(t);
        }
    }

    private void dropLabel(int index) {
        if (index >= labels.size()) return;
        var l = labels.get(index);
        if (l == null) return;
        try { l.remove(); } catch (RuntimeException ignored) {}
        labels.set(index, null);
    }

    boolean valid() {
        for (var d : displays) if (d == null || !d.isValid()) return false;
        return !displays.isEmpty();
    }

    void remove() {
        for (var d : displays) {
            try { if (d != null) d.remove(); } catch (RuntimeException ignored) {}
        }
        displays.clear();
        for (var l : labels) {
            try { if (l != null) l.remove(); } catch (RuntimeException ignored) {}
        }
        labels.clear();
    }

    private static Transformation pose(Vector3f at, float yaw, float scale) {
        return new Transformation(at, new Quaternionf().rotationY(yaw), new Vector3f(scale), ItemDisplayPose.compensation());
    }

    private static void apply(ItemDisplay d, Transformation t) {
        var current = d.getTransformation();
        if (current != null && DisplayUpdates.same(current, t)) return;
        if (d.getInterpolationDuration() != STEP) d.setInterpolationDuration(STEP);
        d.setInterpolationDelay(0);
        d.setTransformation(t);
    }

    Event step(Location viewer) {
        elapsed += STEP;
        int spinEnd = revealAt();
        if (elapsed >= total()) return Event.FINISH;
        double base = stage.scale() * .2, n = ring.size();
        if (elapsed < spinEnd) {
            double grow = easeOut((double) elapsed / a.wylot());
            double theta = ringAngle(facing, a.obroty(), elapsed, spinEnd);
            float size = (float) (a.skala() * grow);
            for (int i = 0; i < displays.size(); i++) {
                double angle = theta + i * 2 * Math.PI / n;
                double r = a.promien() * grow;
                double y = base + (a.wysokosc() - base) * grow + .08 * Math.sin(elapsed * .25 + i);
                var at = new Vector3f((float) (Math.cos(angle) * r), (float) y, (float) (Math.sin(angle) * r));
                apply(displays.get(i), pose(at, faceYaw(angle), size));
                label(i, at, size, (float) (a.etykietaSkala() * Math.min(1, grow * 1.4) * .75));
            }
            int index = (int) Math.floor((theta - facing) / (2 * Math.PI / n));
            boolean ticked = index != lastIndex && lastIndex != Integer.MIN_VALUE;
            lastIndex = index;
            return ticked ? Event.TICK : Event.NONE;
        }
        Event event = Event.NONE;
        if (!revealed) {
            revealed = true;
            event = Event.REVEAL;
            for (int i = 1; i < labels.size(); i++) dropLabel(i);
        }
        int show = elapsed - spinEnd;

        double back = smooth(show / 10.0);
        for (int i = 1; i < displays.size(); i++) {
            double angle = facing + i * 2 * Math.PI / n;
            double r = a.promien() * (1 - back);
            double y = a.wysokosc() + (base - a.wysokosc()) * back;
            apply(displays.get(i), pose(new Vector3f((float) (Math.cos(angle) * r), (float) y, (float) (Math.sin(angle) * r)), faceYaw(angle), (float) (a.skala() * (1 - back))));
        }
        if (displays.isEmpty()) return event;
        var main = displays.getFirst();
        if (show < a.pokaz()) {
            double rise = smooth(show / (double) Math.min(20, a.pokaz()));
            double r = a.promien() * (1 - rise);
            double y = a.wysokosc() + (stage.scale() * .5 + .9 - a.wysokosc()) * rise + .06 * Math.sin(show * .2);
            float spinYaw = faceYaw(facing) + (float) Math.toRadians(Math.max(0, show - 20) * 4.5);
            float size = (float) (a.skala() + (a.skalaWygranej() - a.skala()) * rise);
            var at = new Vector3f((float) (Math.cos(facing) * r), (float) y, (float) (Math.sin(facing) * r));
            apply(main, pose(at, spinYaw, size));
            label(0, at, size, (float) (a.etykietaSkala() * (.75 + .35 * rise)));
            return event;
        }

        dropLabel(0);
        var from = flightStart;
        if (from == null) from = flightStart = new Vector3f(0, (float) (stage.scale() * .5 + .9), 0);
        Vector3f to = target(viewer);
        if (to == null) return Event.FINISH;
        double fly = easeOut((elapsed - spinEnd - a.pokaz()) / (double) a.odlot());
        var at = new Vector3f(from).lerp(to, (float) fly);
        apply(main, pose(at, faceYaw(facing), (float) (a.skalaWygranej() + (.2 - a.skalaWygranej()) * fly)));
        return event;
    }

    private Vector3f target(Location viewer) {
        var c = stage.center();
        if (viewer == null || viewer.getWorld() == null || viewer.getWorld() != c.getWorld()) return null;
        double dx = viewer.getX() - c.getX(), dy = viewer.getY() - .45 - c.getY(), dz = viewer.getZ() - c.getZ();
        if (dx * dx + dy * dy + dz * dz > 32 * 32) return null;
        return new Vector3f((float) dx, (float) dy, (float) dz);
    }

    void glow() {
        if (!a.podswietlenie() || displays.isEmpty()) return;
        var main = displays.getFirst();
        main.setGlowColorOverride(kolory.c1());
        main.setGlowing(true);
    }

    Location winnerLocation() {
        if (displays.isEmpty()) return stage.center().clone();
        var t = displays.getFirst().getTransformation();
        if (t == null) return stage.center().clone();
        var v = t.getTranslation();
        return stage.center().clone().add(v.x(), v.y(), v.z());
    }

}
