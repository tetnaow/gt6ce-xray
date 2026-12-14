import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

/**
 * 极简 GitHub REST 调用器：本机 Schannel TLS 故障，git 自带 curl 与 .NET 都不可用，
 * 所以统一走 JDK 的 JSSE。token 只从 GITHUB_TOKEN 环境变量读取，不打印、不落盘。
 *
 * <p>用法：GITHUB_TOKEN=... java GhApi.java &lt;METHOD&gt; &lt;path&gt; [bodyFile]
 * 例如：java GhApi.java PATCH /repos/owner/repo body.json</p>
 */
public final class GhApi {
    private static final String API = "https://api.github.com";

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("usage: <METHOD> <path> [bodyFile]");
            System.exit(2);
        }
        String method = args[0].toUpperCase();
        String path = args[1].startsWith("http") ? args[1] : API + args[1];
        String token = System.getenv("GITHUB_TOKEN");
        if (token == null || token.isBlank()) {
            System.err.println("GITHUB_TOKEN 未设置");
            System.exit(2);
        }

        HttpClient client = HttpClient.newBuilder()
                .proxy(ProxySelector.of(new InetSocketAddress("127.0.0.1", 9674)))
                .connectTimeout(Duration.ofSeconds(20))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(path))
                .timeout(Duration.ofMinutes(2))
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "gt6ce-xray-tool");

        if (args.length >= 3) {
            String body = Files.readString(Path.of(args[2]), StandardCharsets.UTF_8);
            builder.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }

        HttpResponse<String> response = client.send(builder.build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        System.out.println(method + " " + path + " -> HTTP " + response.statusCode());
        String body = response.body();
        System.out.println(body.length() <= 1200 ? body : body.substring(0, 1200) + "…");
        if (response.statusCode() / 100 != 2) {
            System.exit(1);
        }
    }
}
