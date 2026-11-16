package com.pranav.erdb.repositories;

import com.pranav.erdb.dto.database.DatabaseDTO;
import com.pranav.erdb.entity.Database;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DatabaseRepository extends JpaRepository<Database, String> {

    @Query("select new com.pranav.erdb.dto.database.DatabaseDTO("
            + "d.id, d.name, d.environment, d.type, "
            + "(select count(e) from DbEntity e where e.database = d), d.createdAt, "
            + "c.databaseId, c.lastTestOk, c.lastTestedAt) "
            + "from Database d left join DatabaseConnection c on c.databaseId = d.id "
            + "where d.organization.id = :organizationId order by lower(d.environment)")
    List<DatabaseDTO> findAllWithEntityCount(@Param("organizationId") String organizationId);

    boolean existsByOrganization_IdAndEnvironmentIgnoreCase(String organizationId, String environment);

    Optional<Database> findByIdAndOrganization_Id(String id, String organizationId);
}
