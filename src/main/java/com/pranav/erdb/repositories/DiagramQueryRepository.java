package com.pranav.erdb.repositories;

import com.pranav.erdb.entity.DiagramQuery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DiagramQueryRepository extends JpaRepository<DiagramQuery, String> {

    List<DiagramQuery> findAllByDiagram_IdOrderByDialect(String diagramId);
}
