package com.vkbot.VK_bot_football.service;

import com.vk.api.sdk.client.VkApiClient;
import com.vk.api.sdk.client.actors.GroupActor;
import com.vk.api.sdk.exceptions.ApiException;
import com.vk.api.sdk.exceptions.ClientException;
import com.vkbot.VK_bot_football.client.BarcelonaApiClient;
import com.vkbot.VK_bot_football.client.SportsRuParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

@Service
public class BotService {

    private static final Logger log = LoggerFactory.getLogger(BotService.class);

    private final VkApiClient vk;
    private final GroupActor group;
    private final BarcelonaApiClient apiClient;
    private final SportsRuParser sportsRuParser; // Наш парсер Sports.ru

    // Внедряем ОБА клиента
    public BotService(VkApiClient vk, GroupActor group, BarcelonaApiClient apiClient, SportsRuParser sportsRuParser) {
        this.vk = vk;
        this.group = group;
        this.apiClient = apiClient;
        this.sportsRuParser = sportsRuParser;
    }

    public void handleMessage(long fromId, long peerId, String text) {
        if (fromId <= 0) return;

        String answer = buildAnswer(text);

        try {
            vk.messages().sendDeprecated(group)
                    .peerId(peerId)
                    .randomId(ThreadLocalRandom.current().nextInt())
                    .message(answer)
                    .execute();
        } catch (ApiException | ClientException e) {
            log.error("Ошибка при отправке сообщения в peerId={}", peerId, e);
        }
    }

    private String buildAnswer(String text) {
        if (text == null || text.isBlank()) {
            return "Напишите команду. Например: «состав» или «матчи».";
        }

        String lower = text.trim().toLowerCase();

        if (lower.equals("привет") || lower.equals("/start") || lower.equals("начать")) {
            return "Привет! Я футбольный бот, помогу тебе узнать о команде Barcelona ⚽\nДоступные команды:\n" +
                    "👥 «состав» — полный состав команды\n" +
                    "📅 «матчи» — 3 будущих и 5 прошлых матчей\n" +
                    "🔄 «состав апи» — резервный состав без номеров (если сайт недоступен)\n" +
                    "Данные были взяты с ресурса Sports.ru";
        }

        if (lower.equals("матчи")) {
            // Берем матчи из надежного API
            return apiClient.getMatches();
        }

        if (lower.equals("состав")) {
            // Берем состав с сайта Sports.ru (там есть номера)
            return sportsRuParser.getSquad();
        }

        if (lower.equals("состав апи")) {
            // Резервный вариант состава через API
            return apiClient.getSquad();
        }

        return "Неизвестная команда. Попробуй «/start» или «начать».";
    }
}
