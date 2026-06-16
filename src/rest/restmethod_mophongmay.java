package rest;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.util.*;

public class restmethod_mophongmay {
    static final String EXAM_IP = "36.50.135.242";
    static final String STUDENT_CODE = "B22DCVT598";
    static final String Q_CODE = "q3mWbhXV";

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // BƯỚC 1: GET
        String getUrl = "http://" + EXAM_IP + ":2230/api/rest/method"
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

        // Lấy initialState
        String initialState = extractValue(body, "initialState");
        System.out.println("initialState: " + initialState);

        // Lấy mảng events ["E1","E2",...]
        int evIdx = body.indexOf("\"events\"");
        int evStart = body.indexOf('[', evIdx);
        int evEnd = body.indexOf(']', evStart);
        String evStr = body.substring(evStart + 1, evEnd);
        List<String> events = new ArrayList<>();
        for (String e : evStr.split(",")) {
            String ev = e.trim().replace("\"", "");
            if (!ev.isEmpty()) events.add(ev);
        }
        System.out.println("events: " + events);

        // Lấy mảng transitions [{from,event,to},{...},...]
        int trIdx = body.indexOf("\"transitions\"");
        int trStart = body.indexOf('[', trIdx);
        int trEnd = body.lastIndexOf(']');
        String trStr = body.substring(trStart + 1, trEnd);

        // Parse từng transition object
        // Map: "fromState|event" -> "toState"
        Map<String, String> transMap = new HashMap<>();
        int i = 0;
        while (i < trStr.length()) {
            int objStart = trStr.indexOf('{', i);
            if (objStart == -1) break;
            int objEnd = trStr.indexOf('}', objStart);
            String obj = trStr.substring(objStart + 1, objEnd);

            String from  = extractValue("{" + obj + "}", "from");
            String event = extractValue("{" + obj + "}", "event");
            String to    = extractValue("{" + obj + "}", "to");

            transMap.put(from + "|" + event, to);
            i = objEnd + 1;
        }
        System.out.println("transitions: " + transMap);

        // BƯỚC 2: Mô phỏng máy trạng thái
        String currentState = initialState;
        for (String event : events) {
            String key = currentState + "|" + event;
            if (transMap.containsKey(key)) {
                currentState = transMap.get(key);
            }
            // Nếu không có transition thì giữ nguyên trạng thái
            System.out.println("Event: " + event + " -> State: " + currentState);
        }

        String answer = currentState;
        System.out.println("answer: " + answer);

        // BƯỚC 3: PUT /api/rest/method/{requestId}
        String putUrl = "http://" + EXAM_IP + ":2230/api/rest/method/" + requestId;

        String jsonBody = "{"
                + "\"studentCode\":\"" + STUDENT_CODE + "\","
                + "\"qCode\":\"" + Q_CODE + "\","
                + "\"answer\":\"" + answer + "\""
                + "}";

        System.out.println("PUT body: " + jsonBody);

        HttpRequest putRequest = HttpRequest.newBuilder()
                .uri(URI.create(putUrl))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> putResponse = client.send(putRequest,
                HttpResponse.BodyHandlers.ofString());

        System.out.println("PUT Response: " + putResponse.body());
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