package com.library.repository;

import com.library.model.Borrower;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BorrowerRepository extends JpaRepository<Borrower, Long> {

    Page<Borrower> findByReturnedFalse(Pageable pageable);

    Optional<Borrower> findByEmailAndReturnedFalse(String email);

    @Query("SELECT b FROM Borrower b WHERE b.returned = false AND b.dueDate < :now")
    List<Borrower> findOverdueBorrows(@Param("now") LocalDateTime now);

    boolean existsByEmailAndReturnedFalse(String email);

    Page<Borrower> findByEmail(String email, Pageable pageable);
}
