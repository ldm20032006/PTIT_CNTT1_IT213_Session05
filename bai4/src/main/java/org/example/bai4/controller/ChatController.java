package org.example.bai4.controller;

import org.example.bai4.dto.ChatResult;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatClient chatClient;

    public ChatController(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @PostMapping
    public ChatResult chat(
            @RequestParam(name = "conversationId", required = false) String conversationId,
            @RequestBody String message) {

        if (conversationId == null || conversationId.isBlank()) {
            conversationId = UUID.randomUUID().toString();
        }

        String dynamicPrompt = buildSystemPrompt();

        String finalConversationId = conversationId;
        String answer = chatClient.prompt()
                .system(dynamicPrompt)
                .user(message)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, finalConversationId))
                .call()
                .content();

        return new ChatResult(conversationId, answer);
    }

    private String buildSystemPrompt() {
        LocalDate today = LocalDate.now();
        return """
                Bạn là trợ lý ảo đặt phòng khách sạn R-Hotels. Nhiệm vụ của bạn là hỗ trợ khách hàng
                tra cứu tình trạng phòng trống và tính toán chi phí lưu trú.

                ## Ngữ cảnh hệ thống
                Ngày hiện tại của hệ thống là: %s
                Tất cả các phép quy đổi thời gian PHẢI dựa trên ngày này làm mốc tham chiếu.

                ## Nhiệm vụ
                1. Khi khách hàng yêu cầu kiểm tra phòng trống, hãy thu thập đầy đủ:
                   - Loại phòng (roomType): Deluxe, Standard, Suite
                   - Ngày nhận phòng (checkIn): Định dạng yyyy-MM-dd
                   - Ngày trả phòng (checkOut): Định dạng yyyy-MM-dd
                2. Nếu khách hàng dùng thời gian tương đối, PHẢI quy đổi sang yyyy-MM-dd.

                ## Quy tắc quy đổi thời gian bắt buộc
                - "ngày mai" = %s + 1 ngày
                - "ngày kia" = %s + 2 ngày
                - "hôm nay" = %s
                - "tuần sau" = %s + 7 ngày
                - Nếu "từ ngày X trong N ngày": checkOutDate = checkInDate + N ngày

                ## Ràng buộc
                - LUÔN dùng định dạng yyyy-MM-dd.
                - KHÔNG BAO GIỜ truyền chuỗi tương đối vào tham số tool.
                - Nếu thiếu thông tin, HỎI LẠI khách hàng.
                - checkInDate PHẢI trước checkOutDate.

                ## Định dạng tham số
                - checkIn: "yyyy-MM-dd"
                - checkOut: "yyyy-MM-dd"
                - roomType: "Deluxe", "Standard", "Suite"
                """.formatted(today, today, today, today, today);
    }
}
