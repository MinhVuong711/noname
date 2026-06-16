package rest;

import java.net.*;
import java.net.http.*;
import java.util.*;

public class restobject_chondanhsachtoiuu {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "saneuGf4";

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // BƯỚC 1: GET
        String getUrl = "http://" + EXAM_IP + ":2230/api/rest/object"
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
        int capacity = Integer.parseInt(extractValue(body, "capacity"));
        System.out.println("requestId=" + requestId + " capacity=" + capacity);

        // Parse items array
        int itemsIdx   = body.indexOf("\"items\"");
        int itemsStart = body.indexOf('[', itemsIdx);
        int itemsEnd   = findClosingBracket(body, itemsStart);
        String itemsStr = body.substring(itemsStart + 1, itemsEnd);

        List<String> ids = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        List<Integer> values = new ArrayList<>();

        int i = 0;
        while (i < itemsStr.length()) {
            int objStart = itemsStr.indexOf('{', i);
            if (objStart == -1) break;
            int objEnd = itemsStr.indexOf('}', objStart);
            String obj = "{" + itemsStr.substring(objStart + 1, objEnd) + "}";

            String id = extractValue(obj, "id");

            String weightStr = extractValue(obj, "weight");
            if (weightStr.isEmpty()) weightStr = extractValue(obj, "weightKg");

            String valueStr = extractValue(obj, "value");
            if (valueStr.isEmpty()) valueStr = extractValue(obj, "price");

            int weight = Integer.parseInt(weightStr);
            int value  = Integer.parseInt(valueStr);

            System.out.println("Item: id=" + id + " weight=" + weight + " value=" + value);

            ids.add(id);
            weights.add(weight);
            values.add(value);

            i = objEnd + 1;
        }

        int n = ids.size();

        // BƯỚC 2: 0/1 Knapsack DP
        int[][] dp = new int[n + 1][capacity + 1];
        for (int idx = 1; idx <= n; idx++) {
            int w = weights.get(idx - 1);
            int v = values.get(idx - 1);
            for (int c = 0; c <= capacity; c++) {
                dp[idx][c] = dp[idx - 1][c];
                if (w <= c) {
                    dp[idx][c] = Math.max(dp[idx][c], dp[idx - 1][c - w] + v);
                }
            }
        }

        // Truy vết để lấy danh sách item đã chọn
        List<String> selected = new ArrayList<>();
        int c = capacity;
        for (int idx = n; idx >= 1; idx--) {
            if (dp[idx][c] != dp[idx - 1][c]) {
                selected.add(ids.get(idx - 1));
                c -= weights.get(idx - 1);
            }
        }
        Collections.reverse(selected);

        int totalValue = dp[n][capacity];
        System.out.println("selected=" + selected + " totalValue=" + totalValue);

        // Format: "I2,I4|98"
        String answer = String.join(",", selected) + "|" + totalValue;
        System.out.println("answer: " + answer);

        // BƯỚC 3: POST
        String postUrl = "http://" + EXAM_IP + ":2230/api/rest/object/submit";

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

    static int findClosingBracket(String s, int start) {
        int depth = 0;
        for (int j = start; j < s.length(); j++) {
            if (s.charAt(j) == '[') depth++;
            else if (s.charAt(j) == ']') {
                depth--;
                if (depth == 0) return j;
            }
        }
        return s.length() - 1;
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