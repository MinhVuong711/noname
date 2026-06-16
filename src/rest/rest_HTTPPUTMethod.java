package rest;

import java.net.*;
import java.net.http.*;

public class rest_HTTPPUTMethod {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "RPeOoUZh";

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // BƯỚC 1: GET
        String getUrl = "http://" + EXAM_IP + ":2230/api/rest/method"
                + "?studentCode=" + STUDENT_CODE
                + "&qCode=" + Q_CODE;

        HttpRequest getRequest = HttpRequest.newBuilder()
                .uri(URI.create(getUrl))
                .GET()
                .build();

        HttpResponse<String> getResponse = client.send(getRequest,
                HttpResponse.BodyHandlers.ofString());

        String body = getResponse.body();
        System.out.println("GET Response: " + body);

        String requestId = extractValue(body, "requestId");
        String id     = extractValue(body, "id");
        String title  = extractValue(body, "title");
        String status = extractValue(body, "status");

        System.out.println("requestId=" + requestId + " id=" + id
                + " title=" + title + " status=" + status);

        // BƯỚC 2: PUT (đúng phương thức yêu cầu) với answer.status = "done"
        String putUrl = "http://" + EXAM_IP + ":2230/api/rest/method/" + requestId;

        String jsonBody = "{"
                + "\"studentCode\":\"" + STUDENT_CODE + "\","
                + "\"qCode\":\"" + Q_CODE + "\","
                + "\"answer\":{\"status\":\"done\"}"
                + "}";

        System.out.println("PUT body: " + jsonBody);

        HttpRequest putRequest = HttpRequest.newBuilder()
                .uri(URI.create(putUrl))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> putResponse = client.send(putRequest,
                HttpResponse.BodyHandlers.ofString());

        System.out.println("PUT Response: " + putResponse.body());
    }

    static String extractValue(String json, String key) {
        String search = "\"" + key + "\"";
        int idx = json.indexOf(search);
        if (idx == -1) return "";
        int colon = json.indexOf(':', idx);
        int start = colon + 1;
        while (start < json.length() && json.charAt(start) == ' ') start++;
        if (json.charAt(start) == '"') {
            int end = json.indexOf('"', start + 1);
            return json.substring(start + 1, end);
        } else {
            int end = start;
            while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}') end++;
            return json.substring(start, end).trim();
        }
    }
}