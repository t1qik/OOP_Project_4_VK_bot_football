package com.vkbot.VK_bot_football;

import com.vk.api.sdk.client.VkApiClient;
import com.vk.api.sdk.client.actors.GroupActor;
import com.vk.api.sdk.exceptions.ApiException;
import com.vk.api.sdk.exceptions.ClientException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RestController
public class VkCallbackController {

    private final VkApiClient vk;
    private final GroupActor group;
    private final String confirmationCode;
    private final String callbackSecret;

    public VkCallbackController(
            VkApiClient vk,
            GroupActor group,
            @Value("${vk.confirmation-code}") String confirmationCode,
            @Value("${vk.callback-secret}") String callbackSecret) {
        this.vk = vk;
        this.group = group;
        this.confirmationCode = confirmationCode;
        this.callbackSecret = callbackSecret;
    }

    @PostMapping("/vk/callback")
    @SuppressWarnings("unchecked")
    public String onEvent(@RequestBody Map<String, Object> event)
            throws ApiException, ClientException {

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

            if (fromId > 0) {
                String answer = "ок";

                vk.messages().sendDeprecated(group)
                        .peerId(peerId)
                        .randomId(ThreadLocalRandom.current().nextInt())
                        .message(answer)
                        .execute();
            }
        }

        return "ok";
    }
}

