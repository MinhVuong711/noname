package rest;

import java.net.*;
import java.net.http.*;
import java.util.*;

public class restheader_PhathienChuoiconlap {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "CnRVXTFG";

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

        // Parse các trường cần thiết
        String requestId     = extractValue(body, "requestId");
        String text          = extractValue(body, "text");
        String windowSizeStr = extractValue(body, "windowSize");
        int windowSize       = Integer.parseInt(windowSizeStr);

        System.out.println("requestId=" + requestId);
        System.out.println("text=" + text);
        System.out.println("windowSize=" + windowSize);

        // BƯỚC 2: Tìm chuỗi con độ dài windowSize đầu tiên xuất hiện lặp lại (rolling hash)
        String answer = findFirstRepeatedSubstring(text, windowSize);
        if (answer.isEmpty()) {
            answer = "NONE";
        }
        System.out.println("answer=" + answer);

        // BƯỚC 3: POST với answer trong body
        String postUrl = "http://" + EXAM_IP + ":2230/api/rest/header/submit";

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

    /**
     * Tìm chuỗi con độ dài windowSize đầu tiên xuất hiện lặp lại
     * sử dụng Rolling Hash (Rabin-Karp)
     */
    static String findFirstRepeatedSubstring(String text, int w) {
        if (w <= 0 || w > text.length()) return "";

        final long BASE = 31L;
        final long MOD  = 1_000_000_007L;

        // Tính BASE^w mod MOD
        long power = 1;
        for (int i = 0; i < w; i++) {
            power = power * BASE % MOD;
        }

        // Hash cửa sổ đầu tiên
        long hash = 0;
        for (int i = 0; i < w; i++) {
            hash = (hash * BASE + text.charAt(i)) % MOD;
        }

        // seen: map hash -> list các vị trí bắt đầu (để xử lý collision)
        Map<Long, List<Integer>> seen = new HashMap<>();
        seen.put(hash, new ArrayList<>(Collections.singletonList(0)));

        for (int i = 1; i + w <= text.length(); i++) {
            // Rolling: bỏ ký tự cũ, thêm ký tự mới
            hash = (hash * BASE - text.charAt(i - 1) * power % MOD + MOD + text.charAt(i + w - 1)) % MOD;

            if (seen.containsKey(hash)) {
                String candidate = text.substring(i, i + w);
                // Kiểm tra collision
                for (int prev : seen.get(hash)) {
                    if (text.substring(prev, prev + w).equals(candidate)) {
                        return candidate;
                    }
                }
                seen.get(hash).add(i);
            } else {
                List<Integer> list = new ArrayList<>();
                list.add(i);
                seen.put(hash, list);
            }
        }

        return ""; // Không tìm thấy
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