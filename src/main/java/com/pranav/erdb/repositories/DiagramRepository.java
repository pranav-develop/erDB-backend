package com.pranav.erdb.repositories;

import com.pranav.erdb.dto.diagram.DiagramSummaryDTO;
import com.pranav.erdb.entity.Diagram;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DiagramRepository extends JpaRepository<Diagram, String> {

    /**
     * @param namePattern lower-case LIKE pattern with '\' as escape character; "%" matches every name
     */
    @Query(value = "select new com.pranav.erdb.dto.diagram.DiagramSummaryDTO("
            + "d.id, d.name, d.description, d.type, u.name, d.createdAt, d.updatedAt, d.queryStatus, "
            + "db.id, db.name) "
            + "from Diagram d join d.createdBy u left join d.database db "
            + "where d.organization.id = :organizationId "
            + "and lower(d.name) like :namePattern escape '\\'",
            countQuery = "select count(d) from Diagram d where d.organization.id = :organizationId "
                    + "and lower(d.name) like :namePattern escape '\\'")
    Page<DiagramSummaryDTO> findSummariesByOrganizationId(@Param("organizationId") String organizationId,
                                                          @Param("namePattern") String namePattern,
                                                          Pageable pageable);

    Optional<Diagram> findByIdAndOrganization_Id(String id, String organizationId);
}
