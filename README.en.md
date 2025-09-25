# Kangsi Games - XXOO

This is a classic Tic-Tac-Toe game application based on Android, supporting single-player mode, multiplayer Bluetooth battle mode, and integrating a real-time leaderboard feature. The application also provides rich setting options, including background music, theme colors, and volume control.

## 📌 Key Features

- **Single-player Mode**: Challenge an intelligent algorithm and try to complete the game in the fewest moves possible.
- **Multiplayer Bluetooth Battle**: Engage in battles with friends via Bluetooth connectivity.
- **Real-time Leaderboard**: View top players globally, in single-player, and multiplayer modes.
- **Personalized Settings**: Customize background colors, select background music, and adjust volume.
- **Game Hints**: Offers a limited number of hint functions to help solve difficult situations.
- **Game History**: Supports undo and redo operations for reviewing and correcting mistakes.
- **Background Music Playback**: Supports background music playback during gameplay.

## 📱 Supported Platforms

- Android 5.0 (API 21) and above

## 🛠️ Technology Stack

- Java
- Android SDK
- Firebase Realtime Database (for leaderboard)
- Bluetooth API (for multiplayer battles)
- RecyclerView & Material Design components
- SharedPreferences (for local settings storage)

## 📦 Installation Instructions

1. Ensure your device supports Bluetooth functionality and has it enabled.
2. Download the APK file or build the project using Android Studio.
3. After installing the app, you can choose the game difficulty or start playing directly upon the first launch.
4. Customize background colors, music, and volume in the settings.

## 🎮 Usage Instructions

### Single-player Mode
- Click on empty cells to place X or O.
- The game automatically checks win conditions.
- Use the "Undo" and "Redo" buttons to review actions.
- Click the "Hint" button to get limited help.

### Multiplayer Bluetooth Mode
- Select "Multiplayer Game" from the main menu.
- Create a room or join discovered devices.
- Take turns playing with your opponent, synchronizing game states via Bluetooth.

### Leaderboard
- Click "Leaderboard" in the main menu to view top players globally, in single-player, and multiplayer modes.
- Leaderboard data is sourced from the Firebase Realtime Database.

### Settings
- In the settings menu, you can:
  - Change background colors
  - Select background music
  - Adjust volume
  - Enable/disable dark mode

## 📎 Project Structure

- `app/src/main/java/com/example/myapplication/` - Main Java source code
- `app/src/main/res/` - Resource files (layouts, images, strings, etc.)
- `app/src/main/AndroidManifest.xml` - Application configuration file
- `build.gradle.kts` - Gradle build script

## 📚 Third-party Dependencies

- Firebase Realtime Database
- AndroidX libraries
- Material Design components

## 📄 License

This project is licensed under the MIT License. See the [LICENSE](LICENSE) file for details.

## 🤝 Contribution Guidelines

Pull requests are welcome! Please ensure to follow these guidelines:
- Submit clear and concise code changes
- Add necessary comments
- Update README.md (if needed)
- Follow project coding conventions

## 📬 Contact

For questions or suggestions, please contact the project maintainer via private message on Gitee.