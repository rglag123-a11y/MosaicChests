package pl.mosaicchests;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.inventory.ItemStack;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Tekst {
    record Parsed(String value) {}

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer FALLBACK = LegacyComponentSerializer.builder().character('&').hexColors().build();
    private static final Pattern SPIGOT_HEX = Pattern.compile("&x((?:&[0-9a-fA-F]){6})");
    private static final Pattern AMP_HEX = Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern LEGACY = Pattern.compile("(?i)&(#[0-9a-f]{6}|[0-9a-fk-or])");
    private static final Pattern SMALL_TOKEN = Pattern.compile("\\{[^{}]*}|<[^<>]*>|%[A-Za-z0-9_]+%|&#[0-9A-Fa-f]{6}|&[0-9A-Fa-fk-orK-OR]");
    private static final String PLAIN = "abcdefghijklmnopqrstuvwxyz", CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";

    private Tekst() {}

    static Component render(String raw, Wyglad.Kolory k, Map<String, ?> placeholders) {
        if (raw == null || raw.isEmpty()) return Component.empty();
        String s = raw.replace("{kolor2}", k.kolor2()).replace("{kolor}", k.kolor()).replace("{ikona}", k.ikona());
        List<TagResolver> resolvers = new ArrayList<>();
        for (var e : placeholders.entrySet()) {
            String token = "{" + e.getKey() + "}";
            if (!s.contains(token)) continue;
            String tag = "mc_" + e.getKey().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
            s = s.replace(token, "<" + tag + ">");
            Object v = e.getValue();
            if (v instanceof Component c) resolvers.add(Placeholder.component(tag, c));
            else if (v instanceof Parsed p) resolvers.add(Placeholder.parsed(tag, toMiniMessage(p.value())));
            else resolvers.add(Placeholder.unparsed(tag, String.valueOf(v)));
        }
        try {
            return MM.deserialize(toMiniMessage(s), TagResolver.resolver(resolvers));
        } catch (RuntimeException e) {
            return FALLBACK.deserialize(s);
        }
    }

    static Component item(Component c) {
        return Component.text().decoration(TextDecoration.ITALIC, false).append(c).build();
    }

    static Component itemName(ItemStack item) {
        try {
            var meta = item.getItemMeta();
            if (meta != null && meta.hasDisplayName() && meta.displayName() != null) return meta.displayName();
            if (meta != null && meta.hasItemName()) return meta.itemName();
            var type = item.getType();
            if (type != null) return Component.translatable(type.translationKey());
        } catch (RuntimeException | LinkageError ignored) {
        }
        var type = item == null ? null : item.getType();
        if (type == null) return Component.text("?");
        String n = type.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Component.text(Character.toUpperCase(n.charAt(0)) + n.substring(1));
    }

    static String plain(String s) {
        return s == null ? "" : LEGACY.matcher(s).replaceAll("");
    }

    static String smallCaps(String text) {
        if (text == null) return "";
        String ascii = Normalizer.normalize(text.replace('ł', 'l').replace('Ł', 'L'), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        StringBuilder out = new StringBuilder();
        Matcher m = SMALL_TOKEN.matcher(ascii);
        int i = 0;
        while (m.find()) {
            caps(ascii.substring(i, m.start()), out);
            out.append(m.group());
            i = m.end();
        }
        caps(ascii.substring(i), out);
        return out.toString();
    }

    private static void caps(String s, StringBuilder out) {
        for (char c : s.toCharArray()) {
            int idx = PLAIN.indexOf(Character.toLowerCase(c));
            out.append(idx >= 0 ? CAPS.charAt(idx) : c);
        }
    }

    static String toMiniMessage(String in) {
        String s = in.replace('§', '&');
        Matcher sx = SPIGOT_HEX.matcher(s);
        s = sx.replaceAll(r -> Matcher.quoteReplacement("&#" + r.group(1).replace("&", "")));
        StringBuilder out = new StringBuilder(s.length() + 32);
        Matcher hm = AMP_HEX.matcher(s);
        boolean decorated = false;
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '&' && i + 1 < s.length()) {
                hm.region(i, s.length());
                if (hm.lookingAt()) {
                    if (decorated) out.append("<reset>");
                    decorated = false;
                    out.append("<#").append(hm.group(1)).append('>');
                    i = hm.end();
                    continue;
                }
                char key = Character.toLowerCase(s.charAt(i + 1));
                String tag = legacyTag(key);
                if (tag != null) {
                    boolean color = (key >= '0' && key <= '9') || (key >= 'a' && key <= 'f');
                    if (key == 'r') { out.append("<reset>"); decorated = false; }
                    else if (color) { if (decorated) out.append("<reset>"); decorated = false; out.append('<').append(tag).append('>'); }
                    else { out.append('<').append(tag).append('>'); decorated = true; }
                    i += 2;
                    continue;
                }
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    private static String legacyTag(char k) {
        return switch (k) {
            case '0' -> "black"; case '1' -> "dark_blue"; case '2' -> "dark_green"; case '3' -> "dark_aqua";
            case '4' -> "dark_red"; case '5' -> "dark_purple"; case '6' -> "gold"; case '7' -> "gray";
            case '8' -> "dark_gray"; case '9' -> "blue"; case 'a' -> "green"; case 'b' -> "aqua";
            case 'c' -> "red"; case 'd' -> "light_purple"; case 'e' -> "yellow"; case 'f' -> "white";
            case 'k' -> "obfuscated"; case 'l' -> "bold"; case 'm' -> "strikethrough"; case 'n' -> "underlined";
            case 'o' -> "italic"; case 'r' -> "reset";
            default -> null;
        };
    }
}
