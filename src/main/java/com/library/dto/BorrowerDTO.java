package com.library.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Borrower DTOs as Java records (Java 16+, available in Java 21).
 * BorrowRequest is inbound (validated), BorrowResponse is outbound (read-only).
 */
public class BorrowerDTO {

    // --- Inbound: borrow a book ---
    public record BorrowRequest(
            @NotNull(message = "Book ID is required") Long bookId,
            @NotBlank(message = "Name is required")  String name,
            @Email @NotBlank(message = "Email is required") String email,
            Integer dueDays   // optional — defaults to 14 if null
    ) {}

    // --- Outbound: borrow/return confirmation ---
    public record BorrowResponse(
            Long   borrowerId,
            String borrowerName,
            String bookTitle,
            LocalDateTime borrowedAt,
            LocalDateTime dueDate,
            String status        // "ACTIVE" | "RETURNED"
    ) {}
}