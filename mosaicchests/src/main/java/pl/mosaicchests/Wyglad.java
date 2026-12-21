package pl.mosaicchests;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class Wyglad {
    record Kolory(String kolor, String kolor2, Material szklo, Material szklo2, String ikona) {
        Color c1() { return rgb(kolor); }
        Color c2() { return rgb(kolor2); }
        private static Color rgb(String hex) { return Color.fromRGB(Integer.parseInt(hex.substring(1), 16)); }
    }

    record Animacja(int przedmioty, double promien, double wysokosc, double obroty, int wylot, int pokaz, int odlot,
                    float skala, float skalaWygranej, boolean podswietlenie, boolean czasteczki,
                    String dzwiekStart, String dzwiekTyk, String dzwiekOdlot,
                    String etykiety, float etykietaSkala, boolean etykietaTlo) {
        boolean etykieta(int index) { return etykiety.equals("wszystkie") || etykiety.equals("wygrana") && index == 0; }
    }

    record Masowe(boolean wlaczone, int rzedy, List<Integer> ilosci, List<Integer> sloty, int slotKlucze, int slotPowrot) {
        static final Masowe DOMYSLNE = new Masowe(true, 3, List.of(2, 3, 4, 5, 6), List.of(11, 12, 13, 14, 15), 4, 22);
        int ilosc(int slot) { int i = sloty.indexOf(slot); return i < 0 ? 0 : ilosci.get(i); }
    }

    record Odpychanie(boolean wlaczone, double sila, double wysokosc, String dzwiek) {}

    record Ustawienia(Map<String, Kolory> skrzynie, Kolory domyslna, boolean smallCapsNazwy,
                      int rzedy, Material menuWypelnienie, Material menuMasowe, Material menuAnimacjaWl, Material menuAnimacjaWyl, Material menuZamknij,
                      Material menuPowrot, int slotAnimacja, int slotMasowe, int slotZamknij,
                      boolean tytul, int fadeIn, int stay, int fadeOut, boolean efekty,
                      boolean ogloszenia, double ogloszeniePonizej, String dzwiekWygranej, String dzwiekRzadkiej, Animacja animacja,
                      Odpychanie odpychanie, Masowe masowe) {
        static int pasek(int slot, int rzedy) { return (rzedy - 1) * 9 + slot - 45; }
    }

    static int rzedy(CrateFiles.Config c) {
        int base = c != null && c.rows() > 0 ? c.rows() : u().rzedy(), last = -1;
        if (c != null) for (var d : c.drops()) {
            try { last = Math.max(last, Integer.parseInt(d.id().substring(5)) - 1); } catch (RuntimeException ignored) {}
        }
        int needed = last < 0 ? 2 : last / 9 + 2;
        return Math.max(2, Math.min(6, Math.max(base, needed)));
    }

    private static volatile Ustawienia ustawienia;

    private Wyglad() {}

    static Ustawienia u() {
        Ustawienia u = ustawienia;
        if (u == null) ustawienia = u = read(new YamlConfiguration());
        return u;
    }

    static void load(ConfigurationSection config) { ustawienia = read(config); }

    private static YamlConfiguration defaults() {
        var y = new YamlConfiguration();
        try (var in = Wyglad.class.getResourceAsStream("/config.yml")) {
            if (in != null) y.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (Exception ignored) {
        }
        return y;
    }

    static Ustawienia read(ConfigurationSection config) {
        var def = defaults();
        ConfigurationSection d = def.getConfigurationSection("wyglad");
        if (d == null) d = def.createSection("wyglad");
        ConfigurationSection c = config == null ? null : config.getConfigurationSection("wyglad");
        if (c == null) c = new YamlConfiguration().createSection("wyglad");
        ConfigurationSection root = config == null ? new YamlConfiguration() : config;
        var odpychanie = new Odpychanie(bool(root, def, "odpychanie.wlaczone", true), dbl(root, def, "odpychanie.sila", .6, 0, 3),
                dbl(root, def, "odpychanie.wysokosc", .25, 0, 1.5), str(root, def, "odpychanie.dzwiek", "entity.villager.no"));
        Kolory fiolet = new Kolory("#A855F7", "#E879F9", Material.PURPLE_STAINED_GLASS_PANE, Material.MAGENTA_STAINED_GLASS_PANE, "✦");
        Kolory domyslna = kolory(c.getConfigurationSection("domyslna"), kolory(d.getConfigurationSection("domyslna"), fiolet));

        Map<String, Kolory> skrzynie = new HashMap<>();
        Set<String> typy = new LinkedHashSet<>();
        var ds = d.getConfigurationSection("skrzynie");
        var cs = c.getConfigurationSection("skrzynie");
        if (ds != null) typy.addAll(ds.getKeys(false));
        if (cs != null) typy.addAll(cs.getKeys(false));
        for (String typ : typy) {
            Kolory base = kolory(ds == null ? null : ds.getConfigurationSection(typ), domyslna);
            skrzynie.put(typ.toLowerCase(Locale.ROOT), kolory(cs == null ? null : cs.getConfigurationSection(typ), base));
        }

        int[] slots = {num(c, d, "menu.slot-animacja", 48), num(c, d, "menu.slot-masowe", 49), num(c, d, "menu.slot-zamknij", 50)};
        if (Arrays.stream(slots).anyMatch(v -> v < 45 || v > 53) || slots[0] == slots[1] || slots[0] == slots[2] || slots[1] == slots[2])
            slots = new int[]{48, 49, 50};
        var animacja = new Animacja(clamp(num(c, d, "animacja-3d.przedmioty", 8), 3, 16), dbl(c, d, "animacja-3d.promien", 1.3, .4, 4),
                dbl(c, d, "animacja-3d.wysokosc", 1.0, 0, 4), dbl(c, d, "animacja-3d.obroty", 2.5, .5, 8),
                clamp(num(c, d, "animacja-3d.wylot-tickow", 12), 1, 60), clamp(num(c, d, "animacja-3d.pokaz-tickow", 40), 10, 200),
                clamp(num(c, d, "animacja-3d.odlot-tickow", 10), 1, 60), (float) dbl(c, d, "animacja-3d.skala", .275, .1, 3),
                (float) dbl(c, d, "animacja-3d.skala-wygranej", .5, .1, 4), bool(c, d, "animacja-3d.podswietlenie", true),
                bool(c, d, "animacja-3d.czasteczki", true),
                str(c, d, "animacja-3d.dzwiek-start", "block.ender_chest.open"), str(c, d, "animacja-3d.dzwiek-tyk", "block.note_block.hat"),
                str(c, d, "animacja-3d.dzwiek-odlot", "entity.item.pickup"),
                etykiety(str(c, d, "animacja-3d.etykiety", "wszystkie")), (float) dbl(c, d, "animacja-3d.etykieta-skala", .7, .1, 3),
                bool(c, d, "animacja-3d.etykieta-tlo", false));
        var masowe = masowe(c, d);
        return new Ustawienia(Map.copyOf(skrzynie), domyslna, bool(c, d, "small-caps-nazwy", true),
                clamp(num(c, d, "menu.rzedy", 6), 2, 6),
                mat(c, d, "menu.wypelnienie", Material.BLACK_STAINED_GLASS_PANE), mat(c, d, "menu.masowe-przycisk", Material.CHEST),
                mat(c, d, "menu.animacja-wl", Material.LIME_DYE), mat(c, d, "menu.animacja-wyl", Material.GRAY_DYE),
                mat(c, d, "menu.zamknij", Material.BARRIER), mat(c, d, "menu.powrot", Material.ARROW),
                slots[0], slots[1], slots[2],
                bool(c, d, "wygrana.napis", true), clamp(num(c, d, "wygrana.napis-czas.pojawienie", 5), 0, 100),
                clamp(num(c, d, "wygrana.napis-czas.trwanie", 50), 1, 400), clamp(num(c, d, "wygrana.napis-czas.znikanie", 15), 0, 100),
                bool(c, d, "wygrana.czasteczki", true), bool(c, d, "wygrana.ogloszenia", true),
                dbl(c, d, "wygrana.ogloszenie-ponizej-procent", 1, 0, 100),
                str(c, d, "wygrana.dzwiek", "entity.player.levelup"), str(c, d, "wygrana.dzwiek-rzadkiej", "ui.toast.challenge_complete"),
                animacja, odpychanie, masowe);
    }

    private static Kolory kolory(ConfigurationSection s, Kolory fallback) {
        if (s == null) return fallback;
        String ikona = s.isString("ikona") ? s.getString("ikona") : fallback.ikona();
        return new Kolory(hex(s.getString("kolor"), fallback.kolor()), hex(s.getString("kolor2"), fallback.kolor2()),
                mat(s.getString("szklo"), fallback.szklo()), mat(s.getString("szklo2"), fallback.szklo2()),
                ikona == null || ikona.length() > 8 ? fallback.ikona() : ikona);
    }

    private static String etykiety(String v) {
        return Set.of("wszystkie", "wygrana", "brak").contains(v) ? v : "wszystkie";
    }

    private static Masowe masowe(ConfigurationSection c, ConfigurationSection d) {
        boolean on = bool(c, d, "menu.masowe.wlaczone", true);
        int rzedy = num(c, d, "menu.masowe.rzedy", 3), klucze = num(c, d, "menu.masowe.slot-klucze", 4), powrot = num(c, d, "menu.masowe.slot-powrot", 22);
        List<Integer> ilosci = ints(c.isList("menu.masowe.ilosci") ? c : d, "menu.masowe.ilosci");
        List<Integer> sloty = ints(c.isList("menu.masowe.sloty") ? c : d, "menu.masowe.sloty");
        int size = rzedy * 9;
        boolean ok = rzedy >= 2 && rzedy <= 6 && !ilosci.isEmpty() && ilosci.size() == sloty.size();
        Set<Integer> uzyte = new HashSet<>();
        for (int s : new int[]{klucze, powrot}) ok = ok && s >= 0 && s < size && uzyte.add(s);
        for (int i = 0; ok && i < ilosci.size(); i++) {
            int n = ilosci.get(i), slot = sloty.get(i);
            ok = n >= 2 && n <= 64 && slot >= 0 && slot < size && uzyte.add(slot);
        }
        if (ok) return new Masowe(on, rzedy, List.copyOf(ilosci), List.copyOf(sloty), klucze, powrot);
        var def = Masowe.DOMYSLNE;
        return new Masowe(on, def.rzedy(), def.ilosci(), def.sloty(), def.slotKlucze(), def.slotPowrot());
    }

    private static List<Integer> ints(ConfigurationSection s, String path) {
        List<Integer> out = new ArrayList<>();
        if (s == null || !s.isList(path)) return out;
        for (Object o : s.getList(path, List.of())) {
            if (o instanceof Number n && n.doubleValue() == Math.rint(n.doubleValue())) out.add(n.intValue());
            else return List.of();
        }
        return out;
    }

    private static String hex(String v, String fallback) {
        if (v == null) return fallback;
        v = v.trim();
        if (v.startsWith("&")) v = v.substring(1);
        if (!v.startsWith("#")) v = "#" + v;
        return v.matches("#[0-9A-Fa-f]{6}") ? v.toUpperCase(Locale.ROOT) : fallback;
    }

    private static Material mat(String name, Material fallback) {
        if (name == null || name.isBlank()) return fallback;
        try {
            Material m = Material.matchMaterial(name.trim());
            return m != null && m != Material.AIR ? m : fallback;
        } catch (RuntimeException | LinkageError e) {
            return fallback;
        }
    }

    private static Material mat(ConfigurationSection c, ConfigurationSection d, String path, Material fallback) {
        return mat(c.contains(path) ? c.getString(path) : d.getString(path), fallback);
    }

    private static boolean bool(ConfigurationSection c, ConfigurationSection d, String path, boolean fallback) {
        if (c.isBoolean(path)) return c.getBoolean(path);
        return d.isBoolean(path) ? d.getBoolean(path) : fallback;
    }

    private static int clamp(int v, int min, int max) { return Math.max(min, Math.min(max, v)); }

    private static double dbl(ConfigurationSection c, ConfigurationSection d, String path, double fallback, double min, double max) {
        double v = c.contains(path) && (c.isDouble(path) || c.isInt(path)) ? c.getDouble(path)
                : d.contains(path) && (d.isDouble(path) || d.isInt(path)) ? d.getDouble(path) : fallback;
        return Double.isFinite(v) ? Math.max(min, Math.min(max, v)) : fallback;
    }

    private static String str(ConfigurationSection c, ConfigurationSection d, String path, String fallback) {
        String v = c.isString(path) ? c.getString(path) : d.isString(path) ? d.getString(path) : fallback;
        return v == null ? "" : v.trim().toLowerCase(Locale.ROOT);
    }

    private static int num(ConfigurationSection c, ConfigurationSection d, String path, int fallback) {
        if (c.isInt(path)) return c.getInt(path);
        return d.isInt(path) ? d.getInt(path) : fallback;
    }

    static Kolory kolory(String category) {
        var u = u();
        return category == null ? u.domyslna() : u.skrzynie().getOrDefault(category.toLowerCase(Locale.ROOT), u.domyslna());
    }

    static Tekst.Parsed nazwa(CrateFiles.Config c) {
        String title = c.title() == null || c.title().isBlank() ? c.name() : c.title();
        return new Tekst.Parsed(u().smallCapsNazwy() ? Tekst.smallCaps(title) : title);
    }

    static double szansa(double weight, double total) {
        return total <= 0 || !Double.isFinite(weight) ? 100 : weight / total * 100;
    }

    static String raw(CrateFiles.Config c, String key) {
        if (c != null && c.messages().containsKey(key)) return c.messages().get(key);
        return Messages.raw("wyglad." + key);
    }

    static Component line(String key, Kolory k, Map<String, ?> ph) { return line(null, key, k, ph); }

    static Component line(CrateFiles.Config c, String key, Kolory k, Map<String, ?> ph) {
        String raw = raw(c, key);
        return Tekst.render(raw == null ? "wyglad." + key : raw, k, ph);
    }

    static List<Component> lines(String key, Kolory k, Map<String, ?> ph) { return lines(null, key, k, ph); }

    static List<Component> lines(CrateFiles.Config c, String key, Kolory k, Map<String, ?> ph) {
        String raw = raw(c, key);
        if (raw == null) raw = "wyglad." + key;
        if (raw.isEmpty()) return List.of();
        List<Component> out = new ArrayList<>();
        for (String l : raw.split("\n", -1)) out.add(Tekst.render(l, k, ph));
        return out;
    }

    static void send(CommandSender to, String key, Kolory k, Map<String, ?> ph) { send(to, null, key, k, ph); }

    static void send(CommandSender to, CrateFiles.Config c, String key, Kolory k, Map<String, ?> ph) {
        if (to == null) return;
        String raw = raw(c, key);
        if (raw == null) raw = "wyglad." + key;
        if (raw.isEmpty()) return;
        String prefix = Objects.requireNonNullElse(Messages.raw("wyglad.prefix"), "");
        for (String l : raw.split("\n", -1)) to.sendMessage(Tekst.render(prefix + l, k, ph));
    }

    static void send(CommandSender to, String key) { send(to, key, u().domyslna(), Map.of()); }
}
