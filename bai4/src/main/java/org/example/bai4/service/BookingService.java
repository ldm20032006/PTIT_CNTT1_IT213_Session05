package org.example.bai4.service;

import org.example.bai4.dto.RoomCheckRequest;
import org.example.bai4.dto.RoomCheckResponse;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.regex.Pattern;

@Service
public class BookingService {

    private static final Pattern DATE_PATTERN = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");

    @Tool(description = """
            Kiểm tra tình trạng phòng trống khách sạn.
            Tham số đầu vào:
            - checkIn: ngày nhận phòng, định dạng yyyy-MM-dd
            - checkOut: ngày trả phòng, định dạng yyyy-MM-dd
            - roomType: loại phòng (Deluxe, Standard, Suite)
            Trả về: kết quả có còn phòng, đơn giá mỗi đêm, và thông điệp chi tiết.
            """)
    public RoomCheckResponse getRoomAvailability(RoomCheckRequest request) {

        // 1. Validate null
        if (request == null
                || request.checkIn() == null
                || request.checkOut() == null
                || request.roomType() == null) {
            return RoomCheckResponse.failure(
                    "Thiếu thông tin bắt buộc. Vui lòng cung cấp đầy đủ: ngày nhận phòng (checkIn), "
                    + "ngày trả phòng (checkOut) và loại phòng (roomType).");
        }

        String checkIn = request.checkIn().trim();
        String checkOut = request.checkOut().trim();
        String roomType = request.roomType().trim();

        if (checkIn.isEmpty() || checkOut.isEmpty() || roomType.isEmpty()) {
            return RoomCheckResponse.failure(
                    "Thông tin không được để trống. Vui lòng nhập ngày nhận phòng, "
                    + "ngày trả phòng và loại phòng.");
        }

        // 2. Validate định dạng ngày bằng Regex
        if (!DATE_PATTERN.matcher(checkIn).matches()) {
            return RoomCheckResponse.failure(
                    "Định dạng ngày nhận phòng không hợp lệ: '%s'. "
                    + "Vui lòng sử dụng định dạng yyyy-MM-dd (ví dụ: 2026-07-15).".formatted(checkIn));
        }

        if (!DATE_PATTERN.matcher(checkOut).matches()) {
            return RoomCheckResponse.failure(
                    "Định dạng ngày trả phòng không hợp lệ: '%s'. "
                    + "Vui lòng sử dụng định dạng yyyy-MM-dd (ví dụ: 2026-07-18).".formatted(checkOut));
        }

        // 3. Parse an toàn trong try-catch
        LocalDate start;
        LocalDate end;
        try {
            start = LocalDate.parse(checkIn);
        } catch (DateTimeParseException e) {
            return RoomCheckResponse.failure(
                    "Không thể phân tích ngày nhận phòng '%s'. "
                    + "Vui lòng kiểm tra lại ngày tháng hợp lệ.".formatted(checkIn));
        }

        try {
            end = LocalDate.parse(checkOut);
        } catch (DateTimeParseException e) {
            return RoomCheckResponse.failure(
                    "Không thể phân tích ngày trả phòng '%s'. "
                    + "Vui lòng kiểm tra lại ngày tháng hợp lệ.".formatted(checkOut));
        }

        // 4. Validate business logic
        if (start.isAfter(end) || start.isEqual(end)) {
            return RoomCheckResponse.failure(
                    "Ngày nhận phòng (%s) phải trước ngày trả phòng (%s). "
                    + "Vui lòng nhập lại ngày nhận và ngày trả phòng hợp lệ."
                    .formatted(checkIn, checkOut));
        }

        // 5. Logic nghiệp vụ chính
        double pricePerNight = calculatePrice(roomType);
        boolean isAvailable = pricePerNight > 0;

        if (!isAvailable) {
            return RoomCheckResponse.failure(
                    "Loại phòng '%s' không tồn tại. "
                    + "Vui lòng chọn: Deluxe, Standard hoặc Suite.".formatted(roomType));
        }

        long numberOfDays = ChronoUnit.DAYS.between(start, end);
        return RoomCheckResponse.success(
                true,
                pricePerNight,
                "Phòng %s còn trống từ %s đến %s (%d đêm). "
                + "Đơn giá: %,.0f VNĐ/đêm. Tổng chi phí: %,.0f VNĐ."
                .formatted(roomType, checkIn, checkOut, numberOfDays,
                        pricePerNight, pricePerNight * numberOfDays));
    }

    @Tool(description = """
            Tính tổng chi phí lưu trú.
            Chỉ gọi tool này SAU KHI đã xác định được roomType và số ngày lưu trú từ kết quả getRoomAvailability.
            Tham số:
            - roomType: loại phòng (Deluxe, Standard, Suite)
            - numberOfDays: số ngày lưu trú, phải lớn hơn 0
            Trả về: tổng chi phí bằng VNĐ.
            """)
    public String calculateTotalPrice(
            @ToolParam(description = "Loại phòng: Deluxe, Standard, Suite") String roomType,
            @ToolParam(description = "Số ngày lưu trú, phải > 0") int numberOfDays) {

        if (roomType == null || roomType.trim().isEmpty()) {
            return "Lỗi: Thiếu loại phòng. Vui lòng cung cấp roomType.";
        }

        if (numberOfDays <= 0) {
            return "Lỗi: Số ngày lưu trú phải lớn hơn 0. Hiện tại: " + numberOfDays;
        }

        double pricePerNight = calculatePrice(roomType.trim());
        if (pricePerNight == 0) {
            return "Lỗi: Loại phòng '%s' không tồn tại. Vui lòng chọn: Deluxe, Standard hoặc Suite."
                    .formatted(roomType);
        }

        double total = pricePerNight * numberOfDays;
        return "Tổng chi phí phòng %s cho %d đêm: %,.0f VNĐ (%,.0f VNĐ/đêm)."
                .formatted(roomType, numberOfDays, total, pricePerNight);
    }

    private double calculatePrice(String roomType) {
        return switch (roomType.toLowerCase()) {
            case "deluxe" -> 1_500_000;
            case "standard" -> 800_000;
            case "suite" -> 3_000_000;
            default -> 0;
        };
    }
}
