package org.example.bai4.dto;

public record RoomCheckResponse(
        boolean isSuccess,
        boolean isAvailable,
        double pricePerNight,
        String message
) {
    public static RoomCheckResponse success(boolean isAvailable, double pricePerNight, String message) {
        return new RoomCheckResponse(true, isAvailable, pricePerNight, message);
    }

    public static RoomCheckResponse failure(String message) {
        return new RoomCheckResponse(false, false, 0.0, message);
    }
}
