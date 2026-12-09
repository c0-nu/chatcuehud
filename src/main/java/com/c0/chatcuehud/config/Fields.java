package com.c0.chatcuehud.config;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Sets rule settings from text, for "/chatcue set <rule> <field> <value>".
 * Field names: rule fields (pattern, match ...), overlay fields (text, color, anchor ... or show.text),
 * sound / endSound (sound id, "none" to remove), sound.volume, sound.pitch.
 */
public final class Fields {
    private Fields() {}

    /** All accepted field names, for tab completion. */
    public static List<String> names() {
        List<String> out = new ArrayList<>();
        for (Field f : fields(Rule.class).values()) if (!f.getName().equals("show")) out.add(f.getName());
        for (Field f : fields(Overlay.class).values()) out.add(f.getName());
        out.addAll(List.of("sound.volume", "sound.pitch", "show"));
        return out;
    }

    /** 設定できなかった理由。表示用の文は呼び出し側（lang ファイル）で作る。 */
    public enum Problem { UNKNOWN_FIELD, NOT_BOOLEAN, NOT_NUMBER, NOT_SETTABLE }

    /** Sets one field. Empty = done; otherwise why it could not be set (the rule is left unchanged). */
    public static Optional<Problem> set(Rule rule, String path, String value) {
        try {
            return apply(rule, path, value);
        } catch (NumberFormatException e) {
            return Optional.of(Problem.NOT_NUMBER);
        }
    }

    private static Optional<Problem> apply(Rule rule, String path, String value) {
        String p = path.startsWith("show.") ? path.substring(5) : path;
        boolean none = value.equalsIgnoreCase("none") || value.equalsIgnoreCase("null");

        switch (p) {
            case "show" -> {
                if (none) rule.show = null;
                else if (rule.show == null) { rule.show = new Overlay(); rule.show.text = value; }
                else rule.show.text = value;
                return Optional.empty();
            }
            case "sound" -> { rule.sound = none ? null : sound(rule.sound, value); return Optional.empty(); }
            case "sound.volume" -> { float v = Float.parseFloat(value); soundOf(rule).volume = v; return Optional.empty(); }
            case "sound.pitch" -> { float v = Float.parseFloat(value); soundOf(rule).pitch = v; return Optional.empty(); }
            case "endSound" -> {
                Overlay o = overlayOf(rule);
                o.endSound = none ? null : sound(o.endSound, value);
                return Optional.empty();
            }
            default -> {}
        }

        Field rf = path.startsWith("show.") ? null : fields(Rule.class).get(p);
        boolean onRule = rf != null && !rf.getName().equals("show");
        Field f = onRule ? rf : fields(Overlay.class).get(p);
        if (f == null) return Optional.of(Problem.UNKNOWN_FIELD);
        Parsed parsed = parse(f.getType(), value, none);
        if (parsed instanceof Parsed.Bad bad) return Optional.of(bad.problem());
        return write(f, onRule ? rule : overlayOf(rule), ((Parsed.Ok) parsed).value());
    }

    /** Reads one field as text; empty when the field is unknown or unset. */
    public static Optional<String> get(Rule rule, String path) {
        String p = path.startsWith("show.") ? path.substring(5) : path;
        Field rf = path.startsWith("show.") ? null : fields(Rule.class).get(p);
        Field f = rf != null ? rf : fields(Overlay.class).get(p);
        Object target = rf != null ? rule : rule.show;
        if (f == null || target == null) return Optional.empty();
        return read(f, target).map(v -> v instanceof List<?> list
                ? String.join(",", list.stream().map(String::valueOf).toList())
                : String.valueOf(v));
    }

    private sealed interface Parsed {
        record Ok(Object value) implements Parsed {}
        record Bad(Problem problem) implements Parsed {}
    }

    private static Parsed parse(Class<?> type, String value, boolean none) {
        if (type == String.class) return new Parsed.Ok(none ? null : value);
        if (type == boolean.class) {
            return switch (value.toLowerCase()) {
                case "true", "on", "yes", "1", "はい" -> new Parsed.Ok(true);
                case "false", "off", "no", "0", "いいえ" -> new Parsed.Ok(false);
                default -> new Parsed.Bad(Problem.NOT_BOOLEAN);
            };
        }
        if (type == int.class) return new Parsed.Ok(Integer.parseInt(value));
        if (type == long.class) return new Parsed.Ok(parseMillis(value));
        if (type == float.class) return new Parsed.Ok(Float.parseFloat(value));
        if (type == List.class) {
            return new Parsed.Ok(none ? new ArrayList<String>() : new ArrayList<>(Arrays.stream(value.split(","))
                    .map(String::trim).filter(s -> !s.isEmpty()).toList()));
        }
        return new Parsed.Bad(Problem.NOT_SETTABLE);
    }

    // 反射の境界。fields() は public フィールドだけを返すので IllegalAccessException は起きない想定だが、
    // 起きたら「設定できない項目」として値に変える。
    private static Optional<Problem> write(Field f, Object target, Object value) {
        try {
            f.set(target, value);
            return Optional.empty();
        } catch (IllegalAccessException e) {
            return Optional.of(Problem.NOT_SETTABLE);
        }
    }

    private static Optional<Object> read(Field f, Object target) {
        try {
            return Optional.ofNullable(f.get(target));
        } catch (IllegalAccessException e) {
            return Optional.empty();
        }
    }

    /** "3000", "3s", "1.5s", "2m" -> milliseconds. */
    public static long parseMillis(String v) {
        String s = v.trim().toLowerCase();
        if (s.endsWith("ms")) return Long.parseLong(s.substring(0, s.length() - 2));
        if (s.endsWith("s")) return Math.round(Double.parseDouble(s.substring(0, s.length() - 1)) * 1000);
        if (s.endsWith("m")) return Math.round(Double.parseDouble(s.substring(0, s.length() - 1)) * 60000);
        return Long.parseLong(s);
    }

    private static Sound sound(Sound existing, String id) {
        Sound s = existing != null ? existing : new Sound();
        s.id = id;
        return s;
    }

    private static Sound soundOf(Rule rule) {
        if (rule.sound == null) rule.sound = new Sound();
        return rule.sound;
    }

    private static Overlay overlayOf(Rule rule) {
        if (rule.show == null) rule.show = new Overlay();
        return rule.show;
    }

    private static Map<String, Field> fields(Class<?> c) {
        Map<String, Field> map = new LinkedHashMap<>();
        for (Field f : c.getFields()) {
            if (Modifier.isStatic(f.getModifiers()) || f.getType() == Sound.class) continue;
            map.put(f.getName(), f);
        }
        return map;
    }
}
