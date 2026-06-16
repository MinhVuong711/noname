package restdata_sum;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.util.*;
import java.util.regex.*;

public class restcharacter_chedulieu {

    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "FPyTo1Nf"; // alias từ đề bài mới

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // BƯỚC 1: GET để lấy data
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

        // BƯỚC 2: Parse JSON
        String body = getResponse.body();

        String requestId = extractValue(body, "requestId");
        System.out.println("requestId: " + requestId);

        // Lấy data (chuỗi log nối bằng ||)
        String data = extractValue(body, "data");
        System.out.println("data: " + data);

        // BƯỚC 3: Xử lý từng dòng log
        String[] lines = data.split("\\|\\|");

        StringBuilder resultBuilder = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];

            // Thay email: chứa @ và .
            line = line.replaceAll("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}", "[EMAIL]");

            // Thay số điện thoại VN: 10 chữ số bắt đầu bằng 0
            line = line.replaceAll("\\b0\\d{9}\\b", "[PHONE]");

            // Thay token: dạng token=<giá_trị>
            line = line.replaceAll("token=[^\\s|\\]]+", "token=[TOKEN]");

            if (i > 0) resultBuilder.append("||");
            resultBuilder.append(line);
        }

        String answer = resultBuilder.toString();
        System.out.println("answer: " + answer);

        // BƯỚC 4: POST submit
        String postUrl = "http://" + EXAM_IP + ":2230/api/rest/character/submit";

        // Escape answer cho JSON (xử lý dấu ngoặc kép nếu có)
        String answerEscaped = answer.replace("\\", "\\\\").replace("\"", "\\\"");

        String jsonBody = "{"
                + "\"studentCode\":\"" + STUDENT_CODE + "\","
                + "\"qCode\":\"" + Q_CODE + "\","
                + "\"requestId\":\"" + requestId + "\","
                + "\"answer\":\"" + answerEscaped + "\""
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