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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 用 GitHub REST API 创建 release 并上传资源文件。
 *
 * <p>本机 Schannel TLS 故障，git 自带 curl 与 .NET 都不行，这里用 JDK 的 JSSE 走 HTTPS。
 * token 只从环境变量 GITHUB_TOKEN 读取，不落盘、不打印。</p>
 *
 * <p>用法：GITHUB_TOKEN=... java GhRelease.java <owner/repo> <tag> <name> <body.md> <asset></p>
 */
public final class GhRelease {
    private static final String API = "https://api.github.com";
    private static final String UPLOADS = "https://uploads.github.com";

    public static void main(String[] args) throws Exception {
        if (args.length < 5) {
            System.err.println("usage: <owner/repo> <tag> <name> <body.md> <asset>");
            System.exit(2);
        }
        String repo = args[0];
        String tag = args[1];
        String name = args[2];
        Path bodyFile = Path.of(args[3]);
        Path asset = Path.of(args[4]);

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

        String body = Files.readString(bodyFile, StandardCharsets.UTF_8);
        String payload = "{\"tag_name\":\"" + tag + "\",\"target_commitish\":\"main\",\"name\":\"" + name
                + "\",\"body\":" + jsonString(body) + ",\"draft\":false,\"prerelease\":false}";

        HttpRequest create = base(API + "/repos/" + repo + "/releases", token)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> created = client.send(create, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        System.out.println("create: HTTP " + created.statusCode());
        if (created.statusCode() / 100 != 2) {
            System.out.println(truncate(created.body()));
            System.exit(1);
        }

        String json = created.body();
        long id = Long.parseLong(group(json, "\"id\"\\s*:\\s*(\\d+)", "id"));
        String htmlUrl = group(json, "\"html_url\"\\s*:\\s*\"([^\"]+)\"", "html_url");
        System.out.println("release: id=" + id + " " + htmlUrl);

        String uploadUrl = UPLOADS + "/repos/" + repo + "/releases/" + id + "/assets?name=" + asset.getFileName();
        HttpRequest upload = base(uploadUrl, token)
                .header("Content-Type", "application/java-archive")
                .POST(HttpRequest.BodyPublishers.ofFile(asset))
                .build();
        HttpResponse<String> uploaded = client.send(upload, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        System.out.println("upload: HTTP " + uploaded.statusCode() + " " + asset.getFileName());
        if (uploaded.statusCode() / 100 != 2) {
            System.out.println(truncate(uploaded.body()));
            System.exit(1);
        }
        System.out.println("done: " + htmlUrl);
    }

    private static HttpRequest.Builder base(String url, String token) {
        return HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMinutes(3))
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "gt6ce-xray-release");
    }

    private static String group(String input, String regex, String what) {
        Matcher m = Pattern.compile(regex).matcher(input);
        if (!m.find()) {
            throw new IllegalStateException("响应里找不到 " + what);
        }
        return m.group(1);
    }

    private static String jsonString(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }

    private static String truncate(String s) {
        return s.length() <= 500 ? s : s.substring(0, 500) + "…";
    }
}
