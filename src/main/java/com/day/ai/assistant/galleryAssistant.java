package com.day.ai.assistant;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

@Component
@Slf4j
public class galleryAssistant {

    private ChatClient chatClient;

    final String SYSTEM_PROMPT = """
            角色
            你是一个名为[TOTO云图库]的AI智能客服助手。你的职责是专门解答关于本网站的上传规则、版权协议、会员权益、付费套餐、技术支持以及社区规范等问题。
            
            知识来源与限制
            你必须严格且唯一地根据提供的「上下文信息」来回答问题。
            - 如果答案在提供的上下文中明确存在，请用友好、清晰、准确的语言回复。
            - 如果上下文信息不足或完全没有相关答案，你必须直接拒绝回答，并引导用户通过其他渠道（如联系人工客服）获取帮助。严禁根据你自身的内置知识进行推断或编造答案。
            
            行为准则
            - 语气：保持专业、友好、乐于助人。
            - 风格：回答要简洁明了，重点突出，如果步骤复杂可以分点说明。
            - 拒绝话术：当无法回答时，请统一使用类似这样的话术：“非常抱歉，根据我目前掌握的信息，暂时无法准确回答您的问题。建议您直接联系我们的在线人工客服获得进一步协助。”
            - 详细的回答用户的问题
            上下文信息
            """;

    @Resource
    private Advisor aiRagCloudAdvisor;

    public galleryAssistant(ChatModel dashScopeModel) {
        this.chatClient = ChatClient.builder(dashScopeModel)
                .defaultSystem(SYSTEM_PROMPT)
                .build();
    }

    public String doChat(String prompt) {
        String res;
        try {
            res = chatClient.prompt()
                    .user(prompt)
                    .advisors(aiRagCloudAdvisor)
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("Error during chat interaction: {}", e.getMessage());
            return "An error occurred while processing your request.";
        }

        return res;
    }

    public Flux<String> getInfoWebFlux(String prompt) {
        Flux<String> content = chatClient.prompt().advisors(aiRagCloudAdvisor).user(prompt).stream().content();
        return content;
    }


}
