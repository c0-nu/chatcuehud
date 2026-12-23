package com.c0.chatcuehud.catalog;

import com.c0.chatcuehud.config.Origin;
import com.c0.chatcuehud.config.Overlay;
import com.c0.chatcuehud.config.Profile;
import com.c0.chatcuehud.config.Rule;
import com.c0.chatcuehud.share.Decode;
import com.c0.chatcuehud.share.Decoded;
import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogTest {
    private static final String V1 = "a".repeat(64);
    private static final String V2 = "b".repeat(64);

    private static Profile profile(String pattern) {
        Profile p = new Profile();
        p.description = "d";
        p.servers = List.of("hypixel.net");
        Rule r = new Rule();
        r.name = "r";
        r.pattern = pattern;
        r.match = "contains";
        r.show = new Overlay();
        r.show.text = "hi";
        p.rules = List.of(r);
        return p;
    }

    private static Submitted file(String id, String json) {
        return new Submitted(id, json.getBytes(StandardCharsets.UTF_8));
    }

    // ---- ValidId

    @Test
    void ids() {
        assertTrue(ValidId.apply("hypixel-healer"));
        assertTrue(ValidId.apply("a"));
        assertFalse(ValidId.apply("Hypixel"));
        assertFalse(ValidId.apply("-a"));
        assertFalse(ValidId.apply("a-"));
        assertFalse(ValidId.apply("../x"));
        assertFalse(ValidId.apply("a".repeat(41)));
        assertFalse(ValidId.apply(null));
    }

    // ---- ReadIndex

    @Test
    void readsIndexAndSkipsBrokenEntries() {
        String json = """
                {"format":1,"profiles":[
                  {"id":"good","name":"Good","description":"x","servers":["a.net"],"rules":2,"version":"%s","size":10,"changesChat":true},
                  {"id":"BAD","version":"%s"},
                  {"id":"noversion"},
                  {"id":"good","version":"%s"},
                  {"id":"plain","version":"%s","unknown":1}
                ]}""".formatted(V1, V1, V2, V2);
        Index index = assertInstanceOf(IndexRead.Ok.class, ReadIndex.apply(json)).index();
        assertEquals(List.of("good", "plain"), index.profiles().stream().map(Entry::id).toList());
        Entry good = index.profiles().get(0);
        assertEquals(new Entry("good", "Good", "x", List.of("a.net"), 2, V1, 10, true), good);
        assertEquals("profiles/good.json", good.path());
        assertEquals("plain", index.profiles().get(1).name());
    }

    @Test
    void indexFailures() {
        assertEquals(IndexRead.Failure.BAD_JSON, failure("not json"));
        assertEquals(IndexRead.Failure.BAD_JSON, failure("[]"));
        assertEquals(IndexRead.Failure.BAD_JSON, failure("{\"profiles\":[]}"));
        assertEquals(IndexRead.Failure.BAD_JSON, failure("{\"format\":1}"));
        assertEquals(IndexRead.Failure.NEWER_FORMAT, failure("{\"format\":2,\"profiles\":[]}"));
    }

    private static IndexRead.Failure failure(String json) {
        return assertInstanceOf(IndexRead.Failed.class, ReadIndex.apply(json)).failure();
    }

    @Test
    void writeThenReadIsTheSame() {
        Index index = new Index(1, List.of(new Entry("a", "A", "", List.of(), 1, V1, 5, false)));
        assertEquals(index, assertInstanceOf(IndexRead.Ok.class, ReadIndex.apply(WriteIndex.apply(index))).index());
    }

    // ---- Fingerprint

    @Test
    void fingerprintIgnoresOnOffOriginAndDefaults() {
        Profile a = profile("x");
        Profile b = profile("x");
        b.enabled = false;
        b.exportName = "other";
        b.origin = new Origin();
        assertEquals(Fingerprint.apply(a), Fingerprint.apply(b));

        // JSON に書かれていない項目（既定値）と、書かれている既定値は同じ扱い
        Profile fromSparse = ((Decoded.Ok) Decode.apply("""
                {"description":"d","servers":["hypixel.net"],"rules":[{"name":"r","pattern":"x","match":"contains","show":{"text":"hi"}}]}""")).profile();
        Profile roundTrip = new Gson().fromJson(new Gson().toJson(a), Profile.class);
        assertEquals(Fingerprint.apply(a), Fingerprint.apply(fromSparse));
        assertEquals(Fingerprint.apply(a), Fingerprint.apply(roundTrip));
    }

    @Test
    void fingerprintSeesEdits() {
        String base = Fingerprint.apply(profile("x"));
        assertNotEquals(base, Fingerprint.apply(profile("y")));
        Profile p = profile("x");
        p.rules.get(0).show.text = "changed";
        assertNotEquals(base, Fingerprint.apply(p));
        Profile q = profile("x");
        q.description = "changed";
        assertNotEquals(base, Fingerprint.apply(q));
    }

    // ---- Compare / InstalledOf

    @Test
    void states() {
        Entry e = new Entry("a", "A", "", List.of(), 1, V2, 1, false);
        assertEquals(State.NEW, Compare.apply(e, Optional.empty()));
        assertEquals(State.CURRENT, Compare.apply(e, Optional.of(new Installed("p", "a", V2, "f", "f"))));
        assertEquals(State.UPDATE, Compare.apply(e, Optional.of(new Installed("p", "a", V1, "f", "f"))));
        assertEquals(State.EDITED, Compare.apply(e, Optional.of(new Installed("p", "a", V2, "f", "g"))));
        assertEquals(State.EDITED_UPDATE, Compare.apply(e, Optional.of(new Installed("p", "a", V1, "f", "g"))));
    }

    @Test
    void installedOnlyListsProfilesWithOrigin() {
        Profile online = profile("x");
        online.origin = new Origin();
        online.origin.id = "a";
        online.origin.version = V1;
        online.origin.base = Fingerprint.apply(online);
        List<Installed> list = InstalledOf.apply(Map.of("mine", profile("x"), "from-online", online));
        assertEquals(1, list.size());
        assertEquals("from-online", list.get(0).profile());
        assertFalse(list.get(0).edited());
    }

    @Test
    void originIsNotTakenFromFiles() {
        Profile p = ((Decoded.Ok) Decode.apply("{\"rules\":[],\"origin\":{\"id\":\"a\",\"version\":\"v\",\"base\":\"b\"}}")).profile();
        assertNull(p.origin);
    }

    // ---- BuildIndex

    @Test
    void buildsIndexAndReportsProblems() {
        String good = new Gson().toJson(profile("x"));
        Built built = BuildIndex.apply(List.of(
                file("zeta", good),
                file("alpha", good.replace("\"description\":\"d\"", "\"description\":\"d\",\"exportName\":\"Alpha!\"")),
                file("Bad_Id", good),
                file("code", "CUE1:abc"),
                file("empty", "{\"rules\":[]}"),
                file("broken", "{\"rules\":[{\"name\":\"r\",\"pattern\":\"(\"}]}"),
                file("slow", "{\"rules\":[{\"name\":\"r\",\"pattern\":\"(.*a){25}$\"}]}"),
                file("image", "{\"rules\":[{\"name\":\"r\",\"pattern\":\"x\",\"show\":{\"image\":\"a.png\"}}]}"),
                file("big", "{\"rules\":[],\"description\":\"" + "x".repeat(BuildIndex.MAX_KB * 1024) + "\"}"),
                file("chat", "{\"rules\":[{\"name\":\"r\",\"pattern\":\"x\",\"cancelMessage\":true}]}")));

        assertEquals(List.of("alpha", "chat", "zeta"), built.index().profiles().stream().map(Entry::id).toList());
        Entry alpha = built.index().profiles().get(0);
        assertEquals("Alpha!", alpha.name());
        assertEquals(1, alpha.rules());
        assertEquals(List.of("hypixel.net"), alpha.servers());
        assertTrue(built.index().profiles().get(1).changesChat());
        assertEquals(Hash.apply(good.getBytes(StandardCharsets.UTF_8)), built.index().profiles().get(2).version());

        assertEquals(Map.of(
                        "Bad_Id", Built.Kind.BAD_ID,
                        "code", Built.Kind.BAD_FILE,
                        "empty", Built.Kind.NO_RULES,
                        "broken", Built.Kind.BAD_PATTERN,
                        "slow", Built.Kind.SLOW_PATTERN,
                        "image", Built.Kind.USES_IMAGE,
                        "big", Built.Kind.TOO_LARGE),
                built.problems().stream().collect(java.util.stream.Collectors.toMap(Built.Problem::id, Built.Problem::kind)));
    }

    // ---- Bundle

    @Test
    void bundlesAFolderInOrderWithoutLocalState() {
        var result = Bundle.apply("demo", """
                {"enabled":false,"description":"d","servers":["a.net"],"order":["z"],"origin":{"id":"x"}}""",
                Map.of("a", "{\"pattern\":\"1\"}", "z", "{\"name\":\"Z\",\"pattern\":\"2\"}"));
        String json = new String(result.file().orElseThrow().bytes(), StandardCharsets.UTF_8);
        Profile p = assertInstanceOf(Decoded.Ok.class, Decode.apply(json)).profile();
        assertEquals(List.of("Z", "a"), p.rules.stream().map(r -> r.name).toList());
        assertEquals("d", p.description);
        assertTrue(p.enabled);
        assertFalse(json.contains("origin"));
        assertFalse(json.contains("ignoreCase"), "defaults are not filled in");
    }

    @Test
    void bundleReportsEveryUnreadableFile() {
        var result = Bundle.apply("demo", "[]", Map.of("a", "{ oops", "b", "{}"));
        assertTrue(result.file().isEmpty());
        assertEquals(2, result.problems().size());
        assertTrue(result.problems().stream().allMatch(p -> p.kind() == Built.Kind.BAD_FILE));
    }
}
