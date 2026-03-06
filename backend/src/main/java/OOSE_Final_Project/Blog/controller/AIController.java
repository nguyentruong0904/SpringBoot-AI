package OOSE_Final_Project.Blog.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Controller để tương tác với AI models thông qua Spring AI ChatClient
 * 
 * ChatClient là interface chính để giao tiếp với các AI models (OpenAI, Ollama, Azure OpenAI...)
 * 
 * Cách hoạt động:
 * 1. ChatClient.Builder được Spring AI tự động inject
 * 2. Build ChatClient từ Builder
 * 3. Sử dụng fluent API để tạo prompt và gọi AI
 */
@RestController
@RequestMapping("/api/ai")
public class AIController {

    private final ChatClient chatClient;

    /**
     * Constructor injection
     * Spring AI tự động cung cấp ChatClient.Builder dựa trên cấu hình trong application.yml
     */
    public AIController(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    /**
     * Endpoint đơn giản nhất - Gửi text và nhận response
     * 
     * Example: GET /api/ai/chat?message=Hello AI
     */
    @GetMapping("/chat")
    public String simpleChat(@RequestParam String message) {
        return this.chatClient.prompt()
                .user(message)           // User input
                .call()                  // Gọi AI model
                .content();              // Lấy nội dung response
    }

    /**
     * Endpoint với system message (hướng dẫn AI cách trả lời)
     * 
     * Example POST body:
     * {
     *   "userMessage": "Giới thiệu về Spring Boot",
     *   "systemMessage": "Bạn là một chuyên gia Java. Trả lời ngắn gọn bằng tiếng Việt."
     * }
     */
    @PostMapping("/chat-with-system")
    public Map<String, String> chatWithSystem(@RequestBody Map<String, String> request) {
        String userMessage = request.get("userMessage");
        String systemMessage = request.getOrDefault("systemMessage", 
                "Bạn là một trợ lý AI thông minh.");

        String response = this.chatClient.prompt()
                .system(systemMessage)    // Hướng dẫn cho AI
                .user(userMessage)        // Câu hỏi từ user
                .call()
                .content();

        return Map.of(
                "question", userMessage,
                "answer", response
        );
    }

    /**
     * Endpoint với streaming response (nhận từng phần của response)
     * Hữu ích cho các câu trả lời dài
     * 
     * Example: GET /api/ai/stream?prompt=Viết một bài văn về AI
     */
    @GetMapping("/stream")
    public String streamChat(@RequestParam String prompt) {
        // Note: Để streaming thực sự, bạn cần dùng Server-Sent Events (SSE)
        // Đây là ví dụ đơn giản, collect tất cả chunks
        StringBuilder fullResponse = new StringBuilder();
        
//        this.chatClient.prompt()
//                .user(prompt)
//                .stream()
//                .content()
//                .forEach(fullResponse::append);
        
        return fullResponse.toString();
    }

    /**
     * Endpoint với metadata đầy đủ
     * Trả về cả response, model, tokens used, etc.
     */
    @PostMapping("/chat-detailed")
    public Map<String, Object> detailedChat(@RequestBody Map<String, String> request) {
        String userMessage = request.get("message");

        ChatResponse chatResponse = this.chatClient.prompt()
                .user(userMessage)
                .call()
                .chatResponse();  // Lấy full ChatResponse object

        return Map.of(
                "content", chatResponse.getResult().getOutput().getContent(),
                "model", chatResponse.getMetadata().getModel(),
                "usage", chatResponse.getMetadata().getUsage()
        );
    }

    /**
     * Endpoint cho use case blog - Generate blog summary
     */
    @PostMapping("/generate-summary")
    public Map<String, String> generateBlogSummary(@RequestBody Map<String, String> request) {
        String blogContent = request.get("content");
        
        String summary = this.chatClient.prompt()
                .system("Bạn là một chuyên gia viết blog. " +
                        "Hãy tạo một tóm tắt ngắn gọn (2-3 câu) cho nội dung blog.")
                .user("Nội dung blog:\n" + blogContent)
                .call()
                .content();

        return Map.of(
                "originalContent", blogContent,
                "summary", summary
        );
    }

    /**
     * Endpoint cho use case blog - Generate tags
     */
    @PostMapping("/generate-tags")
    public Map<String, Object> generateTags(@RequestBody Map<String, String> request) {
        String blogContent = request.get("content");
        
        String tags = this.chatClient.prompt()
                .system("Bạn là một chuyên gia phân loại nội dung. " +
                        "Hãy đề xuất 5-7 tags phù hợp cho blog này. " +
                        "Chỉ trả về các tags, cách nhau bởi dấu phẩy.")
                .user("Nội dung blog:\n" + blogContent)
                .call()
                .content();

        String[] tagArray = tags.split(",");
        
        return Map.of(
                "originalContent", blogContent,
                "tags", tagArray
        );
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
                "status", "ok",
                "message", "AI Controller is ready",
                "provider", "Spring AI with OpenAI/Ollama"
        );
    }
}
