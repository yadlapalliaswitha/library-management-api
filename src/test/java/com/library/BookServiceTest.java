package com.library;

import com.library.exception.ResourceNotFoundException;
import com.library.model.Book;
import com.library.repository.AuthorRepository;
import com.library.repository.BookRepository;
import com.library.service.BookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * BookService unit tests — Spring Boot 4 / Java 25.
 * Uses Mockito + AssertJ. Nested test classes group related behaviour.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("BookService")
class BookServiceTest {

    @Mock BookRepository bookRepository;
    @Mock AuthorRepository authorRepository;
    @InjectMocks BookService bookService;

    private Book cleanCode;

    @BeforeEach
    void setUp() {
        cleanCode = Book.builder()
                .id(1L)
                .title("Clean Code")
                .isbn("978-0132350884")
                .genre("Programming")
                .publishedYear(2008)
                .available(true)
                .build();
    }

    // ------------------------------------------------------------------ //
    @Nested
    @DisplayName("getById()")
    class GetById {

        @Test
        @DisplayName("returns book when it exists")
        void returnsBook() {
            when(bookRepository.findById(1L)).thenReturn(Optional.of(cleanCode));

            Book result = bookService.getById(1L);

            assertThat(result.getTitle()).isEqualTo("Clean Code");
            assertThat(result.getIsbn()).isEqualTo("978-0132350884");
            verify(bookRepository).findById(1L);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException for unknown ID")
        void throwsForUnknownId() {
            when(bookRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bookService.getById(99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("99");
        }
    }

    // ------------------------------------------------------------------ //
    @Nested
    @DisplayName("save()")
    class Save {

        @Test
        @DisplayName("persists book and marks it available")
        void savesBook() {
            Book newBook = Book.builder().title("Effective Java").genre("Programming").build();
            when(bookRepository.save(any())).thenAnswer(inv -> {
                Book b = inv.getArgument(0);
                b.setId(2L);
                return b;
            });

            Book saved = bookService.save(newBook, null);

            assertThat(saved.getId()).isEqualTo(2L);
            assertThat(saved.getAvailable()).isTrue();
        }

        @Test
        @DisplayName("rejects duplicate ISBN")
        void rejectsDuplicateIsbn() {
            Book dup = Book.builder().title("Dup").isbn("978-0132350884").build();
            when(bookRepository.existsByIsbn("978-0132350884")).thenReturn(true);

            assertThatThrownBy(() -> bookService.save(dup, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("978-0132350884");

            verify(bookRepository, never()).save(any());
        }
    }

    // ------------------------------------------------------------------ //
    @Nested
    @DisplayName("delete()")
    class Delete {

        @Test
        @DisplayName("deletes when book exists")
        void deletesExisting() {
            when(bookRepository.existsById(1L)).thenReturn(true);
            doNothing().when(bookRepository).deleteById(1L);

            assertThatCode(() -> bookService.delete(1L)).doesNotThrowAnyException();
            verify(bookRepository).deleteById(1L);
        }

        @Test
        @DisplayName("throws when book does not exist")
        void throwsForMissing() {
            when(bookRepository.existsById(999L)).thenReturn(false);

            assertThatThrownBy(() -> bookService.delete(999L))
                    .isInstanceOf(ResourceNotFoundException.class);

            verify(bookRepository, never()).deleteById(any());
        }
    }

    // ------------------------------------------------------------------ //
    @Nested
    @DisplayName("getAllBooks()")
    class GetAll {

        @Test
        @DisplayName("returns filtered paginated results")
        void returnsPaginatedBooks() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Book> page = new PageImpl<>(List.of(cleanCode));
            when(bookRepository.findWithFilters(null, "Programming", true, pageable)).thenReturn(page);

            Page<Book> result = bookService.getAllBooks(null, "Programming", true, pageable);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().getFirst().getGenre()).isEqualTo("Programming"); // Java 21+ List.getFirst()
        }
    }
}
