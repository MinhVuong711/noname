package rest;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.util.*;

public class restdata_topK {

    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "R1HM1I94";

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // BƯỚC 1: GET
        String getUrl = "http://" + EXAM_IP + ":2230/api/rest/data"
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

        // Lấy k
        int k = Integer.parseInt(extractValue(body, "k"));
        System.out.println("k: " + k);

        // Lấy mảng codes (mảng string)
        int startArr = body.indexOf('[');
        int endArr = body.indexOf(']');
        String arrStr = body.substring(startArr + 1, endArr);

        // Tách từng phần tử string (có dấu ngoặc kép)
        List<String> codes = new ArrayList<>();
        String[] parts = arrStr.split(",");
        for (String p : parts) {
            String code = p.trim().replace("\"", "");
            if (!code.isEmpty()) codes.add(code);
        }
        System.out.println("codes: " + codes);

        // BƯỚC 2: Đếm tần suất từng mã
        Map<String, Integer> freqMap = new LinkedHashMap<>();
        for (String code : codes) {
            freqMap.put(code, freqMap.getOrDefault(code, 0) + 1);
        }
        System.out.println("freqMap: " + freqMap);

        // BƯỚC 3: Sắp xếp - tần suất cao nhất, nếu hòa chọn mã nhỏ hơn theo từ điển
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(freqMap.entrySet());
        entries.sort((a, b) -> {
            if (!b.getValue().equals(a.getValue())) {
                return b.getValue() - a.getValue(); // tần suất cao hơn trước
            }
            return a.getKey().compareTo(b.getKey()); // hòa: chọn mã nhỏ hơn từ điển
        });

        // Lấy top k mã
        StringBuilder answerBuilder = new StringBuilder();
        for (int i = 0; i < k && i < entries.size(); i++) {
            if (i > 0) answerBuilder.append("|");
            Map.Entry<String, Integer> e = entries.get(i);
            answerBuilder.append(e.getKey()).append("=").append(e.getValue());
        }

        String answer = answerBuilder.toString();
        System.out.println("answer: " + answer);

        // BƯỚC 4: POST submit
        String postUrl = "http://" + EXAM_IP + ":2230/api/rest/data/submit";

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