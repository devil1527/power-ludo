package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.LogicalOperator;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.power.handlers.DiceRolledHandler;
import com.hiddenpower.ludo.power.handlers.NotLastRemainingPieceHandler;
import com.hiddenpower.ludo.power.handlers.OpponentHasPieceHandler;
import com.hiddenpower.ludo.power.handlers.PieceNotOnLocationHandler;
import com.hiddenpower.ludo.power.handlers.PieceOnLocationHandler;
import com.hiddenpower.ludo.power.handlers.PlayerHasPieceHandler;
import com.hiddenpower.ludo.power.handlers.ProximityHandler;

/**
 * Generic eligibility evaluator that recursively processes the condition tree
 * defined in a power's {@link EligibilityRules}.
 * <p>
 * NO power names are referenced anywhere in this class. Eligibility is determined
 * entirely by evaluating condition nodes via the registered handlers.
 * <p>
 * Permanent unusability uses conservative heuristics: only returns true when it
 * is provably impossible for any future game state to satisfy the eligibility.
 * False positives (marking usable powers as permanent) are bugs.
 * False negatives (leaving truly dead powers as temporary) are acceptable.
 */
public class EligibilityEvaluator implements IEligibilityEvaluator {

    private final ConditionHandlerRegistry registry;

    /**
     * Creates an EligibilityEvaluator with all standard condition handlers registered.
     */
    public EligibilityEvaluator() {
        this.registry = new ConditionHandlerRegistry();
        registerDefaultHandlers();
    }

    /**
     * Creates an EligibilityEvaluator with a custom registry (useful for testing).
     *
     * @param registry the condition handler registry to use
     */
    public EligibilityEvaluator(ConditionHandlerRegistry registry) {
        this.registry = registry;
    }

    private void registerDefaultHandlers() {
        registry.register("PLAYER_HAS_PIECE", new PlayerHasPieceHandler());
        registry.register("OPPONENT_HAS_PIECE", new OpponentHasPieceHandler());
        registry.register("DICE_ROLLED", new DiceRolledHandler());
        registry.register("PIECE_ON_LOCATION", new PieceOnLocationHandler());
        registry.register("PIECE_NOT_ON_LOCATION", new PieceNotOnLocationHandler());
        registry.register("PROXIMITY", new ProximityHandler());
        registry.register("NOT_LAST_REMAINING_PIECE", new NotLastRemainingPieceHandler());
    }

    @Override
    public boolean isEligible(PowerDefinition power, GameState state, Player activator) {
        EligibilityRules rules = power.getEligibilityRules();
        if (rules == null || rules.getRoot() == null) {
            // No eligibility rules means always eligible
            return true;
        }
        return evaluateNode(rules.getRoot(), state, activator);
    }

    @Override
    public boolean isPermanentlyUnusable(PowerDefinition power, GameState state, Player activator) {
        EligibilityRules rules = power.getEligibilityRules();
        if (rules == null || rules.getRoot() == null) {
            return false;
        }

        // Conservative heuristics only:
        // 1. If the activator has ALL pieces in FINAL_HOME, any power requiring own pieces
        //    on the board can never be satisfied again.
        // 2. If ALL opponents are eliminated (all their pieces in FINAL_HOME),
        //    any power requiring opponent pieces can never be satisfied again.

        boolean allOwnPiecesInFinalHome = allPiecesInFinalHome(activator);
        boolean allOpponentsEliminated = allOpponentsEliminated(state, activator);

        if (allOwnPiecesInFinalHome && requiresOwnPieceOnBoard(rules.getRoot())) {
            return true;
        }

        if (allOpponentsEliminated && requiresOpponentPiece(rules.getRoot())) {
            return true;
        }

        // Default: NOT permanently unusable (conservative)
        return false;
    }

    /**
     * Recursively evaluates a condition node against the current game state.
     *
     * @param node      the condition node to evaluate
     * @param state     the current game state
     * @param activator the activating player
     * @return true if the condition is satisfied
     */
    public boolean evaluateNode(ConditionNode node, GameState state, Player activator) {
        if (node instanceof LeafCondition leaf) {
            return evaluateLeaf(leaf, state, activator);
        } else if (node instanceof CompoundCondition compound) {
            return evaluateCompound(compound, state, activator);
        }
        // Unknown node type — fail closed (condition not met)
        return false;
    }

    private boolean evaluateLeaf(LeafCondition leaf, GameState state, Player activator) {
        ConditionHandler handler = registry.getHandler(leaf.getType());
        if (handler == null) {
            // No handler registered for this type — fail closed
            return false;
        }
        return handler.evaluate(leaf, state, activator);
    }

    private boolean evaluateCompound(CompoundCondition compound, GameState state, Player activator) {
        LogicalOperator operator = compound.getOperator();
        var children = compound.getChildren();

        if (children == null || children.isEmpty()) {
            return false;
        }

        return switch (operator) {
            case AND -> {
                for (ConditionNode child : children) {
                    if (!evaluateNode(child, state, activator)) {
                        yield false;
                    }
                }
                yield true;
            }
            case OR -> {
                for (ConditionNode child : children) {
                    if (evaluateNode(child, state, activator)) {
                        yield true;
                    }
                }
                yield false;
            }
            case NOT -> {
                // NOT expects exactly 1 child
                yield !evaluateNode(children.get(0), state, activator);
            }
        };
    }

    // ========== Permanent Unusability Heuristics ==========

    private boolean allPiecesInFinalHome(Player player) {
        for (Piece piece : player.getPieces()) {
            if (piece.getLocation().getType() != LocationType.FINAL_HOME) {
                return false;
            }
        }
        return true;
    }

    private boolean allOpponentsEliminated(GameState state, Player activator) {
        for (Player player : state.getPlayers()) {
            if (player == activator) {
                continue;
            }
            if (!allPiecesInFinalHome(player)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Checks if the condition tree requires the activator to have pieces on the board
     * (SHARED_PATH or HOME_LANE). Conservative: only returns true if we can prove it.
     */
    private boolean requiresOwnPieceOnBoard(ConditionNode node) {
        if (node instanceof LeafCondition leaf) {
            String type = leaf.getType();
            // These condition types require the activator to have pieces on the board
            return "PLAYER_HAS_PIECE".equals(type)
                    || "PIECE_ON_LOCATION".equals(type)
                    || "NOT_LAST_REMAINING_PIECE".equals(type)
                    || "PROXIMITY".equals(type);
        } else if (node instanceof CompoundCondition compound) {
            LogicalOperator op = compound.getOperator();
            if (op == LogicalOperator.AND) {
                // If ANY child requires own piece, the AND requires it
                for (ConditionNode child : compound.getChildren()) {
                    if (requiresOwnPieceOnBoard(child)) {
                        return true;
                    }
                }
                return false;
            } else if (op == LogicalOperator.OR) {
                // For OR: ALL children must require own piece for the OR to require it
                for (ConditionNode child : compound.getChildren()) {
                    if (!requiresOwnPieceOnBoard(child)) {
                        return false;
                    }
                }
                return !compound.getChildren().isEmpty();
            } else {
                // NOT: conservative — don't assume anything about negated conditions
                return false;
            }
        }
        return false;
    }

    /**
     * Checks if the condition tree requires opponent pieces on the board.
     * Conservative: only returns true if we can prove it.
     */
    private boolean requiresOpponentPiece(ConditionNode node) {
        if (node instanceof LeafCondition leaf) {
            String type = leaf.getType();
            return "OPPONENT_HAS_PIECE".equals(type)
                    || "PROXIMITY".equals(type);
        } else if (node instanceof CompoundCondition compound) {
            LogicalOperator op = compound.getOperator();
            if (op == LogicalOperator.AND) {
                for (ConditionNode child : compound.getChildren()) {
                    if (requiresOpponentPiece(child)) {
                        return true;
                    }
                }
                return false;
            } else if (op == LogicalOperator.OR) {
                for (ConditionNode child : compound.getChildren()) {
                    if (!requiresOpponentPiece(child)) {
                        return false;
                    }
                }
                return !compound.getChildren().isEmpty();
            } else {
                return false;
            }
        }
        return false;
    }

    /**
     * Provides access to the registry for testing or extension.
     */
    public ConditionHandlerRegistry getRegistry() {
        return registry;
    }
}
