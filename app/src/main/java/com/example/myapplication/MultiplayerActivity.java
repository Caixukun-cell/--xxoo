package com.example.myapplication;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.IBinder;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textview.MaterialTextView;

import java.util.ArrayList;
import java.util.List;

public class MultiplayerActivity extends AppCompatActivity implements BluetoothGameService.GameServiceListener {
    // 标签
    private static final String TAG = "MultiplayerActivity";
    //
    // 请求启用蓝牙
    private static final int REQUEST_ENABLE_BT = 1;
    // 请求权限
    private static final int REQUEST_PERMISSIONS = 2;
    // 蓝牙适配器
    private BluetoothAdapter bluetoothAdapter;
    // 蓝牙服务
    private BluetoothGameService bluetoothService;
    // 是否已绑定服务
    private boolean isServiceBound = false;
    //
    // UI组件
    private MaterialTextView statusText;
    // 创建房间按钮
    private MaterialButton createRoomButton;
    // 刷新按钮
    private MaterialButton refreshButton;
    // 返回按钮
    private MaterialButton backButton;
    // 加载指示器
    private CircularProgressIndicator loadingIndicator;
    // 设备列表
    private RecyclerView devicesRecyclerView;
    // 状态卡片
    private MaterialCardView statusCard;
    
    // 难度选择组件
    private MaterialButton easyModeButton;
    private MaterialButton normalModeButton;
    private MaterialButton hardModeButton;
    private MaterialTextView selectedDifficultyText;
    
    // 设备列表适配器
    private DeviceListAdapter deviceAdapter;
    // 设备列表
    private final List<BluetoothDevice> deviceList = new ArrayList<>();
    // 是否已跳转到游戏
    private boolean hasJumpedToGame = false;
    
    // 游戏设置
    private int selectedBoardSize = 8; // 默认普通难度
    private boolean isRoomCreator = false; // 是否是房间创建者
    private boolean receivedGameSettings = false; // 是否已收到游戏设置
    
    @Override
    // 重写onCreate方法
    protected void onCreate(Bundle savedInstanceState) {
        // 调用父类onCreate方法
        super.onCreate(savedInstanceState);
        // 设置布局
        setContentView(R.layout.activity_multiplayer);
        // 初始化视图
        initViews();
        setupUI();
        // 获取蓝牙适配器
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        // 检查蓝牙适配器是否为空
        if (bluetoothAdapter == null) {
            Toast.makeText(this, "设备不支持蓝牙", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        // 检查权限
        checkPermissions();
    }
    
    // 初始化视图
    @SuppressLint("WrongViewCast")
    private void initViews() {
        // 状态文本
        statusText = findViewById(R.id.statusText);
        // 创建房间按钮
        createRoomButton = findViewById(R.id.createRoomButton);
        // 刷新按钮
        refreshButton = findViewById(R.id.refreshButton);
        // 返回按钮
        backButton = findViewById(R.id.backButton);
        // 加载指示器
        loadingIndicator = findViewById(R.id.loadingIndicator);
        // 设备列表
        devicesRecyclerView = findViewById(R.id.devicesRecyclerView);
        // 状态卡片
        statusCard = findViewById(R.id.statusCard);
        
        // 初始化难度选择组件
        easyModeButton = findViewById(R.id.easyModeButton);
        // 普通模式按钮
        normalModeButton = findViewById(R.id.normalModeButton);
        // 困难模式按钮
        hardModeButton = findViewById(R.id.hardModeButton);
        // 选择难度文本
        selectedDifficultyText = findViewById(R.id.selectedDifficultyText);
    }
    
    // 设置UI
    private void setupUI() {
        // 设备列表适配器
        deviceAdapter = new DeviceListAdapter(deviceList, this::connectToDevice);
        // 设备列表布局管理器
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        // 设置设备列表布局管理器
        devicesRecyclerView.setLayoutManager(layoutManager);
        // 设置设备列表适配器
        devicesRecyclerView.setAdapter(deviceAdapter);
        
        // 优化RecyclerView性能
        devicesRecyclerView.setHasFixedSize(true);
        devicesRecyclerView.setItemAnimator(null); // 禁用动画以提高性能
        devicesRecyclerView.setNestedScrollingEnabled(true);
        
        // 按钮点击事件
        createRoomButton.setOnClickListener(v -> createRoom());
        refreshButton.setOnClickListener(v -> refreshDevices());
        backButton.setOnClickListener(v -> finish());
        
        // 难度选择按钮事件
        easyModeButton.setOnClickListener(v -> selectDifficulty(6, "简单模式 (6×6)"));
        normalModeButton.setOnClickListener(v -> selectDifficulty(8, "普通模式 (8×8)"));
        hardModeButton.setOnClickListener(v -> selectDifficulty(10, "困难模式 (10×10)"));
        
        // 默认选择普通难度
        selectDifficulty(8, "普通模式 (8×8)");
        
        updateUI(BluetoothGameService.STATE_NONE);
    }
    
    // 选择难度
    @SuppressLint("SetTextI18n")
    private void selectDifficulty(int boardSize, String description) {
        selectedBoardSize = boardSize;
        selectedDifficultyText.setText("当前选择: " + description);
        
        // 更新按钮状态
        resetDifficultyButtons();
        switch (boardSize) {
            case 6:
                easyModeButton.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.md_theme_primary)));
                break;
            case 8:
                normalModeButton.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.md_theme_primary)));
                break;
            case 10:
                hardModeButton.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.md_theme_primary)));
                break;
        }
    }
    
    // 更新难度按钮
    private void updateDifficultyButtons(int boardSize) {
        resetDifficultyButtons();
        switch (boardSize) {
            case 6:
                easyModeButton.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.md_theme_primary)));
                break;
            case 8:
                normalModeButton.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.md_theme_primary)));
                break;
            case 10:
                hardModeButton.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.md_theme_primary)));
                break;
        }
    }
    
    // 重置难度按钮
    private void resetDifficultyButtons() {
        easyModeButton.setBackgroundTintList(ColorStateList.valueOf(
            ContextCompat.getColor(this, R.color.md_theme_tertiaryContainer)));
        normalModeButton.setBackgroundTintList(ColorStateList.valueOf(
            ContextCompat.getColor(this, R.color.md_theme_secondaryContainer)));
        hardModeButton.setBackgroundTintList(ColorStateList.valueOf(
            ContextCompat.getColor(this, R.color.md_theme_errorContainer)));
    }
    
    // 检查权限
    private void checkPermissions() {
        List<String> permissionsNeeded = new ArrayList<>();
        
        // 检查蓝牙权限
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH) != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.BLUETOOTH);
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_ADMIN) != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.BLUETOOTH_ADMIN);
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }
        
        // Android 12+ 权限
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.BLUETOOTH_SCAN);
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.BLUETOOTH_ADVERTISE);
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.BLUETOOTH_CONNECT);
            }
        }
        
        // 如果权限不足，则请求权限
        if (!permissionsNeeded.isEmpty()) {
            ActivityCompat.requestPermissions(this, 
                permissionsNeeded.toArray(new String[0]), REQUEST_PERMISSIONS);
        } else {
            checkBluetoothEnabled();
        }
    }
    
    // 检查蓝牙是否启用
    private void checkBluetoothEnabled() {
        if (!bluetoothAdapter.isEnabled()) {
            Intent enableBtIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                startActivityForResult(enableBtIntent, REQUEST_ENABLE_BT);
            }
        } else {
            bindBluetoothService();
        }
    }
    
    // 绑定蓝牙服务
    private void bindBluetoothService() {
        Intent intent = new Intent(this, BluetoothGameService.class);
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
    }
    
    // 蓝牙服务连接
    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        // 蓝牙服务连接成功
        public void onServiceConnected(ComponentName name, IBinder service) {
            // 获取蓝牙服务
            BluetoothGameService.GameServiceBinder binder = (BluetoothGameService.GameServiceBinder) service;
            // 设置蓝牙服务
            bluetoothService = binder.getService();
            // 设置蓝牙服务监听器
            bluetoothService.setGameServiceListener(MultiplayerActivity.this);
            // 设置是否已绑定服务
            isServiceBound = true;
            // 更新UI
            Log.d(TAG, "蓝牙服务已连接");
            updateUI(bluetoothService.getConnectionState());
        }
        
        @Override
        // 蓝牙服务连接断开
        public void onServiceDisconnected(ComponentName name) {
            // 设置蓝牙服务为空
            bluetoothService = null;
            // 设置是否已绑定服务为false
            isServiceBound = false;
            // 打印日志
            Log.d(TAG, "蓝牙服务已断开");
        }
    };
    
    // 创建房间
    @SuppressLint("SetTextI18n")
    private void createRoom() {
        if (bluetoothService == null) return;
        
        // 获取难度文本
        String difficultyText = getDifficultyText(selectedBoardSize);
        
        // 创建房间对话框
        new AlertDialog.Builder(this)
            .setTitle("🏠 创建游戏房间")
            .setMessage("创建房间后，你将成为房主等待其他玩家加入。\n\n当前设置：\n• 游戏难度：" + difficultyText + "\n• 棋盘大小：" + selectedBoardSize + "×" + selectedBoardSize + "\n\n请确保：\n• 蓝牙已开启并可被发现\n• 保持在此界面等待连接")
            .setPositiveButton("创建房间", (dialog, which) -> {
                isRoomCreator = true; // 设置为房间创建者
                bluetoothService.startAsServer();
                statusText.setText("正在创建房间（" + difficultyText + "），等待玩家加入...");
                createRoomButton.setEnabled(false);
                refreshButton.setEnabled(false);
                loadingIndicator.setVisibility(View.VISIBLE);
                statusCard.setCardBackgroundColor(getColor(R.color.md_theme_primaryContainer));
                Toast.makeText(this, "房间已创建，等待其他玩家加入", Toast.LENGTH_LONG).show();
            })
            .setNegativeButton("取消", null)
            .show();
    }
    
    // 获取难度文本
    private String getDifficultyText(int boardSize) {
        switch (boardSize) {
            case 6: return "简单";
            case 8: return "普通";
            case 10: return "困难";
            default: return "普通";
        }
    }
    
    // 刷新设备
    @SuppressLint("MissingPermission")
    private void refreshDevices() {
        if (bluetoothService == null) return;
        
        // 显示搜索对话框
        new AlertDialog.Builder(this)
            .setTitle("🔍 加入游戏房间")
            .setMessage("开始搜索附近的游戏房间。\n\n请确保：\n• 对方已创建房间\n• 两台设备距离较近\n• 蓝牙已开启")
            .setPositiveButton("开始搜索", (dialog, which) -> {
                startDeviceSearch();
            })
            .setNegativeButton("取消", null)
            .show();
    }
    
    // 开始搜索设备
    @SuppressLint({"MissingPermission", "NotifyDataSetChanged", "SetTextI18n"})
    private void startDeviceSearch() {
        // 清空设备列表
        deviceList.clear();
        // 首先添加已配对的设备
        if (bluetoothAdapter != null && bluetoothAdapter.getBondedDevices() != null) {
            for (BluetoothDevice device : bluetoothAdapter.getBondedDevices()) {
                if (!deviceList.contains(device)) {
                    deviceList.add(device);
                }
            }
        }

        deviceAdapter.notifyDataSetChanged();
        
        // 然后开始搜索新设备
        bluetoothService.startDiscovery();
        
        // 设置加载指示器为可见
        loadingIndicator.setVisibility(View.VISIBLE);
        refreshButton.setEnabled(false);
        createRoomButton.setEnabled(false);
        statusCard.setCardBackgroundColor(getColor(R.color.md_theme_secondaryContainer));
        
        if (deviceList.isEmpty()) {
            statusText.setText("正在搜索游戏房间...");
        } else {
            statusText.setText("已显示 " + deviceList.size() + " 个设备，继续搜索中...");
        }
        
        // 15秒后停止搜索
        new android.os.Handler().postDelayed(() -> {
            if (bluetoothService != null) {
                bluetoothService.stopDiscovery();
            }
            loadingIndicator.setVisibility(View.GONE);
            refreshButton.setEnabled(true);
            createRoomButton.setEnabled(true);
            statusCard.setCardBackgroundColor(getColor(R.color.md_theme_surfaceVariant));
            
            if (deviceList.isEmpty()) {
                statusText.setText("未发现游戏房间，请确保对方已创建房间");
                Toast.makeText(this, "未发现游戏房间，请重试或让对方先创建房间", Toast.LENGTH_LONG).show();
            } else {
                statusText.setText("搜索完成，点击设备加入房间");
            }
        }, 15000);
    }
    
    // 连接到设备
    @SuppressLint("MissingPermission")
    private void connectToDevice(BluetoothDevice device) {
        if (bluetoothService == null) return;
        
        // 停止搜索
        bluetoothService.stopDiscovery();
        
        // 获取设备名称
        String deviceName = device.getName() != null ? device.getName() : "未知设备";
        // 获取设备地址
        String deviceAddress = device.getAddress();
        
        // 连接到设备对话框
        new AlertDialog.Builder(this)
            .setTitle("🔗 连接到游戏房间")
            .setMessage("确定要连接到以下设备的游戏房间吗？\n\n" +
                       "设备名称: " + deviceName + "\n" +
                       "设备地址: " + deviceAddress + "\n\n" +
                       "连接后将直接开始游戏。")
            .setPositiveButton("连接", (dialog, which) -> {
                updateUI(BluetoothGameService.STATE_CONNECTING);
                bluetoothService.connectToDevice(device);
                Toast.makeText(this, "正在连接到 " + deviceName, Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("取消", null)
            .show();
    }
    
    // 更新UI
    private void updateUI(int state) {
        // 根据状态更新UI
        switch (state) {
            case BluetoothGameService.STATE_NONE:
                statusText.setText("选择游戏模式");
                statusCard.setCardBackgroundColor(getColor(R.color.md_theme_surfaceVariant));
                loadingIndicator.setVisibility(View.GONE);
                createRoomButton.setEnabled(true);
                refreshButton.setEnabled(true);
                break;
                
            case BluetoothGameService.STATE_LISTENING:
                statusText.setText("🏠 房间已创建，等待玩家加入...");
                statusCard.setCardBackgroundColor(getColor(R.color.md_theme_primaryContainer));
                loadingIndicator.setVisibility(View.VISIBLE);
                createRoomButton.setEnabled(false);
                refreshButton.setEnabled(false);
                break;
                
            case BluetoothGameService.STATE_CONNECTING:
                statusText.setText("🔗 正在连接游戏房间...");
                statusCard.setCardBackgroundColor(getColor(R.color.md_theme_secondaryContainer));
                loadingIndicator.setVisibility(View.VISIBLE);
                createRoomButton.setEnabled(false);
                refreshButton.setEnabled(false);
                break;
                
            case BluetoothGameService.STATE_CONNECTED:
                statusText.setText("✅ 已连接，准备开始游戏！");
                statusCard.setCardBackgroundColor(getColor(R.color.md_theme_tertiaryContainer));
                loadingIndicator.setVisibility(View.GONE);
                createRoomButton.setEnabled(false);
                refreshButton.setEnabled(false);
                
                // 如果是房间创建者，发送游戏设置
                if (isRoomCreator) {
                    bluetoothService.sendGameSettings(selectedBoardSize);
                    Log.d(TAG, "房间创建者发送游戏设置: " + selectedBoardSize);
                }
                
                // 延迟2秒后跳转到游戏界面
                new android.os.Handler().postDelayed(() -> {
                    if (!hasJumpedToGame) {
                        hasJumpedToGame = true;
                        Intent intent = new Intent(this, MainActivity.class);
                        intent.putExtra("isMultiplayer", true);
                        // 使用selectedBoardSize，加入者的已经在收到消息时更新了
                        intent.putExtra(StartActivity.EXTRA_BOARD_SIZE, selectedBoardSize);
                        Log.d(TAG, "跳转到游戏界面，难度: " + selectedBoardSize + ", 是房间创建者: " + isRoomCreator);
                        startActivity(intent);
                        // 延迟5秒后finish，给MainActivity足够时间绑定服务
                        new android.os.Handler().postDelayed(this::finish, 5000);
                    }
                }, 2000);
                break;
                
            case BluetoothGameService.STATE_CONNECTION_FAILED:
                statusText.setText("❌ 连接失败，请重试");
                statusCard.setCardBackgroundColor(getColor(R.color.md_theme_errorContainer));
                loadingIndicator.setVisibility(View.GONE);
                createRoomButton.setEnabled(true);
                refreshButton.setEnabled(true);
                Toast.makeText(this, "连接失败，请检查蓝牙设置后重试", Toast.LENGTH_LONG).show();
                break;
                
            case BluetoothGameService.STATE_DISCONNECTED:
                statusText.setText("💔 对手离开了房间");
                statusCard.setCardBackgroundColor(getColor(R.color.md_theme_errorContainer));
                loadingIndicator.setVisibility(View.GONE);
                createRoomButton.setEnabled(true);
                refreshButton.setEnabled(true);
                Toast.makeText(this, "对手离开了房间，请重新创建或加入房间", Toast.LENGTH_LONG).show();
                break;
        }
    }
    
    // 请求权限结果
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        
        // 如果请求权限结果为REQUEST_PERMISSIONS
        if (requestCode == REQUEST_PERMISSIONS) {
            // 设置所有权限都已授予
            boolean allGranted = true;
            // 遍历权限结果
            for (int result : grantResults) {
                // 如果权限未授予
                if (result != PackageManager.PERMISSION_GRANTED) {
                    // 设置所有权限都未授予
                    allGranted = false;
                    break;
                }
            }
            
            // 如果所有权限都已授予
            if (allGranted) {
                // 检查蓝牙是否启用
                checkBluetoothEnabled();
                // 如果所有权限都未授予
            } else {
                Toast.makeText(this, "需要蓝牙权限才能使用多人游戏功能", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }
    
    // 重写onActivityResult方法
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        //
        // 如果请求权限结果为REQUEST_ENABLE_BT
        if (requestCode == REQUEST_ENABLE_BT) {
            // 如果结果为RESULT_OK
            if (resultCode == RESULT_OK) {
                // 绑定蓝牙服务
                bindBluetoothService();
            } else {
                // 如果结果为RESULT_CANCELED
                Toast.makeText(this, "需要启用蓝牙才能使用多人游戏功能", Toast.LENGTH_LONG).show();
                finish();
            }
            } else {
                Toast.makeText(this, "需要启用蓝牙才能使用多人游戏功能", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }
    
    // 启动蓝牙对战界面
    private void startBluetoothBattle() {
        // 检查蓝牙是否可用
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled()) {
            Toast.makeText(this, "请先开启蓝牙", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // 启动蓝牙对战界面
        Intent intent = new Intent(this, BluetoothBattleActivity.class);
        intent.putExtra("isHost", true); // 作为主机创建游戏
        intent.putExtra("boardSize", selectedBoardSize); // 传递选择的棋盘大小
        startActivity(intent);
    }
    
    // 重写onDestroy方法
    @Override
    protected void onDestroy() {
        super.onDestroy();
        
        // 如果已绑定服务且蓝牙服务不为空
        if (isServiceBound && bluetoothService != null) {
            // 停止搜索
            bluetoothService.stopDiscovery();
            
            // 如果还没跳转到游戏，或者蓝牙连接已断开，则解绑服务
            if (!hasJumpedToGame || bluetoothService.getConnectionState() != BluetoothGameService.STATE_CONNECTED) {
                bluetoothService.setGameServiceListener(null);
                unbindService(serviceConnection);
            } else {
                // 已跳转到游戏且连接正常，不清除监听器，让MainActivity来接管
                // 注意：不调用setGameServiceListener(null)，保持监听器有效
                Log.d(TAG, "游戏已开始，保持蓝牙监听器有效，让MainActivity接管");
                unbindService(serviceConnection);
            }
        }
    }
    
    // BluetoothGameService.GameServiceListener 实现
    @SuppressLint("SetTextI18n")
    @Override
    // 重写onDeviceFound方法
    public void onDeviceFound(BluetoothDevice device) {
        // 如果设备列表不包含设备
        if (!deviceList.contains(device)) {
            // 添加设备到设备列表
            deviceList.add(device);
            // 通知设备列表适配器
            deviceAdapter.notifyItemInserted(deviceList.size() - 1);
            // 如果设备列表大小为1
            
            if (deviceList.size() == 1) {
                statusText.setText("发现 " + deviceList.size() + " 个设备");
            } else {
                statusText.setText("发现 " + deviceList.size() + " 个设备");
            }
        }
    }
    
    // 重写onConnectionStateChanged方法
    @Override
    public void onConnectionStateChanged(int state) {
        updateUI(state);
    }
    
    // 重写onGameDataReceived方法
    @SuppressLint("SetTextI18n")
    @Override
    public void onGameDataReceived(String data) {
        // 解析游戏数据
        try {
            org.json.JSONObject json = new org.json.JSONObject(data);
            String type = json.getString("type");
            
            if ("game_settings".equals(type)) {
                int receivedBoardSize = json.getInt("boardSize");
                Log.d(TAG, "收到游戏设置: " + receivedBoardSize);
                
                if (!isRoomCreator) {
                    // 只有加入者才使用收到的设置
                    selectedBoardSize = receivedBoardSize;
                    receivedGameSettings = true;
                    Log.d(TAG, "加入者更新难度为: " + selectedBoardSize);
                    
                    // 更新UI显示
                    runOnUiThread(() -> {
                        String difficultyText = getDifficultyText(selectedBoardSize);
                        selectedDifficultyText.setText(difficultyText);
                        updateDifficultyButtons(selectedBoardSize);
                        statusText.setText("✅ 已接收房主设置（" + difficultyText + "），准备开始游戏！");
                    });
                }
            }
        } catch (org.json.JSONException e) {
            Log.e(TAG, "解析游戏设置失败", e);
        }
    }
    
    @Override
    public void onChatMessageReceived(String message) {
        // 在这个界面不需要处理聊天消息
    }
    
    @Override
    public void onError(String error) {
        runOnUiThread(() -> {
            Toast.makeText(this, "错误: " + error, Toast.LENGTH_LONG).show();
            updateUI(BluetoothGameService.STATE_NONE);
        });
    }
} 