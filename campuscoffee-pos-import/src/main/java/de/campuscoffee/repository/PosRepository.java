package de.campuscoffee.repository;

import de.campuscoffee.model.Pos;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PosRepository extends JpaRepository<Pos, Long> {
    // Custom query methods can be defined here if needed
}