package com.pranav.erdb.repositories;

import com.pranav.erdb.dto.entity.EntitySummaryDTO;
import com.pranav.erdb.entity.DbEntity;
import com.pranav.erdb.entity.enums.EntityOrigin;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface DbEntityRepository extends JpaRepository<DbEntity, String> {

    String SUMMARY_FILTER = "from DbEntity e join e.database d "
            + "where d.organization.id = :organizationId "
            + "and (:databaseId is null or d.id = :databaseId) "
            + "and (:origin is null or e.origin = :origin) "
            + "and lower(e.name) like :namePattern escape '\\'";

    /**
     * @param databaseId  null = every database of the organization
     * @param origin      null = both origins
     * @param namePattern lower-case LIKE pattern with '\' as escape character; "%" matches every name
     */
    @Query(value = "select new com.pranav.erdb.dto.entity.EntitySummaryDTO("
            + "e.id, e.schemaName, e.name, d.id, d.name, d.environment, e.origin, "
            + "(select count(c) from DbEntityColumn c where c.entity = e), e.missingSince, e.updatedAt) " + SUMMARY_FILTER,
            countQuery = "select count(e) " + SUMMARY_FILTER)
    Page<EntitySummaryDTO> findSummaries(@Param("organizationId") String organizationId,
                                         @Param("databaseId") String databaseId,
                                         @Param("origin") EntityOrigin origin,
                                         @Param("namePattern") String namePattern,
                                         Pageable pageable);

    Optional<DbEntity> findByIdAndDatabase_Organization_Id(String id, String organizationId);

    List<DbEntity> findAllByDatabase_Id(String databaseId);

    List<DbEntity> findAllByIdInAndDatabase_Id(Collection<String> ids, String databaseId);
}
