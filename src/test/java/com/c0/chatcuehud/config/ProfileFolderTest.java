package com.c0.chatcuehud.config;

import com.google.gson.Gson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileFolderTest {
    @TempDir
    Path temp;
    private Path dir;

    @BeforeEach
    void dir() {
        dir = temp.resolve("demo");
    }

    private static Profile profile(String... rules) {
        Profile p = new Profile();
        for (String name : rules) p.rules.add(rule(name));
        return p;
    }

    private static Rule rule(String name) {
        Rule r = new Rule();
        r.name = name;
        r.pattern = name + " ping";
        return r;
    }

    private static List<String> names(Profile p) {
        return p.rules.stream().map(r -> r.name).toList();
    }

    private Profile read() {
        return ProfileFolder.read(dir).profile().orElseThrow();
    }

    private Path file(String rule) {
        return dir.resolve("rules").resolve(rule);
    }

    @Test
    void roundTripKeepsEverythingAndTheOrder() throws IOException {
        Profile p = profile("z", "a", "m");
        p.enabled = false;
        p.description = "説明";
        p.servers.add("hypixel.net");
        p.origin = new Origin();
        p.origin.id = "x";
        p.rules.getFirst().show = new Overlay();
        ProfileFolder.write(dir, p);
        assertEquals(new Gson().toJson(p), new Gson().toJson(read()));
    }

    @Test
    void onlyChangedRulesAreWritten() throws IOException {
        ProfileFolder.write(dir, profile("a", "b"));
        Files.writeString(file("a.json"), "{\"name\":\"a\",  \"pattern\":\"mine\"}"); // 手で書いた整形
        Profile p = read();
        p.rules.get(1).pattern = "changed";
        ProfileFolder.write(dir, p);
        assertEquals("{\"name\":\"a\",  \"pattern\":\"mine\"}", Files.readString(file("a.json")));
        assertEquals("changed", read().rules.get(1).pattern);
    }

    @Test
    void renamedAndDeletedRulesLeaveNoFiles() throws IOException {
        Profile p = profile("Wish", "b");
        ProfileFolder.write(dir, p);
        p.rules.getFirst().name = "wish";
        p.rules.remove(1);
        ProfileFolder.write(dir, p);
        try (var files = Files.list(dir.resolve("rules"))) {
            assertEquals(List.of("wish.json"), files.map(f -> f.getFileName().toString()).toList());
        }
    }

    @Test
    void aBrokenRuleIsSkippedAndSurvivesSaving() throws IOException {
        ProfileFolder.write(dir, profile("a", "b", "c"));
        Files.writeString(file("b.json"), "{ oops");
        var loaded = ProfileFolder.read(dir);
        assertEquals(1, loaded.problems().size());
        Profile p = loaded.profile().orElseThrow();
        p.rules.add(rule("b"));
        ProfileFolder.write(dir, p);
        assertEquals("{ oops", Files.readString(file("b.json")));
        Files.writeString(file("b.json"), "{\"name\": \"fixed\"}");
        assertEquals(List.of("a", "fixed", "c", "b"), names(read()));
    }

    @Test
    void handPlacedRuleWithoutNameUsesTheFileName() throws IOException {
        Files.createDirectories(dir.resolve("rules"));
        Files.writeString(file("my rule.json"), "{\"pattern\": \"x\"}");
        assertTrue(ProfileFolder.isProfile(dir));
        assertEquals(List.of("my rule"), names(read()));
        assertTrue(read().enabled);
    }

    @Test
    void brokenHeadIsReported() throws IOException {
        ProfileFolder.write(dir, profile("a"));
        Files.writeString(dir.resolve("profile.json"), "[]");
        assertTrue(ProfileFolder.read(dir).profile().isEmpty());
        assertEquals(1, ProfileFolder.read(dir).problems().size());
    }

    @Test
    void deleteRemovesTheWholeFolder() throws IOException {
        ProfileFolder.write(dir, profile("a"));
        ProfileFolder.delete(dir);
        assertFalse(Files.exists(dir));
    }
}
