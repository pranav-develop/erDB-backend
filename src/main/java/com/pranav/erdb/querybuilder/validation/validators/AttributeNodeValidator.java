package com.pranav.erdb.querybuilder.validation.validators;

import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.validation.NodeIssue;
import com.pranav.erdb.querybuilder.validation.NodeValidator;
import com.pranav.erdb.querybuilder.validation.ValidationContext;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AttributeNodeValidator implements NodeValidator {

    @Override
    public NodeType supports() {
        return NodeType.ATTRIBUTE;
    }

    @Override
    public List<NodeIssue> validate(GraphNode node, ValidationContext context) {
        ValidationContext.Issues issues = new ValidationContext.Issues(node);
        if (node.name().isEmpty()) {
            issues.add("Name this attribute; the name is used as the column name");
        } else {
            issues.add(context.checkIdentifier(node, "Attribute name", node.name()));
        }
        return issues.toList();
    }
}
