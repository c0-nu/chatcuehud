package com.c0.chatcuehud.tool;

import com.c0.chatcuehud.catalog.BuildIndex;
import com.c0.chatcuehud.catalog.Built;
import com.c0.chatcuehud.catalog.Entry;
import com.c0.chatcuehud.catalog.Submitted;
import com.c0.chatcuehud.catalog.WriteIndex;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * プロファイル用リポジトリの CI から呼ぶツール（入口）。profiles/*.json を {@link BuildIndex} で調べる。
 *
 * <pre>
 * ./gradlew catalogIndex -PprofilesRepo=&lt;リポジトリの場所&gt;          調べるだけ（PR 用）
 * ./gradlew catalogIndex -PprofilesRepo=&lt;リポジトリの場所&gt; -Pwrite  profiles/index.json も書く（main 用）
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
        Built built = BuildIndex.apply(read(repo.resolve("profiles")));

        built.problems().forEach(p -> System.out.println(
                "PROBLEM " + p.id() + ": " + p.kind() + (p.detail().isEmpty() ? "" : " (" + p.detail() + ")")));
        System.out.println("OK " + built.index().profiles().size() + " profile(s)");
        System.out.println("CHANGES_CHAT: " + built.index().profiles().stream()
                .filter(Entry::changesChat).map(Entry::id).collect(Collectors.joining(",")));
        if (write) Files.writeString(repo.resolve("profiles/index.json"), WriteIndex.apply(built.index()), StandardCharsets.UTF_8);
        if (!built.problems().isEmpty()) System.exit(1);
    }

    private static List<Submitted> read(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(f -> f.getFileName().toString().endsWith(".json"))
                    .filter(f -> !f.getFileName().toString().equals("index.json"))
                    .map(f -> {
                        String name = f.getFileName().toString();
                        try {
                            return new Submitted(name.substring(0, name.length() - ".json".length()), Files.readAllBytes(f));
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    })
                    .toList();
        }
    }
}
