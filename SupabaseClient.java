import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class SupabaseClient {

    private String url;
    private String key;
    private String accessToken;
    private String userId;

    private final HttpClient client = HttpClient.newHttpClient();

    public SupabaseClient() throws Exception {

        Properties properties = new Properties();

        properties.load(
            Files.newInputStream(Path.of("supabase.properties"))
        );

        url = properties.getProperty("supabase.url");
        key = properties.getProperty("supabase.key");

        if (url == null || key == null) {
            throw new Exception("Supabase configuration is missing!");
        }
    }

    // Sign Up
    public String signUp(String email, String password) throws Exception {

        String body = "{\"email\":\"" + escape(email)
                + "\",\"password\":\"" + escape(password) + "\"}";

        return sendRequest(
            "/auth/v1/signup", "POST", body, false
        );
    }

    // Login
    public String login(String email, String password) throws Exception {

        String body = "{\"email\":\"" + escape(email)
                + "\",\"password\":\"" + escape(password) + "\"}";

        String response = sendRequest(
            "/auth/v1/token?grant_type=password",
            "POST",
            body,
            false
        );

        accessToken = extractValue(response, "access_token");
        userId = extractValue(response, "id");

        if (accessToken == null) {
            throw new Exception("Login failed: " + response);
        }

        return response;
    }

    // Get data
    public String get(String endpoint) throws Exception {

        return sendRequest(
            "/rest/v1/" + endpoint,
            "GET",
            null,
            true
        );
    }

    // Insert data
    public String post(String endpoint, String json) throws Exception {

        return sendRequest(
            "/rest/v1/" + endpoint,
            "POST",
            json,
            true
        );
    }

    // Update data
    public String patch(String endpoint, String json) throws Exception {

        return sendRequest(
            "/rest/v1/" + endpoint,
            "PATCH",
            json,
            true
        );
    }

    // Send HTTP request
    private String sendRequest(
        String endpoint,
        String method,
        String body,
        boolean authenticated
    ) throws Exception {

        HttpRequest.Builder request = HttpRequest.newBuilder()
            .uri(URI.create(url + endpoint))
            .header("apikey", key)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json");

        if (authenticated) {

            if (accessToken == null) {
                throw new Exception("Please login first.");
            }

            request.header(
                "Authorization",
                "Bearer " + accessToken
            );
        }

        switch (method) {

            case "GET":
                request.GET();
                break;

            case "POST":
                request.POST(
                    HttpRequest.BodyPublishers.ofString(body)
                );
                break;

            case "PATCH":
                request.method(
                    "PATCH",
                    HttpRequest.BodyPublishers.ofString(body)
                );
                break;

            default:
                throw new Exception("Invalid HTTP method.");
        }

        HttpResponse<String> response = client.send(
            request.build(),
            HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() < 200 ||
            response.statusCode() >= 300) {

            throw new Exception(
                "Supabase Error: " + response.body()
            );
        }

        return response.body();
    }

    // Extract JSON string value
    private String extractValue(String json, String name) {

        String search = "\"" + name + "\":\"";

        int start = json.indexOf(search);

        if (start == -1) {
            return null;
        }

        start += search.length();

        int end = json.indexOf("\"", start);

        return end == -1
            ? null
            : json.substring(start, end);
    }

    // Escape JSON text
    private String escape(String value) {

        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r");
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getUserId() {
        return userId;
    }
}