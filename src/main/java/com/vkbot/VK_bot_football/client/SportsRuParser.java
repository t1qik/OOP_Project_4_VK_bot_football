package com.vkbot.VK_bot_football.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class SportsRuParser {

    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    public String getSquad() {
        try {
            Document doc = Jsoup.connect("https://www.sports.ru/football/club/barcelona/team/")
                    .userAgent(USER_AGENT)
                    .timeout(10000)
                    .get();

            // 1. Получаем имена и амплуа через JSON-LD
            Elements scripts = doc.select("script[type=application/ld+json]");
            ObjectMapper mapper = new ObjectMapper();
            List<Player> players = new ArrayList<>();

            for (Element script : scripts) {
                String json = script.data();
                if (json.contains("\"SportsTeam\"")) {
                    JsonNode root = mapper.readTree(json);
                    JsonNode athletes = root.get("athlete");
                    if (athletes != null && athletes.isArray()) {
                        for (JsonNode athlete : athletes) {
                            String name = athlete.has("name") ? athlete.get("name").asText().trim() : "Неизвестно";
                            String position = athlete.has("jobTitle") ? athlete.get("jobTitle").asText() : "—";
                            players.add(new Player(name, position, "—"));
                        }
                    }
                }
            }

            // 2. Ищем номера в HTML-таблице
            Elements rows = doc.select("table tr");
            for (Element row : rows) {
                Elements cells = row.select("td");
                if (cells.size() >= 2) {
                    String numberStr = cells.get(0).text().trim();
                    String nameStr = cells.get(1).text().trim();

                    if (numberStr.matches("\\d+")) {
                        for (Player p : players) {
                            // Сравниваем имена (убираем лишние пробелы и приводим к нижнему регистру)
                            if (p.name.equalsIgnoreCase(nameStr) || p.name.toLowerCase().contains(nameStr.toLowerCase())) {
                                p.number = numberStr;
                                break;
                            }
                        }
                    }
                }
            }

            if (players.isEmpty()) return "❌ Состав не найден.";

            StringBuilder sb = new StringBuilder("👥 Состав Барселоны (Sports.ru):\n\n");
            for (Player p : players) {
                sb.append(String.format("%s. %s (%s)\n", p.number, p.name, p.position));
            }
            return truncateMessage(sb.toString());

        } catch (Exception e) {
            e.printStackTrace();
            return "❌ Ошибка при загрузке состава со Sports.ru: " + e.getMessage() + "\nПопробуйте команду «состав апи».";
        }
    }

    private String truncateMessage(String message) {
        int MAX_LENGTH = 4000;
        if (message.length() > MAX_LENGTH) {
            return message.substring(0, MAX_LENGTH - 3) + "...";
        }
        return message;
    }

    private static class Player {
        String name;
        String position;
        String number;

        Player(String name, String position, String number) {
            this.name = name;
            this.position = position;
            this.number = number;
        }
    }
}
