package com.vkbot.VK_bot_football.client;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.io.IOException;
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

            // ВАЖНО: Селектор "table tr" может потребовать уточнения (например, "table.squad-table tr")
            Elements rows = doc.select("table tr");
            if (rows.isEmpty()) return "Не удалось найти таблицу состава.";

            StringBuilder sb = new StringBuilder("👥 Текущий состав Барселоны:\n\n");
            int count = 0;

            for (Element row : rows) {
                Elements cells = row.select("td");
                if (cells.size() >= 3) {
                    String number = cells.get(0).text();
                    String name = cells.get(1).text();
                    String position = cells.get(2).text();

                    if (number.matches("\\d+")) { // Проверка, что в первой ячейке число (номер игрока)
                        sb.append(String.format("%s. %s (%s)\n", number, name, position));
                        count++;
                    }
                }
                if (count >= 15) break;
            }
            return count > 0 ? sb.toString() : "Данные о составе не найдены. Возможно, изменился дизайн сайта.";
        } catch (IOException e) {
            return "Ошибка при загрузке состава: " + e.getMessage();
        }
    }

    public String getMatches() {
        try {
            Document doc = Jsoup.connect("https://www.sports.ru/football/club/barcelona/calendar/")
                    .userAgent(USER_AGENT)
                    .timeout(10000)
                    .get();

            Elements rows = doc.select("table tr");
            if (rows.isEmpty()) return "Не удалось найти таблицу матчей.";

            List<String> pastMatches = new ArrayList<>();
            List<String> futureMatches = new ArrayList<>();

            for (Element row : rows) {
                Elements cells = row.select("td");
                if (cells.size() >= 4) {
                    String date = cells.get(0).text();
                    String opponent = cells.get(2).text();
                    String result = cells.get(3).text();

                    if (result.contains("превью") || result.equals("–")) {
                        futureMatches.add(String.format("🔜 %s — %s", date, opponent));
                    } else if (result.contains(":")) {
                        pastMatches.add(String.format("✅ %s — %s (%s)", date, opponent, result));
                    }
                }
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

            return sb.toString();
        } catch (IOException e) {
            return "Ошибка при загрузке матчей: " + e.getMessage();
        }
    }
}
