---
title: University Escape
author: Mateo Villan villanm1@myumanitoba.ca
date: Fall 2026
---

# University Escape

University Escape is a console game where a student has to escape a maze (the university) while collecting the assignments that the wind blew around. Guards walk through the maze and try to catch the student.

## How to run

You need **JDK 25** and **Maven**, IntelliJ already brings both. From the folder that has 'pom.xml' run 'mvn compile exec:exec'. The exec plugin in 'pom.xml' already starts 'UI.Main' with '-ea', so the assertions (postconditions) are on.

In **IntelliJ** open the project and run 'src/main/java/UI/Main.java'. To turn on the assertions add '-ea' in 'Run > Edit Configurations > VM options'.

When the game starts type 'help' to see the commands and 'exit' to close it. Typing 'cancel' in any question goes back to the menu.

## How to play

First create a maze with 'addmaze', it can be **random** or **empty**, the height and width go from 1 to 10 and the seed is 0 or more. I recommend at least two mazes, with only one the player escapes back into the same maze. The first maze you create is the one being played. Then put the player in it with 'addplayer'. After that create sets of assignments with 'addset' and add assignments to them with 'addassignment', each assignment is dropped in a random cell. You can also add guards with 'addguard' (damage and health from 1 to 100) and power-ups with 'additem'.

Positions are asked as **x** (the column, from left to right) and **y** (the row, from top to bottom), so '(0, 0)' is the top-left corner. Moving 'w' goes up (y - 1) and 's' goes down (y + 1).

To play move with 'move' or the shortcuts 'w', 'a', 's', 'd'. The command 'status' shows the player and the data of the maze, 'showmaze' opens a maze in a window and 'usepower' uses a power-up from the backpack. Everything you add can also be removed: 'removemaze', 'removeplayer', 'removeguard', 'removeallguards', 'removeitem', 'removeallitems', 'removeset', 'removeallinset' and 'removeassignment'. The command 'mazes' lists all the mazes.

The maze is only drawn in the window of 'showmaze', the console never prints its shape. The console shows the **data** of the maze instead (name, size, seed, exit and the position of the player, guards, items and assignments), for example in 'status' or before asking for a position. In the window the player is **blue**, guards are **red**, assignments **green**, power-ups **yellow** and the exit is the **light red** cell. If the computer can't open a window (no screen), 'showmaze' prints the data instead.

A short game looks like this: 'addmaze' (twice), 'addplayer', 'addset', 'addassignment' (a few times), maybe 'addguard' and 'additem', then 'showmaze' to see the maze and 'w', 'a', 's', 'd' to walk to the assignments and then to the exit.

## Game rules

The game description lets us decide a lot of things ("you can decide..."), these are our decisions. Most of them are in 'logicGame/GameController', the rule of half of the assignments is in 'GameStatus' and how a power-up is stored, activated and runs out is in 'Player' and 'PowerUp'.

**Turns.** There is only one person playing, the guards are moved by the game. In a turn the player makes its moves first, that is 1 move plus 1 for each active SPEED. When the moves run out the guards play by themselves and a new turn starts, so without power-ups every step of the player is one step of every guard. Using a stored power-up doesn't cost a move, and the other commands (add, remove, show...) are not part of a turn, the game waits between commands.

**Guards.** A guard that is 5 cells or closer to the player (counting steps, without walls) chases it with the path finding, the others move to a random open side. The player is **caught** when a guard is in the same cell, or next to it with no wall in the middle. The guard then hits the player with its damage and rests 2 turns (no moving, no attacking) so the player can run away. If the health of the player gets to 0 it goes back to its start cell with full health and keeps everything it collected. Guards don't pick up anything.

**Power-ups.** There are three types and each one can be **instant** (it works when the player steps on it) or **collectible** (it goes to the backpack and you use it later with 'usepower'). 'HEAL' gives 30 health once. 'SPEED' gives 1 extra move per turn for 3 turns. 'INVISIBILITY' makes the guards stop chasing and attacking the player for 3 turns.

**Assignments and points.** Collecting an assignment gives 10 points if it is EASY, 20 if MEDIUM and 30 if HARD. When all the assignments of a set are collected the player gets 50 more points and full health. The exit only lets the player out with **at least half** of all the assignments, from any set, so if there are no assignments the exit is open. Escaping gives 100 points, marks the collected assignments as completed and moves the player to the next maze (after the last one it goes back to the first). The new maze starts empty, the guards, items and sets of the old maze are removed, and the player keeps its health, points and backpack. The game never ends by itself, the player closes it with 'exit'.

**Mazes and paths.** A **random** maze has corridors made from the seed (same seed = same maze) plus some extra openings so there is more than one way to the exit. An **empty** maze is one big room. The exit is always the bottom-right corner and the player enters a new maze at (0, 0). Every time something is added to the map we use the path finding to be sure the player can reach it, guards, items and assignments need a path to the player and the player needs a path to the exit. The path finding is a depth first search, so the path it finds is always valid but not always the shortest, that is why a guard sometimes takes a longer way to the player. Guards and items share the same id counter so ids never repeat.

## Changes (Phase 2, Part 2)

* EXCEPTIONS: New package `exceptions` with our own exceptions, all of them are inside `GameException` and each one has an error message that says what went wrong and how to fix it. They are checked so the UI has to handle them
* DOMAIN MODEL/LOGIC: `GameStatus` is implemented and holds the current match, every object of the game lives there. The logic only keeps the turn data (moves left, resting guards and the start cell of the player)
* DOMAIN MODEL/LOGIC: Cells were implemented instead of walls because it was easier, each cell knows its 4 walls using the `Direction` enum, and `Maze` got the methods to open and close walls
* DOMAIN MODEL: `numberOfTasks` was removed, now we have `countAllAssignments`, `countCollectedAssignments` and `hasEnoughAssignmentsToExit`
* DOMAIN MODEL: `GameStatus.removeMaze` was fixed because it removed guards while looping the same list, and `placePlayer` was added to send a defeated player back to its start
* LOGIC: `MazeGenerator` was moved from domain to logic and generates the maze with a DFS algorithm. It starts at (0,0), chooses a random neighbour that was not visited, opens the wall between them and pushes it to the stack. When there are no neighbours left it pops and goes back, until the stack is empty. After that it opens some extra walls so there is more than one way to the exit
* LOGIC: `Phatfinder` implemented using a backtracking algorithm with our stack, as the path finding document asks
* LOGIC: Guards rest 2 turns after attacking, without this a guard next to the player caught it every turn
* UML/LOGIC: `Guard`, `PowerUp` and `Assignment` have a static nested `Builder` (builder pattern) because they take several values of the same type that are easy to mix up, and `MazeBuilder` builds the mazes using the generator. The builders only collect values, the constructors still check every precondition and the class invariant
* `Stack` is now the official course interface (`ca.umanitoba.cs.umbrist1.generics.stacks.Stack`) and `LinkedListStack` implements it
* UI: `UniversityMazeUI` was rewritten to follow the flow diagram. `Show maze` now opens an extra window that draws the maze and the elements inside using Jframe and swing, the console only prints the data of the maze
* FLOW DIAGRAM: New flow **Use power**, because collectible power-ups had no way to be used
* **In general** I made a lot of changes inside the classes to make the game playable and correct, and I added several methods to make the program more robust and easier to extend in the future

## Packages

'domain' is the domain model, see [DomainModel.md](DomainModel.md). 'ca.umanitoba.cs.umbrist1.generics.stacks' has the official 'Stack' interface. 'logicGame' has the game logic ('GameController', 'PathFinder', 'MazeGenerator' and 'MazeBuilder'). 'exceptions' has 'GameException' with the errors the logic sends to the UI. 'UI' has the console ('UniversityMazeUI') and the window that draws the maze ('MazeWindow'). The flows of interaction are in [FlowDiagram.md](FlowDiagram.md).

## Resources

For the diagrams we used the Mermaid documentation <https://mermaid.js.org/syntax/classDiagram.html>, and for the preconditions the Guava wiki <https://github.com/google/guava/wiki/PreconditionsExplained>, plus the class material and slides.

To draw the maze in a window we followed the Oracle tutorial **Performing Custom Painting** <https://docs.oracle.com/javase/tutorial/uiswing/painting/index.html>, that explains how to draw by overriding 'paintComponent' of a 'JPanel' inside a 'JFrame', and the 'JFrame' documentation <https://docs.oracle.com/en/java/javase/25/docs/api/java.desktop/javax/swing/JFrame.html>.

For the maze generator I saw two videos from the coding train channel https://youtu.be/D8UgRyRnvXU?si=f6bfZ98R5vGVve9M, as well extra research in google and github repositories