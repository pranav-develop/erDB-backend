package com.pranav.erdb.querybuilder.validation.validators;

import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.HandleId;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.data.ColumnRefData;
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

        checkSide(context, node, HandleId.LEFT, "top", "left", data.leftColumn(), issues);
        checkSide(context, node, HandleId.RIGHT, "bottom", "right", data.rightColumn(), issues);
        return issues.toList();
    }

    private void checkSide(ValidationContext context, GraphNode join, String handle, String inputName,
                           String side, ColumnRefData column, ValidationContext.Issues issues) {
        Optional<GraphNode> entity = context.singleInput(join, handle, Set.of(NodeType.ENTITY),
                "the join's " + inputName + " input", "an entity", issues);
        if (entity.isEmpty()) {
            return;
        }
        DiagramGraph graph = context.graph();
        List<ColumnRefData> available = context.catalog().columnsOf(entity.get(), graph);
        context.columnProblem(column, available).ifPresent(problem -> issues.add(switch (problem) {
            case NOT_CHOSEN -> "Choose the " + side + " column to join on";
            case NO_LONGER_EXISTS -> context.columnLabel(column) + " no longer exists; choose another " + side + " column";
            case NOT_AVAILABLE -> "The " + side + " column must be a column of "
                    + context.catalog().entityName(entity.get(), graph);
        }));
    }
}
