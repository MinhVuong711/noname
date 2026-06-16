package rest;

import java.net.*;
import java.net.http.*;
import java.security.MessageDigest;
import java.util.*;

public class restheader_TinhgocMerkle {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "yX61bwGE";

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

        String requestId = extractValue(body, "requestId");
        System.out.println("requestId=" + requestId);

        // Parse mảng leaves
        int leavesIdx   = body.indexOf("\"leaves\"");
        int leavesStart = body.indexOf('[', leavesIdx);
        int leavesEnd   = findClosingBracket(body, leavesStart);
        String leavesStr = body.substring(leavesStart + 1, leavesEnd);

        List<String> leaves = new ArrayList<>();
        int i = 0;
        while (i < leavesStr.length()) {
            int qStart = leavesStr.indexOf('"', i);
            if (qStart == -1) break;
            int qEnd = leavesStr.indexOf('"', qStart + 1);
            leaves.add(leavesStr.substring(qStart + 1, qEnd));
            i = qEnd + 1;
        }
        System.out.println("leaves=" + leaves);

        // BƯỚC 2: Tính Merkle root
        String answer = computeMerkleRoot(leaves);
        System.out.println("answer=" + answer);

        // BƯỚC 3: POST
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
     * Tính Merkle root:
     * - Băm từng leaf (UTF-8 string) bằng SHA-256
     * - Ghép cặp trái-phải (byte), nếu lẻ thì nhân đôi node cuối
     * - Lặp lên tầng trên cho đến khi còn 1 node
     * - Trả về hex chữ thường
     */
    static String computeMerkleRoot(List<String> leaves) throws Exception {
        if (leaves.isEmpty()) return "";

        // Băm từng leaf thành byte[]
        List<byte[]> level = new ArrayList<>();
        for (String leaf : leaves) {
            level.add(sha256(leaf.getBytes("UTF-8")));
        }

        // Leo lên tầng trên
        while (level.size() > 1) {
            List<byte[]> nextLevel = new ArrayList<>();
            for (int i = 0; i < level.size(); i += 2) {
                byte[] left  = level.get(i);
                // Nếu lẻ, nhân đôi node cuối
                byte[] right = (i + 1 < level.size()) ? level.get(i + 1) : left;

                // Nối byte thô rồi SHA-256
                byte[] combined = new byte[left.length + right.length];
                System.arraycopy(left,  0, combined, 0,           left.length);
                System.arraycopy(right, 0, combined, left.length, right.length);
                nextLevel.add(sha256(combined));
            }
            level = nextLevel;
        }

        return bytesToHex(level.get(0));
    }

    static byte[] sha256(byte[] data) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(data);
    }

    static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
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