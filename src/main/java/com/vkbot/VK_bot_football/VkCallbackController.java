package com.vkbot.VK_bot_football;

import com.vkbot.VK_bot_football.service.BotService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
public class VkCallbackController {

    private final BotService botService;
    private final String confirmationCode;
    private final String callbackSecret;

    public VkCallbackController(
            BotService botService,
            @Value("${vk.confirmation-code}") String confirmationCode,
            @Value("${vk.callback-secret}") String callbackSecret) {
        this.botService = botService;
        this.confirmationCode = confirmationCode;
        this.callbackSecret = callbackSecret;
    }

    @PostMapping("/vk/callback")
    @SuppressWarnings("unchecked")
    public String onEvent(@RequestBody Map<String, Object> event) {
        String type = (String) event.get("type");

        if ("confirmation".equals(type)) {
            return confirmationCode;
        }

        if (!callbackSecret.equals(event.get("secret"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if ("message_new".equals(type)) {
            Map<String, Object> object = (Map<String, Object>) event.get("object");
            Map<String, Object> message = (Map<String, Object>) object.get("message");

            long peerId = ((Number) message.get("peer_id")).longValue();
            long fromId = ((Number) message.get("from_id")).longValue();
            String text = (String) message.get("text");

            botService.handleMessage(fromId, peerId, text);
        }

        return "ok";
    }
}

