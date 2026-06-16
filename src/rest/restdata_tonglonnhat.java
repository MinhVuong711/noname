package rest;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.util.*;

public class restdata_tonglonnhat {

    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "rMzsWfnf";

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

        // Lấy mảng values
        int startArr = body.indexOf('[');
        int endArr = body.indexOf(']');
        String arrStr = body.substring(startArr + 1, endArr);
        String[] parts = arrStr.split(",");
        int n = parts.length;
        long[] values = new long[n];
        for (int i = 0; i < n; i++) {
            values[i] = Long.parseLong(parts[i].trim());
        }
        System.out.println("values: " + Arrays.toString(values));

        // BƯỚC 2: Tính prefix sum
        // prefixSum[i] = values[0] + ... + values[i-1]
        long[] prefix = new long[n + 1];
        for (int i = 0; i < n; i++) {
            prefix[i + 1] = prefix[i] + values[i];
        }

        // BƯỚC 3: Tìm tổng lớn nhất đoạn con liên tiếp độ dài <= k
        // Tổng đoạn [i..j] = prefix[j+1] - prefix[i]
        // Với mỗi j, tìm prefix[i] nhỏ nhất trong khoảng [j+1-k .. j]
        // Dùng deque để duy trì min prefix trong cửa sổ
        long maxSum = Long.MIN_VALUE;
        Deque<Integer> deque = new ArrayDeque<>(); // lưu index của prefix, tăng dần theo giá trị

        for (int j = 0; j <= n; j++) {
            // Với j là điểm kết thúc (prefix[j] là prefix sum đến j)
            // Tính max tổng kết thúc tại j-1: prefix[j] - min(prefix[i]) với i >= j-k
            if (!deque.isEmpty()) {
                long sum = prefix[j] - prefix[deque.peekFirst()];
                if (sum > maxSum) maxSum = sum;
            }

            // Loại bỏ các index quá cũ (ngoài cửa sổ k)
            while (!deque.isEmpty() && deque.peekFirst() < j - k + 1) {
                deque.pollFirst();
            }

            // Duy trì deque tăng dần theo giá trị prefix
            while (!deque.isEmpty() && prefix[deque.peekLast()] >= prefix[j]) {
                deque.pollLast();
            }
            deque.addLast(j);
        }

        System.out.println("answer: " + maxSum);

        // BƯỚC 4: POST submit
        String postUrl = "http://" + EXAM_IP + ":2230/api/rest/data/submit";

        String jsonBody = "{"
                + "\"studentCode\":\"" + STUDENT_CODE + "\","
                + "\"qCode\":\"" + Q_CODE + "\","
                + "\"requestId\":\"" + requestId + "\","
                + "\"answer\":" + maxSum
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