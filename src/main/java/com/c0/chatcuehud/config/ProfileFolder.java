package com.c0.chatcuehud.config;

import com.c0.chatcuehud.folder.Head;
import com.c0.chatcuehud.folder.KeepPlaces;
import com.c0.chatcuehud.folder.Ordered;
import com.c0.chatcuehud.folder.RuleFileNames;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Reads and writes one profile folder: profile.json plus rules/&lt;rule&gt;.json (one rule per file).
 * ファイルの出入口だけ。名前と順番の計算は {@code folder} の純粋な関数。Minecraft には触らない。
 */
public final class ProfileFolder {
    public static final String HEAD = "profile.json";
    public static final String RULES = "rules";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** profile が空 = profile.json が読めない。problems は読めなかったファイルと理由。 */
    public record Loaded(Optional<Profile> profile, List<String> problems) {}

    private ProfileFolder() {}

    /** フォルダがプロファイルか（関係ないフォルダを読み込まないため）。 */
    public static boolean isProfile(Path dir) {
        return !dir.getFileName().toString().startsWith(".")
                && (Files.isRegularFile(dir.resolve(HEAD)) || Files.isDirectory(dir.resolve(RULES)));
    }

    /** 読めないルールは飛ばして残りを読む。profile.json が無ければ既定値（ON・どこでも）。 */
    public static Loaded read(Path dir) {
        String name = dir.getFileName().toString();
        Head head;
        List<String> files;
        try {
            head = Files.exists(dir.resolve(HEAD)) ? parse(dir.resolve(HEAD), Head.class) : new Head();
            files = ruleFiles(dir);
        } catch (IOException | JsonParseException e) {
            return new Loaded(Optional.empty(), List.of(name + "/" + HEAD + ": " + e.getMessage()));
        }
        Profile p = head.toProfile();
        List<String> problems = new ArrayList<>();
        List<String> order = head.order == null ? List.of() : head.order;
        for (String stem : Ordered.apply(order, files.stream().map(RuleFileNames::stem).toList())) {
            String file = stem + RuleFileNames.SUFFIX;
            try {
                Path path = dir.resolve(RULES).resolve(file);
                Rule r = parse(path, Rule.class);
                // 名前を書いていないルールは、ファイル名をそのまま名前にする。
                if (r.name == null || !JsonParser.parseString(Files.readString(path)).getAsJsonObject().has("name")) r.name = stem;
                p.rules.add(r);
                p.files.put(file, new Profile.Saved("", ""));
            } catch (IOException | JsonParseException e) {
                problems.add(name + "/" + RULES + "/" + file + ": " + e.getMessage());
            }
        }
        ConfigManager.normalize(p);
        List<String> loaded = List.copyOf(p.files.keySet());
        for (int i = 0; i < loaded.size(); i++) p.files.put(loaded.get(i), saved(p.rules.get(i)));
        return new Loaded(Optional.of(p), List.copyOf(problems));
    }

    /**
     * 変わったルールのファイルだけを書き、消えたルールのファイルを消す。
     * 読み込んでいないファイル（書き間違いで読めなかったもの・あとから置かれたもの）には触らない。
     */
    public static void write(Path dir, Profile p) throws IOException {
        Path rules = dir.resolve(RULES);
        Files.createDirectories(rules);
        Set<String> foreign = new HashSet<>(ruleFiles(dir));
        foreign.removeAll(p.files.keySet());

        Map<String, String> current = new LinkedHashMap<>();
        p.files.forEach((file, saved) -> current.put(file, saved.name()));
        List<String> names = RuleFileNames.apply(p.rules.stream().map(r -> r.name).toList(), current, foreign);
        Map<Boolean, List<String>> stale = p.files.keySet().stream().filter(f -> !names.contains(f))
                .collect(Collectors.partitioningBy(f -> names.stream().anyMatch(f::equalsIgnoreCase)));
        // 大文字小文字だけ変わった名前は、区別しないファイルシステムで新しい方を消さないよう先に消す。
        for (String f : stale.get(true)) Files.deleteIfExists(rules.resolve(f));

        Map<String, Profile.Saved> written = new LinkedHashMap<>();
        for (int i = 0; i < names.size(); i++) {
            Profile.Saved now = saved(p.rules.get(i));
            if (!now.equals(p.files.get(names.get(i)))) Files.writeString(rules.resolve(names.get(i)), now.json());
            written.put(names.get(i), now);
        }
        String head = GSON.toJson(Head.of(p, KeepPlaces.apply(names.stream().map(RuleFileNames::stem).toList(), orderOnDisk(dir),
                foreign.stream().map(RuleFileNames::stem).collect(Collectors.toSet()))));
        Path headFile = dir.resolve(HEAD);
        if (Files.notExists(headFile) || !Files.readString(headFile).equals(head)) Files.writeString(headFile, head);

        for (String f : stale.get(false)) Files.deleteIfExists(rules.resolve(f));
        p.files.clear();
        p.files.putAll(written);
    }

    private static Profile.Saved saved(Rule r) {
        return new Profile.Saved(r.name, GSON.toJson(r));
    }

    /** フォルダごと消す（リンクの先は消さない）。 */
    public static void delete(Path dir) throws IOException {
        if (Files.notExists(dir)) return;
        List<Path> all;
        try (Stream<Path> paths = Files.walk(dir)) {
            all = paths.sorted(Comparator.reverseOrder()).toList();
        }
        for (Path path : all) Files.deleteIfExists(path);
    }

    private static List<String> orderOnDisk(Path dir) {
        try {
            Head h = Files.exists(dir.resolve(HEAD)) ? parse(dir.resolve(HEAD), Head.class) : new Head();
            return h.order == null ? List.of() : h.order;
        } catch (IOException | JsonParseException e) {
            return List.of();
        }
    }

    private static List<String> ruleFiles(Path dir) throws IOException {
        Path rules = dir.resolve(RULES);
        if (!Files.isDirectory(rules)) return List.of();
        try (Stream<Path> files = Files.list(rules)) {
            return files.filter(Files::isRegularFile).map(f -> f.getFileName().toString())
                    .filter(f -> f.endsWith(RuleFileNames.SUFFIX) && !f.startsWith(".")).sorted().toList();
        }
    }

    private static <T> T parse(Path file, Class<T> type) throws IOException {
        JsonElement json = JsonParser.parseString(Files.readString(file));
        if (!json.isJsonObject()) throw new JsonParseException("not a JSON object");
        return GSON.fromJson(json, type);
    }
}
