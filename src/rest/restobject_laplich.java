package rest;

import java.net.*;
import java.net.http.*;
import java.util.*;

public class restobject_laplich {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "4nleHbkN";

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
        System.out.println("requestId: " + requestId);

        // Parse jobs array
        int jobsIdx   = body.indexOf("\"jobs\"");
        int jobsStart = body.indexOf('[', jobsIdx);
        int jobsEnd   = findClosingBracket(body, jobsStart);
        String jobsStr = body.substring(jobsStart + 1, jobsEnd);

        // Mỗi job: {id, start, end} hoặc {id, startTime, endTime}
        List<int[]> jobs = new ArrayList<>();   // [start, end, index]
        List<String> jobIds = new ArrayList<>();

        int i = 0;
        while (i < jobsStr.length()) {
            int objStart = jobsStr.indexOf('{', i);
            if (objStart == -1) break;
            int objEnd = jobsStr.indexOf('}', objStart);
            String obj = "{" + jobsStr.substring(objStart + 1, objEnd) + "}";

            String id = extractValue(obj, "id");

            // Thử các tên field có thể có
            String startStr = extractValue(obj, "start");
            if (startStr.isEmpty()) startStr = extractValue(obj, "startTime");
            String endStr = extractValue(obj, "end");
            if (endStr.isEmpty()) endStr = extractValue(obj, "endTime");

            int start = Integer.parseInt(startStr);
            int end   = Integer.parseInt(endStr);

            System.out.println("Job: id=" + id + " start=" + start + " end=" + end);
            jobs.add(new int[]{start, end, jobIds.size()});
            jobIds.add(id);

            i = objEnd + 1;
        }

        // BƯỚC 2: Greedy - sắp xếp theo thời điểm kết thúc tăng dần
        jobs.sort((a, b) -> {
            if (a[1] != b[1]) return a[1] - b[1]; // end tăng dần
            return a[0] - b[0];                    // start tăng dần nếu end bằng nhau
        });

        List<String> selected = new ArrayList<>();
        int lastEnd = Integer.MIN_VALUE;

        for (int[] job : jobs) {
            int start = job[0];
            int end   = job[1];
            int idx   = job[2];
            if (start >= lastEnd) {
                selected.add(jobIds.get(idx));
                lastEnd = end;
            }
        }

        String answer = String.join(",", selected);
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