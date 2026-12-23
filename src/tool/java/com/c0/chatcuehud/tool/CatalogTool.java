package com.c0.chatcuehud.tool;

import com.c0.chatcuehud.catalog.BuildIndex;
import com.c0.chatcuehud.catalog.Built;
import com.c0.chatcuehud.catalog.Bundle;
import com.c0.chatcuehud.catalog.Entry;
import com.c0.chatcuehud.catalog.Submitted;
import com.c0.chatcuehud.catalog.WriteIndex;
import com.c0.chatcuehud.config.ProfileFolder;
import com.c0.chatcuehud.folder.RuleFileNames;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * プロファイル用リポジトリの CI から呼ぶツール（入口）。profiles/&lt;id&gt;/ のフォルダを
 * 1 つの JSON にまとめ（{@link Bundle}）、{@link BuildIndex} で調べる。
 *
 * <pre>
 * ./gradlew catalogIndex -PprofilesRepo=&lt;リポジトリの場所&gt;          調べるだけ（PR 用）
 * ./gradlew catalogIndex -PprofilesRepo=&lt;リポジトリの場所&gt; -Pwrite  配布用の profiles/&lt;id&gt;.json と index.json も書く（main 用）
 * </pre>
 * 問題があれば終了コード 1。チャットを変えるプロファイルの id は「CHANGES_CHAT: a,b」の行に出す。
 */
public final class CatalogTool {
    private CatalogTool() {}

    public static void main(String[] args) throws IOException {
        if (args.length < 1 || args[0].isBlank()) {
            System.err.println("usage: CatalogTool <profiles repository> [--write]");
            System.exit(2);
        }
        Path repo = Path.of(args[0]);
        boolean write = List.of(args).contains("--write");
        Path dir = repo.resolve("profiles");
        List<Bundle.Result> bundles = bundles(dir);
        List<Submitted> files = bundles.stream().flatMap(b -> b.file().stream()).toList();
        Built built = BuildIndex.apply(files);
        List<String> alone = withoutFolder(dir);
        List<Built.Problem> problems = Stream.of(
                bundles.stream().flatMap(b -> b.problems().stream()),
                built.problems().stream(),
                // main では、フォルダを消したあとに残った配布用のファイル。PR では、1 つの JSON のままの投稿。
                write ? Stream.<Built.Problem>empty() : alone.stream().map(id -> new Built.Problem(id, Built.Kind.BAD_FILE,
                        "profiles/" + id + ".json is generated; submit the folder profiles/" + id + "/ (or delete this file too)")))
                .flatMap(s -> s).toList();

        problems.forEach(p -> System.out.println(
                "PROBLEM " + p.id() + ": " + p.kind() + (p.detail().isEmpty() ? "" : " (" + p.detail() + ")")));
        System.out.println("OK " + built.index().profiles().size() + " profile(s)");
        System.out.println("CHANGES_CHAT: " + built.index().profiles().stream()
                .filter(Entry::changesChat).map(Entry::id).collect(Collectors.joining(",")));
        // 問題があるときは何も書かない（配っているものを半端に変えない）。
        if (write && problems.isEmpty()) {
            for (Submitted f : files) Files.write(dir.resolve(f.id() + ".json"), f.bytes());
            for (String id : alone) Files.delete(dir.resolve(id + ".json"));
            Files.writeString(dir.resolve("index.json"), WriteIndex.apply(built.index()), StandardCharsets.UTF_8);
        }
        if (!problems.isEmpty()) System.exit(1);
    }

    /** profiles/ の下の 1 フォルダ = 1 プロファイルを、配布用の 1 ファイルにまとめる。 */
    private static List<Bundle.Result> bundles(Path dir) throws IOException {
        List<Bundle.Result> out = new ArrayList<>();
        for (Path folder : list(dir, Files::isDirectory)) {
            String id = folder.getFileName().toString();
            Path head = folder.resolve(ProfileFolder.HEAD);
            Path rulesDir = folder.resolve(ProfileFolder.RULES);
            Map<String, String> rules = new LinkedHashMap<>();
            if (Files.isDirectory(rulesDir)) {
                for (Path f : list(rulesDir, CatalogTool::isJson)) rules.put(RuleFileNames.stem(f.getFileName().toString()), Files.readString(f));
            }
            out.add(Files.isRegularFile(head) ? Bundle.apply(id, Files.readString(head), rules)
                    : new Bundle.Result(Optional.empty(), List.of(new Built.Problem(id, Built.Kind.BAD_FILE, "no profile.json"))));
        }
        return out;
    }

    /** フォルダの無い 1 つの JSON（書き出したファイルをそのまま置いたもの）の id。 */
    private static List<String> withoutFolder(Path dir) throws IOException {
        return list(dir, CatalogTool::isJson).stream()
                .map(f -> RuleFileNames.stem(f.getFileName().toString()))
                .filter(id -> !id.equals("index") && !Files.isDirectory(dir.resolve(id)))
                .toList();
    }

    private static boolean isJson(Path f) {
        return Files.isRegularFile(f) && f.getFileName().toString().endsWith(RuleFileNames.SUFFIX);
    }

    private static List<Path> list(Path dir, Predicate<Path> wanted) throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(wanted).sorted().toList();
        }
    }
}
