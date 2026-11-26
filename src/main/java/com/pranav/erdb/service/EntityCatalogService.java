package com.pranav.erdb.service;

import com.pranav.erdb.entity.Database;
import com.pranav.erdb.entity.DbEntity;
import com.pranav.erdb.entity.DbEntityColumn;
import com.pranav.erdb.querybuilder.catalog.CatalogColumn;
import com.pranav.erdb.querybuilder.catalog.CatalogEntity;
import com.pranav.erdb.querybuilder.catalog.EntityCatalog;
import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.UnreadableNodeDataException;
import com.pranav.erdb.querybuilder.graph.data.EntityNodeData;
import com.pranav.erdb.repositories.DbEntityColumnRepository;
import com.pranav.erdb.repositories.DbEntityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Loads the entities a VISUAL diagram's Entity nodes pick, from the diagram's database only.
 */
@Service
public class EntityCatalogService {

    @Autowired
    private DbEntityRepository dbEntityRepository;
    @Autowired
    private DbEntityColumnRepository dbEntityColumnRepository;

    /**
     * @param database the diagram's database; null gives an empty catalog
     */
    public EntityCatalog forDiagram(Database database, DiagramGraph graph) {
        if (database == null) {
            return EntityCatalog.empty("this diagram's database");
        }
        Set<String> entityIds = pickedEntityIds(graph);
        if (entityIds.isEmpty()) {
            return EntityCatalog.empty(database.getName());
        }

        List<DbEntity> entities = dbEntityRepository.findAllByIdInAndDatabase_Id(entityIds, database.getId());
        Map<String, List<DbEntityColumn>> columnsByEntityId = dbEntityColumnRepository
                .findAllByEntity_IdIn(entities.stream().map(DbEntity::getId).toList()).stream()
                .collect(Collectors.groupingBy(column -> column.getEntity().getId()));
        Map<String, CatalogEntity> catalogEntities = entities.stream()
                .map(entity -> new CatalogEntity(entity.getId(), entity.getSchemaName(), entity.getName(),
                        columnsByEntityId.getOrDefault(entity.getId(), List.of()).stream()
                                .sorted(Comparator.comparingInt(DbEntityColumn::getPosition))
                                .map(column -> new CatalogColumn(column.getName(), column.getDataType(),
                                        column.isPrimaryKey()))
                                .toList()))
                .collect(Collectors.toMap(CatalogEntity::id, Function.identity()));
        return new EntityCatalog(database.getName(), catalogEntities);
    }

    /** Unreadable node settings are skipped here; the node's validator reports them */
    private static Set<String> pickedEntityIds(DiagramGraph graph) {
        Set<String> entityIds = new HashSet<>();
        graph.nodesOfType(NodeType.ENTITY).forEach(node -> {
            try {
                entityIds.add(graph.data(node, EntityNodeData.class).entityId());
            } catch (UnreadableNodeDataException e) {
                // skipped
            }
        });
        entityIds.removeIf(Objects::isNull);
        return entityIds;
    }
}
