package com.library.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "borrowers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Borrower {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Name is required")
    @Column(nullable = false)
    private String name;

    @Email(message = "Must be a valid email")
    @NotBlank(message = "Email is required")
    // FIX: Removed unique = true from email column.
    // A borrower (identified by email) can borrow multiple books over time (after returning).
    // Uniqueness of active borrows is enforced at the service layer via
    // borrowerRepository.existsByEmailAndReturnedFalse(), not at the DB schema level.
    // Keeping unique=true here would cause a ConstraintViolationException the second
    // time the same person tries to borrow a book, even after returning the first one.
    @Column(nullable = false)
    private String email;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "book_id")
    private Book borrowedBook;

    private LocalDateTime borrowedAt;

    private LocalDateTime dueDate;

    // FIX: Use primitive-wrapper Boolean (nullable) consistently.
    // The service checks Boolean.TRUE.equals(b.getReturned()) which handles null safely.
    @Builder.Default
    private Boolean returned = false;
}