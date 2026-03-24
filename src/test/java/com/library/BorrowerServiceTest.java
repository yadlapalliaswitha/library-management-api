package com.library;

import com.library.dto.BorrowerDTO;
import com.library.exception.BookNotAvailableException;
import com.library.exception.ResourceNotFoundException;
import com.library.model.Book;
import com.library.model.Borrower;
import com.library.repository.BookRepository;
import com.library.repository.BorrowerRepository;
import com.library.service.BorrowerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * BorrowerService unit tests — Java 25 records as DTOs.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("BorrowerService")
class BorrowerServiceTest {

    @Mock BorrowerRepository borrowerRepository;
    @Mock BookRepository bookRepository;
    @InjectMocks BorrowerService borrowerService;

    private Book availableBook;
    private Book unavailableBook;

    @BeforeEach
    void setUp() {
        availableBook = Book.builder()
                .id(1L).title("Clean Code").available(true).build();

        unavailableBook = Book.builder()
                .id(2L).title("Effective Java").available(false).build();
    }

    @Nested
    @DisplayName("borrowBook()")
    class BorrowBook {

        @Test
        @DisplayName("successfully borrows an available book")
        void borrowsAvailableBook() {
            // Java 25 record constructor for the request DTO
            var request = new BorrowerDTO.BorrowRequest(1L, "Alice", "alice@example.com", 14);

            when(borrowerRepository.existsByEmailAndReturnedFalse("alice@example.com")).thenReturn(false);
            when(bookRepository.findById(1L)).thenReturn(Optional.of(availableBook));
            when(borrowerRepository.save(any())).thenAnswer(inv -> {
                Borrower b = inv.getArgument(0);
                b.setId(100L);
                return b;
            });

            BorrowerDTO.BorrowResponse response = borrowerService.borrowBook(request);

            // Java 25 record accessor methods
            assertThat(response.bookTitle()).isEqualTo("Clean Code");
            assertThat(response.status()).isEqualTo("ACTIVE");
            assertThat(response.borrowerName()).isEqualTo("Alice");

            verify(bookRepository).save(argThat(b -> !b.getAvailable()));
        }

        @Test
        @DisplayName("throws when borrower already has an unreturned book")
        void throwsWhenBorrowerHasUnreturnedBook() {
            var request = new BorrowerDTO.BorrowRequest(1L, "Bob", "bob@example.com", null);
            when(borrowerRepository.existsByEmailAndReturnedFalse("bob@example.com")).thenReturn(true);

            assertThatThrownBy(() -> borrowerService.borrowBook(request))
                    .isInstanceOf(BookNotAvailableException.class)
                    .hasMessageContaining("bob@example.com");

            verify(bookRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws when book is already borrowed")
        void throwsWhenBookUnavailable() {
            var request = new BorrowerDTO.BorrowRequest(2L, "Carol", "carol@example.com", null);
            when(borrowerRepository.existsByEmailAndReturnedFalse("carol@example.com")).thenReturn(false);
            when(bookRepository.findById(2L)).thenReturn(Optional.of(unavailableBook));

            assertThatThrownBy(() -> borrowerService.borrowBook(request))
                    .isInstanceOf(BookNotAvailableException.class)
                    .hasMessageContaining("Effective Java");
        }

        @Test
        @DisplayName("throws when book does not exist")
        void throwsWhenBookNotFound() {
            var request = new BorrowerDTO.BorrowRequest(99L, "Dave", "dave@example.com", null);
            when(borrowerRepository.existsByEmailAndReturnedFalse("dave@example.com")).thenReturn(false);
            when(bookRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> borrowerService.borrowBook(request))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("defaults to 14 due days when dueDays is null")
        void defaultsDueDays() {
            var request = new BorrowerDTO.BorrowRequest(1L, "Eve", "eve@example.com", null);
            when(borrowerRepository.existsByEmailAndReturnedFalse("eve@example.com")).thenReturn(false);
            when(bookRepository.findById(1L)).thenReturn(Optional.of(availableBook));
            when(borrowerRepository.save(any())).thenAnswer(inv -> {
                Borrower b = inv.getArgument(0);
                b.setId(101L);
                return b;
            });

            BorrowerDTO.BorrowResponse response = borrowerService.borrowBook(request);

            assertThat(response.dueDate())
                    .isAfter(LocalDateTime.now().plusDays(13))
                    .isBefore(LocalDateTime.now().plusDays(15));
        }
    }

    @Nested
    @DisplayName("returnBook()")
    class ReturnBook {

        @Test
        @DisplayName("successfully marks a book as returned")
        void returnsBook() {
            Borrower activeBorrow = Borrower.builder()
                    .id(10L)
                    .name("Alice")
                    .email("alice@example.com")
                    .borrowedBook(availableBook)
                    .borrowedAt(LocalDateTime.now().minusDays(5))
                    .dueDate(LocalDateTime.now().plusDays(9))
                    .returned(false)
                    .build();

            when(borrowerRepository.findById(10L)).thenReturn(Optional.of(activeBorrow));
            when(borrowerRepository.save(any())).thenReturn(activeBorrow);

            BorrowerDTO.BorrowResponse response = borrowerService.returnBook(10L);

            assertThat(response.status()).isEqualTo("RETURNED");
            verify(bookRepository).save(argThat(Book::getAvailable));
        }

        @Test
        @DisplayName("throws when book was already returned")
        void throwsWhenAlreadyReturned() {
            Borrower alreadyReturned = Borrower.builder()
                    .id(20L).returned(true).borrowedBook(availableBook).build();

            when(borrowerRepository.findById(20L)).thenReturn(Optional.of(alreadyReturned));

            assertThatThrownBy(() -> borrowerService.returnBook(20L))
                    .isInstanceOf(BookNotAvailableException.class)
                    .hasMessageContaining("already been returned");
        }

        @Test
        @DisplayName("throws when borrow record does not exist")
        void throwsWhenBorrowNotFound() {
            when(borrowerRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> borrowerService.returnBook(999L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
