import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

/** 最小下载器：绕过本机 Schannel TLS 故障，用 JDK 自带的 JSSE 走 HTTPS。 */
public final class Download {
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("usage: java Download.java <url> <out>");
            System.exit(2);
        }
        URI uri = URI.create(args[0]);
        Path out = Path.of(args[1]);
        HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(20))
                .build();
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofMinutes(5))
                .header("User-Agent", "gt6ce-xray-downloader")
                .GET()
                .build();
        HttpResponse<Path> response = client.send(request, HttpResponse.BodyHandlers.ofFile(out));
        System.out.println("HTTP " + response.statusCode() + " -> " + out.toAbsolutePath()
                + " (" + Files.size(out) + " bytes)");
    }
}
