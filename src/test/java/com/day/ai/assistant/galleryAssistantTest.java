package com.day.ai.assistant;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class galleryAssistantTest {

    @Resource
    private GalleryAssistant galleryAssistant;

    @Test
    void doChat() {
        String  prompt = "简单介绍该网站的使用说明";
        String response = galleryAssistant.doChat(prompt);
        assertNotNull(response);
    }

    @Test
    void testDoChat() {
    }

    @Test
    void doChatStream() {
    }

    @Test
    void doChatStreamWebFlux() {
        String  prompt = "简单介绍该网站的使用说明";
        galleryAssistant.getInfoWebFlux(prompt);
    }

    @Test
    void getInfoWebFlux() {
        String  prompt = "简单介绍该网站的使用说明";
        galleryAssistant.getInfoWebFlux(prompt);
    }
}