package com.day.controller;

import com.day.ai.assistant.GalleryAssistant;
import com.day.domain.User;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@Tag(name = "GalleryAIController", description = "AI智能聊天相关接口")
@RestController
@Slf4j
public class GalleryAIController {

    @Resource
    private GalleryAssistant galleryAssistant;

    @Resource
    private com.day.service.UserService userService;

    @GetMapping(value = "/webflux",produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> getTravelInfoWebFlux(String prompt,HttpServletRequest request) {
        User user = userService.getCurrentUser(request);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_LOGIN_ERROR);
        return galleryAssistant.getInfoWebFlux(prompt);
    }
}
