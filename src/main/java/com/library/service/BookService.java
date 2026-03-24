package com.library.service;

import com.library.exception.ResourceNotFoundException;
import com.library.model.Author;
import com.library.model.Book;
import com.library.repository.AuthorRepository;
import com.library.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookService {

    private final BookRepository bookRepository;
    private final AuthorRepository authorRepository;

    // FIX: The original used a single @Query with nullable parameters which caused
    // Hibernate 6 + PostgreSQL to pass nulls as untyped bytea, breaking lower() and
    // boolean casts. Solution: delegate to the correct Spring Data derived-query method
    // based on which filters are actually present. Spring Data generates type-safe SQL
    // for each combination — no manual JPQL, no null parameter type ambiguity.
    @Transactional(readOnly = true)
    public Page<Book> getAllBooks(String title, String genre, Boolean available, Pageable pageable) {
        log.debug("Fetching books with filters: title={}, genre={}, available={}", title, genre, available);

        boolean hasTitle     = title != null && !title.isBlank();
        boolean hasGenre     = genre != null && !genre.isBlank();
        boolean hasAvailable = available != null;

        if (hasTitle && hasGenre && hasAvailable) {
            return bookRepository
                    .findByTitleContainingIgnoreCaseAndGenreIgnoreCaseAndAvailable(
                            title, genre, available, pageable);
        }
        if (hasTitle && hasGenre) {
            return bookRepository
                    .findByTitleContainingIgnoreCaseAndGenreIgnoreCase(title, genre, pageable);
        }
        if (hasTitle && hasAvailable) {
            return bookRepository
                    .findByTitleContainingIgnoreCaseAndAvailable(title, available, pageable);
        }
        if (hasGenre && hasAvailable) {
            return bookRepository
                    .findByGenreIgnoreCaseAndAvailable(genre, available, pageable);
        }
        if (hasTitle) {
            return bookRepository.findByTitleContainingIgnoreCase(title, pageable);
        }
        if (hasGenre) {
            return bookRepository.findByGenreIgnoreCase(genre, pageable);
        }
        if (hasAvailable) {
            return bookRepository.findByAvailable(available, pageable);
        }

        return bookRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Book getById(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book", id));
    }

    @Transactional
    public Book save(Book book, Long authorId) {
        if (book.getIsbn() != null && bookRepository.existsByIsbn(book.getIsbn())) {
            throw new IllegalArgumentException(
                    "A book with ISBN " + book.getIsbn() + " already exists");
        }
        if (authorId != null) {
            Author author = authorRepository.findById(authorId)
                    .orElseThrow(() -> new ResourceNotFoundException("Author", authorId));
            book.setAuthor(author);
        }
        book.setAvailable(true);
        Book saved = bookRepository.save(book);
        log.info("Created book: id={}, title={}", saved.getId(), saved.getTitle());
        return saved;
    }

    @Transactional
    public Book update(Long id, Book updatedBook, Long authorId) {
        Book existing = getById(id);
        existing.setTitle(updatedBook.getTitle());
        existing.setGenre(updatedBook.getGenre());
        existing.setPublishedYear(updatedBook.getPublishedYear());
        existing.setIsbn(updatedBook.getIsbn());

        if (authorId != null) {
            Author author = authorRepository.findById(authorId)
                    .orElseThrow(() -> new ResourceNotFoundException("Author", authorId));
            existing.setAuthor(author);
        }
        Book updated = bookRepository.save(existing);
        log.info("Updated book: id={}", id);
        return updated;
    }

    @Transactional
    public void delete(Long id) {
        if (!bookRepository.existsById(id)) {
            throw new ResourceNotFoundException("Book", id);
        }
        bookRepository.deleteById(id);
        log.info("Deleted book: id={}", id);
    }

    @Transactional
    public void setAvailability(Long bookId, boolean available) {
        Book book = getById(bookId);
        book.setAvailable(available);
        bookRepository.save(book);
    }
}