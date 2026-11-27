## Diagram
```mermaid
classDiagram

GameStatus --* Maze : owns
GameStatus --* Player : owns
GameStatus --* Guard : owns
GameStatus --* PowerUp : owns
GameStatus --* AssignmentSet : owns
Maze --* Cell : owns
Maze ..> Direction : uses
Cell ..> Direction : uses
Actor --* CoordinateXY : owns
Player --|> Actor : extends
Guard --|> Actor : extends
Player --* Backpack : owns
Player --o PowerUp : has
Backpack --o PowerUp : has
PowerUp --* CoordinateXY : owns
PowerUp --> PowerType : type
PowerUp --> UseMode : mode
PowerUp --> PowerStatus : status
AssignmentSet --* Assignment : owns
Assignment --* CoordinateXY : owns
Assignment --> Difficulty : difficulty
Assignment --> AssignmentStatus : status
LinkedListStack ..|> Stack : implements
LinkedListStack --* Node : owns


class GameStatus {
-List~Maze~ mazes
-Maze currentMaze
-Player player
-List~Guard~ guards
-List~PowerUp~ powerUps
-List~AssignmentSet~ assignmentSets
-int nextId
+takeNextId() int
+addMaze(maze: Maze) void
+removeMaze(name: String) void
+switchToMaze(name: String, playerStart: CoordinateXY) void
+addPlayer(player: Player) void
+removePlayer() void
+movePlayer(direction: Direction) void
+placePlayer(position: CoordinateXY) void
+isPlayerOnExit() boolean
+addGuard(guard: Guard) void
+removeGuard(id: int) void
+removeAllGuards() void
+moveGuard(id: int, direction: Direction) void
+addPowerUp(powerUp: PowerUp) void
+removePowerUp(id: int) void
+removeAllPowerUps() void
+givePowerUpToPlayer(id: int) void
+addAssignmentSet(set: AssignmentSet) void
+removeAssignmentSet(name: String) void
+addAssignment(setName: String, assignment: Assignment) void
+removeAssignment(setName: String, assignmentName: String) void
+removeAllAssignmentsInSet(setName: String) void
+countCollectedAssignments() int
+hasEnoughAssignmentsToExit() boolean
+isCellFree(position: CoordinateXY) boolean
}
note for GameStatus "Class invariants:
    * mazes != null && guards != null && powerUps != null && assignmentSets != null
    * noNulls(mazes) && noNulls(guards) && noNulls(powerUps) && noNulls(assignmentSets)
    * allDistinct(mazes.names) && allDistinct(guards.ids) && allDistinct(powerUps.ids) && allDistinct(assignmentSets.names)
    * currentMaze == null || mazes.contains(currentMaze)
    * currentMaze != null || (player == null && guards.isEmpty() && powerUps.isEmpty() && assignmentSets.isEmpty())
    * currentMaze == null || ((player == null || currentMaze.isInside(player.position)) && allInside(guards) && allInside(powerUps) && allInside(assignmentsOnMap()))
    * allHaveStatus(powerUps, ON_MAP)
    * nextId >= 1 && allLessThan(guards.ids, nextId) && allLessThan(powerUps.ids, nextId)"

class Maze {
-String name
-int seed
-int height
-int width
-Cell[][] cells
-CoordinateXY exit
+isInside(position: CoordinateXY) boolean
+getCell(position: CoordinateXY) Cell
+getExitPosition() CoordinateXY
+isExit(position: CoordinateXY) boolean
+hasNeighbour(position: CoordinateXY, direction: Direction) boolean
+canMove(position: CoordinateXY, direction: Direction) boolean
+neighbour(position: CoordinateXY, direction: Direction) CoordinateXY
+reachableNeighbours(position: CoordinateXY) List~CoordinateXY~
+setWall(position: CoordinateXY, direction: Direction, closed: boolean) void
+setAllInteriorWalls(closed: boolean) void
+moveExit(newExit: CoordinateXY) void
}
note for Maze "Class invariants:
    * name != null && !name.isBlank()
    * seed >= 0 && height > 0 && width > 0
    * cells != null && isRectangular(cells, height, width)
    * exit != null && isInside(exit)
    * borderIsClosed(cells)
    * sharedWallsMatch(cells)"

class Cell {
-boolean wallUp
-boolean wallDown
-boolean wallLeft
-boolean wallRight
+hasWall(direction: Direction) boolean
~setWall(direction: Direction, closed: boolean) void
+countWalls() int
}
note for Cell "Class invariants:
    * 0 <= countWalls() <= 4"

class Direction {
<<enumeration>>
UP
DOWN
LEFT
RIGHT
+opposite() Direction
}

class Actor {
<<abstract>>
-CoordinateXY position
-int health
+moveTo(newPosition: CoordinateXY) void
+takeDamage(amount: int) void
+heal(amount: int) void
+isDefeated() boolean
}
note for Actor "Class invariants:
    * position != null
    * health >= 0 && health <= 100"

class Player {
-String name
-Backpack backpack
-int points
-List~PowerUp~ activePowers
+addPoints(amount: int) void
+collectPower(power: PowerUp) void
+storePower(power: PowerUp) void
+useStoredPower(type: PowerType) void
+applyPower(power: PowerUp) void
+hasActivePower(type: PowerType) boolean
+endTurn() void
}
note for Player "Class invariants:
    * name != null && !name.isBlank()
    * backpack != null
    * points >= 0
    * activePowers != null && noNulls(activePowers)
    * allHaveStatus(activePowers, ACTIVE)"

class Guard {
-int id
-int damage
+attack(target: Player) void
+builder()$ Builder
}
note for Guard "Class invariants:
    * id >= 1
    * damage >= 1 && damage <= 100"

class PowerUp {
-int id
-CoordinateXY position
-PowerType type
-UseMode mode
-PowerStatus status
-int amount
-int duration
+store() void
+activate() void
+canBeActivated() boolean
+consumeTurn() void
+isExpired() boolean
+builder()$ Builder
}
note for PowerUp "Class invariants:
    * id >= 1
    * type != null && mode != null && status != null
    * amount >= 1
    * duration >= 0
    * status == ACTIVE || duration >= 1
    * (status == ON_MAP) == (position != null)
    * mode != INSTANT || status != STORED"

class PowerType {
<<enumeration>>
SPEED
HEAL
INVISIBILITY
}

class UseMode {
<<enumeration>>
INSTANT
COLLECTIBLE
}

class PowerStatus {
<<enumeration>>
ON_MAP
STORED
ACTIVE
}

class Backpack {
-List~PowerUp~ powers
+addPower(power: PowerUp) void
+hasPower(type: PowerType) boolean
+countPowers(type: PowerType) int
+usePower(type: PowerType) PowerUp
}
note for Backpack "Class invariants:
    * powers != null && noNulls(powers)
    * allHaveStatus(powers, STORED)"

class AssignmentSet {
-String name
-List~Assignment~ assignments
+addAssignment(assignment: Assignment) void
+hasAssignment(name: String) boolean
+removeAssignment(name: String) void
+removeAllAssignments() void
+countCollected() int
+isCompleted() boolean
}
note for AssignmentSet "Class invariants:
    * name != null && !name.isBlank()
    * assignments != null && noNulls(assignments)
    * allDistinct(assignments.names)"

class Assignment {
-String name
-String description
-Difficulty difficulty
-AssignmentStatus status
-CoordinateXY position
+markCollected() void
+markCompleted() void
+isCollected() boolean
+builder()$ Builder
}
note for Assignment "Class invariants:
    * name != null && !name.isBlank()
    * description != null && !description.isBlank()
    * difficulty != null && status != null && position != null"

class Difficulty {
<<enumeration>>
EASY
MEDIUM
HARD
}

class AssignmentStatus {
<<enumeration>>
ON_MAP
COLLECTED
COMPLETED
}

class CoordinateXY {
<<record>>
-int x
-int y
+distanceTo(other: CoordinateXY) int
+isNextTo(other: CoordinateXY) boolean
}
note for CoordinateXY "Class invariants:
    * x >= 0 && y >= 0"

class Stack~T~ {
<<interface>>
+push(item: T) void
+pop() T
+peek() T
+size() int
+isEmpty() boolean
}
note for Stack "Official course interface, used without changes
    (package ca.umanitoba.cs.umbrist1.generics.stacks).
    pop and peek throw Stack.EmptyStackException when the stack is empty"

class LinkedListStack~T~ {
-Node~T~ top
-int size
+push(item: T) void
+pop() T
+peek() T
+size() int
+isEmpty() boolean
}
note for LinkedListStack "Class invariants:
    * size >= 0
    * size == countNodes(top)
    * (top == null) == (size == 0)
    * isAcyclic(top)
    * noNullItems(top)"

class Node~T~ {
-T item
-Node~T~ next
}
note for Node "Private static inner class of LinkedListStack
    Class invariants:
    * item != null"
```
