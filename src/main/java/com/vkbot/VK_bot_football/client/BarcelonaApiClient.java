package com.vkbot.VK_bot_football.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

@Component
public class BarcelonaApiClient {

    private static final String BASE_URL = "https://api.fc-barcelona.app";
    private final RestClient restClient;
    private final ObjectMapper mapper;

    public BarcelonaApiClient() {
        this.restClient = RestClient.create();
        this.mapper = new ObjectMapper();
    }

    public String getMatches() {
        try {
            String json = restClient.get()
                    .uri(BASE_URL + "/api/calendar?limit=50")
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                    .retrieve()
                    .body(String.class);

            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(json);
            JsonNode matches = root.path("data").path("matches");

            List<String> pastMatches = new ArrayList<>();
            List<String> futureMatches = new ArrayList<>();

            if (matches.isArray()) {
                for (JsonNode match : matches) {
                    String status = match.path("status").asText();
                    String home = match.path("homeTeam").asText("—");
                    String away = match.path("awayTeam").asText("—");
                    String date = match.path("matchDate").asText("").split("T")[0];

                    if ("scheduled".equalsIgnoreCase(status)) {
                        futureMatches.add(String.format("🔜 %s — %s vs %s", date, home, away));
                    } else if ("completed".equalsIgnoreCase(status)) {
                        String homeScore = match.path("homeScore").asText("-");
                        String awayScore = match.path("awayScore").asText("-");
                        pastMatches.add(String.format("✅ %s — %s %s:%s %s", date, home, homeScore, awayScore, away));
                    }
                }
            }

            if (pastMatches.isEmpty() && futureMatches.isEmpty()) {
                return "⚠️ Матчи не найдены. Возможно, API вернул пустой список.";
            }

            StringBuilder sb = new StringBuilder("📅 Матчи Барселоны:\n\n");

            sb.append("🔜 Ближайшие матчи:\n");
            for (int i = 0; i < Math.min(3, futureMatches.size()); i++) {
                sb.append(futureMatches.get(i)).append("\n");
            }

            sb.append("\n✅ Последние результаты:\n");
            int start = Math.max(0, pastMatches.size() - 5);
            for (int i = start; i < pastMatches.size(); i++) {
                sb.append(pastMatches.get(i)).append("\n");
            }

            return truncateMessage(sb.toString());

        } catch (Exception e) {
            e.printStackTrace();
            return "❌ Ошибка при загрузке матчей: " + e.getMessage();
        }
    }

    // Вспомогательный метод для разбора JSON
    private List<String> parseMatches(String json, boolean isFuture) throws Exception {
        List<String> result = new ArrayList<>();
        JsonNode root = mapper.readTree(json);
        JsonNode matches = root.path("data").path("matches");

        if (matches.isArray()) {
            for (JsonNode match : matches) {
                String home = match.path("homeTeam").asText("—");
                String away = match.path("awayTeam").asText("—");
                String date = match.path("matchDate").asText("").split("T")[0]; // Берем только дату (YYYY-MM-DD)

                if (isFuture) {
                    result.add(String.format("🔜 %s — %s vs %s", date, home, away));
                } else {
                    String homeScore = match.path("homeScore").asText("-");
                    String awayScore = match.path("awayScore").asText("-");
                    result.add(String.format("✅ %s — %s %s:%s %s", date, home, homeScore, awayScore, away));
                }
            }
        }
        return result;
    }

    public String getSquad() {
        try {
            String json = restClient.get()
                    .uri(BASE_URL + "/api/squad")
                    .retrieve()
                    .body(String.class);

            JsonNode root = mapper.readTree(json);
            JsonNode players = root.path("data");

            if (players.isArray()) {
                StringBuilder sb = new StringBuilder("👥 Состав Барселоны:\n\n");
                for (JsonNode player : players) {
                    String number = player.path("number").asText("—");
                    String name = player.path("name").asText("Неизвестно");
                    String position = player.path("position").asText("—");
                    sb.append(String.format("%s. %s (%s)\n", number, name, position));
                }
                return truncateMessage(sb.toString());
            }
            return "❌ Состав не найден.";
        } catch (Exception e) {
            return "Ошибка при загрузке состава: " + e.getMessage();
        }
    }

    private String truncateMessage(String message) {
        int MAX_LENGTH = 4000;
        if (message.length() > MAX_LENGTH) {
            return message.substring(0, MAX_LENGTH - 3) + "...";
        }
        return message;
    }

    public String getStandings() {
        try {
            String json = restClient.get()
                    .uri(BASE_URL + "/api/standings")
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                    .retrieve()
                    .body(String.class);

            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(json);
            JsonNode data = root.path("data");

            if (!data.isArray() || data.isEmpty()) {
                return "⚠️ Не удалось загрузить турнирную таблицу.";
            }

            StringBuilder sb = new StringBuilder("🏆 Турнирная таблица Ла Лиги:\n\n");

            sb.append(String.format("%-2s %-20s %-3s %-3s %-3s %-3s %s\n",
                    "#", "Команда", "И", "В", "Н", "П", "Очки"));
            sb.append("--------------------------------------------------\n");

            for (JsonNode team : data) {
                int position = team.path("position").asInt();
                String teamName = team.path("team").asText("—");
                int played = team.path("played").asInt();
                int won = team.path("won").asInt();
                int drawn = team.path("drawn").asInt();
                int lost = team.path("lost").asInt();
                int points = team.path("points").asInt();

                String prefix = teamName.contains("Barcelona") ? "⭐ " : "  ";

                sb.append(String.format("%s%-2d %-20s %-3d %-3d %-3d %-3d %d\n",
                        prefix, position, teamName, played, won, drawn, lost, points));
            }

            return truncateMessage(sb.toString());

        } catch (Exception e) {
            e.printStackTrace();
            return "❌ Ошибка при загрузке таблицы: " + e.getMessage();
        }
    }
}
