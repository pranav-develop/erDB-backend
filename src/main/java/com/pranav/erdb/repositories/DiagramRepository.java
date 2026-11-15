package com.pranav.erdb.repositories;

import com.pranav.erdb.dto.diagram.DiagramSummaryDTO;
import com.pranav.erdb.entity.Diagram;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface DiagramRepository extends JpaRepository<Diagram, String> {

    @Query(value = "select new com.pranav.erdb.dto.diagram.DiagramSummaryDTO("
            + "d.id, d.name, d.description, d.type, u.name, d.createdAt, d.updatedAt) "
            + "from Diagram d join d.createdBy u "
            + "where d.organization.id = :organizationId",
            countQuery = "select count(d) from Diagram d where d.organization.id = :organizationId")
    Page<DiagramSummaryDTO> findSummariesByOrganizationId(@Param("organizationId") String organizationId, Pageable pageable);
}
