package com.library;

import com.library.exception.ResourceNotFoundException;
import com.library.model.Author;
import com.library.repository.AuthorRepository;
import com.library.service.AuthorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthorService")
class AuthorServiceTest {

    @Mock AuthorRepository authorRepository;
    @InjectMocks AuthorService authorService;

    private Author tolkien;

    @BeforeEach
    void setUp() {
        tolkien = Author.builder()
                .id(1L)
                .firstName("J.R.R.")
                .lastName("Tolkien")
                .nationality("British")
                .build();
    }

    @Nested
    @DisplayName("getById()")
    class GetById {

        @Test
        @DisplayName("returns author when found")
        void returnsAuthor() {
            when(authorRepository.findById(1L)).thenReturn(Optional.of(tolkien));
            Author result = authorService.getById(1L);
            assertThat(result.getFullName()).isEqualTo("J.R.R. Tolkien");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException for unknown ID")
        void throwsForUnknownId() {
            when(authorRepository.findById(99L)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> authorService.getById(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("save()")
    class Save {

        @Test
        @DisplayName("saves a new author")
        void savesAuthor() {
            when(authorRepository.existsByFirstNameAndLastName("J.R.R.", "Tolkien")).thenReturn(false);
            when(authorRepository.save(any())).thenReturn(tolkien);

            Author result = authorService.save(tolkien);

            assertThat(result.getLastName()).isEqualTo("Tolkien");
            verify(authorRepository).save(tolkien);
        }

        @Test
        @DisplayName("throws for duplicate author name")
        void throwsForDuplicate() {
            when(authorRepository.existsByFirstNameAndLastName("J.R.R.", "Tolkien")).thenReturn(true);

            assertThatThrownBy(() -> authorService.save(tolkien))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Tolkien");

            verify(authorRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("update()")
    class Update {

        @Test
        @DisplayName("updates author fields")
        void updatesAuthor() {
            Author updated = Author.builder()
                    .firstName("John").lastName("Tolkien").nationality("British").build();

            when(authorRepository.findById(1L)).thenReturn(Optional.of(tolkien));
            when(authorRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            Author result = authorService.update(1L, updated);

            assertThat(result.getFirstName()).isEqualTo("John");
        }
    }

    @Nested
    @DisplayName("delete()")
    class Delete {

        @Test
        @DisplayName("deletes author when exists")
        void deletesAuthor() {
            when(authorRepository.existsById(1L)).thenReturn(true);
            doNothing().when(authorRepository).deleteById(1L);

            assertThatCode(() -> authorService.delete(1L)).doesNotThrowAnyException();
            verify(authorRepository).deleteById(1L);
        }

        @Test
        @DisplayName("throws when author not found")
        void throwsWhenNotFound() {
            when(authorRepository.existsById(99L)).thenReturn(false);
            assertThatThrownBy(() -> authorService.delete(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
