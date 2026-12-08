package com.vkbot.VK_bot_football.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vk.api.sdk.client.actors.GroupActor;
import com.vkbot.VK_bot_football.client.BarcelonaApiClient;
import com.vkbot.VK_bot_football.client.SportsRuParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class BotService {

    private static final Logger log = LoggerFactory.getLogger(BotService.class);
    private static final String VK_API_URL = "https://api.vk.com/method/messages.send";
    private static final String VK_API_VERSION = "5.131";

    private final GroupActor group;
    private final BarcelonaApiClient apiClient;
    private final SportsRuParser sportsRuParser;
    private final RestClient restClient;
    private final ObjectMapper mapper;
    private final String groupToken; // <-- Храним токен здесь

    public BotService(
            GroupActor group,
            BarcelonaApiClient apiClient,
            SportsRuParser sportsRuParser,
            @Value("${vk.group-token}") String groupToken) {

        this.group = group;
        this.apiClient = apiClient;
        this.sportsRuParser = sportsRuParser;
        this.groupToken = groupToken;
        this.restClient = RestClient.create();
        this.mapper = new ObjectMapper();
    }

    public void handleMessage(long fromId, long peerId, String text) {
        if (fromId <= 0) return;

        String answer = buildAnswer(text);
        String lower = (text == null) ? "" : text.trim().toLowerCase();

        boolean showKeyboard = !(lower.equals("состав") || lower.equals("состав апи") || lower.equals("таблица"));

        sendMessage(peerId, answer, showKeyboard);
    }

    private void sendMessage(long peerId, String message, boolean showKeyboard) {
        try {
            String url = VK_API_URL; // https://api.vk.com/method/messages.send
            String keyboardJson = showKeyboard ? getKeyboardJson() : "";

            // Собираем тело запроса в формате x-www-form-urlencoded
            StringBuilder body = new StringBuilder();
            body.append("access_token=").append(URLEncoder.encode(groupToken, StandardCharsets.UTF_8));
            body.append("&peer_id=").append(peerId);
            body.append("&message=").append(URLEncoder.encode(message, StandardCharsets.UTF_8));
            body.append("&random_id=").append(ThreadLocalRandom.current().nextInt());
            body.append("&v=").append(VK_API_VERSION);

            if (showKeyboard && !keyboardJson.isEmpty()) {
                body.append("&keyboard=").append(URLEncoder.encode(keyboardJson, StandardCharsets.UTF_8));
            }

            // Отправляем POST-запрос
            String response = restClient.post()
                    .uri(url)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .body(body.toString())
                    .retrieve()
                    .body(String.class);

            JsonNode root = mapper.readTree(response);
            if (root.has("error")) {
                log.error("Ошибка VK API: {}", root.get("error").toString());
            }

        } catch (Exception e) {
            log.error("Ошибка при отправке сообщения: ", e);
        }
    }

    private String buildAnswer(String text) {
        if (text == null || text.isBlank()) {
            return "Напишите команду или нажмите на кнопку ниже.";
        }

        String lower = text.trim().toLowerCase();

        if (lower.equals("привет") || lower.equals("/start") || lower.equals("начать")) {
            return "Привет! Я футбольный бот, помогу тебе узнать о команде Barcelona ⚽\n" +
                    "Нажми на кнопку ниже или напиши команду.";
        }

        if (lower.equals("матчи")) {
            return apiClient.getMatches();
        }

        if (lower.equals("состав")) {
            return sportsRuParser.getSquad();
        }

        if (lower.equals("таблица")) {
            return apiClient.getStandings();
        }

        if (lower.equals("состав апи")) {
            return apiClient.getSquad();
        }

        return "Неизвестная команда. Попробуй «матчи» или «состав».";
    }

    private String getKeyboardJson() {
        return """
                {
                  "one_time": false,
                  "inline": false,
                  "buttons": [
                    [
                      {
                        "action": { "type": "text", "label": "Матчи" },
                        "color": "primary"
                      },
                      {
                        "action": { "type": "text", "label": "Состав" },
                        "color": "secondary"
                      }
                    ],
                    [
                      {
                        "action": { "type": "text", "label": "Таблица" },
                        "color": "positive"
                      }
                    ]
                  ]
                }
                """;
    }
}