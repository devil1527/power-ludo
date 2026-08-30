package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.LogicalOperator;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A compound condition node that combines child conditions using a logical operator.
 *
 * <p>AND/OR operators expect 2 or more children. NOT expects exactly 1 child.
 * The condition tree is evaluated recursively by the eligibility evaluator.
 */
public class CompoundCondition extends ConditionNode {

    private LogicalOperator operator;
    private List<ConditionNode> children;

    /**
     * No-arg constructor for JSON deserialization.
     */
    public CompoundCondition() {
        super();
        this.children = new ArrayList<>();
    }

    /**
     * Creates a compound condition with the given operator and children.
     *
     * @param operator the logical operator (AND, OR, NOT)
     * @param children the child condition nodes
     */
    public CompoundCondition(LogicalOperator operator, List<ConditionNode> children) {
        super();
        this.operator = Objects.requireNonNull(operator, "operator must not be null");
        this.children = new ArrayList<>(Objects.requireNonNull(children, "children must not be null"));
    }

    public LogicalOperator getOperator() {
        return operator;
    }

    public void setOperator(LogicalOperator operator) {
        this.operator = operator;
    }

    public List<ConditionNode> getChildren() {
        return children;
    }

    public void setChildren(List<ConditionNode> children) {
        this.children = children;
    }

    @Override
    public String toString() {
        return "CompoundCondition{" +
                "operator=" + operator +
                ", children=" + children +
                '}';
    }
}
