# Implementation Plan: Hidden Powers Ludo

## Overview

This plan implements Hidden Powers Ludo — a 2D local multiplayer board game built with LibGDX (Java 17) combining traditional Ludo with a data-driven hidden-superpower system. The architecture separates Game_Engine (board state, movement, capture, turns) from Power_Engine (loading, eligibility, effects, reveal). All power logic is generic and JSON-driven — no engine code references any power by name.

## Tasks

- [x] 1. Phase 1 — Project Scaffolding
  - [x] 1.1 Create Gradle multi-module project
    - Create root project with core, desktop, android modules
    - Configure Java 17, LibGDX (gdx 1.12+), JUnit 5.10.2, jqwik 1.8.5, Mockito 5.11.0, LWJGL3, Android backend
    - _Requirements: 17.1, 17.2, 17.3, 17.5_

  - [x] 1.2 Create core package structure
    - Create com.hiddenpower.ludo/ with subdirectories: engine, model, event, power, screen, render, input, config
    - Create HiddenPowersLudo.java extending Game
    - _Requirements: 17.3_

  - [x] 1.3 Create desktop launcher
    - Configure LWJGL3 desktop launcher (800x800 window)
    - Verify gradlew desktop:run compiles without errors
    - _Requirements: 17.1_

  - [x] 1.4 Create Android launcher
    - Configure Android launcher, AndroidManifest.xml, min API 21
    - Verify gradlew android:assembleDebug produces a valid APK
    - _Requirements: 17.2_

  - [x] 1.5 Checkpoint
    - Both desktop and Android modules compile successfully

- [x] 2. Phase 2 — Core Models
  - [x] 2.1 Enumerations
    - Implement PlayerColor, PowerCategory, TimingWindow, LocationType, TargetType, CellType, TurnPhase, LogicalOperator
    - _Requirements: 1.2, 8.2_

  - [x] 2.2 Board and Cell
    - Implement Cell with index, CellType, isSafe, occupants
    - Implement Board with 52 shared cells, 4 home lanes × 6 cells, 4 final homes, 4 starting areas
    - Configure safe cells: {0, 8, 13, 21, 26, 34, 39, 47}
    - Configure player entry positions per color
    - Implement Board path-distance API: getDistanceFromPlayerEntry(), getSharedCellAtDistance(), entersHomeLane(), cellsUntilHomeLaneEntry()
    - Movement uses path-distance relative to player's entry point, not raw modular arithmetic
    - _Requirements: 1.3, 5.5_

  - [x] 2.3 Piece and Player
    - Implement Piece with owner, id (0-3), PieceLocation, shield state, ghost state
    - Implement Player with color, 4 pieces, power slots, consecutiveSixCount, rank, eliminated flag
    - _Requirements: 1.2, 1.5_

  - [x] 2.4 GameState
    - Implement GameState with board, players, activePlayerIndex, currentTurn, activeEffects, rankings, matchOver
    - _Requirements: 6.1_

  - [x] 2.5 TurnState
    - Implement TurnState with activePlayer, phase (BEFORE_ROLL through TURN_END), diceResult, powerUsedThisTurn, bonusTurnGranted, consecutiveSixCount
    - _Requirements: 6.1, 6.2_

  - [x] 2.6 Initial-state property tests
    - **Property 4: Player count validation rejects out-of-range values**
    - **Property 5: Initial board state invariant — all pieces in Starting_Area, 52 cells, 8 safe cells**
    - **Validates: Requirements 1.4, 1.5, 5.5**

- [x] 3. Phase 3 — Pure Ludo Engine
  - [x] 3.1 Dice abstraction
    - Create IDiceRoller interface with int roll()
    - Implement RandomDiceRoller (LibGDX MathUtils, uniform [1,6])
    - Implement FixedDiceRoller for deterministic testing
    - _Requirements: 3.1_

  - [x] 3.2 MoveValidator
    - Implement IMoveValidator with isValidMove, getMovablePieces, calculateDestination
    - Use Board path-distance API (getDistanceFromPlayerEntry, entersHomeLane) for movement calculations
    - Handle home-lane entry detection via Board.entersHomeLane() and redirection into home lane
    - Handle exact Final_Home requirement (dice must equal remaining cells in home lane)
    - Block self-occupation at destination
    - Do not put rendering logic here
    - _Requirements: 4.1, 4.2, 4.3, 4.4_

  - [x] 3.3 Movement property tests
    - **Property 8: Dice result range [1,6]**
    - **Property 9: Movement correctness along board path**
    - **Property 10: Self-occupation blocks move**
    - **Property 11: Home lane requires exact dice**
    - **Validates: Requirements 3.1, 4.1, 4.2, 4.3, 4.4**

  - [x] 3.4 GameEngine movement
    - Implement initializeSession(), beginTurn(), rollDice(), movePiece(), advancePhase()
    - _Requirements: 1.2, 1.5, 3.1, 4.1_

  - [x] 3.5 Capture mechanics
    - Implement checkCapture() and executeCapture()
    - Capture only on non-safe shared-path cells
    - No capture in home lanes or on safe cells
    - Send all opponent pieces on destination back to Starting_Area
    - Shielded/ghosted pieces cannot be captured (check active effects)
    - _Requirements: 5.1, 5.4, 5.6_

  - [x] 3.6 Capture property tests
    - **Property 12: Capture mechanics on non-safe cells**
    - **Validates: Requirements 5.1, 5.4, 5.6**

  - [x] 3.7 Bonus turns
    - Grant bonus on capture or rolling 6 (unless third consecutive 6)
    - Implement shouldGrantBonusTurn() and isThirdConsecutiveSix()
    - _Requirements: 5.2, 6.2_

  - [x] 3.8 Consecutive-six management
    - 1st six → retain movement + bonus
    - 2nd six → retain movement + bonus
    - 3rd six → discard third movement, end turn, retain previous movements and power effects
    - _Requirements: 6.3, 6.4_

  - [x] 3.9 Turn cycling
    - Clockwise order, skip eliminated players
    - Bonus turns grant independent power opportunity (powerUsedThisTurn resets)
    - _Requirements: 6.1, 9.5_

  - [x] 3.10 Ranking and match completion
    - Assign rankings in completion order
    - Last remaining player gets last-place rank
    - Set matchOver when only one active player remains
    - _Requirements: 6.5, 6.6, 7.1, 7.2, 7.3, 7.4_

  - [x] 3.11 Turn management property tests
    - **Property 13: Bonus turn triggers**
    - **Property 14: Consecutive-six management**
    - **Property 15: Clockwise turn order**
    - **Property 16: Rankings follow completion order**
    - **Property 24: Third consecutive six preserves prior state** — test that movements from rolls 1-2 are retained, power effects retained, consumed powers retained, only third movement discarded, turn passes
    - **Validates: Requirements 5.2, 6.1, 6.2, 6.3, 6.4, 6.5, 6.6, 7.2**

- [x] 4. Phase 4 — Event Bus
  - [x] 4.1 EventBus
    - Implement subscribe(), publish(), unsubscribe()
    - _Requirements: (architectural)_

  - [x] 4.2 Events
    - Implement GameEvent (base), DiceRolledEvent, PieceMoveEvent, CaptureEvent, PowerActivatedEvent, RevealEvent, TurnStartEvent, TurnEndEvent
    - _Requirements: (architectural)_

  - [x] 4.3 Integrate GameEngine
    - GameEngine publishes events at state transitions
    - _Requirements: 6.1, 5.2, 5.3_

  - [x] 4.4 Checkpoint
    - Pure Ludo engine operates entirely without rendering. All core:test passes.

- [ ] 5. Phase 5 — Generic Power Data Model
  - [x] 5.1 PowerDefinition
    - Implement PowerDefinition with name, category, timingWindow, targetRules, eligibilityRules, effect, duration, usageLimit, revealBehavior
    - _Requirements: 8.1, 8.7_

  - [x] 5.2 Generic condition tree
    - Implement ConditionNode (abstract base)
    - Implement CompoundCondition with LogicalOperator (AND, OR, NOT) and List of children
    - Implement LeafCondition with type and Map of params
    - _Requirements: 12.4_

  - [x] 5.3 Generic effect model
    - Implement EffectDefinition with List of EffectAction
    - Implement EffectAction with type, target, params, constraints
    - Support ordered action lists for future composite powers
    - _Requirements: 10.1_

  - [x] 5.4 Runtime power model
    - Implement PowerInstance (definition, consumed, revealed, permanentlyUnusable)
    - Implement ActiveEffect (source, action, owner, affectedPiece, turnsRemaining)
    - _Requirements: 10.4, 10.5_

  - [x] 5.5 Serialization property tests
    - **Property 1: PowerDefinition → JSON → PowerDefinition produces identical field values**
    - **Validates: Requirements 18.3**

- [x] 6. Phase 6 — Power Loading and Validation
  - [x] 6.1 PowerLoader
    - Parse powers.json using LibGDX Json utility
    - Handle: missing file, unreadable file, malformed JSON, field/path errors
    - _Requirements: 8.1, 18.1, 18.2, 18.4, 18.6_

  - [x] 6.2 PowerValidator
    - Validate required fields: name, category, timing_window, target_rules, eligibility_rules, effect, duration, usage_limit, reveal_behavior
    - Validate category ∈ {ATTACK, DEFENSE, MOVEMENT, CONTROL, UTILITY}
    - Validate timing_window ∈ {BEFORE_ROLL, AFTER_ROLL, INSTEAD_OF_MOVE}
    - Validate usage_limit ≥ 0, duration ≥ 0
    - Return field-specific error messages
    - _Requirements: 8.2, 8.3, 18.5_

  - [x] 6.3 Enum mapping
    - Define JSON string ↔ Java enum mapping for categories, timing windows, operators
    - _Requirements: 8.2_

  - [x] 6.4 Partial-file loading
    - Invalid definitions rejected individually with field name and reason
    - Valid definitions continue loading
    - _Requirements: 8.3_

  - [x] 6.5 Startup validation
    - Game cannot start when: file missing, file unreadable, no valid definitions exist
    - _Requirements: 8.4, 8.5_

  - [x] 6.6 Validation property tests
    - **Property 2: Invalid PowerDefinition produces field-specific error**
    - **Property 3: Malformed JSON produces parse error with location**
    - **Validates: Requirements 8.2, 8.3, 18.4, 18.5**

- [x] 7. Phase 7 — Generic Eligibility Engine
  - [x] 7.1 EligibilityEvaluator
    - Implement IEligibilityEvaluator with isEligible() and isPermanentlyUnusable()
    - Evaluate the generic condition tree — NO power names referenced
    - _Requirements: 12.1, 12.2, 12.4_

  - [x] 7.2 Condition handler architecture
    - Implement extensible condition-handler mechanism (registry/strategy pattern)
    - Initial condition types: PLAYER_HAS_PIECE, OPPONENT_HAS_PIECE, DICE_ROLLED, PIECE_ON_LOCATION, PIECE_NOT_ON_LOCATION, PROXIMITY, NOT_LAST_REMAINING_PIECE
    - _Requirements: 12.4_

  - [x] 7.3 Compound condition evaluation
    - Evaluate AND, OR, NOT recursively through condition tree
    - _Requirements: 12.4_

  - [x] 7.4 Permanently unusable analysis
    - Conservative heuristics only: false positives forbidden, false negatives acceptable
    - Currently ineligible ≠ permanently unusable
    - _Requirements: 12.3, 12.5_

  - [x] 7.5 Eligibility property tests
    - Test leaf conditions, compound conditions (NOT, OR, AND), NOT_LAST_REMAINING_PIECE
    - **Property 25: Permanent unusability is conservative** — engine must NOT mark a power permanently unusable merely because it isn't currently eligible. Test: power with no current valid target but reachable future state → UNAVAILABLE_CONDITION_UNMET, not PERMANENTLY_UNUSABLE
    - Explicitly distinguish: UNAVAILABLE_CONDITION_UNMET ≠ PERMANENTLY_UNUSABLE ≠ CONSUMED
    - _Requirements: 12.1, 12.3_

- [x] 8. Phase 8 — Generic Power Activation
  - [x] 8.1 Timing-window enforcement
    - Map BEFORE_ROLL, AFTER_ROLL, INSTEAD_OF_MOVE to corresponding TurnPhase
    - Deny activation outside matching phase with informative message
    - _Requirements: 9.1, 9.2, 9.3, 9.4_

  - [x] 8.2 Activation prerequisites
    - Deny when: consumed, power already used this turn, eligibility fails, wrong timing window, permanently unusable
    - _Requirements: 9.5, 9.7_

  - [x] 8.3 Successful activation
    - On success: powerUsedThisTurn = true, power.consumed = true
    - _Requirements: 10.5_

  - [x] 8.4 Failed activation
    - On effect failure: powerUsedThisTurn = true, power.consumed = false, GameState unchanged
    - No partial mutation allowed
    - _Requirements: 10.3_

  - [x] 8.5 PowerAvailability query
    - Return AVAILABLE, UNAVAILABLE_WRONG_PHASE, UNAVAILABLE_CONDITION_UNMET, CONSUMED, PERMANENTLY_UNUSABLE
    - Re-evaluate on each timing window change
    - _Requirements: 12.1, 12.2, 12.3, 12.5_

  - [x] 8.6 Activation property tests
    - **Property 18: Successful activation** — powerUsedThisTurn=true, consumed=true, state changed
    - **Property 19: Failed activation** — powerUsedThisTurn=true, consumed=false, state unchanged, no partial mutations
    - **Property 20: Activation denial** — denied without state change when consumed/already-used/ineligible/wrong-phase/permanent
    - **Property 21: One power per turn across all windows** — test: use BEFORE_ROLL power → AFTER_ROLL denied → INSTEAD_OF_MOVE denied. Then: bonus turn → powerUsedThisTurn=false → power available again
    - **Validates: Requirements 9.1, 9.2, 9.3, 9.4, 9.5, 9.7, 10.3, 10.5**

- [x] 9. Phase 9 — Generic Effect Engine
  - [x] 9.1 EffectAction handler architecture
    - Implement extensible handler registry (one handler per action type)
    - Initial handlers: MOVE_TO, PROTECT, PULL, PUSH_BACK, SEND_HOME, REROLL
    - No handler may identify powers by name
    - _Requirements: 10.1_

  - [x] 9.2 EffectResult
    - Return success/failure, reason, state-change information, affected pieces
    - _Requirements: 10.1, 10.3_

  - [x] 9.3 Board constraint validation
    - Before committing: validate destination, home-lane ownership, Final_Home bounds, occupancy, safe-cell rules
    - If invalid: reject, restore original state, power not consumed, powerUsedThisTurn remains true
    - _Requirements: 10.2, 10.3_

  - [x] 9.4 Composite effects
    - Execute ordered EffectAction lists
    - Support future multi-action powers without modifying PowerEngine
    - _Requirements: 10.1_

  - [x] 9.5 Effect property tests
    - **Property 26: Power effects respect board constraints**
    - Test: effect that would place piece beyond Final_Home → rejected, state unchanged
    - Test: effect that would place piece in wrong player's Home_Lane → rejected, state unchanged
    - **Validates: Requirements 10.2, 10.3**

- [x] 10. Phase 10 — Duration System
  - [x] 10.1 DurationTracker
    - Implement turnsRemaining tracking, tickDurations(), getActiveEffects()
    - _Requirements: 10.4_

  - [x] 10.2 Duration lifecycle
    - Activation: turnsRemaining = duration value
    - End of owning player's turn: turnsRemaining--
    - Activation turn counts as turn 1
    - Remove effect when turnsRemaining reaches 0
    - _Requirements: 10.4_

  - [x] 10.3 Duration property tests
    - **Property 23: Duration lifecycle with activation-turn counting**
    - Explicit test scenario: Shield(duration=2) → activate (turnsRemaining=2) → end activation turn (turnsRemaining=1) → end next owning turn (turnsRemaining=0) → effect removed
    - NOT: activate → 1 → 0. The activation turn counts as the first protected turn.
    - **Validates: Requirements 10.4**

- [x] 11. Phase 11 — Power Engine Integration
  - [x] 11.1 Integrate PowerEngine with EventBus
    - Listen for TurnStartEvent, TurnEndEvent for duration ticking
    - _Requirements: 10.4_

  - [x] 11.2 Integrate power activation flow
    - Request → validate timing → validate eligibility → mark turn opportunity used → RevealEvent → resolve effect → post-effect processing
    - _Requirements: 9.5, 10.1, 11.1_

  - [x] 11.3 INSTEAD_OF_MOVE handling
    - Consumes normal movement (no subsequent dice move)
    - Still executes post-move processing (capture check, bonus turn evaluation)
    - Does not consume/alter dice result
    - **Property 22: INSTEAD_OF_MOVE replaces normal movement** — explicit integration test: dice rolled → power activated → normal movement NOT performed → effect resolved → capture checked → bonus evaluated → diceResult unchanged
    - _Requirements: 9.3_

  - [x] 11.4 Bonus-turn power handling
    - Every bonus turn resets powerUsedThisTurn = false
    - Preserves consecutiveSixCount
    - _Requirements: 9.5_

  - [x] 11.5 Third-six integration
    - Third consecutive 6: discard third movement, retain first two movements, retain power effects, retain consumed powers, end turn
    - Explicit test scenario: Roll 1=6 (move piece A) → Roll 2=6 (move piece B, activate power) → Roll 3=6 → Assert: piece A retained, piece B retained, power effect retained, power consumed, third movement discarded, turn passes
    - _Requirements: 6.3_

- [x] 12. Phase 12 — Initial 8 Powers as JSON Content
  - [x] 12.1 Create powers.json
    - Define all 8 powers: Teleport, Shield, Magnet, Double_Move, Blast, Ghost, Dice_Swap, Reverse
    - All definitions use generic condition nodes and effect actions — no engine changes required
    - _Requirements: 13.1, 13.2, 13.3, 13.4, 13.5, 13.6, 13.7_

  - [x] 12.2 Encode eligibility entirely in JSON
    - Each power's eligibility uses generic ConditionNode tree
    - Example: Teleport = AND(PLAYER_HAS_PIECE(SHARED_PATH, exclude HOME_LANE), NOT_LAST_REMAINING_PIECE)
    - No Java TeleportEligibility class exists
    - _Requirements: 13.3_

  - [x] 12.3 Encode effects entirely in JSON
    - Teleport → MOVE_TO, Shield → PROTECT, Magnet → PULL, Double_Move → MOVE_TO, Blast → SEND_HOME, Ghost → PROTECT, Dice_Swap → REROLL, Reverse → PUSH_BACK
    - _Requirements: 13.5_

  - [x] 12.4 Configure targets and constraints
    - All target selection and board restrictions represented in JSON
    - _Requirements: 13.6_

  - [x] 12.5 Unit-test all 8 powers
    - Test eligibility, effect, invalid states, edge cases, consumption, failed activation, duration, reveal
    - Tests validate JSON content against generic engine (no power-specific engine branches)
    - _Requirements: 13.3, 13.5_

- [x] 13. Phase 13 — Power Selection
  - [x] 13.1 PowerSelectionScreen
    - Display available powers grouped by category with name, category, description
    - Allow exactly 2 selections from different categories
    - _Requirements: 2.1, 2.2, 14.1, 14.2_

  - [x] 13.2 Different-category enforcement
    - Two selected powers must belong to different PowerCategories
    - _Requirements: 14.1_

  - [x] 13.3 Category disabling
    - After first selection: same category disabled, others enabled
    - Deselecting restores all categories
    - _Requirements: 2.6, 14.3, 14.4_

  - [x] 13.4 Selection property tests
    - **Property 6: Power selection different-category constraint**
    - **Property 7: Category disabling during selection**
    - Explicit test: ATTACK+DEFENSE → valid, ATTACK+MOVEMENT → valid, DEFENSE+DEFENSE → invalid, MOVEMENT+MOVEMENT → invalid
    - Test deselection restores category availability
    - **Validates: Requirements 2.2, 2.6, 14.1, 14.3, 14.4**

  - [x] 13.5 Pass-and-play selection handoff
    - Handoff screen per player identifying next player by color
    - Private selection, confirm, next player
    - Other players cannot see selection state
    - _Requirements: 2.3, 2.4, 2.5, 2.9_

  - [x] 13.6 Selection integration
    - After all players select: PowerInstances stored on Player, first turn begins
    - _Requirements: 2.8_

- [ ] 14. Phase 14 — Desktop Board Rendering
  - [x] 14.1 BoardRenderer
    - Render 52-cell path, home lanes, starting areas, safe cells using ShapeRenderer/SpriteBatch
    - _Requirements: 15.1_

  - [x] 14.2 PieceRenderer
    - Render player pieces, stacking offsets, cell-by-cell movement animation (100-200ms per cell)
    - _Requirements: 15.1, 15.2, 4.6_

  - [x] 14.3 DiceRenderer
    - Roll animation (500-1000ms), final result display
    - _Requirements: 3.2, 15.2_

  - [x] 14.4 UnifiedInputHandler
    - Abstract mouse clicks (desktop) and touch taps (android) to identical game actions
    - _Requirements: 17.4_

  - [x] 14.5 GamePlayScreen
    - Wire renderers and input into complete turn flow: handoff → before_roll → dice → after_roll → movement → capture → bonus/turn_end
    - Display active player indicator, movable piece highlights
    - _Requirements: 3.4, 3.5, 4.1, 6.1_

  - [x] 14.6 No-valid-move handling
    - Automatically advance turn when no legal move exists
    - _Requirements: 3.4_

- [ ] 15. Phase 15 — Menus and Victory
  - [~] 15.1 MainMenuScreen
    - Game title and "New Game" button
    - _Requirements: 1.1_

  - [~] 15.2 GameSetupScreen
    - Player count selection (2, 3, 4)
    - _Requirements: 1.1, 1.4_

  - [~] 15.3 VictoryScreen
    - Display rankings in completion order with colors
    - _Requirements: 7.3_

  - [~] 15.4 ScreenManager
    - Wire all screens: MainMenu → Setup → PowerSelection → GamePlay → Victory
    - _Requirements: 1.1_

- [ ] 16. Phase 16 — Pass-and-Play Secrecy
  - [~] 16.1 TurnTransitionOverlay
    - Display next player's color, "Tap to Continue", block gameplay input until dismissed
    - _Requirements: 16.1, 16.2, 16.4_

  - [~] 16.2 Hide private information
    - Do not expose hidden power names, icons, previous player's private state, selection state
    - _Requirements: 16.3, 2.9_

  - [~] 16.3 In-game power panel
    - Current player sees "Power 1" / "Power 2" with availability indicators
    - Observers do not see power names
    - Show permanently unusable distinctly from temporarily unavailable
    - _Requirements: 16.3, 12.1, 12.3_

  - [~] 16.4 Revealed power handling
    - After RevealEvent: power becomes publicly visible permanently
    - Unused second power remains hidden
    - _Requirements: 11.4, 11.5_

- [ ] 17. Phase 17 — Reveal and Animation
  - [~] 17.1 RevealOverlay
    - Display power name, icon, category in centered overlay
    - Animation duration configurable from JSON reveal_behavior
    - Block all input during reveal
    - _Requirements: 11.1, 11.2, 11.3_

  - [~] 17.2 AnimationRunner
    - Sequenced controller: Reveal → Effect → Resume
    - Easing interpolation, no instantaneous jumps
    - _Requirements: 15.2_

  - [~] 17.3 Effect animations
    - Support: movement, teleport, capture, pull, push, shield/ghost visual, dice reroll
    - _Requirements: 15.2_

  - [~] 17.4 Reveal ordering enforcement
    - PowerActivated → RevealEvent → RevealOverlay → Effect resolution → Effect animation → Post-effect processing
    - Effect MUST NOT resolve before reveal completes
    - _Requirements: 11.1, 11.2_

- [ ] 18. Phase 18 — Power Gameplay Integration
  - [~] 18.1 Before-roll activation
    - Support before_roll powers (Shield, Ghost) through generic timing rules
    - _Requirements: 9.1_

  - [~] 18.2 After-roll activation
    - Support after_roll powers requiring dice result
    - _Requirements: 9.2_

  - [~] 18.3 Instead-of-move activation
    - Power replaces normal movement, proceeds to post-move processing
    - _Requirements: 9.3_

  - [~] 18.4 Target selection UI
    - Generic target selection based on TargetRules from JSON
    - _Requirements: 9.1, 9.2, 9.3_

  - [~] 18.5 Decline activation
    - Player may decline and continue normally without penalty
    - _Requirements: 9.8_

  - [~] 18.6 Power usage restriction
    - Maximum one power per turn across all timing windows
    - _Requirements: 9.5, 9.7_

  - [~] 18.7 Bonus-turn independence
    - Fresh power opportunity per bonus turn
    - _Requirements: 9.5_

- [ ] 19. Phase 19 — Android
  - [~] 19.1 Android configuration
    - Configure backend, assets (include powers.json), min API 21, target SDK
    - _Requirements: 17.2_

  - [~] 19.2 Touch adaptation
    - Minimum 48×48 dp interactive targets, 14 dp minimum text
    - _Requirements: 15.5_

  - [~] 19.3 Responsive layout
    - Support different screen densities and aspect ratios
    - _Requirements: 15.5_

  - [~] 19.4 Android smoke test
    - Verify: startup, touch, board rendering, selection, gameplay, powers, reveal, victory
    - _Requirements: 17.2_

- [ ] 20. Phase 20 — Integration Testing
  - [~] 20.1 Complete game flow test
    - Setup → Power selection → Turn handoff → Dice → Movement → Capture → Power → Bonus turn → Ranking → Victory
    - _Requirements: 1.1, 7.1, 7.2, 7.3_

  - [~] 20.2 Edge case tests
    - No valid moves, all pieces home, final remaining player, third consecutive 6, failed power activation, no teleport destination, no reverse target, no magnet target, expired duration, permanently unusable power
    - _Requirements: 3.4, 6.3, 10.3, 12.3_

  - [~] 20.3 Secrecy tests
    - Verify hidden powers not exposed before reveal
    - _Requirements: 2.9, 16.3_

  - [~] 20.4 Offline test
    - Verify no network calls exist
    - _Requirements: 16.5_

  - [~] 20.5 Power-count independence test
    - **Property 27: Power-count independence** — load 8 powers → engine works, load 20 powers → engine works, load 50 powers → engine works
    - Architecture test: scan PowerEngine/GameEngine source for string literals "Teleport", "Shield", "Magnet", "Blast", "Double_Move", "Ghost", "Dice_Swap", "Reverse" — must find zero matches
    - _Requirements: 8.6_

- [~] 21. Phase 21 — Final Validation
  - Run gradlew core:test, gradlew desktop:run, gradlew android:assembleDebug
  - Verify: all 27 property tests pass, all unit tests pass, integration tests pass, desktop playable, APK builds, Android playable, no network dependency, all 8 powers operate through generic JSON-driven mechanisms, no PowerEngine/GameEngine code references a power by name
  - _Requirements: 17.1, 17.2_

## Notes

- All property tests are **REQUIRED** — they are not optional and must be implemented
- Desktop is the primary development target; Android APK at milestones only
- No networking, no 3D, no save/resume in this version
- Each task references specific requirements for traceability
- Checkpoints ensure incremental validation
- **27 correctness properties** validate universal behaviors defined in the design document
- Unit tests validate specific examples and edge cases

### Test Directory Structure

```
core/src/test/java/com/hiddenpower/ludo/
├── model/
│   ├── BoardTest
│   ├── GameStateTest
│   └── TurnStateTest
├── engine/
│   ├── GameEngineTest
│   ├── MoveValidatorTest
│   ├── CaptureTest
│   ├── TurnManagementTest
│   └── RankingTest
├── power/
│   ├── PowerLoaderTest
│   ├── PowerValidatorTest
│   ├── EligibilityEvaluatorTest
│   ├── EffectResolverTest
│   ├── DurationTrackerTest
│   └── PowerEngineTest
├── properties/
│   ├── InitialStateProperties
│   ├── MovementProperties
│   ├── CaptureProperties
│   ├── TurnProperties
│   ├── PowerSerializationProperties
│   ├── EligibilityProperties
│   ├── PowerActivationProperties
│   ├── EffectProperties
│   └── DurationProperties
└── integration/
    ├── PowerJsonIntegrationTest
    ├── CompleteGameFlowTest
    ├── SecrecyTest
    ├── OfflineTest
    └── PowerCountIndependenceTest
```

### Final Architectural Rule

**No PowerEngine/GameEngine code may reference a power by name.** Adding Power 9/20/50 requires only powers.json plus a new generic handler if a genuinely new primitive type is needed. Existing powers never require PowerEngine modifications.

## Task Dependency Graph

```json
{
  "waves": [
    { "id": 0, "tasks": ["1.1"] },
    { "id": 1, "tasks": ["1.2", "1.3", "1.4"] },
    { "id": 2, "tasks": ["2.1"] },
    { "id": 3, "tasks": ["2.2", "2.3"] },
    { "id": 4, "tasks": ["2.4", "2.5", "2.6"] },
    { "id": 5, "tasks": ["3.1", "4.1"] },
    { "id": 6, "tasks": ["3.2", "4.2"] },
    { "id": 7, "tasks": ["3.3", "3.4"] },
    { "id": 8, "tasks": ["3.5", "3.6"] },
    { "id": 9, "tasks": ["3.7", "3.8"] },
    { "id": 10, "tasks": ["3.9", "3.10"] },
    { "id": 11, "tasks": ["3.11", "4.3"] },
    { "id": 12, "tasks": ["5.1", "5.2"] },
    { "id": 13, "tasks": ["5.3", "5.4", "5.5"] },
    { "id": 14, "tasks": ["6.1", "6.2", "6.3"] },
    { "id": 15, "tasks": ["6.4", "6.5", "6.6"] },
    { "id": 16, "tasks": ["7.1", "7.2"] },
    { "id": 17, "tasks": ["7.3", "7.4", "7.5"] },
    { "id": 18, "tasks": ["8.1", "8.2"] },
    { "id": 19, "tasks": ["8.3", "8.4", "8.5", "8.6"] },
    { "id": 20, "tasks": ["9.1", "9.2"] },
    { "id": 21, "tasks": ["9.3", "9.4", "9.5"] },
    { "id": 22, "tasks": ["10.1", "10.2", "10.3"] },
    { "id": 23, "tasks": ["11.1", "11.2", "11.3", "11.4", "11.5"] },
    { "id": 24, "tasks": ["12.1", "12.2", "12.3", "12.4"] },
    { "id": 25, "tasks": ["12.5"] },
    { "id": 26, "tasks": ["13.1", "13.2", "13.3"] },
    { "id": 27, "tasks": ["13.4", "13.5", "13.6"] },
    { "id": 28, "tasks": ["14.1", "14.2", "14.3", "14.4"] },
    { "id": 29, "tasks": ["14.5", "14.6", "15.1", "15.2", "15.3", "15.4"] },
    { "id": 30, "tasks": ["16.1", "16.2", "16.3", "16.4"] },
    { "id": 31, "tasks": ["17.1", "17.2", "17.3", "17.4"] },
    { "id": 32, "tasks": ["18.1", "18.2", "18.3", "18.4", "18.5", "18.6", "18.7"] },
    { "id": 33, "tasks": ["19.1", "19.2", "19.3"] },
    { "id": 34, "tasks": ["19.4"] },
    { "id": 35, "tasks": ["20.1", "20.2", "20.3", "20.4", "20.5"] },
    { "id": 36, "tasks": ["21"] }
  ]
}
```
