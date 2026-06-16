package rest; 

import java.io.*;
import java.net.*;
import java.net.http.*;

public class restdata_sum{
    
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598"; // thay mã sinh viên của bạn
    static final String Q_CODE = "BBzJDIiA"; // alias từ đề bài
    
    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        
        // BƯỚC 1: GET để lấy data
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
        
        // BƯỚC 2: Parse JSON thủ công (không cần thư viện ngoài)
        String body = getResponse.body();
        
        // Lấy requestId
        String requestId = extractValue(body, "requestId");
        System.out.println("requestId: " + requestId);
        
        // Lấy mảng data và tính tổng
        int startArr = body.indexOf('[');
        int endArr = body.indexOf(']');
        String arrStr = body.substring(startArr + 1, endArr);
        
        String[] nums = arrStr.split(",");
        long sum = 0;
        for (String n : nums) {
            sum += Long.parseLong(n.trim());
        }
        System.out.println("Tổng: " + sum);
        
        // BƯỚC 3: POST để submit kết quả
        String postUrl = "http://" + EXAM_IP + ":2230/api/rest/data/submit";
        
        String jsonBody = "{"
                + "\"studentCode\":\"" + STUDENT_CODE + "\","
                + "\"qCode\":\"" + Q_CODE + "\","
                + "\"requestId\":\"" + requestId + "\","
                + "\"answer\":" + sum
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
    
    // Hàm extract giá trị string từ JSON đơn giản
    static String extractValue(String json, String key) {
        String search = "\"" + key + "\"";
        int idx = json.indexOf(search);
        if (idx == -1) return "";
        int colon = json.indexOf(':', idx);
        int start = colon + 1;
        // bỏ khoảng trắng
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