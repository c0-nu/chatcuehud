package com.c0.chatcuehud.online;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * オンラインの一覧（GitHub）からファイルを取る入口。利用者が画面で操作したときだけ呼ぶ（自動では通信しない）。
 * 送るのは GET の要求だけ（User-Agent は MOD 名と版）。結果はワーカーで返るので、画面へはゲームスレッドに戻してから渡す。
 */
public final class Fetch {
    /** 取得先。テストのときだけ -Dchatcue.catalog=&lt;URL&gt; で手元のサーバーに向けられる（設定ファイルからは変えられない）。 */
    public static final String BASE = baseUrl();
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    /** 通信は 1 本のスレッドで順に行う（都度スレッドを作らない）。 */
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ChatCue-online");
        t.setDaemon(true);
        return t;
    });
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .executor(WORKER)
            .build();

    private Fetch() {}

    /** BASE からの相対パス（例: profiles/index.json）を、maxKb までの大きさで取る。 */
    public static CompletableFuture<Fetched> apply(String path, int maxKb, String userAgent) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(BASE + path))
                .timeout(TIMEOUT)
                .header("User-Agent", userAgent)
                .GET()
                .build();
        return CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream())
                .thenApplyAsync(r -> read(r, maxKb), WORKER)
                .exceptionally(Fetch::failure);
    }

    private static Fetched read(HttpResponse<InputStream> response, int maxKb) {
        try (InputStream in = response.body()) {
            if (response.statusCode() != 200) return new Fetched.Failed(Fetched.Failure.STATUS, String.valueOf(response.statusCode()));
            byte[] bytes = in.readNBytes(maxKb * 1024 + 1);
            return bytes.length > maxKb * 1024
                    ? new Fetched.Failed(Fetched.Failure.TOO_LARGE, String.valueOf(maxKb))
                    : new Fetched.Ok(bytes);
        } catch (IOException e) {
            return failure(e);
        }
    }

    /** 外部の例外は境界でここだけ値にする。 */
    private static Fetched failure(Throwable t) {
        Throwable cause = t.getCause() != null && t instanceof java.util.concurrent.CompletionException ? t.getCause() : t;
        return cause instanceof HttpTimeoutException
                ? new Fetched.Failed(Fetched.Failure.TIMEOUT, "")
                : new Fetched.Failed(Fetched.Failure.NETWORK, cause.getClass().getSimpleName());
    }

    private static String baseUrl() {
        String override = System.getProperty("chatcue.catalog");
        String base = override == null || override.isBlank()
                ? "https://raw.githubusercontent.com/c0-nu/chatcuehud-profiles/main/" : override;
        return base.endsWith("/") ? base : base + "/";
    }
}
