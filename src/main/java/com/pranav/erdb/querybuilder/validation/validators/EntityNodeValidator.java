package com.pranav.erdb.querybuilder.validation.validators;

import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.validation.NodeIssue;
import com.pranav.erdb.querybuilder.validation.NodeValidator;
import com.pranav.erdb.querybuilder.validation.ValidationContext;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EntityNodeValidator implements NodeValidator {

    @Override
    public NodeType supports() {
        return NodeType.ENTITY;
    }

    @Override
    public List<NodeIssue> validate(GraphNode node, ValidationContext context) {
        ValidationContext.Issues issues = new ValidationContext.Issues(node);
        if (node.name().isEmpty()) {
            issues.add("Name this entity; the name is used as the table name");
        } else {
            issues.add(context.checkIdentifier(node, "Entity name", node.name()));
        }
        return issues.toList();
    }
}
