package com.pranav.erdb.repositories;

import com.pranav.erdb.entity.DbEntityColumn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface DbEntityColumnRepository extends JpaRepository<DbEntityColumn, String> {

    List<DbEntityColumn> findAllByEntity_IdOrderByPosition(String entityId);

    List<DbEntityColumn> findAllByEntity_Database_Id(String databaseId);

    List<DbEntityColumn> findAllByEntity_IdIn(Collection<String> entityIds);
}
