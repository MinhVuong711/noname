package rest;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.util.*;

public class restcharacter_gomtu {

    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "IlCmFngb";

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

        // Lấy mảng words
        int startArr = body.indexOf('[');
        int endArr = body.indexOf(']');
        String arrStr = body.substring(startArr + 1, endArr);

        List<String> words = new ArrayList<>();
        String[] parts = arrStr.split(",");
        for (String p : parts) {
            String w = p.trim().replace("\"", "");
            if (!w.isEmpty()) words.add(w);
        }
        System.out.println("words: " + words);

        // BƯỚC 2: Nhóm các từ cùng chữ cái sau khi sắp xếp (anagram)
        // Key = các chữ cái đã sort, value = list các từ trong nhóm
        Map<String, List<String>> groups = new TreeMap<>(); // TreeMap để sort key tự động

        for (String word : words) {
            char[] chars = word.toCharArray();
            Arrays.sort(chars);
            String key = new String(chars);

            groups.computeIfAbsent(key, x -> new ArrayList<>()).add(word);
        }

        // Sắp xếp từng nhóm theo thứ tự từ điển
        for (List<String> group : groups.values()) {
            Collections.sort(group);
        }

        // Ghép kết quả: các từ trong nhóm nối bằng ",", các nhóm nối bằng "|"
        List<String> groupStrs = new ArrayList<>();
        for (List<String> group : groups.values()) {
            groupStrs.add(String.join(",", group));
        }

        String answer = String.join("|", groupStrs);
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