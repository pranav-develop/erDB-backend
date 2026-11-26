package com.pranav.erdb.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import com.pranav.erdb.dto.diagram.DiagramDTO;
import com.pranav.erdb.entity.Diagram;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DiagramMapper {

    @Mapping(target = "createdByName", source = "diagram.createdBy.name")
    @Mapping(target = "databaseId", source = "diagram.database.id")
    @Mapping(target = "databaseName", source = "diagram.database.name")
    @Mapping(target = "content", source = "content")
    @Mapping(target = "validationErrors", ignore = true)
    @Mapping(target = "queries", ignore = true)
    DiagramDTO toDTO(Diagram diagram, JsonNode content);
}
