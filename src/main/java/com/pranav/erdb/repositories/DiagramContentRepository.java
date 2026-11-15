package com.pranav.erdb.repositories;

import com.pranav.erdb.entity.DiagramContent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DiagramContentRepository extends JpaRepository<DiagramContent, String> { }
