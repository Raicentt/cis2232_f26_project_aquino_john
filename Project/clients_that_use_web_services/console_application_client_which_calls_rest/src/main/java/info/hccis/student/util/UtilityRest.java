package info.hccis.student.util;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * HTTP requests to the running Volleyball Score App.
 * @author John Aquino
 * @since 20261210
 */
public class UtilityRest {
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();

    public static String getJsonFromRest(String url) throws IOException, InterruptedException {
        return request("GET", url, null, 200);
    }

    public static String addUsingRest(String url, String json) throws IOException, InterruptedException {
        return request("POST", url, json, 201);
    }

    public static String updateUsingRest(String url, String json) throws IOException, InterruptedException {
        return request("PUT", url, json, 200);
    }

    public static void deleteUsingRest(String url, int id) throws IOException, InterruptedException {
        request("DELETE", url + "/" + id, null, 204);
    }

    /** Print the actual HTTP status and report server errors without closing the menu. */
    private static String request(String method, String url, String json, int expectedStatus)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(15)).header("Accept", "application/json");
        if (json == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json));
        }
        HttpResponse<String> response = CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        System.out.println(method + " " + url + " -> HTTP " + response.statusCode());
        if (response.statusCode() != expectedStatus) {
            throw new IOException("Request failed: HTTP " + response.statusCode() + " " + response.body());
        }
        return response.body();
    }
}
