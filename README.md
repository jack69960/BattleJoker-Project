# Battle Joker (Version 3)

A multiplayer, server-authoritative version of Battle Joker.
Players join with a JavaFX client, all moves are sent to a central server,
and every client sees the same board in real time.

## Features

- **Server-authoritative**: card movement, merging and scoring all happen in
  `ServerEngine` on the server; the client only renders the board.
- **2 to 4 players per game**, each player makes **4 moves per turn**, then the
  turn passes to the next player.
- **First player may start early** (`Game > Start Game`) or wait; when 4 players
  have joined the game starts automatically.
- **Multiple concurrent games**: once a game has started, every new player gets
  a new game, so several games run at the same time on one server.
- **Turn indicator** on the client (`YOUR TURN - 3 moves left` / `Bob's turn`).
- **Per-game chat** at the bottom of the window.
- **Score report** when a game ends, plus a **top 10 historical scoreboard**
  (`Game > Top 10 Scores`), both served by the server.
- The winner of each game is stored in SQLite on the server.

## Requirements

| Part | Needs |
|---|---|
| Both | JDK 21 or newer (developed with JDK 26) |
| Client | JavaFX SDK 25 (`javafx.controls`, `javafx.fxml`) |
| Server | `lib/slf4j-api-1.7.36.jar`, `lib/sqlite-jdbc-3.45.2.0.jar` (included) |

The JavaFX SDK is **not** committed (it is about 114 MB). Download it from
<https://gluonhq.com/products/javafx/> and point IntelliJ at its `lib` folder.

## How to run

### Server

1. Open the `server` folder as an IntelliJ project.
2. Run `JokerServer`. It listens on TCP port **15556**.
3. The database is created automatically at `server/data/battleJoker.db`.

### Client

1. Open the `client` folder as an IntelliJ project.
2. Add the JavaFX SDK: *File > Project Structure > Libraries > + > Java* and
   select `javafx-sdk-25.x/lib`.
3. Add these VM options to the run configuration:

   ```
   --module-path "<path-to-javafx-sdk>/lib" --add-modules javafx.controls,javafx.fxml
   ```

4. Run `BattleJoker`, then enter your name, the server IP and the port.
5. Start the client several times to test with 2-4 players.

## Project layout

```
server/                 Battle Joker server
  src/JokerServer.java    accept loop, one thread per client, message handling
  src/Game.java           one game: board + players + turn
  src/GameManager.java    matchmaking, keeps all running games
  src/ServerEngine.java   board logic (move, merge, score, game over)
  src/Player.java         per-player state and all outgoing messages
  src/Database.java       SQLite access (scores table)
  lib/                    slf4j + sqlite-jdbc
  data/                   battleJoker.db

client/                 JavaFX client
  src/BattleJoker.java    startup: dialog -> connect -> game window
  src/Client.java         socket + message parsing
  src/GameEngine.java     local copy of the state, for display only
  src/GameWindow.java     rendering, key input, chat box, menus
  src/GetNameDialog.java  name / IP / port dialog
  src/ScoreboardWindow.java  last-game scores and top 10
  src/*.fxml              layouts
  images/                 card images
```

## Protocol

Client to server: `type (int)`, `length (int)`, `payload (bytes)`.

| Type | Name | Direction | Payload |
|---|---|---|---|
| 0 | `NAME` | C→S | player name |
| 1 | `COMMAND` | C→S | `UP` / `DOWN` / `LEFT` / `RIGHT` |
| 2 | `MESSAGE` | S→C | system text |
| 4 | `PUZZLE` | S→C | rows, cols, 16 cells |
| 5 | `GAMEOVER` | S→C | - |
| 6 | `TURN` | S→C | turn index, moves left, name, player count, game id, started |
| 7 | `ASSIGN` | S→C | your index, game id |
| 8 | `SCORES` | S→C | count, then name/score/level |
| 9 | `TOP10` | both | request (C) / count + rows (S) |
| 10 | `HOST` | S→C | - (you are the first player) |
| 11 | `START` | C→S | - (start the game) |
| 12 | `CHAT` | both | chat text |

Server-to-client messages are written as `type` followed by the fields above
(strings use `writeUTF`); client-to-server messages always carry a length so the
server can read them with `readFully`.
