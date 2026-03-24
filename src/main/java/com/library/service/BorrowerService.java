package com.library.service;

import com.library.dto.BorrowerDTO;
import com.library.exception.BookNotAvailableException;
import com.library.exception.ResourceNotFoundException;
import com.library.model.Book;
import com.library.model.Borrower;
import com.library.repository.BookRepository;
import com.library.repository.BorrowerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class BorrowerService {

    private final BorrowerRepository borrowerRepository;
    private final BookRepository bookRepository;

    // --- Borrow a book ---
    @Transactional
    public BorrowerDTO.BorrowResponse borrowBook(BorrowerDTO.BorrowRequest request) {

        if (borrowerRepository.existsByEmailAndReturnedFalse(request.email())) {
            throw new BookNotAvailableException(
                    "Borrower " + request.email() + " already has an unreturned book");
        }

        Book book = bookRepository.findById(request.bookId())
                .orElseThrow(() -> new ResourceNotFoundException("Book", request.bookId()));

        if (!book.getAvailable()) {
            throw new BookNotAvailableException(
                    "Book '" + book.getTitle() + "' is currently not available");
        }

        book.setAvailable(false);
        bookRepository.save(book);

        int dueDays = request.dueDays() != null ? request.dueDays() : 14;
        LocalDateTime now = LocalDateTime.now();

        Borrower borrower = Borrower.builder()
                .name(request.name())
                .email(request.email())
                .borrowedBook(book)
                .borrowedAt(now)
                .dueDate(now.plusDays(dueDays))
                .returned(false)
                .build();

        Borrower saved = borrowerRepository.save(borrower);
        log.info("Book '{}' borrowed by '{}', due: {}", book.getTitle(), request.email(), saved.getDueDate());
        return toResponse(saved);
    }

    // --- Return a book ---
    @Transactional
    public BorrowerDTO.BorrowResponse returnBook(Long borrowerId) {
        Borrower borrower = borrowerRepository.findById(borrowerId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrower record", borrowerId));

        if (Boolean.TRUE.equals(borrower.getReturned())) {
            throw new BookNotAvailableException("This book has already been returned");
        }

        borrower.setReturned(true);
        Book book = borrower.getBorrowedBook();
        book.setAvailable(true);
        bookRepository.save(book);
        Borrower updated = borrowerRepository.save(borrower);

        log.info("Book '{}' returned by '{}'", book.getTitle(), borrower.getEmail());
        return toResponse(updated);
    }

    @Transactional(readOnly = true)
    public Page<Borrower> getActiveBorrows(Pageable pageable) {
        return borrowerRepository.findByReturnedFalse(pageable);
    }

    @Transactional(readOnly = true)
    public List<Borrower> getOverdueBorrows() {
        return borrowerRepository.findOverdueBorrows(LocalDateTime.now());
    }

    // --- Map entity → record DTO (Java 25 records use canonical constructor) ---
    private BorrowerDTO.BorrowResponse toResponse(Borrower b) {
        return new BorrowerDTO.BorrowResponse(
                b.getId(),
                b.getName(),
                b.getBorrowedBook().getTitle(),
                b.getBorrowedAt(),
                b.getDueDate(),
                Boolean.TRUE.equals(b.getReturned()) ? "RETURNED" : "ACTIVE"
        );
    }
}
