package dev.brisa.data;

import dev.brisa.util.AppVersion;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/// [HttpTransport] backed by `java.net.http.HttpClient`.
public final class JdkHttpTransport implements HttpTransport {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(20);
    /// Identifies the app and its version to Open-Meteo, as polite API clients do.
    static final String USER_AGENT = "Brisa/" + AppVersion.current() + " (desktop weather app)";

    private final HttpClient client;

    public JdkHttpTransport() {
        this(HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build());
    }

    JdkHttpTransport(HttpClient client) {
        this.client = client;
    }

    @Override
    public Response get(URI uri) throws IOException {
        var request = HttpRequest.newBuilder(uri)
            .timeout(REQUEST_TIMEOUT)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .GET()
            .build();
        try {
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return new Response(response.statusCode(), response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InterruptedIOException("Request interrupted: " + uri.getHost());
        }
    }
}
