package org.example.bai4.config;

import org.example.bai4.service.BookingService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    @Bean
    public ChatClient chatClient(
            @Qualifier("openAiChatModel") ChatModel chatModel,
            ChatMemory chatMemory,
            BookingService bookingService) {
        return ChatClient.builder(chatModel)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .defaultTools(bookingService)
                .defaultSystem("""
                        Bạn là AI Booking Agent của R-Hotels.
                        Nhiệm vụ của bạn là hỗ trợ khách hàng đặt phòng khách sạn.
                        Hãy trò chuyện lịch sự, chuyên nghiệp và ghi nhớ thông tin từ các lượt chat trước.
                        Nếu khách hàng đã cung cấp thông tin ở lượt trước, không cần hỏi lại.
                        """)
                .build();
    }
}
