# Design Document: Hidden Powers Ludo

## Overview

Hidden Powers Ludo is a 2D local multiplayer board game built with LibGDX (Java 17) that layers a hidden-superpower system on top of traditional Ludo. The architecture separates concerns into two primary engines: the **Game_Engine** (board state, movement, capture, turn management) and the **Power_Engine** (power loading, eligibility evaluation, effect resolution, reveal). Both engines operate within the LibGDX application lifecycle and communicate through a well-defined event bus.

The project uses a standard LibGDX multi-module Gradle structure:
- **core** — all game logic, power logic, data models, and platform-agnostic rendering
- **desktop** — Windows launcher (LWJGL3 backend)
- **android** — Android launcher (Android backend, min API 21)

Key design drivers:
- **Data-driven powers**: Power definitions live in external JSON files parsed at startup. The Power_Engine evaluates eligibility and effects generically — no power-specific code branches.
- **Power-count independence**: The engine loads N PowerDefinitions and operates identically for N = 8, 20, or 50. No engine code references any power by name.
- **Pass-and-play secrecy**: UI must hide player-specific information between turns via handoff screens.
- **Dramatic reveal**: Power activation triggers a cinematic overlay before the effect resolves.
- **Testable logic**: Game_Engine and Power_Engine are pure logic modules with no rendering dependencies, enabling property-based testing with jqwik.
- **Desktop-first development**: All development/testing iterates on Desktop. Android APK is generated at milestones, not on every change.
- **No networking, no 3D, no save/resume**: First version scope is local 2D pass-and-play only.

## Architecture

### High-Level Component Diagram

```mermaid
graph TB
    subgraph "LibGDX Application"
        App[HiddenPowersLudo<br/>Game class]
        SM[ScreenManager]
        
        subgraph "Screens"
            MainMenu[MainMenuScreen]
            Setup[GameSetupScreen]
            PowerSelect[PowerSelectionScreen]
            GamePlay[GamePlayScreen]
            Victory[VictoryScreen]
        end
        
        subgraph "Core Logic"
            GE[GameEngine]
            PE[PowerEngine]
            EB[EventBus]
        end
        
        subgraph "Data Layer"
            BM[BoardModel]
            PM[PlayerModel]
            PD[PowerDefinitions]
        end
        
        subgraph "Rendering"
            BR[BoardRenderer]
            PR[PieceRenderer]
            UIR[UIRenderer]
            AR[AnimationRunner]
        end
    end
    
    subgraph "External Files"
        JSON[powers.json]
    end
    
    App --> SM
    SM --> MainMenu & Setup & PowerSelect & GamePlay & Victory
    GamePlay --> GE & PE & BR & PR & UIR & AR
    GE --> BM & PM
    PE --> PD
    GE <--> EB
    PE <--> EB
    JSON -.-> PD
```

### Screen Flow

```mermaid
stateDiagram-v2
    [*] --> MainMenu
    MainMenu --> GameSetup: New Game
    GameSetup --> PowerSelection: Player count confirmed
    PowerSelection --> PowerSelection: Next player handoff
    PowerSelection --> GamePlay: All players confirmed
    GamePlay --> GamePlay: Turn cycle
    GamePlay --> Victory: Match ends
    Victory --> MainMenu: Return to menu
```

### Turn Phase State Machine

```mermaid
stateDiagram-v2
    [*] --> TurnStart
    TurnStart --> BeforeRoll: Show handoff / transition
    BeforeRoll --> DiceRoll: Player declines or activates power
    DiceRoll --> AfterRoll: Result generated
    AfterRoll --> Movement: Player declines or activates power
    Movement --> MoveExecution: Piece selected (or power used instead_of_move)
    MoveExecution --> CaptureCheck: Move complete
    CaptureCheck --> BonusTurn: Capture occurred OR rolled 6
    CaptureCheck --> TurnEnd: No bonus
    BonusTurn --> BeforeRoll: Same player continues
    TurnEnd --> TurnStart: Next player
    
    BeforeRoll --> RevealEvent: Power activated
    AfterRoll --> RevealEvent: Power activated
    Movement --> RevealEvent: Power activated
    RevealEvent --> DiceRoll: Reveal complete (from before_roll)
    RevealEvent --> Movement: Reveal complete (from after_roll)
    RevealEvent --> MoveExecution: Reveal complete (from instead_of_move)
```

## Gameplay Rules Clarifications

The following rulings resolve ambiguities at the intersection of the turn state machine and the power system. These are authoritative and must be respected by the implementation.

### Power Activation Limit

A player may activate **at most one power per turn**. This applies across all timing windows within a single turn. If a player uses a BEFORE_ROLL power (e.g., Shield), they cannot also use an AFTER_ROLL or INSTEAD_OF_MOVE power in the same turn.

### INSTEAD_OF_MOVE Replaces Normal Movement

When a player activates a power with timing_window `instead_of_move`, the normal dice-based movement is consumed. The player does NOT get an additional move after the power resolves.

### Failed Power Activation Does Not Consume the Power

If a power's effect cannot be applied (e.g., Teleport but no unoccupied safe cell exists), the activation fails per Requirement 10.3. The game state remains unchanged, and the power is **NOT marked as consumed**. The player retains it for a future turn. The "power used this turn" flag IS set, preventing a second activation attempt in the same turn.

The exact state after a failed activation:
- `powerUsedThisTurn` = **true** (turn's power opportunity consumed)
- `power.consumed` = **false** (power itself retained for future turns)
- `gameState` = **unchanged** (no side effects whatsoever)

### Permanently Unusable Powers

Once the Power_Engine determines that no reachable game state can satisfy a power's eligibility condition, the power is marked permanently unusable. This status never reverts. The UI must display it distinctly from temporarily unavailable powers.

### Powers During Bonus Turns

Each bonus turn (granted by rolling a 6 or by capture) is a fully independent turn. The "one power per turn" limit resets at the start of each bonus turn. A player may activate a power during a bonus turn.

### Duration Countdown Timing

Duration-based effects (e.g., Shield: 2 turns, Ghost: 3 turns) decrement at the **end** of the owning player's turn. The turn on which the power was activated counts as the first turn. So Shield (duration 2) protects for: the activation turn + one more full turn, expiring at the end of the second turn.

Exact lifecycle:
1. Power activated during Turn T → effect begins immediately, `turnsRemaining` = duration value (e.g., 2)
2. End of Turn T (activation turn counts as turn 1) → decrement to `turnsRemaining - 1`
3. End of next owning player's turn → decrement again
4. When `turnsRemaining` reaches 0 → remove effect completely

### INSTEAD_OF_MOVE Flow

When a player activates a power with `timing_window = instead_of_move`:
1. The power replaces the normal dice-based movement entirely — no subsequent dice move occurs
2. The power's effect resolves (e.g., Teleport moves piece, Reverse pushes opponent)
3. After effect resolution, proceed to normal post-move processing:
   - Check for captures caused by the power's effect (e.g., Magnet pulling into occupied cell)
   - Evaluate bonus turn conditions (capture grants bonus; rolling a 6 still grants bonus from the dice phase)
   - Advance to turn-end or bonus turn as appropriate
4. The dice result is NOT consumed by the power — it was already used to determine AFTER_ROLL power eligibility. The player simply doesn't get to move a piece normally.

### Third Consecutive 6 and Powers

If a player has already activated a power during a turn sequence of consecutive 6s, and the third 6 is rolled:
- The third roll's movement is discarded (no piece moves).
- All piece movements from the first two rolls are retained.
- Any power effect already applied (on roll 1 or 2 of the sequence) is retained.
- The consumed power remains consumed.
- The turn passes to the next player.

### Different-Category Rule (Locked)

Each player's two selected powers must belong to two different Power_Categories. This rule is final and will not change.

## Components and Interfaces

### Core Module Package Structure

```
com.hiddenpower.ludo/
├── HiddenPowersLudo.java          # Game entry point (extends Game)
├── engine/
│   ├── GameEngine.java             # Turn management, rules enforcement
│   ├── PowerEngine.java            # Power loading, eligibility, effect resolution
│   ├── DiceRoller.java             # Random dice generation (injectable for testing)
│   └── MoveValidator.java          # Movement rule validation
├── model/
│   ├── Board.java                  # Board topology (cells, paths, home lanes)
│   ├── Cell.java                   # Single cell with position and properties
│   ├── Piece.java                  # Player token with position state
│   ├── Player.java                 # Player state (color, pieces, powers, rank)
│   ├── GameState.java              # Complete game snapshot
│   ├── TurnState.java              # Current turn phase and context
│   ├── PowerDefinition.java        # Parsed power data object
│   ├── PowerInstance.java          # Runtime power bound to a player
│   ├── PowerCategory.java          # Enum: ATTACK, DEFENSE, MOVEMENT, CONTROL, UTILITY
│   ├── TimingWindow.java           # Enum: BEFORE_ROLL, AFTER_ROLL, INSTEAD_OF_MOVE
│   └── PlayerColor.java            # Enum: RED, BLUE, GREEN, YELLOW
├── event/
│   ├── EventBus.java               # Pub-sub event dispatcher
│   ├── GameEvent.java              # Base event class
│   ├── DiceRolledEvent.java        
│   ├── PieceMoveEvent.java         
│   ├── CaptureEvent.java           
│   ├── PowerActivatedEvent.java    
│   ├── RevealEvent.java            
│   ├── TurnStartEvent.java         
│   └── TurnEndEvent.java           
├── power/
│   ├── PowerLoader.java            # JSON parsing and validation
│   ├── PowerValidator.java         # Field and constraint validation
│   ├── EligibilityEvaluator.java   # Condition evaluation against game state
│   ├── EffectResolver.java         # Generic effect execution
│   └── DurationTracker.java        # Active effect countdown
├── screen/
│   ├── MainMenuScreen.java         
│   ├── GameSetupScreen.java        
│   ├── PowerSelectionScreen.java   
│   ├── GamePlayScreen.java         
│   └── VictoryScreen.java          
├── render/
│   ├── BoardRenderer.java          # Board drawing
│   ├── PieceRenderer.java          # Piece sprites and animations
│   ├── DiceRenderer.java           # Dice animation
│   ├── RevealOverlay.java          # Power reveal animation overlay
│   ├── TurnTransitionOverlay.java  # Pass-and-play handoff screen
│   └── AnimationRunner.java        # Sequenced animation controller
├── input/
│   └── UnifiedInputHandler.java    # Abstracts mouse/touch to game actions
└── config/
    └── GameConfig.java             # Constants (board size, safe cells, timings)
```

### Key Interfaces

```java
// Engine interfaces — testable without rendering
public interface IDiceRoller {
    int roll(); // Returns 1-6 inclusive
}

public interface IMoveValidator {
    boolean isValidMove(GameState state, Piece piece, int diceValue);
    List<Piece> getMovablePieces(GameState state, Player player, int diceValue);
    int calculateDestination(Board board, Piece piece, int diceValue);
}

public interface IEligibilityEvaluator {
    boolean isEligible(PowerDefinition power, GameState state, Player activator);
    boolean isPermanentlyUnusable(PowerDefinition power, GameState state, Player activator);
}

public interface IEffectResolver {
    EffectResult resolve(PowerDefinition power, GameState state, Player activator, Piece target);
}

public interface IPowerLoader {
    List<PowerDefinition> loadFromFile(FileHandle file);
    ValidationResult validate(PowerDefinition definition);
}
```

### GameEngine Public API

```java
public class GameEngine {
    // Session setup
    public GameState initializeSession(int playerCount);
    
    // Turn management
    public TurnState beginTurn(GameState state);
    public TurnState advancePhase(TurnState turnState);
    public GameState rollDice(GameState state, TurnState turn);
    public GameState movePiece(GameState state, TurnState turn, Piece piece);
    
    // Queries
    public List<Piece> getMovablePieces(GameState state, int diceValue);
    public boolean isGameOver(GameState state);
    public List<Player> getRankings(GameState state);
    
    // Capture
    public CaptureResult checkCapture(GameState state, Piece movedPiece, Cell destination);
    public GameState executeCapture(GameState state, CaptureResult capture);
    
    // Bonus turn logic
    public boolean shouldGrantBonusTurn(TurnState turn, CaptureResult capture);
    public boolean isThirdConsecutiveSix(TurnState turn);
}
```

### PowerEngine Public API

```java
public class PowerEngine {
    // Loading
    public LoadResult loadPowerDefinitions(FileHandle file);
    
    // Selection
    public List<PowerDefinition> getAvailablePowers();
    public SelectionResult selectPower(Player player, PowerDefinition power, int slot);
    public boolean isValidSelection(Player player, PowerDefinition first, PowerDefinition second);
    
    // Activation
    public ActivationResult activatePower(GameState state, TurnState turn, 
                                          Player player, PowerInstance power, Piece target);
    public PowerAvailability getAvailability(GameState state, TurnState turn, 
                                             Player player, PowerInstance power);
    
    // Duration tracking
    public GameState tickDurations(GameState state, Player player);
    public List<ActiveEffect> getActiveEffects(GameState state);
}
```

## Data Models

### Board Layout

The board consists of:
- **52 shared path cells** numbered 0–51 in clockwise order
- **4 starting areas** (one per color, off-board, holds up to 4 pieces)
- **4 home lanes** of 6 cells each (color-exclusive, cells numbered 0–5)
- **4 final home positions** (one per color, terminal)
- **8 safe cells**: 4 entry cells (positions 0, 13, 26, 39) + 4 midpoint cells (positions 8, 21, 34, 47)

Player entry positions on the shared path:
| Color  | Entry Cell | Home Lane Entry (after cell) |
|--------|-----------|------------------------------|
| Red    | 0         | 50                           |
| Blue   | 13        | 11                           |
| Green  | 26        | 24                           |
| Yellow | 39        | 37                           |

### Board Path-Distance API

Movement uses path-distance relative to each player's entry point, not raw shared-path indices. The Board exposes:

```java
public class Board {
    // Returns how many cells this piece has traveled from its player's entry point
    int getDistanceFromPlayerEntry(PlayerColor color, int sharedCellIndex);
    
    // Returns the shared-path cell index at a given distance from the player's entry
    int getSharedCellAtDistance(PlayerColor color, int distance);
    
    // Returns true if moving 'dice' cells forward from 'currentCell' crosses this player's home-lane entry
    boolean entersHomeLane(PlayerColor color, int currentCell, int dice);
    
    // Returns how many cells remain before the home-lane entry for this player's piece
    int cellsUntilHomeLaneEntry(PlayerColor color, int currentCell);
}
```

This keeps home-lane entry logic inside the board model rather than leaking into powers or the MoveValidator's callers. A piece's journey is conceptually: Entry → 51 shared cells → Home Lane (6 cells) → Final Home. The engine calculates distance traveled, not raw modular arithmetic.

### GameState Model

```java
public class GameState {
    private Board board;
    private List<Player> players;           // 2-4 players
    private int activePlayerIndex;
    private TurnState currentTurn;
    private List<ActiveEffect> activeEffects;
    private List<Player> rankings;          // Completed players in order
    private boolean matchOver;
}

public class Board {
    private Cell[] sharedPath;              // 52 cells
    private Map<PlayerColor, Cell[]> homeLanes;  // 6 cells per player
    private Map<PlayerColor, Cell> finalHome;
    private Set<Integer> safeCellIndices;   // {0, 8, 13, 21, 26, 34, 39, 47}
}

public class Cell {
    private int index;
    private CellType type;                  // SHARED_PATH, HOME_LANE, FINAL_HOME, STARTING_AREA
    private boolean isSafe;
    private List<Piece> occupants;
}

public class Player {
    private PlayerColor color;
    private Piece[] pieces;                 // exactly 4
    private PowerInstance[] powers;         // exactly 2 (after selection)
    private int consecutiveSixCount;
    private int rank;                       // 0 = not yet ranked
    private boolean eliminated;             // all pieces in final home
}

public class Piece {
    private PlayerColor owner;
    private int id;                         // 0-3 within player
    private PieceLocation location;
    private boolean isShielded;
    private int shieldTurnsRemaining;
    private boolean isGhosted;
    private int ghostTurnsRemaining;
}

public class PieceLocation {
    private LocationType type;              // STARTING_AREA, SHARED_PATH, HOME_LANE, FINAL_HOME
    private int cellIndex;                  // Position on shared path (0-51) or home lane (0-5)
}
```

### Turn State Model

```java
public class TurnState {
    private Player activePlayer;
    private TurnPhase phase;                // BEFORE_ROLL, DICE_ROLL, AFTER_ROLL, MOVEMENT, TURN_END
    private int diceResult;                 // 0 if not yet rolled
    private boolean powerUsedThisTurn;
    private boolean bonusTurnGranted;
    private int consecutiveSixCount;
}

public enum TurnPhase {
    BEFORE_ROLL,
    DICE_ROLL,
    AFTER_ROLL,
    MOVEMENT,
    MOVE_EXECUTION,
    CAPTURE_CHECK,
    TURN_END
}
```

### Power Definition Model (JSON Schema)

```json
{
  "name": "Teleport",
  "category": "MOVEMENT",
  "timing_window": "instead_of_move",
  "target_rules": {
    "target_type": "OWN_PIECE",
    "filter": {
      "operator": "AND",
      "conditions": [
        { "type": "PIECE_ON_LOCATION", "location": "SHARED_PATH" },
        { "type": "PIECE_NOT_ON_LOCATION", "location": "HOME_LANE" }
      ]
    }
  },
  "eligibility_rules": {
    "operator": "AND",
    "conditions": [
      { "type": "PLAYER_HAS_PIECE", "location": "SHARED_PATH", "exclude": "HOME_LANE" },
      { "type": "NOT_LAST_REMAINING_PIECE", "location": "SHARED_PATH" }
    ]
  },
  "effect": {
    "actions": [
      {
        "type": "MOVE_TO",
        "target": "SELF",
        "destination": "ANY_UNOCCUPIED_SAFE_CELL",
        "constraints": { "exclude_home_lane": true }
      }
    ]
  },
  "duration": 0,
  "usage_limit": 1,
  "reveal_behavior": {
    "show_name": true,
    "show_icon": true,
    "animation_duration_seconds": 3.0
  }
}
```

### Architectural Constraints for Power System

The Power_Engine MUST be power-count-independent. The engine loads N PowerDefinitions from JSON and operates identically whether N = 8, 20, or 50. No engine code may reference a power by name. The initial 8 powers are content, not architecture.

**Extensible Effect Framework**: Effects are defined as an ordered list of actions. Each action has a type, target selector, parameters, and constraints. This supports future composite powers (multiple actions per activation) without engine changes. Supported action types form an open vocabulary — new types can be added by implementing a single `EffectAction` handler without modifying existing code.

**Extensible Eligibility System**: Eligibility conditions support compound logic via `operator` (AND, OR, NOT). This enables future conditions like `HAS_PIECE_ON_BOARD AND (OPPONENT_WITHIN_5 OR OPPONENT_ON_SAFE_CELL)` without modifying the evaluator's core logic. New condition types are added by implementing a single `ConditionEvaluator` handler.

**NOT_LAST_REMAINING_PIECE**: A first-class condition type. Evaluates to true only if the activating player has more than one piece in the relevant location. This prevents players from using powers that would leave them with zero active board presence.

**Permanent Unusability**: This is NOT simply `!currentlyEligible`. A power is permanently unusable only when it is provably impossible for any future game state (reachable through normal play) to satisfy its eligibility. Conservative heuristics are acceptable — if uncertain, keep the power as temporarily unavailable. False positives (marking usable powers as permanent) are bugs. False negatives (leaving truly dead powers as temporary) are acceptable.

### PowerDefinition Java Model

```java
public class PowerDefinition {
    private String name;
    private PowerCategory category;
    private TimingWindow timingWindow;
    private TargetRules targetRules;
    private EligibilityRules eligibilityRules;
    private EffectDefinition effect;
    private int duration;                   // 0 = instant, >0 = lasts N turns
    private int usageLimit;                 // 1 for all initial powers
    private RevealBehavior revealBehavior;
}

public class TargetRules {
    private TargetType targetType;          // OWN_PIECE, OPPONENT_PIECE, NONE
    private ConditionNode filter;           // Compound condition tree for target filtering
}

// --- Extensible Eligibility System (compound conditions) ---

public class EligibilityRules {
    private ConditionNode root;             // Tree of conditions with AND/OR/NOT operators
}

public abstract class ConditionNode {
    // Base for all condition tree nodes
}

public class CompoundCondition extends ConditionNode {
    private LogicalOperator operator;       // AND, OR, NOT
    private List<ConditionNode> children;
}

public class LeafCondition extends ConditionNode {
    private String type;                    // PLAYER_HAS_PIECE, OPPONENT_HAS_PIECE, DICE_ROLLED,
                                            // NOT_LAST_REMAINING_PIECE, PROXIMITY, etc.
    private Map<String, Object> params;     // type-specific parameters (location, exclude, withinCells, etc.)
}

public enum LogicalOperator { AND, OR, NOT }

// --- Extensible Effect Framework (action list) ---

public class EffectDefinition {
    private List<EffectAction> actions;     // Ordered list of actions to execute
}

public class EffectAction {
    private String type;                    // MOVE_TO, PROTECT, PULL, PUSH_BACK, SEND_HOME,
                                            // REROLL, FREEZE, SWAP, BLOCK_CELL, MODIFY_MOVEMENT, etc.
    private String target;                  // SELF, OPPONENT, NONE — who the action targets
    private Map<String, Object> params;     // type-specific parameters (destination, value, duration, constraints)
}

public class RevealBehavior {
    private boolean showName;
    private boolean showIcon;
    private float animationDurationSeconds;
}

public class PowerInstance {
    private PowerDefinition definition;
    private boolean consumed;
    private boolean revealed;
    private boolean permanentlyUnusable;
}

public class ActiveEffect {
    private PowerDefinition source;
    private EffectAction action;            // Which specific action is active
    private Player owner;
    private Piece affectedPiece;            // null for non-piece effects
    private int turnsRemaining;
}
```

### Enumerations

```java
public enum PlayerColor { RED, BLUE, GREEN, YELLOW }
public enum PowerCategory { ATTACK, DEFENSE, MOVEMENT, CONTROL, UTILITY }
public enum TimingWindow { BEFORE_ROLL, AFTER_ROLL, INSTEAD_OF_MOVE }
public enum LocationType { STARTING_AREA, SHARED_PATH, HOME_LANE, FINAL_HOME }
public enum TargetType { OWN_PIECE, OPPONENT_PIECE, NONE }
public enum CellType { SHARED_PATH, HOME_LANE, FINAL_HOME, STARTING_AREA }
```

## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system — essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*

### Property 1: PowerDefinition Serialization Round-Trip

*For any* valid PowerDefinition object, serializing it to JSON and then parsing the resulting JSON back into a PowerDefinition object SHALL produce an object with field values identical to the original.

**Validates: Requirements 18.3**

### Property 2: Invalid PowerDefinition Produces Field-Specific Error

*For any* PowerDefinition JSON structure with exactly one required field missing, out of enumeration range, or containing an invalid value, the Power_Engine validation SHALL return an error that identifies the offending field name and the constraint that was violated.

**Validates: Requirements 8.2, 8.3, 18.5**

### Property 3: Malformed JSON Produces Parse Error With Location

*For any* string that is not valid JSON, the Power_Engine parser SHALL return a parse error that includes the location (field path or line) where parsing failed and a descriptive reason.

**Validates: Requirements 18.4**

### Property 4: Player Count Validation Rejects Out-of-Range Values

*For any* integer value outside the set {2, 3, 4}, the Game_Engine SHALL reject the input as an invalid player count without initializing a session.

**Validates: Requirements 1.4**

### Property 5: Initial Board State Invariant

*For any* valid player count (2, 3, or 4), after session initialization the Game_Engine SHALL produce a state where all pieces are in their owner's Starting_Area, no piece occupies any cell on the shared path or home lanes, and the shared path contains exactly 52 cells with 8 designated safe cells.

**Validates: Requirements 1.5, 5.5**

### Property 6: Power Selection Different-Category Constraint

*For any* pair of PowerDefinitions selected by a single Player, the Power_Engine SHALL accept the selection if and only if the two powers belong to different Power_Categories.

**Validates: Requirements 2.2, 14.1**

### Property 7: Category Disabling During Selection

*For any* Player's first power selection from a given Power_Category, the Power_Engine SHALL disable all other powers in that same category for the second selection. If the player deselects that first power before confirming, the Power_Engine SHALL re-enable all powers in the previously disabled category.

**Validates: Requirements 2.6, 14.3, 14.4**

### Property 8: Dice Result Range Invariant

*For any* dice roll invocation, the Game_Engine's DiceRoller SHALL produce a result that is an integer in the inclusive range [1, 6].

**Validates: Requirements 3.1**

### Property 9: Movement Correctness Along Board Path

*For any* Piece on the shared Board path at position P with a valid dice result D, if the move is valid (no self-occupation at destination, not overshooting Final_Home), the Game_Engine SHALL place the Piece at position (P + D) mod 52 on the shared path, OR direct it into the Player's Home_Lane if the Piece passes its Home_Lane entry cell, consuming remaining cells in the Home_Lane.

**Validates: Requirements 4.1, 4.3**

### Property 10: Self-Occupation Blocks Move

*For any* Piece and dice result where the calculated destination cell is already occupied by another Piece belonging to the same Player, the Game_Engine SHALL treat that move as invalid and exclude that Piece from the selectable options.

**Validates: Requirements 4.2**

### Property 11: Home Lane Requires Exact Dice

*For any* Piece in a Player's Home_Lane at position H (0–5) with a dice result D, if H + D > 5 (the Final_Home index), the Game_Engine SHALL treat that Piece's move as invalid and exclude it from selectable options.

**Validates: Requirements 4.4**

### Property 12: Capture Mechanics on Non-Safe Cells

*For any* Piece that lands on a shared-path cell that is NOT a safe cell and NOT in any Home_Lane, and that cell contains one or more opponent Pieces, the Game_Engine SHALL send all opponent Pieces on that cell back to their respective owner's Starting_Area. Conversely, *for any* Piece landing on a safe cell or within a Home_Lane, no Capture SHALL occur regardless of opponent presence.

**Validates: Requirements 5.1, 5.4, 5.6**

### Property 13: Bonus Turn Triggers

*For any* Turn where a Capture occurs, OR the dice result is 6 (and it is not the third consecutive 6), the Game_Engine SHALL grant the active Player a bonus Turn.

**Validates: Requirements 5.2, 6.2**

### Property 14: Consecutive-Six Management

*For any* Turn sequence, the Game_Engine SHALL maintain a consecutive-6 counter per Player that increments on each roll of 6 and resets to zero on any non-6 roll. When the counter reaches 3, the Game_Engine SHALL discard the third roll's movement, retain all Piece movements from the first two rolls, and pass the Turn to the next Player.

**Validates: Requirements 6.3, 6.4**

### Property 15: Clockwise Turn Order

*For any* game state with N active Players (players not yet eliminated), the Game_Engine SHALL advance Turns in clockwise seat order, skipping eliminated Players. The next active Player after Player at index I is the next Player in clockwise order whose eliminated flag is false.

**Validates: Requirements 6.1**

### Property 16: Rankings Follow Completion Order

*For any* sequence of Players completing all four Pieces into Final_Home, the Game_Engine SHALL assign placement rankings (1st, 2nd, 3rd, 4th) strictly in the order of completion, and when only one Player remains active, that Player receives the last-place rank and the match ends.

**Validates: Requirements 6.5, 6.6, 7.2**

### Property 17: Timing Window Enforcement

*For any* PowerInstance with a defined TimingWindow T, the Power_Engine SHALL allow activation if and only if the current TurnPhase matches T (before_roll → BEFORE_ROLL, after_roll → AFTER_ROLL, instead_of_move → MOVEMENT). Activation requests in any non-matching phase SHALL be denied.

**Validates: Requirements 9.1, 9.2, 9.3, 9.4**

### Property 18: Successful Power Activation

*For any* power activation request where all prerequisites are met (power not consumed, not already used this turn, eligibility satisfied, correct timing window), the Power_Engine SHALL: (a) set `powerUsedThisTurn = true`, (b) mark the power as `consumed = true`, (c) apply the power's effect to the game state. The power SHALL be unavailable for the remainder of the match.

**Validates: Requirements 9.5, 10.5**

### Property 19: Failed Power Activation (Effect Rejected)

*For any* power activation request where prerequisites pass but the effect resolution fails (e.g., no valid destination for Teleport, board constraint violation), the Power_Engine SHALL: (a) set `powerUsedThisTurn = true` (turn's power opportunity is consumed), (b) leave `power.consumed = false` (power retained for future turns), (c) leave the GameState completely unchanged — no partial mutations. The player cannot attempt another power activation in the same turn.

**Validates: Requirements 10.3**

### Property 20: Power Activation Denial

*For any* power activation request, the Power_Engine SHALL deny activation (without changing any state) if any of the following hold: (a) the power has been previously consumed, (b) the Player has already activated a power during the current Turn (`powerUsedThisTurn = true`), (c) the power's Eligibility_Condition is not satisfied, (d) the current TurnPhase does not match the power's TimingWindow, or (e) the power is marked permanently unusable.

**Validates: Requirements 9.4, 9.5, 9.7**

### Property 21: One Power Per Turn Across All Windows

*For any* single turn (including the before_roll, after_roll, and movement phases), the Power_Engine SHALL allow at most one power activation attempt that passes prerequisites. If a player activates a BEFORE_ROLL power, all AFTER_ROLL and INSTEAD_OF_MOVE powers SHALL be denied for that turn. If a player activates an AFTER_ROLL power, all INSTEAD_OF_MOVE powers SHALL be denied for that turn. Each bonus turn resets `powerUsedThisTurn = false` independently.

**Validates: Requirements 9.5, 9.7**

### Property 22: INSTEAD_OF_MOVE Replaces Normal Movement

*For any* successful activation of a power with `timing_window = instead_of_move`: (a) the normal dice-based movement SHALL NOT be performed, (b) the dice result SHALL remain unchanged, (c) post-move processing SHALL still occur (capture check, bonus turn evaluation), (d) the turn SHALL proceed to its normal conclusion (turn-end or bonus turn).

**Validates: Requirements 9.3**

### Property 23: Duration Lifecycle with Activation-Turn Counting

*For any* active power effect with a duration of N turns (N > 0): the activation turn counts as turn 1, `turnsRemaining` starts at N, decrements by 1 at the end of each owning Player's Turn, and the effect is removed entirely when `turnsRemaining` reaches 0. For Shield (duration=2): activate → turnsRemaining=2 → end activation turn → turnsRemaining=1 → end next owning turn → turnsRemaining=0 → effect removed.

**Validates: Requirements 10.4**

### Property 24: Third Consecutive Six Preserves Prior State

*For any* turn sequence where a player rolls three consecutive 6s: (a) all Piece movements from the first two rolls SHALL be retained, (b) all power effects activated during the first two rolls SHALL be retained, (c) all consumed powers SHALL remain consumed, (d) only the third roll's movement SHALL be discarded, (e) the turn SHALL pass to the next player without rolling back any state.

**Validates: Requirements 6.3**

### Property 25: Permanent Unusability Is Conservative

*For any* power marked as permanently unusable, it SHALL be provably impossible for any future reachable game state to satisfy that power's Eligibility_Condition. A power that is currently ineligible but could become eligible in a future state SHALL NOT be marked permanently unusable. False positives (marking usable powers permanent) are forbidden. False negatives (leaving truly dead powers as temporary) are acceptable.

**Validates: Requirements 12.3, 12.5**

### Property 26: Power Effects Respect Board Constraints

*For any* power effect that modifies Piece positions, the resulting game state SHALL satisfy all Board constraints: no Piece positioned beyond Final_Home, only the owning Player's Pieces in their Home_Lane, and safe cell coexistence rules. If the effect would violate any constraint, the Power_Engine SHALL reject the effect and leave the game state unchanged.

**Validates: Requirements 10.2, 10.3**

### Property 27: Power-Count Independence

*For any* valid powers.json containing N PowerDefinitions (where N ≥ 2), the Power_Engine SHALL load and operate correctly regardless of whether N = 8, 20, or 50. No engine code path may depend on a specific power count or reference a power by name.

**Validates: Requirements 8.6**

**Validates: Requirements 10.4**

## Error Handling

### Power Loading Errors

| Error Condition | Behavior |
|----------------|----------|
| Power JSON file not found or unreadable | Prevent game session from starting; display error with file path |
| JSON syntax error in power file | Return parse error with line/field location and reason; reject file |
| All PowerDefinitions in file are invalid | Prevent game session from starting; display "no valid powers" error |
| Individual PowerDefinition has missing/invalid fields | Reject that definition; log field name and constraint violated; continue loading others |

### Game Logic Errors

| Error Condition | Behavior |
|----------------|----------|
| Power activation outside timing window | Deny with message: "Power not available in current phase" |
| Power eligibility condition unmet | Deny with message identifying unmet condition |
| Power already consumed | Deny; show power as consumed in UI |
| Power effect would violate board constraints | Reject effect; leave state unchanged; inform player "activation failed" |
| No valid moves after dice roll | Skip movement phase; advance to next turn |
| Third consecutive 6 | Discard movement; retain previous moves; advance turn |

### Platform Errors

| Error Condition | Behavior |
|----------------|----------|
| Gradle build compilation error | Output source file and line number of failure |
| Rendering frame rate drops below 30 FPS | Continue gameplay; log warning (no gameplay interruption) |

### Error Design Principles

- **Fail-fast on startup**: Invalid power files prevent the game from starting rather than causing runtime crashes.
- **Graceful in-game denial**: Invalid actions during gameplay are denied with informative messages rather than exceptions.
- **State preservation**: Any denied action leaves the game state completely unchanged (no partial modifications).
- **Deterministic recovery**: The game always remains in a valid state — there is no error condition that leaves the game in an irrecoverable state during play.

## Testing Strategy

### Test Frameworks

| Purpose | Tool |
|---------|------|
| Unit tests (example-based) | JUnit 5 |
| Property-based tests | jqwik 1.8+ (JUnit Platform) |
| Mocking | Mockito |
| Build integration | Gradle `test` task in core module |

### Testing Approach

**Dual Testing**: The project uses both example-based unit tests and property-based tests:

- **Unit tests** cover specific examples, integration points, edge cases, and rendering/animation behavior that isn't suitable for property testing.
- **Property-based tests** verify universal game logic properties across many randomly generated inputs (minimum 100 iterations each).

### Property-Based Testing Configuration

- **Library**: jqwik 1.8+ on JUnit 5 platform
- **Minimum iterations**: 100 per property test
- **Tag format**: `@Tag("Feature: hidden-powers-ludo, Property N: <property_text>")`
- **Location**: `core/src/test/java/com/hiddenpower/ludo/properties/`

Each property test references its design document property number. Custom `@Provide` generators will create:
- Random valid `PowerDefinition` objects
- Random `GameState` instances with configurable board positions
- Random `TurnState` instances in various phases
- Random piece placements on board paths and home lanes

### Test Categories

| Category | Scope | Examples |
|----------|-------|---------|
| Properties (PBT) | Game_Engine logic, Power_Engine logic, serialization | Movement, captures, timing windows, round-trip |
| Unit tests | Specific scenarios, configuration verification | Initial 8 powers match spec, safe cell positions |
| Integration tests | File I/O, startup pipeline | Power JSON loading, build verification |
| Smoke tests | Platform compilation, rendering startup | Desktop/Android builds, frame rate |

### What Is NOT Property-Tested

- Animation timing and easing (visual verification)
- UI layout and touch target sizes (platform-specific smoke tests)
- Network absence (architectural constraint, smoke test)
- Turn transition screen display content (example-based UI test)
- Frame rate performance (profiling/benchmarking)

### Gradle Test Configuration

```groovy
// core/build.gradle
dependencies {
    testImplementation 'net.jqwik:jqwik:1.8.5'
    testImplementation 'org.junit.jupiter:junit-jupiter:5.10.2'
    testImplementation 'org.mockito:mockito-core:5.11.0'
}

test {
    useJUnitPlatform()
}
```

