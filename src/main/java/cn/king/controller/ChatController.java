package cn.king.controller;

import cn.king.repository.ChatHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.content.Media;
import org.springframework.util.CollectionUtils;
import org.springframework.util.MimeType;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Objects;

/**
 * @author: wjl@king.cn
 * @time: 2026/3/22
 * @version: 1.0.0
 * @description:
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/ai")
public class ChatController {

    private final ChatClient chatClient;

    private final ChatHistoryRepository chatHistoryRepository;

    @PostMapping(value = "/chat", produces = "text/html;charset=utf-8")
    public Flux<String> chat(@RequestParam("prompt") String prompt,
                             @RequestParam("chatId") String chatId,
                             @RequestParam(value = "files", required = false) List<MultipartFile> files) {
        // 同一轮会话,前端传相同的会话 id
        String conversationId = StringUtils.hasText(chatId) ? chatId : ChatMemory.DEFAULT_CONVERSATION_ID;
        // 保存会话 id.
        chatHistoryRepository.save("chat", conversationId);
        // 请求模型
        return CollectionUtils.isEmpty(files)
                ? chatText(prompt, conversationId) : chatMultimodal(prompt, conversationId, files);
    }

    private Flux<String> chatText(String prompt, String chatId) {
        return chatClient.prompt()
                .user(prompt)
                // 添加会话 id 到 advisor 会话上下文中
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
                .stream()
                .content();
    }

    private Flux<String> chatMultimodal(String prompt, String chatId, List<MultipartFile> files) {
        // 解析多媒体
        List<Media> mediaList = files.stream()
                .map(file -> new Media(
                        MimeType.valueOf(Objects.requireNonNull(file.getContentType())),
                        // 上句也可以手动调用下列方法
                        // resolveMimeType(file),
                        file.getResource()
                )).toList();
        // 请求模型
        return chatClient.prompt()
                // 提示词
                // .user(prompt)
                .user(p -> p.text(prompt).media(mediaList.toArray(Media[]::new)))
                // 添加会话 id 到 advisor 会话上下文中
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
                .stream()
                .content();
    }

    private MimeType resolveMimeType(MultipartFile file) {
        String contentType = file.getContentType();
        String filename = file.getOriginalFilename();
        String lowerName = filename == null ? "" : filename.toLowerCase();

        // 先按扩展名兜底
        if (lowerName.endsWith(".mp3")) {
            return MimeType.valueOf("audio/mp3");
        }
        if (lowerName.endsWith(".wav")) {
            return MimeType.valueOf("audio/wav");
        }
        if (lowerName.endsWith(".png")) {
            return MimeType.valueOf("image/png");
        }
        if (lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")) {
            return MimeType.valueOf("image/jpeg");
        }

        // 再处理常见浏览器 MIME
        if ("audio/mpeg".equalsIgnoreCase(contentType)) {
            return MimeType.valueOf("audio/mp3");
        }
        if ("audio/mp3".equalsIgnoreCase(contentType)) {
            return MimeType.valueOf("audio/mp3");
        }
        if ("audio/wav".equalsIgnoreCase(contentType)
                || "audio/x-wav".equalsIgnoreCase(contentType)
                || "audio/wave".equalsIgnoreCase(contentType)) {
            return MimeType.valueOf("audio/wav");
        }

        if (StringUtils.hasText(contentType)) {
            return MimeType.valueOf(contentType);
        }

        throw new IllegalArgumentException("无法识别文件类型: " + filename);
    }

}
