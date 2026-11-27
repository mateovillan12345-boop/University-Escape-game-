# Flow Diagram 
```mermaid
flowchart TD
    subgraph ADDMAZE["Add maze"]
        enterMazeName[["Enter maze name"]]
        checkMazeName{"Checking name and seed"}
        checkMazeExists{"Checking existing maze"}
        enterMazeParams["Enter maze parameters"]
        checkMazeFields{"Checking height and width"}
        chooseMazeOption["Choose maze option"]
        checkMazeOption{"Checking option"}
        generatingMaze{"Generating maze"}
        previewMaze["Preview maze"]
        addMaze[["Add maze"]]
        cancelMaze[["Return"]]

        enterMazeName=="Maze name + seed"==>checkMazeName
        checkMazeName-."Empty name or negative seed".->enterMazeName
        checkMazeName-."Name + seed ok".->checkMazeExists
        checkMazeExists-."Maze already exists".->enterMazeName
        checkMazeExists-."Name available".->enterMazeParams
        enterMazeParams=="Height + width"==>checkMazeFields
        checkMazeFields-."Height or width not positive".->enterMazeParams
        checkMazeFields-."Fields ok".->chooseMazeOption
        chooseMazeOption=="Random or empty maze"==>checkMazeOption
        checkMazeOption-."Invalid option".->chooseMazeOption
        checkMazeOption-."Option ok".->generatingMaze
        generatingMaze-."Building cells, border and exit".->previewMaze
        previewMaze=="Confirm"==>addMaze
        previewMaze=="Cancel"==>cancelMaze
    end

    subgraph REMOVEMAZE["Remove maze"]
        enterRemoveMazeName[["Enter maze name"]]
        findRemoveMaze{"Finding maze"}
        confirmRemoveMaze["Confirm deletion"]
        removingMaze{"Removing maze"}
        removeMaze[["Remove maze"]]
        cancelRemoveMaze[["Return"]]

        enterRemoveMazeName=="Maze name"==>findRemoveMaze
        findRemoveMaze-."Maze does not exist".->enterRemoveMazeName
        findRemoveMaze-."Maze found".->confirmRemoveMaze
        confirmRemoveMaze=="Yes"==>removingMaze
        confirmRemoveMaze=="No"==>cancelRemoveMaze
        removingMaze-."Deleting data".->removeMaze
    end

    subgraph SHOWMAZE["Show maze"]
        enterShowMazeName[["Enter maze name"]]
        findShowMaze{"Finding maze"}
        printingMaze{"Printing maze"}
        showMaze[["Show maze"]]

        enterShowMazeName=="Maze name"==>findShowMaze
        findShowMaze-."Maze does not exist".->enterShowMazeName
        findShowMaze-."Maze found".->printingMaze
        printingMaze-."Displaying maze".->showMaze
    end

    subgraph ADDPLAYER["Add player"]
        enterPlayerName[["Enter player name"]]
        checkPlayerName{"Checking name"}
        enterPlayerPosition["Enter player position"]
        checkPlayerPosition{"Checking position"}
        viewPlayer["Player info"]
        creatingPlayer{"Creating player"}
        addPlayer[["Add player"]]
        cancelPlayer[["Return"]]

        enterPlayerName=="Name"==>checkPlayerName
        checkPlayerName-."Empty name".->enterPlayerName
        checkPlayerName-."A player already exists".->cancelPlayer
        checkPlayerName-."Name ok".->enterPlayerPosition
        enterPlayerPosition=="Coordinates"==>checkPlayerPosition
        checkPlayerPosition-."Invalid position".->enterPlayerPosition
        checkPlayerPosition-."Position ok".->viewPlayer
        viewPlayer=="Confirm"==>creatingPlayer
        viewPlayer=="Cancel"==>cancelPlayer
        creatingPlayer-."Setting default health, points and backpack".->addPlayer
    end

    subgraph REMOVEPLAYER["Remove player"]
        confirmRemove["Confirm deletion"]
        removingPlayer{"Removing player"}
        removePlayer[["Remove player"]]
        cancelRemove[["Return"]]

        confirmRemove=="Yes"==>removingPlayer
        confirmRemove=="No"==>cancelRemove
        removingPlayer-."Deleting player".->removePlayer
    end

    subgraph MOVEPLAYER["Move player"]
        enterDirection[["Enter movement direction"]]
        checkDirection{"Checking direction"}
        checkWall{"Checking wall"}
        movingPlayer{"Moving player"}
        newPosition[["Move player"]]

        enterDirection=="Up, down, left or right"==>checkDirection
        checkDirection-."Invalid direction".->enterDirection
        checkDirection-."Direction ok".->checkWall
        checkWall-."Wall in that direction".->enterDirection
        checkWall-."Side is open".->movingPlayer
        movingPlayer-."Picking up items/assignments, checking exit, guards turn".->newPosition
    end

    subgraph USEPOWER["Use power"]
        enterPowerType[["Choose stored power type"]]
        checkPowerType{"Checking power type"}
        checkBackpack{"Checking backpack"}
        activatingPower{"Activating power"}
        usePower[["Use power"]]

        enterPowerType=="Speed, Heal or Invisibility"==>checkPowerType
        checkPowerType-."Choose proper power type".->enterPowerType
        checkPowerType-."Power type ok".->checkBackpack
        checkBackpack-."No power of that type stored".->enterPowerType
        checkBackpack-."Power found".->activatingPower
        activatingPower-."Taking it out of the backpack and starting its effect".->usePower
    end

    subgraph ADDGUARD["Add guard"]
        guardPosition[["Enter guard position"]]
        checkPosition{"Checking position"}
        checkGuardPath{"Checking possibles path to player"}
        guardDamage["Enter guard damage"]
        checkDamage{"Checking damage"}
        guardHealth["Enter guard health"]
        checkHealth{"Checking health"}
        viewGuard["Guard info"]
        creatingGuard{"Creating guard"}
        addGuard[["Add guard"]]
        cancelGuard[["Return"]]

        guardPosition=="Initial position"==>checkPosition
        checkPosition-."Invalid position".->guardPosition
        checkPosition-."Position ok".->checkGuardPath
        checkGuardPath-."No path to player".->guardPosition
        checkGuardPath-."Path found".->guardDamage
        guardDamage=="Damage"==>checkDamage
        checkDamage-."Damage not between 1 and 100".->guardDamage
        checkDamage-."Damage ok".->guardHealth
        guardHealth=="Health"==>checkHealth
        checkHealth-."Health not between 1 and 100".->guardHealth
        checkHealth-."Health ok".->viewGuard
        viewGuard=="Confirm"==>creatingGuard
        viewGuard=="Cancel"==>cancelGuard
        creatingGuard-."Assigning next ID".->addGuard
    end

    subgraph REMOVEGUARD["Remove guard"]
        enterID[["Enter guard ID"]]
        checkGuardID{"Checking ID"}
        findGuard{"Finding guard"}
        confirmRemoveGuard["Confirm deletion"]
        removingGuard{"Removing guard"}
        removeGuard[["Remove guard"]]
        cancelRemoveGuard[["Return"]]

        enterID=="ID"==>checkGuardID
        checkGuardID-."ID is not a positive number".->enterID
        checkGuardID-."ID ok".->findGuard
        findGuard-."Guard does not exist".->enterID
        findGuard-."Guard found".->confirmRemoveGuard
        confirmRemoveGuard=="Yes"==>removingGuard
        confirmRemoveGuard=="No"==>cancelRemoveGuard
        removingGuard-."Deleting guard".->removeGuard
    end

    subgraph REMOVEALLGUARDS["Remove all guards"]
        confirmRemoveAll["Confirm deletion of all guards"]
        removingAllGuards{"Removing guards"}
        removeAllGuards[["Remove all guards"]]
        cancelRemoveAll[["Return"]]

        confirmRemoveAll=="Yes"==>removingAllGuards
        confirmRemoveAll=="No"==>cancelRemoveAll
        removingAllGuards-."Deleting all guards".->removeAllGuards
    end

    subgraph ADDITEM["Add item"]
        itemPosition[["Enter item position"]]
        checkItemPosition{"Checking position"}
        checkItemPath{"Checking possibles path to player"}
        itemType["Choose power type"]
        checkItemType{"Checking power type"}
        itemMode["Choose use mode"]
        checkItemMode{"Checking use mode"}
        viewItem["Item info"]
        creatingItem{"Creating item"}
        addItem[["Add item"]]
        cancelItem[["Return"]]

        itemPosition=="Coordinates"==>checkItemPosition
        checkItemPosition-."Invalid position".->itemPosition
        checkItemPosition-."Position ok".->checkItemPath
        checkItemPath-."No path to player".->itemPosition
        checkItemPath-."Path found".->itemType
        itemType=="Speed, Heal or Invisibility"==>checkItemType
        checkItemType-."Choose proper power type".->itemType
        checkItemType-."Power type ok".->itemMode
        itemMode=="Instant or Collectible"==>checkItemMode
        checkItemMode-."Choose proper use mode".->itemMode
        checkItemMode-."Use mode ok".->viewItem
        viewItem=="Confirm"==>creatingItem
        viewItem=="Cancel"==>cancelItem
        creatingItem-."Assigning next ID and status on map".->addItem
    end

    subgraph REMOVEITEM["Remove item"]
        enterItemID[["Enter item ID"]]
        checkItemID{"Checking ID"}
        findItem{"Finding item"}
        confirmRemoveItem["Confirm deletion"]
        removingItem{"Removing item"}
        removeItem[["Remove item"]]
        cancelRemoveItem[["Return"]]

        enterItemID=="ID"==>checkItemID
        checkItemID-."ID is not a positive number".->enterItemID
        checkItemID-."ID ok".->findItem
        findItem-."Item does not exist".->enterItemID
        findItem-."Item found".->confirmRemoveItem
        confirmRemoveItem=="Yes"==>removingItem
        confirmRemoveItem=="No"==>cancelRemoveItem
        removingItem-."Deleting item".->removeItem
    end

    subgraph REMOVEALLITEMS["Remove all items"]
        confirmRemoveAllItems["Confirm deletion of all items"]
        removingAllItems{"Removing items"}
        removeAllItems[["Remove all items"]]
        cancelRemoveAllItems[["Return"]]

        confirmRemoveAllItems=="Yes"==>removingAllItems
        confirmRemoveAllItems=="No"==>cancelRemoveAllItems
        removingAllItems-."Deleting all items".->removeAllItems
    end

    subgraph ADDSET["Add set"]
        enterSetName[["Enter set name"]]
        checkSetName{"Checking name"}
        creatingSet{"Creating set"}
        addSet[["Add set"]]

        enterSetName=="Set name"==>checkSetName
        checkSetName-."Empty name".->enterSetName
        checkSetName-."Set already exists".->enterSetName
        checkSetName-."Name ok".->creatingSet
        creatingSet-."Creating empty set".->addSet
    end

    subgraph REMOVESET["Remove set"]
        enterRemoveSetName[["Enter set name"]]
        findSet{"Finding set"}
        confirmRemoveSet["Confirm deletion"]
        removingSet{"Removing set"}
        removeSet[["Remove set"]]
        cancelRemoveSet[["Return"]]

        enterRemoveSetName=="Set name"==>findSet
        findSet-."Set does not exist".->enterRemoveSetName
        findSet-."Set found".->confirmRemoveSet
        confirmRemoveSet=="Yes"==>removingSet
        confirmRemoveSet=="No"==>cancelRemoveSet
        removingSet-."Deleting set, its assignments and updating task count".->removeSet
    end

    subgraph REMOVEALLINSET["Remove all in set"]
        enterClearSetName[["Enter set name"]]
        findClearSet{"Finding set"}
        confirmClearSet["Confirm deletion of all assignments"]
        clearingSet{"Removing assignments"}
        removeAllInSet[["Remove all in set"]]
        cancelClearSet[["Return"]]

        enterClearSetName=="Set name"==>findClearSet
        findClearSet-."Set does not exist".->enterClearSetName
        findClearSet-."Set found".->confirmClearSet
        confirmClearSet=="Yes"==>clearingSet
        confirmClearSet=="No"==>cancelClearSet
        clearingSet-."Deleting assignments and updating task count".->removeAllInSet
    end

    subgraph ADDASSIGNMENT["Add assignment"]
        enterAssignSetName[["Enter set name"]]
        findAssignSet{"Finding set"}
        enterAssignmentName["Enter assignment name"]
        checkAssignmentName{"Checking name"}
        enterDescription["Enter description"]
        checkDescription{"Checking description"}
        chooseDifficulty["Choose difficulty"]
        checkDifficulty{"Checking difficulty"}
        viewAssignment["Assignment info"]
        creatingAssignment{"Creating assignment"}
        addAssignment[["Add assignment"]]
        cancelAssignment[["Return"]]

        enterAssignSetName=="Set name"==>findAssignSet
        findAssignSet-."Set does not exist".->enterAssignSetName
        findAssignSet-."Set found".->enterAssignmentName
        enterAssignmentName=="Assignment name"==>checkAssignmentName
        checkAssignmentName-."Empty name".->enterAssignmentName
        checkAssignmentName-."Assignment already exists in set".->enterAssignmentName
        checkAssignmentName-."Name ok".->enterDescription
        enterDescription=="Description"==>checkDescription
        checkDescription-."Empty description".->enterDescription
        checkDescription-."Description ok".->chooseDifficulty
        chooseDifficulty=="Easy, Medium or Hard"==>checkDifficulty
        checkDifficulty-."Choose proper difficulty".->chooseDifficulty
        checkDifficulty-."Difficulty ok".->viewAssignment
        viewAssignment=="Confirm"==>creatingAssignment
        viewAssignment=="Cancel"==>cancelAssignment
        creatingAssignment-."Placing in a random cell with a path to player and updating task count".->addAssignment
    end

    subgraph REMOVEASSIGNMENT["Remove assignment"]
        enterRemoveAssignSetName[["Enter set name"]]
        findRemoveAssignSet{"Finding set"}
        enterRemoveAssignmentName["Enter assignment name"]
        findAssignment{"Finding assignment"}
        confirmRemoveAssignment["Confirm deletion"]
        removingAssignment{"Removing assignment"}
        removeAssignment[["Remove assignment"]]
        cancelRemoveAssignment[["Return"]]

        enterRemoveAssignSetName=="Set name"==>findRemoveAssignSet
        findRemoveAssignSet-."Set does not exist".->enterRemoveAssignSetName
        findRemoveAssignSet-."Set found".->enterRemoveAssignmentName
        enterRemoveAssignmentName=="Assignment name"==>findAssignment
        findAssignment-."Assignment does not exist".->enterRemoveAssignmentName
        findAssignment-."Assignment found".->confirmRemoveAssignment
        confirmRemoveAssignment=="Yes"==>removingAssignment
        confirmRemoveAssignment=="No"==>cancelRemoveAssignment
        removingAssignment-."Deleting assignment and updating task count".->removeAssignment
    end
```