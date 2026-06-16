package rest;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.util.*;
import java.util.regex.*;

public class restcharacter_khopnhieumau {

    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "F2lMHlyV";

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // BƯỚC 1: GET
        String getUrl = "http://" + EXAM_IP + ":2230/api/rest/character"
                      + "?studentCode=" + STUDENT_CODE
                      + "&qCode=" + Q_CODE;

        HttpRequest getRequest = HttpRequest.newBuilder()
                .uri(URI.create(getUrl))
                .GET()
                .build();

        HttpResponse<String> getResponse = client.send(getRequest,
                HttpResponse.BodyHandlers.ofString());

        System.out.println("GET Response: " + getResponse.body());

        String body = getResponse.body();
        String requestId = extractValue(body, "requestId");
        System.out.println("requestId: " + requestId);

        // Lấy text
        String text = extractValue(body, "text");
        System.out.println("text: " + text);

        // Lấy mảng patterns
        int startArr = body.indexOf("\"patterns\"");
        startArr = body.indexOf('[', startArr);
        int endArr = body.indexOf(']', startArr);
        String arrStr = body.substring(startArr + 1, endArr);

        List<String> patterns = new ArrayList<>();
        String[] parts = arrStr.split(",");
        for (String p : parts) {
            String w = p.trim().replace("\"", "");
            if (!w.isEmpty()) patterns.add(w);
        }
        System.out.println("patterns: " + patterns);

        // BƯỚC 2: Đếm số lần xuất hiện của từng pattern trong text (khớp đa mẫu - overlapping)
        List<String> results = new ArrayList<>();
        for (String pattern : patterns) {
            int count = countOccurrences(text, pattern);
            results.add(pattern + "=" + count);
            System.out.println(pattern + " count: " + count);
        }

        String answer = String.join("|", results);
        System.out.println("answer: " + answer);

        // BƯỚC 3: POST submit
        String postUrl = "http://" + EXAM_IP + ":2230/api/rest/character/submit";

        String jsonBody = "{"
                + "\"studentCode\":\"" + STUDENT_CODE + "\","
                + "\"qCode\":\"" + Q_CODE + "\","
                + "\"requestId\":\"" + requestId + "\","
                + "\"answer\":\"" + answer + "\""
                + "}";

        System.out.println("POST body: " + jsonBody);

        HttpRequest postRequest = HttpRequest.newBuilder()
                .uri(URI.create(postUrl))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> postResponse = client.send(postRequest,
                HttpResponse.BodyHandlers.ofString());

        System.out.println("POST Response: " + postResponse.body());
    }

    // Đếm số lần xuất hiện có overlapping
    static int countOccurrences(String text, String pattern) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(pattern, idx)) != -1) {
            count++;
            idx++; // cho phép overlapping
        }
        return count;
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