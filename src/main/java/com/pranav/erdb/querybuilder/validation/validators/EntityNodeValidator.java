package com.pranav.erdb.querybuilder.validation.validators;

import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.data.EntityNodeData;
import com.pranav.erdb.querybuilder.validation.NodeIssue;
import com.pranav.erdb.querybuilder.validation.NodeValidator;
import com.pranav.erdb.querybuilder.validation.ValidationContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

@Component
public class EntityNodeValidator implements NodeValidator {

    /** A plain SQL identifier; Postgres truncates identifiers longer than 63 bytes */
    private static final Pattern ALIAS = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,62}");

    @Override
    public NodeType supports() {
        return NodeType.ENTITY;
    }

    @Override
    public List<NodeIssue> validate(GraphNode node, ValidationContext context) {
        ValidationContext.Issues issues = new ValidationContext.Issues(node);
        EntityNodeData data = context.graph().data(node, EntityNodeData.class);
        String entityId = data.entityId();
        String alias = data.aliasOrNull();
        if (alias != null && !ALIAS.matcher(alias).matches()) {
            issues.add("Use letters, digits and _ in the alias, starting with a letter or _ (at most 63)");
        }
        if (entityId == null || entityId.isBlank()) {
            issues.add("Choose an entity");
        } else if (context.catalog().entityOf(node, context.graph()).isEmpty()) {
            issues.add("This entity isn't in " + context.catalog().databaseName() + "; choose another");
        }
        return issues.toList();
    }
}
