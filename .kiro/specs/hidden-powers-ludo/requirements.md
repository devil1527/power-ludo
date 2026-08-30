# Requirements Document

## Introduction

Hidden Powers Ludo is a 2D local multiplayer board game built with LibGDX (Java 17). It combines traditional Ludo mechanics with a hidden-superpower system where each player secretly selects two powers before the match begins. Powers remain concealed until activated, creating bluffing and psychological depth on top of the familiar dice-based race. The game supports 2–4 local players in pass-and-play mode, targeting Desktop for development and Android APK for distribution.

## Glossary

- **Game_Engine**: The core system responsible for Ludo rules, turn management, dice rolling, piece movement, capture logic, and win condition detection.
- **Power_Engine**: The separate system responsible for loading power definitions, evaluating eligibility conditions, resolving power effects, managing one-time consumption, and triggering reveal events. Operates independently of the Game_Engine.
- **Power_Definition**: A self-contained, data-driven specification of a single superpower including name, category, timing window, target rules, eligibility rules, effect, duration, usage limit, and reveal behavior.
- **Board**: The 2D game surface containing the path, starting areas, home lanes, and final home positions for all players.
- **Piece**: A single token belonging to a player. Each player owns exactly four pieces.
- **Starting_Area**: The off-board zone where a player's pieces reside before entering the main path.
- **Home_Lane**: The final colored lane leading to a player's finish position; only that player's pieces may enter.
- **Final_Home**: The terminal position inside the Home_Lane where a piece completes its journey.
- **Capture**: The event where a piece landing on an occupied cell sends the opponent's piece back to the opponent's Starting_Area.
- **Timing_Window**: The phase of a turn during which a power may be activated: before_roll, after_roll, or instead_of_move.
- **Eligibility_Condition**: A set of rules that must be satisfied for a power to be activatable at a given moment.
- **Power_Category**: A classification grouping for powers: Attack, Defense, Movement, Control, or Utility.
- **Reveal_Event**: The sequence triggered when a power is activated — pause, visual highlight, animation, power name display, effect execution, and game resumption.
- **Pass_And_Play**: A local multiplayer mode where players take turns on the same device by passing control.
- **Player**: A human participant controlling four pieces and holding two secretly chosen powers.
- **Turn**: A single cycle in which the active player rolls dice, optionally activates a power, and moves a piece.

## Requirements

### Requirement 1: Game Session Setup

**User Story:** As a player, I want to configure a new game session with 2–4 players, so that I can start a match with friends.

#### Acceptance Criteria

1. WHEN the player selects "New Game", THE Game_Engine SHALL present player count options of 2, 3, or 4.
2. WHEN a player count is confirmed, THE Game_Engine SHALL assign each Player a unique color from the set {Red, Blue, Green, Yellow} and a Starting_Area containing exactly four Pieces, using the following corner allocation: for 2 players, opposite corners (Red, Yellow); for 3 players, three corners (Red, Blue, Yellow); for 4 players, all four corners (Red, Blue, Green, Yellow).
3. WHEN the session is initialized, THE Game_Engine SHALL generate the Board with a shared path of 52 cells, one Home_Lane of 6 cells per player, and one Final_Home position per player, corresponding to the selected player count.
4. IF a player count outside the range 2–4 is submitted, THEN THE Game_Engine SHALL reject the input and display the player count selection again without starting a session.
5. WHEN the Board is generated, THE Game_Engine SHALL place each Player's four Pieces in their assigned Starting_Area with no Pieces on the shared path.

### Requirement 2: Secret Power Selection

**User Story:** As a player, I want to secretly choose two superpowers before the match begins, so that my opponents cannot predict my strategy.

#### Acceptance Criteria

1. WHEN the game session is initialized, THE Power_Engine SHALL present each Player with the available power pool for selection, displaying each power's name, Power_Category, and a brief description of its effect.
2. THE Power_Engine SHALL require each Player to select exactly 2 powers from different Power_Categories.
3. THE Power_Engine SHALL conduct power selection in player order (Player 1 through Player N) one Player at a time.
4. WHEN a Player's selection turn begins, THE Power_Engine SHALL display a handoff screen identifying the next selecting Player by color, and SHALL not display the selection screen until that Player confirms readiness.
5. WHILE a Player is selecting powers, THE Power_Engine SHALL hide the selection screen from all other Players by showing only the handoff screen between selections.
6. WHEN a Player selects their first power, THE Power_Engine SHALL disable all other powers in that same Power_Category for that Player's second selection.
7. IF a Player has not yet confirmed their selection, THEN THE Power_Engine SHALL allow the Player to change their chosen powers before confirmation.
8. WHEN all Players have confirmed their power selections, THE Game_Engine SHALL begin the first Turn.
9. THE Power_Engine SHALL keep each Player's selected powers hidden from all other Players until a Reveal_Event occurs.

### Requirement 3: Dice Rolling

**User Story:** As a player, I want to roll a dice on my turn, so that I can determine how far my piece moves.

#### Acceptance Criteria

1. WHEN the active Player initiates a dice roll, THE Game_Engine SHALL generate a uniformly random result between 1 and 6 inclusive.
2. WHEN the dice result is generated, THE Game_Engine SHALL display the result with a dice animation lasting no longer than 2 seconds before enabling player input for the movement phase.
3. WHEN a Player rolls a 6 and has one or more Pieces in the Starting_Area, THE Game_Engine SHALL allow the Player to either move a Piece from the Starting_Area onto that Player's designated entry cell on the Board path, or move an existing Piece on the Board six cells forward.
4. IF the active Player has no valid moves after the dice roll, THEN THE Game_Engine SHALL skip the Player's movement phase and advance to the next Turn.
5. WHILE it is a Player's Turn, THE Game_Engine SHALL permit exactly one dice roll per Turn phase, disabling the roll action after the result is generated until the next Turn or bonus Turn begins.

### Requirement 4: Piece Movement

**User Story:** As a player, I want to move my pieces along the board path, so that I can progress toward the Final_Home.

#### Acceptance Criteria

1. WHEN a valid dice result is available and the Player selects a Piece, THE Game_Engine SHALL move that Piece forward by the dice value number of cells in clockwise direction along the Board path.
2. IF a Piece's move would cause it to land on a cell already occupied by the same Player's own Piece, THEN THE Game_Engine SHALL treat that move as invalid and not offer that Piece as a selectable option.
3. WHEN a Piece on the shared path reaches its Home_Lane entry cell, THE Game_Engine SHALL direct that Piece into the Player's Home_Lane for any remaining movement cells.
4. WHILE a Piece is on the Home_Lane, THE Game_Engine SHALL require an exact dice roll to reach Final_Home; IF the dice value exceeds the remaining cells to Final_Home, THEN THE Game_Engine SHALL treat that Piece's move as invalid and not offer it as a selectable option.
5. WHEN a Piece reaches Final_Home, THE Game_Engine SHALL mark that Piece as completed and remove it from the active Board.
6. THE Game_Engine SHALL animate Piece movement from the origin cell to the destination cell, traversing each intermediate cell in sequence, completing the full animation within 1 second.

### Requirement 5: Capture Mechanics

**User Story:** As a player, I want to capture opponent pieces by landing on their cell, so that I can set back their progress.

#### Acceptance Criteria

1. WHEN a Piece lands on a cell occupied by one or more opponent Pieces, THE Game_Engine SHALL send all opponent Pieces on that cell back to their respective owner's Starting_Area.
2. WHEN a Capture occurs, THE Game_Engine SHALL grant the capturing Player a bonus Turn.
3. WHEN a Capture occurs, THE Game_Engine SHALL play a capture animation and sound effect.
4. IF the destination cell is a safe cell, THEN THE Game_Engine SHALL prevent Capture and allow both the moving Piece and the existing Piece to coexist on that cell.
5. THE Game_Engine SHALL designate exactly 8 safe cells on the Board: the 4 starting entry cells (one per player color) and 4 additional marked cells evenly spaced along the path.
6. THE Game_Engine SHALL prevent Capture within any Player's Home_Lane.

### Requirement 6: Turn Management

**User Story:** As a player, I want turns to cycle correctly among all players, so that the game progresses fairly.

#### Acceptance Criteria

1. THE Game_Engine SHALL cycle Turns among active Players in clockwise seat order starting from Player 1 (the player assigned the first color during session setup).
2. WHEN a Player rolls a 6, THE Game_Engine SHALL increment that Player's consecutive-6 counter and grant that Player an additional Turn.
3. WHEN a Player rolls three consecutive 6s in the same turn sequence, THE Game_Engine SHALL discard the third roll without moving any Piece, retain all Piece movements made on the first two rolls, reset that Player's consecutive-6 counter to zero, and advance to the next Player.
4. WHEN a Player rolls any value other than 6, THE Game_Engine SHALL reset that Player's consecutive-6 counter to zero.
5. WHEN a Player has all four Pieces in Final_Home, THE Game_Engine SHALL assign that Player the next available placement rank and remove that Player from the Turn cycle.
6. WHILE only one Player remains with Pieces not in Final_Home, THE Game_Engine SHALL assign that Player the last placement rank and end the match.

### Requirement 7: Win Condition

**User Story:** As a player, I want the game to determine a winner when all my pieces reach home, so that the match concludes clearly.

#### Acceptance Criteria

1. WHEN a Player moves all four Pieces into Final_Home and is the first Player to do so, THE Game_Engine SHALL declare that Player as the 1st-place winner and continue the match for remaining Players.
2. THE Game_Engine SHALL assign placement rankings (1st, 2nd, 3rd, 4th) to Players in the order they move all four Pieces into Final_Home.
3. WHILE only one Player remains with Pieces not in Final_Home, THE Game_Engine SHALL end the match, assign that Player the last-place ranking, and display a victory screen showing all Players' final rankings in order with their associated colors.
4. WHEN a Player completes all four Pieces (after the 1st-place Player), THE Game_Engine SHALL assign the next available ranking to that Player and remove them from the Turn cycle.

### Requirement 8: Data-Driven Power Definitions

**User Story:** As a developer, I want powers defined as data-driven configurations, so that new powers can be added without modifying the game engine code.

#### Acceptance Criteria

1. THE Power_Engine SHALL load Power_Definitions from external JSON data files at game startup.
2. THE Power_Engine SHALL validate each Power_Definition for required fields: name, category, timing_window, target_rules, eligibility_rules, effect, duration, usage_limit, and reveal_behavior. THE Power_Engine SHALL verify that category is one of Attack, Defense, Movement, Control, or Utility, and timing_window is one of before_roll, after_roll, or instead_of_move.
3. IF a Power_Definition is missing required fields or contains values outside defined enumerations, THEN THE Power_Engine SHALL reject that definition and log an error indicating the field name and the reason for rejection.
4. IF the Power_Definition data file is missing or unreadable at startup, THEN THE Power_Engine SHALL prevent the game session from starting and display an error indicating the file could not be loaded.
5. IF all Power_Definitions in the data file are invalid, THEN THE Power_Engine SHALL prevent the game session from starting and display an error indicating no valid powers are available.
6. THE Power_Engine SHALL support addition and removal of Power_Definitions without requiring changes to the Game_Engine source code, supporting at least 50 simultaneous Power_Definitions.
7. THE Power_Engine SHALL parse Power_Definitions into executable runtime objects that the Game_Engine can query during Turns.

### Requirement 9: Power Activation and Timing

**User Story:** As a player, I want to activate my secret power at the correct moment during my turn, so that I can surprise my opponents strategically.

#### Acceptance Criteria

1. WHILE the Turn is in the before_roll phase, THE Power_Engine SHALL allow activation of powers with Timing_Window set to before_roll.
2. WHILE the Turn is in the after_roll phase, THE Power_Engine SHALL allow activation of powers with Timing_Window set to after_roll.
3. WHILE the Turn is in the movement phase, THE Power_Engine SHALL allow activation of powers with Timing_Window set to instead_of_move.
4. IF a Player requests activation of a power outside its designated Timing_Window, THEN THE Power_Engine SHALL deny activation and display a message indicating the power is not available in the current phase.
5. WHEN a Player requests power activation, THE Power_Engine SHALL verify that the power has not been previously consumed and that the Player has not already activated a power during the current Turn, then evaluate the Eligibility_Condition for that power against the current game state.
6. IF the Eligibility_Condition is not met, THEN THE Power_Engine SHALL deny activation and display a message indicating which condition is not satisfied.
7. IF a Player has already activated a power during the current Turn, THEN THE Power_Engine SHALL prevent any further power activation attempts for that Turn and display the remaining powers as unavailable.
8. WHILE a Timing_Window is active and the Player has not yet activated a power this Turn, THE Power_Engine SHALL allow the Player to decline power activation and proceed to the next phase without penalty.

### Requirement 10: Power Effect Resolution

**User Story:** As a player, I want my activated power to take effect on the game, so that the superpower mechanic changes the board state.

#### Acceptance Criteria

1. WHEN a power is activated and eligibility is confirmed, THE Power_Engine SHALL execute the power's defined effect on the current game state.
2. WHEN a power effect modifies Piece positions, THE Game_Engine SHALL validate the resulting positions against Board constraints (no Piece beyond Final_Home, Home_Lane exclusivity, and safe cell rules).
3. IF a power effect produces a Piece position that violates Board constraints, THEN THE Power_Engine SHALL reject the effect, leave the game state unchanged, and inform the Player that the power activation failed.
4. WHEN a power with a duration greater than 0 turns is activated, THE Power_Engine SHALL track the remaining duration in whole Turns, decrement the counter at the end of the owning Player's Turn, and remove the effect when the counter reaches 0.
5. THE Power_Engine SHALL mark the activated power as consumed and prevent the same Player from using that power again in the match.

### Requirement 11: Power Reveal System

**User Story:** As a player, I want a dramatic reveal when an opponent uses their power, so that the hidden-power mechanic feels exciting and impactful.

#### Acceptance Criteria

1. WHEN a power is activated, THE Power_Engine SHALL trigger a Reveal_Event before applying the power's effect to the game state.
2. WHEN a Reveal_Event is triggered, THE Game_Engine SHALL pause gameplay, highlight the activating Player's Piece, display the power's name and icon in a centered overlay, play a reveal animation lasting between 2 and 4 seconds, and then resume gameplay.
3. WHILE a Reveal_Event is in progress, THE Game_Engine SHALL block all player input until the reveal sequence completes and gameplay resumes.
4. WHEN a Reveal_Event completes, THE Game_Engine SHALL display the revealed power's name and icon in the activating Player's info panel, visible to all Players for the remainder of the match.
5. THE Power_Engine SHALL keep the Player's second (unused) power hidden after the first power is revealed.

### Requirement 12: Power Eligibility Enforcement

**User Story:** As a player, I want the game to prevent me from using a power when its conditions aren't met, so that powers remain balanced and fair.

#### Acceptance Criteria

1. WHEN a Player has a power with an unsatisfied Eligibility_Condition, THE Power_Engine SHALL display that power as unavailable in the player's power UI, visually distinct from powers whose conditions are currently satisfied.
2. WHEN a new Timing_Window begins within a Turn, THE Power_Engine SHALL re-evaluate all Eligibility_Conditions for the active Player's powers and update their availability status.
3. IF no game state reachable through normal play (remaining opponent Pieces, remaining moves, Board positions) can satisfy a power's Eligibility_Condition, THEN THE Power_Engine SHALL mark that power as permanently unusable and display it in a visually distinct state from temporarily unavailable powers.
4. THE Power_Engine SHALL evaluate eligibility based solely on the rules defined in the Power_Definition, without conditional branches specific to any individual power name.
5. WHEN a power is marked as permanently unusable, THE Power_Engine SHALL retain that status for the remainder of the match without further re-evaluation of that power's Eligibility_Condition.

### Requirement 13: Initial Power Pool

**User Story:** As a player, I want a balanced set of starting powers to choose from, so that meaningful strategic decisions exist from the first match.

#### Acceptance Criteria

1. THE Power_Engine SHALL include the following 8 powers in the initial pool: Teleport (Movement), Shield (Defense), Magnet (Attack), Double_Move (Movement), Blast (Attack), Ghost (Defense), Dice_Swap (Utility), and Reverse (Control).
2. THE Power_Engine SHALL assign each initial power to exactly one Power_Category from the set: Attack, Defense, Movement, Control, Utility.
3. THE Power_Engine SHALL define Eligibility_Conditions for each initial power as follows: Teleport requires the activating Player to have at least one Piece on the Board path that is not in the Home_Lane; Shield requires the activating Player to have at least one Piece that is not in Final_Home; Magnet requires at least one opponent Piece on the Board path; Double_Move requires the activating Player to have at least one Piece on the Board path; Blast requires at least one opponent Piece on the Board path (not in a Home_Lane); Ghost requires the activating Player to have at least one Piece on the Board path that is not in Final_Home; Dice_Swap requires the active Player's dice result to have already been rolled in the current Turn; Reverse requires at least one opponent Piece on the Board path within 5 cells ahead or behind any of the activating Player's Pieces.
4. THE Power_Engine SHALL assign Timing_Windows for each initial power: Teleport (instead_of_move), Shield (before_roll), Magnet (after_roll), Double_Move (after_roll), Blast (after_roll), Ghost (before_roll), Dice_Swap (after_roll), Reverse (instead_of_move).
5. THE Power_Engine SHALL define the effect of each initial power as follows: Teleport moves the selected Piece to any unoccupied safe cell on the Board path that is not in a Home_Lane; Shield protects the selected Piece from Capture for 2 Turns; Magnet pulls the closest opponent Piece toward the activating Player's selected Piece by up to 3 cells along the Board path; Double_Move moves the selected Piece forward by the dice value a second time; Blast sends one opponent Piece that is on the Board path back to the opponent's Starting_Area; Ghost makes the selected Piece immune to Capture for 3 Turns but that Piece cannot Capture opponent Pieces during Ghost's duration; Dice_Swap replaces the current dice result with a new uniformly random result between 1 and 6 inclusive; Reverse moves one opponent Piece backward by up to 5 cells along the Board path.
6. THE Power_Engine SHALL define target selection for each initial power as follows: Teleport targets one of the activating Player's own Pieces; Shield targets one of the activating Player's own Pieces; Magnet targets one of the activating Player's own Pieces (pulls the closest opponent toward it); Double_Move targets one of the activating Player's own Pieces; Blast targets one opponent Piece on the Board path; Ghost targets one of the activating Player's own Pieces; Dice_Swap targets no Piece (applies to the dice result); Reverse targets one opponent Piece on the Board path within 5 cells of any of the activating Player's Pieces.
7. THE Power_Engine SHALL set the usage_limit for each initial power to 1 (single use per match per Player).

### Requirement 14: Power Category Balance Rule

**User Story:** As a player, I want to be required to choose powers from different categories, so that no single strategy dominates and variety is encouraged.

#### Acceptance Criteria

1. THE Power_Engine SHALL enforce that each Player's two selected powers belong to two different Power_Categories.
2. THE Power_Engine SHALL present available powers grouped by Power_Category during selection, showing all powers in the pool regardless of other Players' selections.
3. WHEN a Player selects a power from one Power_Category, THE Power_Engine SHALL disable all other powers in that same category for that Player's second selection while keeping powers in other categories enabled.
4. IF a Player deselects their first chosen power before confirming, THEN THE Power_Engine SHALL re-enable all powers in the previously disabled category.

### Requirement 15: Visual Presentation and Animations

**User Story:** As a player, I want smooth 2D visuals and animations, so that the game feels polished and enjoyable.

#### Acceptance Criteria

1. THE Game_Engine SHALL render the Board, Pieces, and UI elements using 2D rendering via LibGDX.
2. THE Game_Engine SHALL animate dice rolls (tumble animation lasting 500–1000 milliseconds), Piece movements (sliding cell-by-cell at a rate of 100–200 milliseconds per cell), Captures (opponent Piece moving back to Starting_Area within 400–800 milliseconds), and Reveal_Events using easing interpolation with no instantaneous position jumps between frames.
3. WHEN a Reveal_Event occurs, THE Game_Engine SHALL display a visual overlay with the power name, icon, and category for a minimum of 2 seconds and a maximum of 4 seconds before applying the effect.
4. THE Game_Engine SHALL maintain a frame rate of at least 30 frames per second during animations on Desktop (Windows) and Android devices as defined in Requirement 17.
5. WHILE running on Android, THE Game_Engine SHALL render interactive UI elements with a minimum touch target size of 48 × 48 density-independent pixels and text at a minimum size of 14 density-independent pixels.

### Requirement 16: Pass-and-Play Multiplayer

**User Story:** As a player, I want to play with friends on the same device by passing it between turns, so that no network connection is needed.

#### Acceptance Criteria

1. THE Game_Engine SHALL operate in Pass_And_Play mode where all Players share a single device.
2. WHEN a Turn ends, THE Game_Engine SHALL display a turn transition screen indicating the next Player's color that requires explicit player input (tap or click) to dismiss before accepting gameplay input.
3. WHILE a Player is taking a Turn, THE Game_Engine SHALL display that Player's powers as generic labels ("Power 1", "Power 2") with availability indicators (available, unavailable, or consumed), without revealing power names or icons to observers.
4. THE turn transition screen SHALL NOT display any power information or game state belonging to the previous Player.
5. THE Game_Engine SHALL not transmit any game data over a network connection.

### Requirement 17: Platform Targets

**User Story:** As a developer, I want the game to build for Desktop and Android, so that I can test on PC and distribute as an APK.

#### Acceptance Criteria

1. THE Game_Engine SHALL compile and run on Desktop (Windows) using LibGDX desktop backend with Java 17 via the `gradlew desktop:run` command completing without errors.
2. THE Game_Engine SHALL compile and package as an Android APK using LibGDX Android backend targeting a minimum Android API level of 21 (Android 5.0) via the `gradlew android:assembleDebug` command producing a valid APK file.
3. THE Game_Engine SHALL use Gradle as the build system with separate modules: core (shared game logic), desktop (desktop launcher), and android (android launcher), where all Game_Engine and Power_Engine logic resides exclusively in the core module.
4. THE Game_Engine SHALL abstract input handling through a unified input interface in the core module that maps mouse clicks (Desktop) and touch taps (Android) to identical game actions, requiring no platform-specific branching in game logic code.
5. IF a Gradle build for either platform fails due to compilation errors, THEN THE Game_Engine build system SHALL produce error output identifying the source file and line number of the failure.

### Requirement 18: Power Definition Parsing and Validation

**User Story:** As a developer, I want the power definition parser to correctly load and validate power data files, so that I can trust that power configurations are well-formed.

#### Acceptance Criteria

1. THE Power_Engine SHALL parse Power_Definition files from JSON format.
2. WHEN a Power_Definition file is parsed successfully, THE Power_Engine SHALL produce an in-memory Power_Definition object with all field values matching the source file (name, category, timing_window, target_rules, eligibility_rules, effect, duration, usage_limit, and reveal_behavior).
3. THE Power_Engine SHALL satisfy the round-trip property: for any valid Power_Definition object, serializing it to JSON and parsing the result back SHALL produce an object with identical field values to the original.
4. IF a Power_Definition file contains JSON syntax errors, THEN THE Power_Engine SHALL return a parse error that includes the field path or line location where parsing failed and a reason describing why it is invalid.
5. IF a Power_Definition file contains a valid JSON structure but has missing required fields or field values outside allowed ranges (invalid Power_Category, invalid Timing_Window, or negative usage_limit), THEN THE Power_Engine SHALL return a validation error that identifies the offending field name and the constraint that was violated.
6. IF a Power_Definition file cannot be found or cannot be read, THEN THE Power_Engine SHALL return an error indicating the file path that could not be loaded.
