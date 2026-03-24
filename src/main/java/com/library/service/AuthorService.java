package com.library.service;

import com.library.exception.ResourceNotFoundException;
import com.library.model.Author;
import com.library.repository.AuthorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthorService {

    private final AuthorRepository authorRepository;

    @Transactional(readOnly = true)
    public Page<Author> getAll(String name, String nationality, Pageable pageable) {
        if (name != null && !name.isBlank()) {
            return authorRepository.searchByName(name, pageable);
        }
        if (nationality != null && !nationality.isBlank()) {
            return authorRepository.findByNationalityIgnoreCase(nationality, pageable);
        }
        return authorRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Author getById(Long id) {
        return authorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Author", id));
    }

    @Transactional
    public Author save(Author author) {
        if (authorRepository.existsByFirstNameAndLastName(author.getFirstName(), author.getLastName())) {
            throw new IllegalArgumentException(
                    "Author " + author.getFirstName() + " " + author.getLastName() + " already exists");
        }
        Author saved = authorRepository.save(author);
        log.info("Created author: id={}, name={}", saved.getId(), saved.getFullName());
        return saved;
    }

    @Transactional
    public Author update(Long id, Author updated) {
        Author existing = getById(id);
        existing.setFirstName(updated.getFirstName());
        existing.setLastName(updated.getLastName());
        existing.setNationality(updated.getNationality());
        existing.setBio(updated.getBio());
        log.info("Updated author: id={}", id);
        return authorRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        if (!authorRepository.existsById(id)) {
            throw new ResourceNotFoundException("Author", id);
        }
        authorRepository.deleteById(id);
        log.info("Deleted author: id={}", id);
    }
}
