package com.library;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.library.model.Book;
import com.library.repository.BookRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * BookController integration tests — Spring Boot 4 / Java 25.
 * Runs against an H2 in-memory DB (profile: test).
 * Uses @Nested to group endpoint scenarios clearly.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("BookController Integration Tests")
class BookControllerIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired BookRepository bookRepository;
    @Autowired ObjectMapper objectMapper;

    private Book savedBook;

    @BeforeEach
    void setUp() {
        bookRepository.deleteAll();
        savedBook = bookRepository.save(Book.builder()
                .title("Clean Code")
                .isbn("978-0132350884")
                .genre("Programming")
                .publishedYear(2008)
                .available(true)
                .build());
    }

    // ------------------------------------------------------------------ //
    @Nested
    @DisplayName("GET /api/books")
    class GetAll {

        @Test
        @WithMockUser
        @DisplayName("returns paginated book list")
        void returnsPaginatedList() throws Exception {
            mockMvc.perform(get("/api/books").param("page", "0").param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.content[0].title", is("Clean Code")))
                    .andExpect(jsonPath("$.totalElements", is(1)));
        }

        @Test
        @WithMockUser
        @DisplayName("filters by genre")
        void filtersByGenre() throws Exception {
            bookRepository.save(Book.builder()
                    .title("Harry Potter").genre("Fantasy").available(true).build());

            mockMvc.perform(get("/api/books").param("genre", "Fantasy"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].genre", is("Fantasy")))
                    .andExpect(jsonPath("$.totalElements", is(1)));
        }

        @Test
        @WithMockUser
        @DisplayName("filters by availability")
        void filtersByAvailability() throws Exception {
            bookRepository.save(Book.builder()
                    .title("Borrowed Book").genre("Fiction").available(false).build());

            mockMvc.perform(get("/api/books").param("available", "false"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalElements", is(1)))
                    .andExpect(jsonPath("$.content[0].title", is("Borrowed Book")));
        }

        @Test
        @WithMockUser
        @DisplayName("sorts by publishedYear descending")
        void sortsByPublishedYear() throws Exception {
            bookRepository.save(Book.builder()
                    .title("Effective Java").genre("Programming").publishedYear(2018).available(true).build());

            mockMvc.perform(get("/api/books")
                            .param("sortBy", "publishedYear")
                            .param("direction", "desc"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].publishedYear", is(2018)));
        }

        @Test
        @DisplayName("returns 401 when unauthenticated")
        void returns401WhenUnauthenticated() throws Exception {
            mockMvc.perform(get("/api/books"))
                    .andExpect(status().isUnauthorized());
        }
    }

    // ------------------------------------------------------------------ //
    @Nested
    @DisplayName("GET /api/books/{id}")
    class GetById {

        @Test
        @WithMockUser
        @DisplayName("returns book by ID")
        void returnsBook() throws Exception {
            mockMvc.perform(get("/api/books/" + savedBook.getId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.title", is("Clean Code")))
                    .andExpect(jsonPath("$.genre", is("Programming")));
        }

        @Test
        @WithMockUser
        @DisplayName("returns 404 for unknown ID")
        void returns404ForUnknownId() throws Exception {
            mockMvc.perform(get("/api/books/9999"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status", is(404)))
                    .andExpect(jsonPath("$.error", is("Not Found")));
        }
    }

    // ------------------------------------------------------------------ //
    @Nested
    @DisplayName("POST /api/books")
    class Create {

        @Test
        @WithMockUser
        @DisplayName("creates a new book and returns 201")
        void createsBook() throws Exception {
            Book newBook = Book.builder()
                    .title("Effective Java")
                    .genre("Programming")
                    .publishedYear(2018)
                    .build();

            mockMvc.perform(post("/api/books")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(newBook)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.title", is("Effective Java")))
                    .andExpect(jsonPath("$.available", is(true)));
        }

        @Test
        @WithMockUser
        @DisplayName("returns 400 when title is blank")
        void returns400ForBlankTitle() throws Exception {
            Book invalid = Book.builder().genre("Fiction").build();

            mockMvc.perform(post("/api/books")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalid)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.title", notNullValue()));
        }

        @Test
        @WithMockUser
        @DisplayName("returns 409 for duplicate ISBN")
        void returns409ForDuplicateIsbn() throws Exception {
            Book dup = Book.builder()
                    .title("Another Book")
                    .isbn("978-0132350884") // same ISBN as setUp book
                    .genre("Tech")
                    .build();

            mockMvc.perform(post("/api/books")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dup)))
                    .andExpect(status().isConflict());
        }
    }

    // ------------------------------------------------------------------ //
    @Nested
    @DisplayName("PUT /api/books/{id}")
    class Update {

        @Test
        @WithMockUser
        @DisplayName("updates an existing book")
        void updatesBook() throws Exception {
            Book updated = Book.builder()
                    .title("Clean Code — 2nd Edition")
                    .genre("Programming")
                    .publishedYear(2024)
                    .build();

            mockMvc.perform(put("/api/books/" + savedBook.getId())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updated)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.title", is("Clean Code — 2nd Edition")))
                    .andExpect(jsonPath("$.publishedYear", is(2024)));
        }

        @Test
        @WithMockUser
        @DisplayName("returns 404 for unknown book ID")
        void returns404ForUnknownId() throws Exception {
            Book updated = Book.builder().title("X").genre("Y").build();

            mockMvc.perform(put("/api/books/9999")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updated)))
                    .andExpect(status().isNotFound());
        }
    }

    // ------------------------------------------------------------------ //
    @Nested
    @DisplayName("DELETE /api/books/{id}")
    class Delete {

        @Test
        @WithMockUser
        @DisplayName("deletes book and returns 204")
        void deletesBook() throws Exception {
            mockMvc.perform(delete("/api/books/" + savedBook.getId()))
                    .andExpect(status().isNoContent());

            mockMvc.perform(get("/api/books/" + savedBook.getId()))
                    .andExpect(status().isNotFound());
        }

        @Test
        @WithMockUser
        @DisplayName("returns 404 when deleting unknown book")
        void returns404ForUnknownBook() throws Exception {
            mockMvc.perform(delete("/api/books/9999"))
                    .andExpect(status().isNotFound());
        }
    }
}
