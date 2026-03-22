package cn.king.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * @author: wjl@king.cn
 * @time: 2026/3/22
 * @version: 1.0.0
 * @description:
 */
@Configuration
public class MultimodalConfig {

    @Bean
    public ChatClient chatClient(OpenAiChatModel model, ChatMemory chatMemory) {
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                // 模型名
                .model("qwen3-omni-flash-2025-12-01")
                // .model("qwen-omni-turbo")
                // 关闭思考模式
                .extraBody(Map.of("enable_thinking", false))
                .temperature(0.8)
                .build();

        return ChatClient.builder(model)
                .defaultOptions(options)
                .defaultAdvisors(
                        // 日志管理的环绕增强
                        new SimpleLoggerAdvisor(),
                        // 记忆管理的环绕增强
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .build();
    }

    // 记忆如何存储. 测试时使用内存存储,生产环境存库
    @Bean
    public ChatMemoryRepository chatMemoryRepository() {
        return new InMemoryChatMemoryRepository();
    }

    // 记忆如何管理.
    @Bean
    public ChatMemory chatMemory(ChatMemoryRepository chatMemoryRepository) {
        return MessageWindowChatMemory.builder()
                // 使用内存存储
                .chatMemoryRepository(chatMemoryRepository)
                // 仅保留最近 20 条消息，避免上下文无限增长
                .maxMessages(20)
                .build();
    }

}
