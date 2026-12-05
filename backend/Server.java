import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;


public class Server {

    public static void main(String[] args) throws IOException {

        String portEnv = System.getenv("PORT");
        int port = portEnv != null ? Integer.parseInt(portEnv) : 8080;

        HttpServer server = HttpServer.create(
            new InetSocketAddress("0.0.0.0",port),
            0
        );

        server.createContext("/", exchange -> {

            String method = exchange.getRequestMethod();

            String response = "Request method: "+method;

            exchange.sendResponseHeaders(200, response.length());

            exchange.getResponseBody().write(response.getBytes());

            exchange.getResponseBody().close();
        });
        server.createContext("/contact", exchange -> {

    // CORS
   exchange.getResponseHeaders().set(
    "Access-Control-Allow-Origin",
    "https://ekbalshah-dev.github.io"
);

    exchange.getResponseHeaders().add(
        "Access-Control-Allow-Methods",
        "POST, OPTIONS"
    );

    exchange.getResponseHeaders().add(
        "Access-Control-Allow-Headers",
        "Content-Type"
    );

    String method = exchange.getRequestMethod();

    // Handle CORS preflight request
    if (method.equals("OPTIONS")) {
        exchange.sendResponseHeaders(204, -1);
        exchange.close();
        return;
    }

    if (method.equals("POST")) {

        InputStream inputStream = exchange.getRequestBody();

        BufferedReader reader =
                new BufferedReader(new InputStreamReader(inputStream));

        StringBuilder requestBody = new StringBuilder();

String line;

while ((line = reader.readLine()) != null) {
    requestBody.append(line);
}

String data = requestBody.toString();

        String[] fields = data.split("&");

String name = "";
String email = "";
String msg = "";

for (String field : fields) {

    String[] pair = field.split("=", 2);
    if(pair.length < 2){
        continue;
    }

    String key = URLDecoder.decode(pair[0], StandardCharsets.UTF_8);
    String value = URLDecoder.decode(pair[1], StandardCharsets.UTF_8);

    if (key.equals("name")) {
        name = value;
    }

    if (key.equals("email")) {
        email = value;
    }

    if (key.equals("message")) {
        msg = value;
    }
}

System.out.println("Name: " + name);
System.out.println("Email: " + email);
System.out.println("Message: " + msg);
String response;
int statusCode;

try {
    sendEmail(name, email, msg);
    response = "Message sent successfully!";
    statusCode = 200;

} catch (Exception e) {

    System.out.println("Error processing contact request:");
    e.printStackTrace();

    response = "Unable to send message. Please try again later.";
    statusCode = 502;
}

byte[] responseBytes = response.getBytes(StandardCharsets.UTF_8);

exchange.getResponseHeaders().set(
    "Content-Type",
    "text/plain; charset=UTF-8"
);

exchange.sendResponseHeaders(statusCode, responseBytes.length);
exchange.getResponseBody().write(responseBytes);
exchange.getResponseBody().close();

    } else {

        String response = "Only POST requests are allowed.";

        exchange.sendResponseHeaders(405, response.length());

        exchange.getResponseBody().write(response.getBytes());

        exchange.getResponseBody().close();
    }
});

        server.start();

        System.out.println("Server started on port : "+port);
    }
 public static void sendEmail(String name, String email, String msg) throws Exception {

    String apiKey = System.getenv("RESEND_API_KEY");
    String receiverEmail = System.getenv("RECEIVER_EMAIL");

  if (apiKey == null || apiKey.isBlank() ||
    receiverEmail == null || receiverEmail.isBlank()) {

    throw new IllegalStateException(
        "Email configuration is missing."
    );
}

    String jsonBody = """
        {
            "from": "Portfolio Contact <onboarding@resend.dev>",
            "to": ["%s"],
            "reply_to": "%s",
            "subject": "New Portfolio Contact Message",
            "text": "Name: %s\\nEmail: %s\\n\\nMessage:\\n%s"
        }
        """.formatted(
            escapeJson(receiverEmail),
            escapeJson(email),
            escapeJson(name),
            escapeJson(email),
            escapeJson(msg)
        );

    HttpClient client = HttpClient.newHttpClient();

    HttpRequest request = HttpRequest.newBuilder()
        .uri(URI.create("https://api.resend.com/emails"))
        .header("Authorization", "Bearer " + apiKey)
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
        .build();

    HttpResponse<String> response = client.send(
        request,
        HttpResponse.BodyHandlers.ofString()
    );

    System.out.println("Resend response: " + response.body());

    if (response.statusCode() < 200 || response.statusCode() >= 300) {
        throw new RuntimeException("Email delivery failed: " + response.body());
    }

    System.out.println("Email sent successfully!");
}

private static String escapeJson(String value) {
    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t");
}
}
