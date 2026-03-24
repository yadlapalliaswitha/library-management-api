package com.library.repository;

import com.library.model.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BookRepository extends JpaRepository<Book, Long> {

    Page<Book> findByGenreIgnoreCase(String genre, Pageable pageable);

    Page<Book> findByTitleContainingIgnoreCase(String title, Pageable pageable);

    Page<Book> findByAvailable(Boolean available, Pageable pageable);

    Page<Book> findByTitleContainingIgnoreCaseAndGenreIgnoreCase(
            String title, String genre, Pageable pageable);

    Page<Book> findByTitleContainingIgnoreCaseAndAvailable(
            String title, Boolean available, Pageable pageable);

    Page<Book> findByGenreIgnoreCaseAndAvailable(
            String genre, Boolean available, Pageable pageable);

    Page<Book> findByTitleContainingIgnoreCaseAndGenreIgnoreCaseAndAvailable(
            String title, String genre, Boolean available, Pageable pageable);

    @Query("SELECT b FROM Book b WHERE b.author.id = :authorId")
    Page<Book> findByAuthorId(@Param("authorId") Long authorId, Pageable pageable);

    Optional<Book> findByIsbn(String isbn);

    boolean existsByIsbn(String isbn);
}