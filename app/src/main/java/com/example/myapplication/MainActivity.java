package com.example.myapplication;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.IBinder;
import android.util.Log;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.app.AlertDialog;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import org.json.JSONException;
import org.json.JSONObject;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public class MainActivity extends AppCompatActivity implements GameBoardView.OnCellClickListener, BluetoothGameService.GameServiceListener {
    //
    private static final String TAG = "MainActivity";
    // 棋盘大小
    private int boardSize;
    // 最大提示次数
    private static final int MAX_HINTS = 30;
    // 偏好设置名称
    private static final String PREFS_NAME = "GameSettings";

    // 游戏棋盘
    private GameBoardView gameBoard;
    // 消息文本
    private TextView messageText;
    // 消息卡片
    private MaterialCardView messageCard;
    // 解决方案
    private String[][] solution;
    // 提示次数
    private int hintsUsed;
    // 游戏棋盘卡片
    private MaterialCardView gameBoardCard;
    // 隐藏消息的Runnable
    private Runnable hideMessageRunnable;

    // 多人游戏相关
    private boolean isMultiplayer = false;
    // 蓝牙游戏服务
    private BluetoothGameService bluetoothService;
    // 是否绑定服务
    private boolean isServiceBound = false;
    
    // 游戏统计相关
    private long gameStartTime;
    // 移动次数
    private int moveCount = 0;
    // 实时数据库管理器
    private RealtimeDatabaseManager realtimeDbManager;
    // 游戏是否结束
    private boolean isGameEnded = false;
    // 游戏计时器是否已开始
    private boolean isGameTimerStarted = false; // 标记计时器是否已开始

    // 重写onCreate方法
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // 获取选择的棋盘大小
        boardSize = getIntent().getIntExtra(StartActivity.EXTRA_BOARD_SIZE, 8);
        
        // 检查是否是多人游戏模式
        isMultiplayer = getIntent().getBooleanExtra("isMultiplayer", false);
        if (isMultiplayer) {
            setTitle("Takuzu - 多人对战");
            // 绑定蓝牙服务
            Intent serviceIntent = new Intent(this, BluetoothGameService.class);
            bindService(serviceIntent, serviceConnection, BIND_AUTO_CREATE);
        }
        
        // 设置语言环境
        Resources resources = getResources();
        // 获取配置
        Configuration config = resources.getConfiguration();
        // 设置语言环境
        config.setLocale(Locale.SIMPLIFIED_CHINESE);
        resources.updateConfiguration(config, resources.getDisplayMetrics());
        
        // 设置布局
        setContentView(R.layout.activity_main);

        // 获取游戏棋盘
        gameBoard = findViewById(R.id.gameBoard);
        gameBoard.setBoardSize(boardSize); // 设置棋盘大小
        
        // 获取消息文本
        messageText = findViewById(R.id.messageText);
        // 获取消息卡片
        messageCard = findViewById(R.id.messageCard);
        // 获取游戏棋盘卡片
        gameBoardCard = findViewById(R.id.gameBoardCard);
        
        // 获取新游戏按钮
        Button newGameButton = findViewById(R.id.newGameButton);
        // 获取清除按钮
        Button clearButton = findViewById(R.id.clearButton);
        // 获取检查按钮
        Button checkButton = findViewById(R.id.checkButton);
        // 获取提示按钮
        Button hintButton = findViewById(R.id.hintButton);
        //
        // 获取音乐按钮
        Button musicButton = findViewById(R.id.musicButton);
        // 获取Firebase测试按钮
        Button firebaseTestButton = findViewById(R.id.firebaseTestButton);
        // 获取撤销按钮
        MaterialButton undoButton = findViewById(R.id.undoButton);
        // 获取重做按钮
        MaterialButton redoButton = findViewById(R.id.redoButton);
        // 获取多人游戏按钮
        MaterialButton multiplayerButton = findViewById(R.id.multiplayerButton);
        // 获取排行榜按钮
        MaterialButton leaderboardButton = findViewById(R.id.leaderboardButton);

        // 设置棋盘点击监听器
        gameBoard.setOnCellClickListener(this);

        // 设置新游戏按钮点击监听器
        newGameButton.setOnClickListener(v -> {
            animateButton(v);
            
            if (isMultiplayer) {
                // 多人模式：显示确认对话框，然后发送请求
                new AlertDialog.Builder(this)
                    .setTitle("🎮 新游戏")
                    .setMessage("在多人模式下开始新游戏需要对手同意。\n\n确定要发送新游戏请求吗？")
                    .setPositiveButton("发送请求", (dialog, which) -> {
                        requestNewGame();
                    })
                    .setNegativeButton("取消", null)
                    .show();
            } else {
                // 单人模式：显示确认对话框
                new AlertDialog.Builder(this)
                    .setTitle("新游戏")
                    .setMessage("确定要开始新游戏吗？这将清除当前的进度。")
                    .setPositiveButton("确定", (dialog, which) -> {
                        requestNewGame();
                    })
                    .setNegativeButton("取消", null)
                    .show();
            }
        });
        
        // 设置清除按钮点击监听器
        clearButton.setOnClickListener(v -> {
            if (isGameEnded) {
                Toast.makeText(this, "游戏已结束，无法继续操作", Toast.LENGTH_SHORT).show();
                return;
            }
            animateButton(v);
            // 显示确认对话框
            new AlertDialog.Builder(this)
                .setTitle("清除答案")
                .setMessage("确定要清除所有填入的答案吗？")
                .setPositiveButton("确定", (dialog, which) -> {
                    clearBoard();
                    Toast.makeText(this, "答案已清除", Toast.LENGTH_SHORT).show();
                    setTitle("Takuzu");
                })
                .setNegativeButton("取消", null)
                .show();
        });
        
        // 设置检查按钮点击监听器
        checkButton.setOnClickListener(v -> {
            animateButton(v);
            android.util.Log.d("MainActivity", "检查按钮被点击");
            checkSolution();
        });
        
        // 设置提示按钮点击监听器
        hintButton.setOnClickListener(v -> {
            if (isGameEnded) {
                Toast.makeText(this, "游戏已结束，无法继续操作", Toast.LENGTH_SHORT).show();
                return;
            }
            animateButton(v);
            showHint();
        });
        
        // 设置音乐按钮点击监听器
        musicButton.setOnClickListener(v -> {
            animateButton(v);
            openMusicSettings();
        });
        
        // 设置Firebase测试按钮点击监听器
        firebaseTestButton.setOnClickListener(v -> {
            animateButton(v);
            testRealtimeDatabase();
            Toast.makeText(this, "Firebase测试开始，请查看日志输出", Toast.LENGTH_LONG).show();
        });
        
        // 设置撤销按钮点击监听器
        undoButton.setOnClickListener(v -> {
            if (isGameEnded) {
                Toast.makeText(this, "游戏已结束，无法继续操作", Toast.LENGTH_SHORT).show();
                return;
            }
            if (gameBoard.canUndo()) {
                animateButton(v);
                gameBoard.undo();
                updateUndoRedoButtons(undoButton, redoButton);
            }
        });
        
        // 设置重做按钮点击监听器
        redoButton.setOnClickListener(v -> {
            if (isGameEnded) {
                Toast.makeText(this, "游戏已结束，无法继续操作", Toast.LENGTH_SHORT).show();
                return;
            }
            if (gameBoard.canRedo()) {
                animateButton(v);
                gameBoard.redo();
                updateUndoRedoButtons(undoButton, redoButton);
            }
        });

        // 多人游戏按钮
        multiplayerButton.setOnClickListener(v -> {
            animateButton(v);
            Intent intent = new Intent(this, MultiplayerActivity.class);
            startActivity(intent);
        });
        
        // 排行榜按钮 - 现在使用Firebase Realtime Database
        leaderboardButton.setOnClickListener(v -> {
            animateButton(v);
            Intent intent = new Intent(this, LeaderboardActivity.class);
            startActivity(intent);
        });

        // 初始化按钮状态
        updateUndoRedoButtons(undoButton, redoButton);

        // 添加入场动画
        animateEntrance();
        
        // 应用所有设置
        applyAllSettings();
        
        // 初始化Firebase服务
        realtimeDbManager = new RealtimeDatabaseManager();
        
        // 清理重复的Firebase数据
        cleanupDuplicateData();
        
        initGame();
    }

    // 应用所有设置
    private void applyAllSettings() {
        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        
        // 应用暗色模式设置
        boolean isDarkMode = preferences.getBoolean("darkMode", false);
        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
        
        // 应用背景颜色
        String color = preferences.getString("backgroundColor", "blue");
        int backgroundRes;
        switch (color) {
            case "green":
                backgroundRes = R.drawable.gradient_background_green;
                break;
            case "purple":
                backgroundRes = R.drawable.gradient_background_purple;
                break;
            default:
                backgroundRes = R.drawable.gradient_background_blue;
                break;
        }
        // 获取根视图
        View root = findViewById(android.R.id.content);
        root.setBackgroundResource(backgroundRes);
        
        // 应用背景音乐
        int musicResource = preferences.getInt("musicResource", -1);
        float volume = preferences.getFloat("musicVolume", 0.5f);
        
        // 创建音乐意图
        Intent musicIntent = new Intent(this, BackgroundMusicService.class);
        if (musicResource != -1) {
            musicIntent.setAction(BackgroundMusicService.ACTION_PLAY);
            musicIntent.putExtra(BackgroundMusicService.EXTRA_MUSIC_RESOURCE, musicResource);
            musicIntent.putExtra(BackgroundMusicService.EXTRA_VOLUME, volume);
        } else {
            musicIntent.setAction(BackgroundMusicService.ACTION_STOP);
        }
        startService(musicIntent);
    }

    // 打开音乐设置
    private void openMusicSettings() {
        // 创建音乐设置意图
        Intent intent = new Intent(this, SettingsActivity.class);
        // 启动音乐设置活动
        startActivityForResult(intent, 1001);
    }

    // 重写onActivityResult方法
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1001 && resultCode == RESULT_OK) {
            // 设置已更改，重新应用所有设置
            applyAllSettings();
        }
    }

    // 添加入场动画
    private void animateEntrance() {
        // 获取所有需要动画的视图
        List<View> animatedViews = new ArrayList<>();
        animatedViews.add(findViewById(R.id.titleCard));
        animatedViews.add(findViewById(R.id.buttonsCard));
        animatedViews.add(gameBoardCard);

        // 设置初始状态
        for (View view : animatedViews) {
            view.setAlpha(0f);
            view.setTranslationY(100f);
        }

        // 创建动画集合
        AnimatorSet animatorSet = null;
        animatorSet = new AnimatorSet();
        List<ObjectAnimator> animators = new ArrayList<>();

        // 为每个视图创建动画
        for (int i = 0; i < animatedViews.size(); i++) {
            View view = animatedViews.get(i);
            ObjectAnimator alpha = null;
            alpha = ObjectAnimator.ofFloat(view, "alpha", 0f, 1f);
            ObjectAnimator translationY = ObjectAnimator.ofFloat(view, "translationY", 100f, 0f);
            // 设置动画持续时间
            alpha.setDuration(500);
            // 设置动画延迟时间
            alpha.setStartDelay(i * 100L);
            translationY.setStartDelay(i * 100L);
            // 添加动画到动画集合
            animators.add(alpha);
            animators.add(translationY);
        }

        // 播放动画
        animatorSet.playTogether(animators.toArray(new ObjectAnimator[0]));
        animatorSet.setInterpolator(new OvershootInterpolator(0.8f));
        animatorSet.start();
    }

    // 动画按钮
    private void animateButton(View view) {
        view.animate()
            .scaleX(0.9f)
            .scaleY(0.9f)
            .setDuration(100)
            .setInterpolator(new AccelerateDecelerateInterpolator())
            .withEndAction(() -> {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(100)
                    .setInterpolator(new OvershootInterpolator())
                    .start();
            })
            .start();
    }

    // 更新撤销和重做按钮
    private void updateUndoRedoButtons(MaterialButton undoButton, MaterialButton redoButton) {
        undoButton.setEnabled(gameBoard.canUndo());
        redoButton.setEnabled(gameBoard.canRedo());
    }

    private void initGame() {
        // 重置游戏结束状态
        isGameEnded = false;
        
        // 重置游戏统计
        gameStartTime = 0; // 计时器将在首次点击时开始
        moveCount = 0;
        isGameTimerStarted = false; // 重置计时器状态
        
        // 生成解决方案
        solution = null;
        int maxAttempts = 10;
        int attempts = 0;
        
        while (solution == null && attempts < maxAttempts) {
            try {
                solution = generateSolution();
                attempts++;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        
        if (solution == null) {
            Toast.makeText(this, "生成解决方案失败，请重试", Toast.LENGTH_SHORT).show();
            return;
        }
        
        hintsUsed = 0;

        // 清除棋盘上的所有标记
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                gameBoard.setInitialCell(i, j, false);
                gameBoard.setCellValue(i, j, null);
            }
        }

        // 随机放置初始标记
        Random random = new Random();
        
        // 随机放置行初始标记
        for (int row = 0; row < boardSize; row++) {
            int col = random.nextInt(boardSize);
            gameBoard.setInitialCell(row, col, true);
            gameBoard.setCellValue(row, col, solution[row][col]);
        }

        // 随机放置列初始标记
        for (int col = 0; col < boardSize; col++) {
            boolean hasInitial = false;
            for (int row = 0; row < boardSize; row++) {
                if (gameBoard.isInitialCell(row, col)) {
                    hasInitial = true;
                    break;
                }
            }
            if (!hasInitial) {
                int row;
                do {
                    row = random.nextInt(boardSize);
                } while (gameBoard.isInitialCell(row, col));
                gameBoard.setInitialCell(row, col, true);
                gameBoard.setCellValue(row, col, solution[row][col]);
            }
        }

        // 目标初始标记数量
        int targetInitialCells = (int) (boardSize * boardSize * 0.5); // 30%的棋盘
        int currentInitialCells = 0;
        
        // 计算当前初始标记数量
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (gameBoard.isInitialCell(i, j)) {
                    currentInitialCells++;
                }
            }
        }

        // 计算可用单元格
        List<Point> availableCells = new ArrayList<>();
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (!gameBoard.isInitialCell(i, j)) {
                    availableCells.add(new Point(i, j));
                }
            }
        }

        // 填充初始标记
        while (currentInitialCells < targetInitialCells && !availableCells.isEmpty()) {
            int index = random.nextInt(availableCells.size());
            Point point = availableCells.remove(index);
            
            // 检查是否需要填充
            int rowCount = 0, colCount = 0;
            for (int k = 0; k < boardSize; k++) {
                if (gameBoard.isInitialCell(point.x, k)) rowCount++;
                if (gameBoard.isInitialCell(k, point.y)) colCount++;
            }
            
            // 如果行或列的初始标记数量小于4，则填充
            if (rowCount < 4 && colCount < 4) {
                gameBoard.setInitialCell(point.x, point.y, true);
                gameBoard.setCellValue(point.x, point.y, solution[point.x][point.y]);
                currentInitialCells++;
            }
        }

        // 清除历史记录
        gameBoard.clearHistory();
        messageText.setVisibility(View.GONE);
        
        // 更新按钮状态
        updateUndoRedoButtons(
            findViewById(R.id.undoButton),
            findViewById(R.id.redoButton)
        );
    }

    // 生成解决方案
    private String[][] generateSolution() {
        String[][] board = new String[boardSize][boardSize];
        if (solve(board, 0, 0)) {
            return board;
        }
        return null;
    }

    // 解决谜题
    private boolean solve(String[][] board, int row, int col) {
        if (col == boardSize) {
            row++;
            col = 0;
        }
        if (row == boardSize) {
            return true;
        }

        // 生成随机值
        String[] values = {"X", "O"};
        Random random = new Random();
        if (random.nextBoolean()) {
            String temp = values[0];
            values[0] = values[1];
            values[1] = temp;
        }

        // 遍历所有可能的值
        for (String value : values) {
            // 检查是否是有效移动
            if (isValidMove(board, row, col, value)) {
                // 设置当前单元格的值
                board[row][col] = value;
                // 递归解决下一个单元格
                if (solve(board, row, col + 1)) {
                    return true;
                }
                board[row][col] = null;
            }
        }

        return false;
    }

    // 检查是否是有效移动
    private boolean isValidMove(String[][] board, int row, int col, String value) {
        // 检查水平方向上的连续标记
        if (col >= 2 &&
            value.equals(board[row][col-1]) &&
            value.equals(board[row][col-2])) {
            return false;
        }

        // 检查垂直方向上的连续标记
        if (row >= 2 &&
            value.equals(board[row-1][col]) &&
            value.equals(board[row-2][col])) {
            return false;
        }

        // 检查水平方向上的标记数量
        int rowX = 0, rowO = 0;
        for (int j = 0; j < boardSize; j++) {
            if (board[row][j] != null) {
                if (board[row][j].equals("X")) rowX++;
                else rowO++;
            }
        }
        // 检查水平方向上的标记数量
        if (value.equals("X") && rowX >= boardSize/2) return false;
        if (value.equals("O") && rowO >= boardSize/2) return false;

        // 检查垂直方向上的标记数量
        int colX = 0, colO = 0;
        for (int i = 0; i < boardSize; i++) {
            if (board[i][col] != null) {
                if (board[i][col].equals("X")) colX++;
                else colO++;
            }
        }
        if (value.equals("X") && colX >= boardSize/2) return false;
        if (value.equals("O") && colO >= boardSize/2) return false;

        return true;
    }

    // 重写onCellClick方法
    @Override
    public void onCellClick(int row, int col) {
        // 如果游戏已结束，不允许继续操作
        if (isGameEnded) {
            Toast.makeText(this, "游戏已结束，无法继续操作", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (gameBoard.isInitialCell(row, col)) {
            return;
        }

        // 如果是首次点击，开始计时
        if (!isGameTimerStarted) {
            gameStartTime = System.currentTimeMillis();
            isGameTimerStarted = true;
            Log.d(TAG, "游戏计时开始");
        }

        // 获取当前单元格的值
        String currentValue = gameBoard.getCellValue(row, col);
        String newValue;
        // 如果当前单元格的值为空，则设置为X
        if (currentValue == null) {
            // 设置当前单元格的值为X
            newValue = "X";
        } else if (currentValue.equals("X")) {
            newValue = "O";
        } else {
            newValue = null;
        }
        
        // 设置当前单元格的值
        gameBoard.setCellValue(row, col, newValue);
        
        // 增加移动计数
        moveCount++;
        
        // 更新按钮状态
        updateUndoRedoButtons(
            findViewById(R.id.undoButton),
            findViewById(R.id.redoButton)
        );
    }

    // 清除棋盘
    private void clearBoard() {
        gameBoard.clearBoard();
        messageText.setVisibility(View.GONE);
        
        // 更新按钮状态
        updateUndoRedoButtons(
            findViewById(R.id.undoButton),
            findViewById(R.id.redoButton)
        );
    }

    // 检查解决方案
    private void checkSolution() {
        // 如果游戏已结束，不允许再检查
        if (isGameEnded) {
            Toast.makeText(this, "游戏已结束，无法继续操作", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // 检查所有单元格是否都被填充
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (gameBoard.getCellValue(i, j) == null) {
                    String message = getString(R.string.message_fill_all);
                    showAllMessages(message, false);
                    return;
                }
            }
        }

        // 检查行、列和没有连续标记
        if (checkRows() && checkColumns() && checkNoTriples()) {
            String message = getString(R.string.message_success);
            showAllMessages(message, true);
            
            Log.d("MainActivity", "玩家获胜！检查多人游戏状态 - isMultiplayer: " + isMultiplayer + ", bluetoothService: " + (bluetoothService != null));
            
            // 计算游戏时间和上传成绩
            long gameTimeSeconds = isGameTimerStarted ? (System.currentTimeMillis() - gameStartTime) / 1000 : 0;
            uploadGameScore(moveCount, gameTimeSeconds); // 提交步数和时间到排行榜
            
            // 在多人游戏中，发送胜利消息给对手
            if (isMultiplayer && bluetoothService != null) {
                isGameEnded = true;
                Log.d("MainActivity", "=== 发送游戏结束消息给对手 ===");
                Log.d("MainActivity", "消息类型: opponent_lose");
                Log.d("MainActivity", "蓝牙服务状态: " + bluetoothService.getClass().getSimpleName());
                bluetoothService.sendGameResult("opponent_lose");
                showMessage("🎉 你获胜了！对手已收到通知");
                Log.d("MainActivity", "=== 游戏结束消息已发送 ===");
            } else {
                Log.d("MainActivity", "非多人游戏或蓝牙服务不可用，不发送消息");
            }
        } else {
            String message = getString(R.string.message_incorrect);
            showAllMessages(message, false);
        }
    }
    
    private void showAllMessages(String message, boolean isSuccess) {
        // 方法1：原来的卡片消息
        showMessage(message);
        
        // 方法2：Toast消息（确保用户能看到）
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        
        // 方法3：如果是成功消息，显示庆祝对话框
        if (isSuccess) {
            showDialog(message + "\n\n你成功解决了这个谜题！");
        }
        
        // 方法4：修改标题栏显示状态
        if (isSuccess) {
            setTitle("✅ 谜题完成！");
        } else {
            setTitle("❌ 请检查答案");
        }
    }
    
    // 上传游戏成绩
    private void uploadGameScore(int moves, long timeSeconds) {
        try {
            // 获取玩家名称
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            String playerName = prefs.getString("playerName", "Player");
            
            // 如果没有设置玩家名称，提示设置
            if ("Player".equals(playerName)) {
                // 弹出对话框让用户输入名称
                android.widget.EditText editText = new android.widget.EditText(this);
                editText.setHint("请输入您的玩家名称");
                new AlertDialog.Builder(this)
                    .setTitle("🏆 上传成绩")
                    .setMessage("恭喜完成游戏！请输入您的名称以上传到排行榜：")
                    .setView(editText)
                    .setPositiveButton("上传", (dialog, which) -> {
                        String name = editText.getText().toString().trim();
                        if (!name.isEmpty()) {
                            prefs.edit().putString("playerName", name).apply();
                            doUploadScore(name, moves, timeSeconds);
                        }
                    })
                    .setNegativeButton("跳过", null)
                    .show();
            } else {
                doUploadScore(playerName, moves, timeSeconds);
            }
        } catch (Exception e) {
            Log.e(TAG, "上传成绩时出错", e);
        }
    }
    
    // 上传游戏成绩
    private void doUploadScore(String playerName, int moves, long timeSeconds) {
        Log.d(TAG, "开始上传成绩 - 玩家: " + playerName + ", 移动数: " + moves + ", 时间: " + timeSeconds + "秒");
        
        // 生成玩家ID（简单的设备ID）
        @SuppressLint("HardwareIds") String playerId = android.provider.Settings.Secure.getString(
            getContentResolver(), android.provider.Settings.Secure.ANDROID_ID);
        
        Log.d(TAG, "玩家ID: " + playerId);
        
        // 保存到排行榜
        realtimeDbManager.saveLeaderboardEntry(playerId, playerName, moves, timeSeconds, 
            isMultiplayer ? "multiplayer" : "single");
        
        runOnUiThread(() -> {
            Toast.makeText(MainActivity.this, 
                         "🎉 成绩已保存到云端排行榜！", 
                         Toast.LENGTH_SHORT).show();
        });
    }

    // 检查行
    private boolean checkRows() {
        for (int i = 0; i < boardSize; i++) {
            int xCount = 0;
            String[] row = new String[boardSize];
            for (int j = 0; j < boardSize; j++) {
                row[j] = gameBoard.getCellValue(i, j);
                if (row[j].equals("X")) xCount++;
            }
            if (xCount != boardSize/2) return false;

            // 检查是否有重复的行
            for (int k = 0; k < i; k++) {
                boolean same = true;
                for (int j = 0; j < boardSize; j++) {
                    if (!row[j].equals(gameBoard.getCellValue(k, j))) {
                        same = false;
                        break;
                    }
                }
                if (same) return false;
            }
        }
        return true;
    }

    // 检查列
    private boolean checkColumns() {
        for (int j = 0; j < boardSize; j++) {
            int xCount = 0;
            String[] col = new String[boardSize];
            for (int i = 0; i < boardSize; i++) {
                col[i] = gameBoard.getCellValue(i, j);
                if (col[i].equals("X")) xCount++;
            }
            if (xCount != boardSize/2) return false;

            // 检查是否有重复的列
            for (int k = 0; k < j; k++) {
                boolean same = true;
                for (int i = 0; i < boardSize; i++) {
                    if (!col[i].equals(gameBoard.getCellValue(i, k))) {
                        same = false;
                        break;
                    }
                }
                if (same) return false;
            }
        }
        return true;
    }

    // 检查没有连续标记
    private boolean checkNoTriples() {
        // 检查水平方向上的连续标记
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize - 2; j++) {
                String v1 = gameBoard.getCellValue(i, j);
                String v2 = gameBoard.getCellValue(i, j+1);
                String v3 = gameBoard.getCellValue(i, j+2);
                if (v1.equals(v2) && v2.equals(v3)) {
                    return false;
                }
            }
        }

        // 检查垂直方向上的连续标记
        for (int j = 0; j < boardSize; j++) {
            for (int i = 0; i < boardSize - 2; i++) {
                String v1 = gameBoard.getCellValue(i, j);
                String v2 = gameBoard.getCellValue(i+1, j);
                String v3 = gameBoard.getCellValue(i+2, j);
                if (v1.equals(v2) && v2.equals(v3)) {
                    return false;
                }
            }
        }

        return true;
    }

    // 显示提示
    private void showHint() {
        if (hintsUsed >= MAX_HINTS) {
            Toast.makeText(this, getString(R.string.message_hint_max), Toast.LENGTH_SHORT).show();
            return;
        }

        // 获取所有空单元格
        List<Point> emptyCells = new ArrayList<>();
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (gameBoard.getCellValue(i, j) == null) {
                    emptyCells.add(new Point(i, j));
                }
            }
        }

        // 如果所有单元格都已填满，则提示
        if (emptyCells.isEmpty()) {
            Toast.makeText(this, getString(R.string.message_all_filled), Toast.LENGTH_SHORT).show();
            return;
        }

        // 生成随机点
        Random random = new Random();
        Point point = emptyCells.get(random.nextInt(emptyCells.size()));
        // 设置当前单元格的值
        gameBoard.setCellValue(point.x, point.y, solution[point.x][point.y]);
        // 显示提示效果
        gameBoard.showHintEffect(point.x, point.y);
        hintsUsed++;

        // 显示提示消息
        Toast.makeText(this, getString(R.string.message_hint_used, hintsUsed, point.x + 1, point.y + 1,
                solution[point.x][point.y]), Toast.LENGTH_LONG).show();
    }

    // 显示消息
    private void showMessage(String message) {
        if (messageText == null || messageCard == null) {
            android.util.Log.e("MainActivity", "messageText 或 messageCard 为 null!");
            return;
        }
        
        android.util.Log.d("MainActivity", "显示消息: " + message);
        android.util.Log.d("MainActivity", "当前卡片可见性: " + messageCard.getVisibility());
        
        // 清除之前的延迟任务
        messageCard.removeCallbacks(hideMessageRunnable);
        
        // 设置消息文本
        messageText.setText(message);
        
        // 强制显示卡片（无论当前状态如何）
        messageCard.clearAnimation();
        messageCard.setVisibility(View.VISIBLE);
        messageCard.setAlpha(0f);
        messageCard.animate()
            .alpha(1f)
            .setDuration(500)
            .setInterpolator(new AccelerateDecelerateInterpolator())
            .start();
        
        android.util.Log.d("MainActivity", "开始显示动画");
        
        // 3秒后自动隐藏消息
        hideMessageRunnable = () -> {
            android.util.Log.d("MainActivity", "开始隐藏消息");
            messageCard.animate()
                .alpha(0f)
                .setDuration(300)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(() -> {
                    messageCard.setVisibility(View.GONE);
                    Log.d("MainActivity", "消息已隐藏");
                })
                .start();
        };
        messageCard.postDelayed(hideMessageRunnable, 3000);
    }
    
    // 显示对话框
    private void showDialog(String message) {
        new AlertDialog.Builder(this)
            .setTitle("🎉 恭喜！")
            .setMessage(message)
            .setPositiveButton("确定", (dialog, which) -> dialog.dismiss())
            .show();
    }

    // 点
    private static class Point {
        int x, y;
        Point(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }
    
    // 蓝牙服务连接
    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        // 蓝牙服务连接成功
        public void onServiceConnected(ComponentName name, IBinder service) {
            Log.d(TAG, "MainActivity绑定蓝牙服务成功");
            BluetoothGameService.GameServiceBinder binder = (BluetoothGameService.GameServiceBinder) service;
            bluetoothService = binder.getService();
            bluetoothService.setGameServiceListener(MainActivity.this);
            Log.d(TAG, "MainActivity已设置为蓝牙服务监听器");
            isServiceBound = true;
            
            // 检查连接状态
            int state = bluetoothService.getConnectionState();
            if (state != BluetoothGameService.STATE_CONNECTED) {
                showMessage("⚠️ 蓝牙连接已断开");
                // 返回多人游戏大厅
                finish();
            } else {
                showMessage("🔗 蓝牙连接正常");
            }
        }
        
        // 蓝牙服务连接断开
        @Override
        public void onServiceDisconnected(ComponentName name) {
            Log.d(TAG, "MainActivity蓝牙服务连接断开");
            bluetoothService = null;
            isServiceBound = false;
        }
    };
    
    // BluetoothGameService.GameServiceListener 实现
    @Override
    public void onConnectionStateChanged(int state) {
        runOnUiThread(() -> {
            // 检查Activity状态，避免在Activity结束后执行UI操作
            if (isFinishing() || isDestroyed()) {
                Log.d(TAG, "Activity已结束，跳过连接状态变化处理");
                return;
            }
            
            // 检查连接状态
            switch (state) {
                case BluetoothGameService.STATE_CONNECTED:
                    showMessage("🔗 蓝牙连接正常");
                    break;
                case BluetoothGameService.STATE_NONE:
                case BluetoothGameService.STATE_CONNECTION_FAILED:
                    showMessage("❌ 蓝牙连接断开");
                    // 返回多人游戏大厅
                    new android.os.Handler().postDelayed(this::finish, 2000);
                    break;
                case BluetoothGameService.STATE_DISCONNECTED:
                    handleOpponentDisconnected();
                    break;
            }
        });
    }
    
    // 处理游戏数据
    @Override
    public void onGameDataReceived(String data) {
        Log.d("MainActivity", "=== onGameDataReceived被调用 ===");
        Log.d("MainActivity", "接收到的数据: " + data);
        Log.d("MainActivity", "当前线程: " + Thread.currentThread().getName());
        
        // 处理接收到的游戏数据
        runOnUiThread(() -> {
            Log.d("MainActivity", "在UI线程中处理游戏数据");
            try {
                JSONObject json = new JSONObject(data);
                String type = json.getString("type");
                Log.d("MainActivity", "消息类型: " + type);

                switch (type) {
                    case "game_result":
                        String result = json.getString("result");
                        Log.d("MainActivity", "收到游戏结果消息，结果: " + result);
                        Log.d("MainActivity", "调用handleGameResult处理...");
                        handleGameResult(result);
                        Log.d("MainActivity", "handleGameResult处理完成");
                        break;
                    case "NEW_GAME_REQUEST":
                        Log.d("MainActivity", "收到新游戏请求");
                        if (!isFinishing() && !isDestroyed()) {
                            Toast.makeText(this, "📨 收到新游戏请求！", Toast.LENGTH_SHORT).show();
                        }
                        showNewGameRequestDialog();
                        break;
                    case "NEW_GAME_ACCEPT":
                        Log.d("MainActivity", "对手同意新游戏");
                        startNewGame();
                        if (!isFinishing() && !isDestroyed()) {
                            Toast.makeText(this, "🎉 对手同意了！新游戏开始", Toast.LENGTH_LONG).show();
                        }
                        break;
                    case "NEW_GAME_REJECT":
                        Log.d("MainActivity", "对手拒绝新游戏");
                        if (!isFinishing() && !isDestroyed()) {
                            Toast.makeText(this, "😔 对手拒绝了新游戏请求", Toast.LENGTH_LONG).show();
                        }
                        break;
                    default:
                        Log.d("MainActivity", "收到其他类型消息: " + type);
                        showMessage("📨 收到对手操作");
                        // TODO: 解析并应用对手的移动
                        break;
                }
            } catch (JSONException e) {
                Log.e("MainActivity", "解析游戏数据JSON失败", e);
                showMessage("📨 收到对手操作");
                // TODO: 解析并应用对手的移动
            }
        });
    }
    
    // 处理游戏结果
    private void handleGameResult(String result) {
        Log.d("MainActivity", "=== 开始处理游戏结果 ===");
        Log.d("MainActivity", "结果类型: " + result);
        Log.d("MainActivity", "当前isGameEnded状态: " + isGameEnded);
        
        // 如果结果类型为对手失败，我方胜利
        if ("opponent_lose".equals(result)) {
            Log.d("MainActivity", "对手失败，我方胜利的情况");
            // 对手获胜，我方失败
            isGameEnded = true;
            Log.d("MainActivity", "设置游戏结束状态为: " + isGameEnded);
            
            Log.d("MainActivity", "更新标题栏...");
            setTitle("😞 游戏结束 - 你输了");
            
            Log.d("MainActivity", "显示失败消息...");
            showMessage("😞 对手先完成了游戏，你失败了！");
            
            Log.d("MainActivity", "显示Toast...");
            if (!isFinishing() && !isDestroyed()) {
                Toast.makeText(this, "对手已完成游戏并获胜，游戏结束", Toast.LENGTH_LONG).show();
            }
            
            Log.d("MainActivity", "显示失败对话框...");
            // 显示失败对话框（检查Activity状态）
            if (!isFinishing() && !isDestroyed()) {
                new AlertDialog.Builder(this)
                    .setTitle("😞 游戏结束")
                    .setMessage("对手已经完成了游戏并获胜！\n\n你可以继续查看你的答案，但无法再进行操作。")
                    .setPositiveButton("确定", (dialog, which) -> {
                        Log.d("MainActivity", "用户点击了确定按钮");
                    })
                    .setCancelable(false)
                    .show();
            } else {
                Log.d("MainActivity", "Activity不在前台，跳过显示失败对话框");
            }
            
            Log.d("MainActivity", "禁用游戏板触摸事件...");
            gameBoard.setEnabled(false);
            
            Log.d("MainActivity", "=== 游戏结果处理完成 ===");
        } else {
            Log.d("MainActivity", "未知的游戏结果类型: " + result);
        }
    }
    

    // 处理聊天消息
    @Override
    public void onChatMessageReceived(String message) {
        // 处理聊天消息
        runOnUiThread(() -> {
            showMessage("💬 " + message);
        });
    }
    
    @Override
    public void onDeviceFound(BluetoothDevice device) {
        // 在MainActivity中不需要处理设备发现
    }
    
    // 处理错误消息
    @Override
    public void onError(String error) {
        runOnUiThread(() -> {
            showMessage("❌ " + error);
        });
    }
    
    // 处理对手断开连接的情况
    private void handleOpponentDisconnected() {
        Log.d(TAG, "=== 检测到对手断开连接 ===");
        
        // 如果游戏还没结束，显示对手离开提示
        if (!isGameEnded) {
            Log.d(TAG, "游戏进行中，对手离开了");
            
            // 设置游戏结束状态
            isGameEnded = true;
            
            // 更新标题栏（安全检查）
            ActionBar actionBar = getSupportActionBar();
            if (actionBar != null) {
                actionBar.setTitle("游戏中断");
            }
            
            // 显示消息
            showMessage("💔 对手离开了游戏");
            
            // 显示Toast（检查Activity状态）
            if (!isFinishing() && !isDestroyed()) {
                Toast.makeText(this, "对手离开了游戏", Toast.LENGTH_LONG).show();
            }
            
            // 禁用游戏板
            if (gameBoard != null) {
                gameBoard.setEnabled(false);
            }
            
            // 显示对话框（检查Activity状态）
            if (!isFinishing() && !isDestroyed()) {
                new AlertDialog.Builder(this)
                    .setTitle("游戏中断")
                    .setMessage("😔 对手离开了游戏\n\n游戏将结束")
                    .setPositiveButton("确定", (dialog, which) -> {
                        Log.d(TAG, "用户确认对手离开，退出游戏");
                        finish(); // 返回上一个界面
                    })
                    .setCancelable(false)
                    .show();
            } else {
                Log.d(TAG, "Activity不在前台，跳过显示对话框");
            }
                
        } else {
            Log.d(TAG, "游戏已结束，对手断开连接");
            // 游戏已经结束，只显示简单提示
            showMessage("🔌 连接已断开");
            if (!isFinishing() && !isDestroyed()) {
                Toast.makeText(this, "连接已断开", Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    // 发送游戏数据（用于自定义协议消息）
    private void sendGameData(String type, String data) {
        if (bluetoothService != null && bluetoothService.getConnectionState() == BluetoothGameService.STATE_CONNECTED) {
            try {
                JSONObject json = new JSONObject();
                json.put("type", type);
                json.put("data", data);
                bluetoothService.sendMessage(json.toString());
                Log.d(TAG, "发送游戏数据: " + json.toString());
                
                // 为新游戏请求提供发送确认
                if ("NEW_GAME_REQUEST".equals(type)) {
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(this, "📤 新游戏请求已发送\n⏰ 等待对方响应...", Toast.LENGTH_LONG).show();
                        Log.d(TAG, "新游戏请求已发送，显示确认Toast");
                    }
                }
            } catch (JSONException e) {
                Log.e(TAG, "创建游戏数据JSON失败", e);
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(this, "❌ 发送请求失败", Toast.LENGTH_SHORT).show();
                }
            }
        } else {
            Log.w(TAG, "蓝牙服务未连接，无法发送游戏数据");
            if (!isFinishing() && !isDestroyed()) {
                Toast.makeText(this, "❌ 蓝牙未连接，无法发送请求", Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    // 请求新游戏
    private void requestNewGame() {
        Log.d(TAG, "requestNewGame被调用，isMultiplayer: " + isMultiplayer);
        
        if (!isMultiplayer) {
            // 单人模式直接重置
            Log.d(TAG, "单人模式，直接重置游戏");
            isGameEnded = false;
            initGame();
            if (!isFinishing() && !isDestroyed()) {
                Toast.makeText(this, "新游戏已开始", Toast.LENGTH_SHORT).show();
            }
            setTitle("Takuzu - 新游戏");
            return;
        }
        
        // 多人模式需要发送请求
        Log.d(TAG, "多人模式，发送新游戏请求");
        sendGameData("NEW_GAME_REQUEST", "");
        Log.d(TAG, "新游戏请求已调用sendGameData");
    }
    
    // 显示新游戏确认对话框
    private void showNewGameRequestDialog() {
        if (isFinishing() || isDestroyed()) {
            Log.w(TAG, "Activity正在销毁，取消显示新游戏请求对话框");
            return;
        }
        
        Log.d(TAG, "准备显示新游戏请求对话框");
        new AlertDialog.Builder(this)
            .setTitle("🎮 新游戏请求")
            .setMessage("对手想要开始新游戏，是否同意？")
            .setPositiveButton("同意", (dialog, which) -> {
                Log.d(TAG, "用户同意新游戏请求，发送回复");
                // 发送同意消息
                sendGameData("NEW_GAME_ACCEPT", "");
                // 重置游戏
                startNewGame();
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(this, "✅ 已同意新游戏，游戏重新开始", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("拒绝", (dialog, which) -> {
                Log.d(TAG, "用户拒绝新游戏请求，发送回复");
                // 发送拒绝消息
                sendGameData("NEW_GAME_REJECT", "");
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(this, "✅ 已拒绝新游戏请求", Toast.LENGTH_SHORT).show();
                }
            })
            .setCancelable(false)
            .show();
        Log.d(TAG, "新游戏请求对话框已显示");
    }
    
    // 开始新游戏（实际重置逻辑）
    private void startNewGame() {
        isGameEnded = false;
        initGame();
        setTitle("Takuzu - 多人对战");
    }
    
    // 测试Firebase排行榜数据上传
    private void testFirebaseUpload() {
        Log.d(TAG, "开始测试Firebase排行榜数据上传...");
        
        // 使用RealtimeDatabaseManager测试排行榜功能
        realtimeDbManager.saveLeaderboardEntry(
            "test_device_001", 
            "测试玩家", 
            25, 
            120, 
            "single"
        );
        
        Log.d(TAG, "✅ 测试排行榜数据已提交");
        runOnUiThread(() -> {
            Toast.makeText(MainActivity.this, "🔥 排行榜测试数据已上传", Toast.LENGTH_LONG).show();
        });
    }
    

    // 测试Realtime Database功能
    private void testRealtimeDatabase() {
        Log.d(TAG, "开始测试Realtime Database");
        
        // 测试写入消息
        realtimeDbManager.writeMessage("Hello from Takuzu game!");
        realtimeDbManager.writeMessage("测试中文消息");
        
        // 测试写入用户数据
        String testUserId = "user_" + System.currentTimeMillis();
        realtimeDbManager.writeUser(testUserId, "测试玩家", "test@example.com");
        
        // 测试读取用户数据
        realtimeDbManager.getUser(testUserId);
        
        // 测试监听消息
        realtimeDbManager.listenToMessages();
        
        // 测试更新用户字段
        realtimeDbManager.updateUserField(testUserId, "lastScore", 1500);
        
        Log.d(TAG, "Realtime Database测试完成");
    }
    
    // 清理重复的Firebase数据
    private void cleanupDuplicateData() {
        if (realtimeDbManager != null) {
            realtimeDbManager.cleanupDuplicateGameScores();
            Log.d(TAG, "已调用清理重复数据方法");
        }
    }


    // 重写onDestroy方法
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isServiceBound && bluetoothService != null) {
            unbindService(serviceConnection);
            isServiceBound = false;
        }
    }
}