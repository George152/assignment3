package com.example.demo.repositories;

import com.example.demo.entities.PersonSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PersonSnapshotRepository extends JpaRepository<PersonSnapshot, UUID> {
}
