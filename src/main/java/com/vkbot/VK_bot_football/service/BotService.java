package com.vkbot.VK_bot_football.service;

import com.vk.api.sdk.client.VkApiClient;
import com.vk.api.sdk.client.actors.GroupActor;
import com.vk.api.sdk.exceptions.ApiException;
import com.vk.api.sdk.exceptions.ClientException;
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
    private final SportsRuParser parser;

    public BotService(VkApiClient vk, GroupActor group, SportsRuParser parser) {
        this.vk = vk;
        this.group = group;
        this.parser = parser;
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
            return "Привет! Я футбольный бот ⚽\nДоступные команды:\n" +
                    "👥 «состав» — текущий состав Барселоны\n" +
                    "📅 «матчи» — 3 будущих и 5 прошлых матчей";
        }

        if (lower.equals("состав")) {
            return parser.getSquad();
        }

        if (lower.equals("матчи")) {
            return parser.getMatches();
        }

        return "Неизвестная команда. Попробуй «состав» или «матчи».";
    }
}
