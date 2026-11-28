# Voting Portal

LAN Polling / Voting application made in Java (Swing + Sockets + Threads).
One computer runs the **Server** and creates a poll, other computers run the **Client** and vote.

### Download Executable (.exe)

| File Name | Download Link |
| :--- | :--- |
| VotingPortal-1.0.0.exe | [<u>Click to Download</u>](https://github.com/varshajangid07/LAN_Polling-Voting_Application-/releases/latest/download/VotingPortal-1.0.0.exe) |

## Features
- Create poll with multiple options
- Multiple clients can connect
- One vote per client
- Live results
- Timer
- Result chart (bar graph)
- Voting history

## Folder structure
```
Voting-Portal/
|-- src/            java source code
|-- bin/            compiled .class files (made by run.bat)
|-- run.bat         compile and run
|-- build_exe.bat   make jar and exe installer
|-- README.md
```

## How to run
1. Install JDK 17 or above
2. Double click `run.bat`
3. Click **Open Server** -> **Start Server** -> enter question, options, timer -> **Start Poll**
4. Click **Open Client** (same or another PC) -> enter server IP -> **Connect** -> **Submit Vote**

## Make the .exe
Install WiX Toolset, then double click `build_exe.bat`.
The installer will come in the `installer` folder.
(The exe is not stored in the repo, download it from the Releases section.)

## Files
| File | Work |
|---|---|
| Main.java | start window |
| ServerApp.java | server, poll, vote count, timer, history |
| ClientApp.java | client, ballot, live results |
| PollGraph.java | draws the bar graph |
