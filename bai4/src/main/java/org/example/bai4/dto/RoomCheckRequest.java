package org.example.bai4.dto;

public record RoomCheckRequest(
        String checkIn,
        String checkOut,
        String roomType
) {}
