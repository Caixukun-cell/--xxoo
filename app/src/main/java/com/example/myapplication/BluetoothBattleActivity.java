package com.example.myapplication;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textview.MaterialTextView;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public abstract class BluetoothBattleActivity extends AppCompatActivity implements BluetoothGameService.GameServiceListener {
    private static final String TAG = "BluetoothBattleActivity";
    //蓝牙服务
    private BluetoothGameService bluetoothService;
    //是否绑定服务
    private boolean isServiceBound = false;
    
    // 游戏相关
    private boolean isMyTurn = false;
    //是否开始游戏
    private boolean isGameStarted = false;
    //是否是房主
    private boolean isHost = false; // 房主决定游戏开始和回合顺序
    //棋盘大小
    private int boardSize = 6;
    //棋盘
    private int[][] gameBoard;
    //移动历史
    private final List<GameMove> moveHistory = new ArrayList<>();
    //我的移动次数
    private int myMoves = 0;
    //对手移动次数
    private int opponentMoves = 0;
    
    // UI组件
    //状态文本
    private MaterialTextView statusText;
    //游戏信息文本
    private MaterialTextView gameInfoText;
    //回合指示器
    private MaterialTextView turnIndicator;
    //棋盘视图
    private GameBoardView gameBoardView;
    //撤销按钮
    private MaterialButton undoButton;
    //重做按钮
    private MaterialButton redoButton;
    //投降按钮
    private MaterialButton surrenderButton;
    //发送聊天按钮
    private MaterialButton sendChatButton;
    //聊天输入框
    private EditText chatInput;
    //聊天列表
    private RecyclerView chatRecyclerView;
    //返回按钮
    private MaterialButton backButton;

    //游戏处理器
    private Handler gameHandler = new Handler();
    //随机数生成器
    private Random random = new Random();
    
    // 游戏移动记录类
    private static class GameMove {
        int row, col, value;
        boolean isMyMove;
        
        GameMove(int row, int col, int value, boolean isMyMove) {
            this.row = row;
            this.col = col;
            this.value = value;
            this.isMyMove = isMyMove;
        }
    }
    
    //创建活动
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        //创建活动
        super.onCreate(savedInstanceState);
        //设置布局
        setContentView(R.layout.activity_bluetooth_battle);
        //初始化游戏
        initGame();
        //初始化视图
        initViews();
        //设置UI
        setupUI();
        //绑定蓝牙服务
        bindBluetoothService();
    }
    
    private void initGame() {
        // 根据连接状态决定是否为房主，并获取棋盘大小
        Intent intent = getIntent();
        isHost = intent.getBooleanExtra("isHost", false);
        boardSize = intent.getIntExtra("boardSize", 6); // 默认6x6
        
        gameBoard = new int[boardSize][boardSize];
        // 初始化棋盘为空
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                gameBoard[i][j] = 0; // 0表示空，1表示X，2表示O
            }
        }
    }
    
    //初始化视图
    private void initViews() {
        //状态文本
        statusText = findViewById(R.id.statusText);
        //游戏信息文本
        gameInfoText = findViewById(R.id.gameInfoText);
        //回合指示器
        turnIndicator = findViewById(R.id.turnIndicator);
        //棋盘视图
        gameBoardView = findViewById(R.id.gameBoard);
        //撤销按钮
        undoButton = findViewById(R.id.undoButton);
        //重做按钮
        redoButton = findViewById(R.id.redoButton);
        //投降按钮
        surrenderButton = findViewById(R.id.surrenderButton);
        //发送聊天按钮
        sendChatButton = findViewById(R.id.sendChatButton);
        //聊天输入框
        chatInput = findViewById(R.id.chatInput);
        chatRecyclerView = findViewById(R.id.chatRecyclerView);
        backButton = findViewById(R.id.backButton);
    }
    
    private void setupUI() {
        // 设置游戏棋盘
        gameBoardView.setBoardSize(boardSize);
        gameBoardView.setBoard(gameBoard);
        //gameBoardView.setOnCellClickListener(this::onCellClick);
        

        
        // 按钮事件
        backButton.setOnClickListener(v -> showExitDialog());
        undoButton.setOnClickListener(v -> requestUndo());
        redoButton.setOnClickListener(v -> requestRedo());
        surrenderButton.setOnClickListener(v -> showSurrenderDialog());
        
        updateGameState();
        statusText.setText("等待连接...");
        setGameControlsEnabled(false);
    }

    /*private boolean isValidMove(int row, int col, int value) {
        if (gameBoard[row][col] != 0) return false;
        
        // 临时放置，检查是否违反规则
        gameBoard[row][col] = value;
        boolean valid = true;
        
        // 检查行
        if (hasThreeConsecutive(gameBoard[row]) || countInArray(gameBoard[row], 1) > boardSize/2 || countInArray(gameBoard[row], 2) > boardSize/2) {
            valid = false;
        }

        // 检查列
        if (valid) {
            int[] column = new int[boardSize];
            for (int i = 0; i < boardSize; i++) {
                column[i] = gameBoard[i][col];
            }
            if (hasThreeConsecutive(column) || countInArray(column, 1) > boardSize/2 || countInArray(column, 2) > boardSize/2) {
                valid = false;
            }
        }
        
        // 恢复原状态
        gameBoard[row][col] = 0;
        
        return valid;
    }*/
    
    /*private boolean hasThreeConsecutive(int[] array) {
        for (int i = 0; i <= array.length - 3; i++) {
            if (array[i] != 0 && array[i] == array[i+1] && array[i+1] == array[i+2]) {
                return true;
            }
        }
        return false;
    }*/
    
    /*private int countInArray(int[] array, int value) {
        int count = 0;
        for (int v : array) {
            if (v == value) count++;
        }
        return count;
    }*/
    
    private void makeMove(int row, int col, int value, boolean isMyMove) {
        gameBoard[row][col] = value;
        moveHistory.add(new GameMove(row, col, value, isMyMove));
        
        if (isMyMove) {
            myMoves++;
        } else {
            opponentMoves++;
        }
        
        gameBoardView.setBoard(gameBoard);
        updateGameState();
        
        // 检查游戏是否结束
        checkGameEnd();
    }
    
    private void switchTurn() {
        isMyTurn = !isMyTurn;
        updateGameState();
    }
    
    private void checkGameEnd() {
        boolean boardFull = true;
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (gameBoard[i][j] == 0) {
                    boardFull = false;
                    break;
                }
            }
            if (!boardFull) break;
        }
        
        if (boardFull) {
            endGame("游戏结束！棋盘已满");
        }
    }
    
    private void endGame(String message) {
        isGameStarted = false;
        statusText.setText(message);
        turnIndicator.setText("游戏结束");
        setGameControlsEnabled(false);
        
        // 显示结果对话框
        new AlertDialog.Builder(this)
            .setTitle("游戏结束")
            .setMessage(message + "\n\n我的移动: " + myMoves + "\n对手移动: " + opponentMoves)
            .setPositiveButton("再来一局", (dialog, which) -> requestNewGame())
            .setNegativeButton("返回", (dialog, which) -> finish())
            .show();
    }
    
    private void requestNewGame() {
        sendGameData("NEW_GAME", "");
        initGame();
        gameBoardView.setBoard(gameBoard);
        moveHistory.clear();
        myMoves = 0;
        opponentMoves = 0;
        updateGameState();
    }
    
    private void requestUndo() {
        if (moveHistory.isEmpty()) {
            Toast.makeText(this, "没有可撤销的移动", Toast.LENGTH_SHORT).show();
            return;
        }
        
        sendGameData("UNDO_REQUEST", "");
        Toast.makeText(this, "已发送撤销请求", Toast.LENGTH_SHORT).show();
    }
    
    private void requestRedo() {
        // 重做功能可以在后续版本中实现
        Toast.makeText(this, "重做功能暂未实现", Toast.LENGTH_SHORT).show();
    }
    
    private void showSurrenderDialog() {
        new AlertDialog.Builder(this)
            .setTitle("投降")
            .setMessage("确定要投降吗？")
            .setPositiveButton("确定", (dialog, which) -> {
                sendGameData("SURRENDER", "");
                endGame("你已投降");
            })
            .setNegativeButton("取消", null)
            .show();
    }
    
    private void updateGameState() {
        if (!isGameStarted) {
            turnIndicator.setText("等待中");
            setGameControlsEnabled(false);
            return;
        }
        
        if (isMyTurn) {
            turnIndicator.setText("你的回合");
            statusText.setText("轮到你下棋");
            setGameControlsEnabled(true);
        } else {
            turnIndicator.setText("对手回合");
            statusText.setText("等待对手下棋");
            setGameControlsEnabled(false);
        }
        
        // 更新撤销按钮状态
        undoButton.setEnabled(!moveHistory.isEmpty());
    }
    
    private void setGameControlsEnabled(boolean enabled) {
        gameBoardView.setEnabled(enabled);
        undoButton.setEnabled(enabled && !moveHistory.isEmpty());
        redoButton.setEnabled(false); // 重做功能暂未实现
    }
    
    private void bindBluetoothService() {
        Intent intent = new Intent(this, BluetoothGameService.class);
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
    }
    
    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            BluetoothGameService.GameServiceBinder binder = (BluetoothGameService.GameServiceBinder) service;
            bluetoothService = binder.getService();
            bluetoothService.setGameServiceListener(BluetoothBattleActivity.this);
            isServiceBound = true;
            
            Log.d(TAG, "蓝牙服务已连接");
            
            // 如果已连接，开始游戏
            if (bluetoothService.getConnectionState() == BluetoothGameService.STATE_CONNECTED) {
                startGame();
            }
        }
        
        @Override
        public void onServiceDisconnected(ComponentName name) {
            bluetoothService = null;
            isServiceBound = false;
            Log.d(TAG, "蓝牙服务已断开");
        }
    };
    
    private void startGame() {
        isGameStarted = true;
        statusText.setText("游戏开始！");
        
        // 房主先开始
        isMyTurn = isHost;
        
        updateGameState();
        
        // 发送游戏开始信号
        sendGameData("GAME_START", String.valueOf(isHost));
        
        //addChatMessage("系统", "游戏开始！" + (isHost ? "你" : "对手") + "先手", false);
    }
    
    private void sendGameData(String type, String data) {
        if (bluetoothService != null && bluetoothService.getConnectionState() == BluetoothGameService.STATE_CONNECTED) {
            try {
                JSONObject json = new JSONObject();
                json.put("type", type);
                json.put("data", data);
                bluetoothService.sendMessage(json.toString());
                Log.d(TAG, "发送游戏数据: " + json.toString());
            } catch (JSONException e) {
                Log.e(TAG, "创建游戏数据JSON失败", e);
            }
        }
    }
    


    
    // BluetoothGameService.GameServiceListener 实现
    @Override
    public void onConnectionStateChanged(int state) {
        runOnUiThread(() -> {
            switch (state) {
                case BluetoothGameService.STATE_CONNECTED:
                    statusText.setText("已连接");
                    if (!isGameStarted) {
                        startGame();
                    }
                    break;
                case BluetoothGameService.STATE_CONNECTING:
                    statusText.setText("连接中...");
                    break;
                case BluetoothGameService.STATE_NONE:
                    statusText.setText("未连接");
                    break;
            }
        });
    }
    
    @Override
    public void onChatMessageReceived(String message) {
        runOnUiThread(() -> {
            try {
                JSONObject json = new JSONObject(message);
                String type = json.getString("type");
                String data = json.getString("data");
                
                handleReceivedMessage(type, data);
                
            } catch (JSONException e) {
                Log.e(TAG, "解析接收消息失败: " + message, e);
            }
        });
    }
    
    private void handleReceivedMessage(String type, String data) {
        switch (type) {
            case "GAME_START":
                boolean opponentIsHost = Boolean.parseBoolean(data);
                isHost = !opponentIsHost;
                if (!isGameStarted) {
                    startGame();
                }
                break;
                
            case "MOVE":
                String[] parts = data.split(",");
                if (parts.length == 3) {
                    int row = Integer.parseInt(parts[0]);
                    int col = Integer.parseInt(parts[1]);
                    int value = Integer.parseInt(parts[2]);
                    makeMove(row, col, value, false);
                    switchTurn();
                }
                break;

                
            case "UNDO_REQUEST":
                showUndoRequestDialog();
                break;
                
            case "UNDO_ACCEPT":
                performUndo();
                break;
                
            case "UNDO_DECLINE":
                Toast.makeText(this, "对手拒绝了撤销请求", Toast.LENGTH_SHORT).show();
                break;
                
            case "SURRENDER":
                endGame("对手投降，你获胜！");
                break;
                
            case "NEW_GAME":
                showNewGameDialog();
                break;
        }
    }
    
    private void showUndoRequestDialog() {
        new AlertDialog.Builder(this)
            .setTitle("撤销请求")
            .setMessage("对手请求撤销上一步，是否同意？")
            .setPositiveButton("同意", (dialog, which) -> {
                sendGameData("UNDO_ACCEPT", "");
                performUndo();
            })
            .setNegativeButton("拒绝", (dialog, which) -> {
                sendGameData("UNDO_DECLINE", "");
            })
            .show();
    }
    
    private void performUndo() {
        if (!moveHistory.isEmpty()) {
            GameMove lastMove = moveHistory.remove(moveHistory.size() - 1);
            gameBoard[lastMove.row][lastMove.col] = 0;
            
            if (lastMove.isMyMove) {
                myMoves--;
            } else {
                opponentMoves--;
            }
            
            gameBoardView.setBoard(gameBoard);
            updateGameState();
            
            Toast.makeText(this, "已撤销上一步", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void showNewGameDialog() {
        new AlertDialog.Builder(this)
            .setTitle("新游戏")
            .setMessage("对手想开始新游戏，是否同意？")
            .setPositiveButton("同意", (dialog, which) -> {
                requestNewGame();
            })
            .setNegativeButton("拒绝", null)
            .show();
    }
    
    @Override
    public void onError(String error) {
        runOnUiThread(() -> {
            Toast.makeText(this, "错误: " + error, Toast.LENGTH_LONG).show();
            Log.e(TAG, "蓝牙错误: " + error);
        });
    }
    
    private void showExitDialog() {
        new AlertDialog.Builder(this)
            .setTitle("退出游戏")
            .setMessage("确定要退出游戏吗？")
            .setPositiveButton("确定", (dialog, which) -> finish())
            .setNegativeButton("取消", null)
            .show();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isServiceBound) {
            unbindService(serviceConnection);
            isServiceBound = false;
        }
    }
} 