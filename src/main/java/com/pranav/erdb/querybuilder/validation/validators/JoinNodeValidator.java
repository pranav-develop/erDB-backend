package com.pranav.erdb.querybuilder.validation.validators;

import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.HandleId;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.data.JoinNodeData;
import com.pranav.erdb.querybuilder.ir.JoinType;
import com.pranav.erdb.querybuilder.validation.NodeIssue;
import com.pranav.erdb.querybuilder.validation.NodeValidator;
import com.pranav.erdb.querybuilder.validation.ValidationContext;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
public class JoinNodeValidator implements NodeValidator {

    @Override
    public NodeType supports() {
        return NodeType.JOIN;
    }

    @Override
    public List<NodeIssue> validate(GraphNode node, ValidationContext context) {
        DiagramGraph graph = context.graph();
        JoinNodeData data = graph.data(node, JoinNodeData.class);
        ValidationContext.Issues issues = new ValidationContext.Issues(node);

        Optional<JoinType> joinType = Arrays.stream(JoinType.values())
                .filter(type -> type.name().equals(data.joinType()))
                .findFirst();
        if (joinType.isEmpty()) {
            issues.add("Choose a join type");
        } else if (!context.dialect().supports(joinType.get())) {
            issues.add(context.dialect().displayName() + " doesn't support "
                    + joinType.get().name().toLowerCase() + " joins");
        }

        Optional<GraphNode> left = checkSide(context, node, HandleId.LEFT, "top", "left", data.leftAttributeId(), issues);
        Optional<GraphNode> right = checkSide(context, node, HandleId.RIGHT, "bottom", "right", data.rightAttributeId(), issues);
        // Tables are referenced by name, so two entities with one name would be the same table twice
        if (left.isPresent() && right.isPresent() && left.get().name().equals(right.get().name())) {
            issues.add("Join two entities with different names; both are named " + left.get().displayName());
        }
        return issues.toList();
    }

    private Optional<GraphNode> checkSide(ValidationContext context, GraphNode join, String handle, String inputName,
                                          String side, String attributeId, ValidationContext.Issues issues) {
        DiagramGraph graph = context.graph();
        Optional<GraphNode> entity = context.singleInput(join, handle, Set.of(NodeType.ENTITY),
                "the join's " + inputName + " input", "an entity", issues);
        if (entity.isEmpty()) {
            return entity;
        }
        if (attributeId == null || attributeId.isBlank()) {
            issues.add("Choose the " + side + " column to join on");
            return entity;
        }
        boolean belongsToEntity = graph.node(attributeId)
                .filter(attribute -> attribute.type() == NodeType.ATTRIBUTE)
                .flatMap(attribute -> graph.entityOf(attribute.id()))
                .filter(owner -> owner.id().equals(entity.get().id()))
                .isPresent();
        if (!belongsToEntity) {
            issues.add("The " + side + " column must be an attribute of " + entity.get().displayName());
        }
        return entity;
    }
}
