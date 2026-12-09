package com.c0.chatcuehud.config;

import com.c0.chatcuehud.ChatCueClient;
import com.c0.chatcuehud.share.Decode;
import com.c0.chatcuehud.share.Decoded;
import com.c0.chatcuehud.share.Encode;
import com.c0.chatcuehud.share.Incoming;
import com.c0.chatcuehud.share.SuggestName;
import com.c0.chatcuehud.trash.Entry;
import com.c0.chatcuehud.trash.Expired;
import com.c0.chatcuehud.trash.Format;
import com.c0.chatcuehud.trash.Parse;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Global settings + every profile in config/chatcuehud/profiles/. Profiles are independent:
 * each can be switched on/off and limited to servers, and all active ones are checked.
 */
public final class ConfigManager {
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    /** Prefix of the compact share code (gzip + base64 of the profile JSON). */
    public static final String SHARE_PREFIX = Decode.SHARE_PREFIX;

    private static TriggerConfig config = new TriggerConfig();
    private static final Map<String, Profile> PROFILES = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private static String diskSignature = "";
    private static String lastError = null;

    private ConfigManager() {}

    // ---------------------------------------------------------------- paths

    public static Path dir() {
        return FabricLoader.getInstance().getConfigDir().resolve(ChatCueClient.MOD_ID);
    }

    private static Path oldDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("chattrigger");
    }

    public static Path file() {
        return dir().resolve("config.json");
    }

    public static Path imagesDir() {
        return dir().resolve("images");
    }

    public static Path profilesDir() {
        return dir().resolve("profiles");
    }

    public static Path exportsDir() {
        return dir().resolve("exports");
    }

    /** 削除したプロファイルの置き場所。{@link Expired#KEEP} を過ぎたものは読み込み時に消す。 */
    public static Path trashDir() {
        return dir().resolve("trash");
    }

    public static Path profileFile(String name) {
        return profilesDir().resolve(name + ".json");
    }

    // ---------------------------------------------------------------- state

    public static TriggerConfig get() {
        return config;
    }

    /** All profiles, sorted by name. Do not add/remove directly; use the methods below. */
    public static Map<String, Profile> profiles() {
        return PROFILES;
    }

    public static Profile profile(String name) {
        return name == null ? null : PROFILES.get(name);
    }

    public static List<String> names() {
        return new ArrayList<>(PROFILES.keySet());
    }

    public static String lastError() {
        return lastError;
    }

    /** True if the profile is switched on and allowed on the current server. */
    public static boolean isActive(Profile p) {
        return p.enabled && serverAllowed(p);
    }

    public static boolean serverAllowed(Profile p) {
        if (p.servers == null || p.servers.isEmpty()) return true;
        String host = currentServerHost();
        if (host == null) return false;
        for (String s : p.servers) {
            String want = s.toLowerCase(Locale.ROOT).trim();
            if (!want.isEmpty() && (host.equals(want) || host.endsWith("." + want))) return true;
        }
        return false;
    }

    /** Host of the multiplayer server we're on (lowercase, no port), or null. */
    public static String currentServerHost() {
        var server = Minecraft.getInstance().getCurrentServer();
        if (server == null || server.ip == null) return null;
        return server.ip.toLowerCase(Locale.ROOT).trim().replaceAll(":\\d+$", "");
    }

    /** Profile names are used as file names, so keep them simple. */
    public static boolean isValidProfileName(String name) {
        return name != null && name.matches("[\\p{L}\\p{N}_\\-.]{1,48}") && !name.startsWith(".");
    }

    // ---------------------------------------------------------------- load / save

    /** Loads config.json and every profile. Returns true on success. */
    public static boolean load() {
        try {
            migrateOldFolder();
            Files.createDirectories(imagesDir());
            Files.createDirectories(profilesDir());
            Files.createDirectories(exportsDir());
            Expired.apply(trashEntries(), Instant.now()).forEach(ConfigManager::purgeTrash);

            TriggerConfig loaded = Files.exists(file()) ? read(file(), TriggerConfig.class) : null;
            if (loaded == null) loaded = new TriggerConfig();
            boolean rewrite = Files.notExists(file()) || loaded.rules != null || loaded.activeProfile != null;
            if (loaded.rules != null) {
                // v0.1: rules inside config.json
                Profile migrated = new Profile();
                migrated.rules = loaded.rules;
                if (Files.notExists(profileFile("default"))) write(profileFile("default"), migrated);
            }
            Map<String, Profile> fresh = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            try (Stream<Path> files = Files.list(profilesDir())) {
                for (Path f : files.sorted().toList()) {
                    String fn = f.getFileName().toString();
                    if (!fn.endsWith(".json")) continue;
                    String name = fn.substring(0, fn.length() - 5);
                    try {
                        fresh.put(name, normalize(read(f, Profile.class)));
                    } catch (Exception e) {
                        throw new IOException(fn + ": " + e.getMessage(), e);
                    }
                }
            }
            if (loaded.activeProfile != null) {
                // v0.2: only one profile was active. Keep that behaviour once.
                for (var e : fresh.entrySet()) {
                    e.getValue().enabled = e.getKey().equalsIgnoreCase(loaded.activeProfile);
                    write(profileFile(e.getKey()), e.getValue());
                }
            }
            loaded.rules = null;
            loaded.activeProfile = null;
            config = loaded;
            if (rewrite) write(file(), config);
            PROFILES.clear();
            PROFILES.putAll(fresh);
            refreshSignature();
            lastError = null;
            ChatCueClient.LOGGER.info("Loaded {} profile(s)", PROFILES.size());
            return true;
        } catch (Exception e) {
            // Keep the previous rules so a typo doesn't wipe working ones.
            lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            refreshSignature();
            ChatCueClient.LOGGER.error("Failed to load Chat Cue HUD config", e);
            return false;
        }
    }

    /** Copies the v0.1/v0.2 folder (config/chattrigger) the first time. */
    private static void migrateOldFolder() throws IOException {
        Path old = oldDir();
        if (Files.exists(dir()) || !Files.isDirectory(old)) return;
        Files.createDirectories(dir());
        for (String sub : List.of("profiles", "images", "exports")) {
            Path from = old.resolve(sub);
            if (!Files.isDirectory(from)) continue;
            Path to = dir().resolve(sub);
            Files.createDirectories(to);
            try (Stream<Path> files = Files.list(from)) {
                for (Path f : files.filter(Files::isRegularFile).toList()) {
                    Files.copy(f, to.resolve(f.getFileName()), StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        if (Files.exists(old.resolve("config.json"))) Files.copy(old.resolve("config.json"), file());
        ChatCueClient.LOGGER.info("Copied settings from {} to {}", old, dir());
    }

    /** True if any file changed on disk since the last load/save. */
    public static boolean changedOnDisk() {
        return !signature().equals(diskSignature);
    }

    private static void refreshSignature() {
        diskSignature = signature();
    }

    private static String signature() {
        StringBuilder sb = new StringBuilder();
        try {
            if (Files.exists(file())) sb.append(Files.getLastModifiedTime(file()).toMillis()).append(';');
            if (Files.isDirectory(profilesDir())) {
                try (Stream<Path> files = Files.list(profilesDir())) {
                    for (Path f : files.sorted().toList()) {
                        sb.append(f.getFileName()).append('@').append(Files.getLastModifiedTime(f).toMillis())
                                .append('#').append(Files.size(f)).append(';');
                    }
                }
            }
        } catch (IOException ignored) {}
        return sb.toString();
    }

    public static void saveConfig() {
        try {
            write(file(), config);
        } catch (IOException e) {
            ChatCueClient.LOGGER.error("Failed to save config.json", e);
        }
        refreshSignature();
    }

    public static void saveProfile(String name) {
        Profile p = PROFILES.get(name);
        if (p == null) return;
        try {
            write(profileFile(name), p);
        } catch (IOException e) {
            ChatCueClient.LOGGER.error("Failed to save profile {}", name, e);
        }
        refreshSignature();
    }

    // ---------------------------------------------------------------- profiles

    public static boolean createProfile(String name, Profile content) {
        if (!isValidProfileName(name) || PROFILES.containsKey(name) || Files.exists(profileFile(name))) return false;
        Profile p = normalize(content == null ? new Profile() : content);
        p.exportName = null;
        PROFILES.put(name, p);
        saveProfile(name);
        return true;
    }

    /** 読み込み確認から作るとき用。ON/OFF は利用者が確認画面で選んだ値にする。 */
    public static boolean createProfile(String name, Profile content, boolean enabled) {
        Profile p = copy(content);
        p.enabled = enabled;
        return createProfile(name, p);
    }

    /**
     * オンラインの一覧からの更新で上書きする。今の中身はゴミ箱へ移す（戻せる）。
     * ゴミ箱へ移せなかったときは何も変えずに false を返す。
     */
    public static boolean replaceProfile(String name, Profile content, boolean enabled) {
        if (PROFILES.containsKey(name) && !deleteProfile(name)) return false;
        return createProfile(name, content, enabled);
    }

    /** Moves the profile into trash/ instead of deleting it (restorable from the trash screen). */
    public static boolean deleteProfile(String name) {
        Profile p = PROFILES.get(name);
        if (p == null) return false;
        try {
            write(trashDir().resolve(Format.apply(name, Instant.now(), ZoneId.systemDefault())), p);
            Files.deleteIfExists(profileFile(name));
        } catch (IOException e) {
            ChatCueClient.LOGGER.error("Failed to move profile {} to the trash", name, e);
            return false;
        }
        PROFILES.remove(name);
        refreshSignature();
        return true;
    }

    // ---------------------------------------------------------------- trash

    /** Profiles in trash/, newest first. Files that don't look like ours are left alone. */
    public static List<Entry> trashEntries() {
        if (!Files.isDirectory(trashDir())) return List.of();
        try (Stream<Path> files = Files.list(trashDir())) {
            return files.map(f -> Parse.apply(f.getFileName().toString(), ZoneId.systemDefault()))
                    .flatMap(Optional::stream)
                    .sorted(Comparator.comparing(Entry::deletedAt).reversed())
                    .toList();
        } catch (IOException e) {
            ChatCueClient.LOGGER.warn("Failed to list the trash", e);
            return List.of();
        }
    }

    /** Puts a trashed profile back. Returns the name it got (name-2 etc. if the old name is taken). */
    public static Optional<String> restoreProfile(Entry entry) {
        Path f = trashDir().resolve(entry.fileName());
        try {
            Profile p = read(f, Profile.class);
            if (p == null) return Optional.empty();
            String name = uniqueProfileName(entry.profile());
            Profile restored = normalize(p);
            write(profileFile(name), restored);
            Files.deleteIfExists(f);
            PROFILES.put(name, restored);
            refreshSignature();
            return Optional.of(name);
        } catch (IOException | JsonParseException e) {
            ChatCueClient.LOGGER.error("Failed to restore {}", entry.fileName(), e);
            return Optional.empty();
        }
    }

    /** Deletes a trashed profile for good. */
    public static boolean purgeTrash(Entry entry) {
        try {
            Files.deleteIfExists(trashDir().resolve(entry.fileName()));
            return true;
        } catch (IOException e) {
            ChatCueClient.LOGGER.error("Failed to delete {}", entry.fileName(), e);
            return false;
        }
    }

    public static boolean renameProfile(String from, String to) {
        Profile p = PROFILES.get(from);
        if (p == null || !isValidProfileName(to) || PROFILES.containsKey(to)) return false;
        try {
            Files.deleteIfExists(profileFile(from));
        } catch (IOException e) {
            return false;
        }
        PROFILES.remove(from);
        PROFILES.put(to, p);
        saveProfile(to);
        return true;
    }

    /** Returns base, base-2, base-3 ... so the name is free. */
    public static String uniqueProfileName(String base) {
        String b = base == null ? "" : base.replaceAll("[^\\p{L}\\p{N}_\\-.]", "_");
        if (b.isEmpty() || b.startsWith(".")) b = "imported";
        if (b.length() > 40) b = b.substring(0, 40);
        String name = b;
        for (int i = 2; PROFILES.containsKey(name) || Files.exists(profileFile(name)); i++) name = b + "-" + i;
        return name;
    }

    public static Profile copy(Profile p) {
        return normalize(GSON.fromJson(GSON.toJson(p), Profile.class));
    }

    // ---------------------------------------------------------------- rules

    public static Rule copy(Rule r) {
        return GSON.fromJson(GSON.toJson(r), Rule.class);
    }

    public static Rule findRule(String profile, String name) {
        Profile p = PROFILES.get(profile);
        if (p == null) return null;
        for (Rule r : p.rules) if (name.equals(r.name)) return r;
        return null;
    }

    /** Returns base, or base-2, base-3 ... so rule names stay unique in the profile. */
    public static String uniqueRuleName(String profile, String base) {
        if (base == null || base.isBlank()) base = "rule";
        String name = base;
        for (int i = 2; findRule(profile, name) != null; i++) name = base + "-" + i;
        return name;
    }

    // ---------------------------------------------------------------- export / import

    /** Writes the profile to exports/<name>-<time>.json and returns the path. */
    public static Path exportToFile(String name) throws IOException {
        Files.createDirectories(exportsDir());
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path out = exportsDir().resolve(name + "-" + stamp + ".json");
        write(out, exportCopy(name));
        return out;
    }

    /** Compact one-line code for sharing in chat / Discord. */
    public static String shareCode(String profileName) {
        return toShareCode(exportCopy(profileName));
    }

    public static String toShareCode(Object profileOrRule) {
        return Encode.apply(profileOrRule);
    }

    private static Profile exportCopy(String name) {
        Profile p = copy(Objects.requireNonNull(PROFILES.get(name), name));
        p.exportName = name;
        p.origin = null;
        return p;
    }

    /**
     * 確認画面を通さずに新しいプロファイルとして読み込む（ゲーム内テスト用）。付いた名前を返す。
     * 利用者の操作からの読み込みは {@code gui.ImportScreen} を通す。
     */
    public static String importAsProfile(String text, String preferredName) throws Exception {
        return importDecoded(Incoming.fromClipboard(text, Optional.ofNullable(preferredName)));
    }

    /** ファイルから確認なしで読み込む（ゲーム内テスト用）。 */
    public static String importFile(Path file) throws Exception {
        return importDecoded(Incoming.fromFile(file.getFileName().toString(), Files.readString(file, StandardCharsets.UTF_8)));
    }

    private static String importDecoded(Incoming in) {
        if (!(in.decoded() instanceof Decoded.Ok(Profile p))) throw new IllegalArgumentException(String.valueOf(in.decoded()));
        String name = uniqueProfileName(SuggestName.apply(in.preferredName(), in.fileName(), p));
        if (!createProfile(name, p)) throw new IllegalArgumentException("cannot create profile " + name);
        return name;
    }

    /** images/ 以下の PNG を、ルールの image 欄と同じ書き方（/ 区切りの相対パス）で返す。 */
    public static Set<String> imageNames() {
        Path base = imagesDir();
        if (!Files.isDirectory(base)) return Set.of();
        try (Stream<Path> files = Files.walk(base)) {
            return files.filter(Files::isRegularFile)
                    .map(f -> base.relativize(f).toString().replace('\\', '/'))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException e) {
            return Set.of();
        }
    }

    // ---------------------------------------------------------------- helpers

    private static Profile normalize(Profile p) {
        if (p == null) p = new Profile();
        if (p.rules == null) p.rules = new ArrayList<>();
        p.rules.removeIf(Objects::isNull);
        if (p.servers == null) p.servers = new ArrayList<>();
        if (p.description == null) p.description = "";
        for (Rule r : p.rules) {
            if (r.hide == null) r.hide = new ArrayList<>();
            if (r.requireVisible == null) r.requireVisible = new ArrayList<>();
            if (r.requireHidden == null) r.requireHidden = new ArrayList<>();
            if (r.count < 1) r.count = 1;
        }
        return p;
    }

    private static <T> T read(Path path, Class<T> type) throws IOException {
        JsonElement json = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));
        if (json.isJsonNull()) return null;
        return GSON.fromJson(json, type);
    }

    private static void write(Path path, Object value) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, GSON.toJson(value), StandardCharsets.UTF_8);
    }
}
