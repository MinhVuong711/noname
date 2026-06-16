package rest;

import java.net.*;
import java.net.http.*;
import java.util.*;

public class rest_HTTPHeaderXchecksum {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "dSi5v27x";

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // BƯỚC 1: GET
        String getUrl = "http://" + EXAM_IP + ":2230/api/rest/header"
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

        // Đọc header X-Checksum từ response
        Optional<String> checksumOpt = getResponse.headers().firstValue("X-Checksum");
        String checksum = checksumOpt.orElse("");
        System.out.println("X-Checksum: " + checksum);

        // In tất cả header để kiểm tra (debug)
        getResponse.headers().map().forEach((k, v) -> System.out.println(k + ": " + v));

        String requestId = extractValue(body, "requestId");
        System.out.println("requestId: " + requestId);

        // BƯỚC 2: POST kèm lại header X-Checksum
        String postUrl = "http://" + EXAM_IP + ":2230/api/rest/header/submit";

        String jsonBody = "{"
                + "\"studentCode\":\"" + STUDENT_CODE + "\","
                + "\"qCode\":\"" + Q_CODE + "\","
                + "\"requestId\":\"" + requestId + "\""
                + "}";

        System.out.println("POST body: " + jsonBody);

        HttpRequest postRequest = HttpRequest.newBuilder()
                .uri(URI.create(postUrl))
                .header("Content-Type", "application/json")
                .header("X-Checksum", checksum)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> postResponse = client.send(postRequest,
                HttpResponse.BodyHandlers.ofString());

        System.out.println("POST Response: " + postResponse.body());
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