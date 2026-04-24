package org.example;
import okhttp3.*;
import org.json.*;
import java.io.IOException;
import java.util.*;
public class App {
    static final String BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    static final String REG_NO = "RA2311033010004"; // your reg no
    static OkHttpClient client = new OkHttpClient();
    public static void main(String[] args) throws Exception {
        List<JSONObject> allEvents = fetchAllData();
        List<JSONObject> uniqueEvents = deduplicate(allEvents);
        Map<String, Integer> scores = calculateScores(uniqueEvents);
        List<JSONObject> leaderboard = createLeaderboard(scores);
        int totalScore = getTotalScore(scores);
        System.out.println("Leaderboard:");
        for (JSONObject obj : leaderboard) {
            System.out.println(obj.toString(2));
        }
        System.out.println("Total Score: " + totalScore);
        System.out.println("Raw events: " + allEvents.size());
        System.out.println("Unique events: " + uniqueEvents.size());
        submitLeaderboard(leaderboard);
    }
    static List<JSONObject> fetchAllData() throws Exception {
        List<JSONObject> allEvents = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            String url = BASE_URL + "/quiz/messages?regNo=" + REG_NO + "&poll=" + i;
            Request request = new Request.Builder().url(url).build();
            try (Response response = client.newCall(request).execute()) {
                ResponseBody body = response.body();
                if (body == null) {
                    System.out.println("Empty response. Retrying...");
                    i--;
                    Thread.sleep(5000);
                    continue;
                }
                String responseBody = body.string();
                System.out.println("Response: " + responseBody);
                if (!responseBody.trim().startsWith("{")) {
                    System.out.println("Invalid response received. Retrying poll " + i);
                    i--; // retry same poll
                    Thread.sleep(5000);
                    continue;
                }
                JSONObject json = new JSONObject(responseBody);
                JSONArray events = json.getJSONArray("events");
                for (int j = 0; j < events.length(); j++) {
                    allEvents.add(events.getJSONObject(j));
                }
                System.out.println("Poll " + i + " fetched");
            }
            Thread.sleep(5000);
        }
        return allEvents;
    }
    static List<JSONObject> deduplicate(List<JSONObject> events) {
        Set<String> seen = new HashSet<>();
        List<JSONObject> unique = new ArrayList<>();
        for (JSONObject event : events) {
            String key = event.getString("roundId") + "_" +
                    event.getString("participant");
            if (!seen.contains(key)) {
                seen.add(key);
                unique.add(event);
            }
        }
        return unique;
    }
    static Map<String, Integer> calculateScores(List<JSONObject> events) {
        Map<String, Integer> scores = new HashMap<>();
        for (JSONObject event : events) {
            String participant = event.getString("participant");
            int score = event.getInt("score");
            scores.put(participant, scores.getOrDefault(participant, 0) + score);
        }
        return scores;
    }
    static List<JSONObject> createLeaderboard(Map<String, Integer> scores) {
        List<JSONObject> leaderboard = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : scores.entrySet()) {
            JSONObject obj = new JSONObject();
            obj.put("participant", entry.getKey());
            obj.put("totalScore", entry.getValue());
            leaderboard.add(obj);
        }
        leaderboard.sort((a, b) ->
                Integer.compare(b.getInt("totalScore"), a.getInt("totalScore"))
        );
        return leaderboard;
    }
    static int getTotalScore(Map<String, Integer> scores) {
        return scores.values().stream().mapToInt(Integer::intValue).sum();
    }
    static void submitLeaderboard(List<JSONObject> leaderboard) throws IOException {
        JSONObject requestBody = new JSONObject();
        requestBody.put("regNo", REG_NO);
        requestBody.put("leaderboard", leaderboard);
        RequestBody body = RequestBody.create(
                requestBody.toString(),
                MediaType.parse("application/json")
        );
        Request request = new Request.Builder()
                .url(BASE_URL + "/quiz/submit")
                .post(body)
                .build();
        try (Response response = client.newCall(request).execute()) {
            System.out.println("Submission Response: " + response.body().string());
        }
    }
}