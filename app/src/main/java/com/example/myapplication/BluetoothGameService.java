package com.example.myapplication;

import android.annotation.SuppressLint;
import android.app.Service;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BluetoothGameService extends Service {
    private static final String TAG = "BluetoothGameService";
    private static final String SERVICE_NAME = "TakuzuGame";
    private static final UUID SERVICE_UUID = UUID.fromString("12345678-1234-5678-9abc-123456789abc");
    
    // 消息类型
    public static final int MESSAGE_DEVICE_FOUND = 1;
    public static final int MESSAGE_CONNECTION_STATE = 2;
    public static final int MESSAGE_GAME_DATA = 3;
    public static final int MESSAGE_CHAT = 4;
    
    // 连接状态
    public static final int STATE_NONE = 0;
    public static final int STATE_LISTENING = 1;
    public static final int STATE_CONNECTING = 2;
    public static final int STATE_CONNECTED = 3;
    public static final int STATE_CONNECTION_FAILED = 4;
    public static final int STATE_DISCONNECTED = 5;
    
    //蓝牙适配器
    private BluetoothAdapter bluetoothAdapter;
    //服务器监听线程
    private AcceptThread acceptThread;
    //客户端连接线程
    private ConnectThread connectThread;
    private ConnectedThread connectedThread;
    //连接状态
    private int connectionState = STATE_NONE;
    //消息处理器
    private Handler messageHandler;
    
    // 发现的设备列表
    private final List<BluetoothDevice> discoveredDevices = new ArrayList<>();
    private GameServiceListener gameServiceListener;
    
    // Binder类
    public class GameServiceBinder extends Binder {
        BluetoothGameService getService() {
            return BluetoothGameService.this;
        }
    }
    
    private final IBinder binder = new GameServiceBinder();
    
    // 游戏服务监听器接口
    public interface GameServiceListener {
        void onDeviceFound(BluetoothDevice device);
        void onConnectionStateChanged(int state);
        void onGameDataReceived(String data);
        void onChatMessageReceived(String message);
        void onError(String error);
    }
    
    //创建服务
    @Override
    public void onCreate() {
        super.onCreate();
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        messageHandler = new Handler(Looper.getMainLooper());
        
        // 注册蓝牙设备发现广播接收器
        IntentFilter filter = new IntentFilter();
        filter.addAction(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        registerReceiver(bluetoothReceiver, filter);
    }
    
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }
    
    @Override
    public void onDestroy() {
        super.onDestroy();
        stop();
        unregisterReceiver(bluetoothReceiver);
    }
    
    public void setGameServiceListener(GameServiceListener listener) {
        this.gameServiceListener = listener;
    }
    
    // 开始作为服务器监听连接
    @SuppressLint("MissingPermission")
    public synchronized void startAsServer() {
        Log.d(TAG, "开始作为服务器");
        
        //如果连接线程不为空，则取消连接
        if (connectThread != null) {
            connectThread.cancel();
            connectThread = null;
        }
        
        //如果连接线程不为空，则取消连接
        if (connectedThread != null) {
            connectedThread.cancel();
            connectedThread = null;
        }
        
        //如果服务器监听线程为空，则创建服务器监听线程
        if (acceptThread == null) {
            acceptThread = new AcceptThread();
            acceptThread.start();
        }
        
        //设置连接状态为监听
        setState(STATE_LISTENING);
    }
    
    // 连接到指定设备
    @SuppressLint("MissingPermission")
    public synchronized void connectToDevice(BluetoothDevice device) {
        Log.d(TAG, "连接到设备: " + device.getName());
        
        if (connectionState == STATE_CONNECTING && connectThread != null) {
            connectThread.cancel();
            connectThread = null;
        }
        
        if (connectedThread != null) {
            connectedThread.cancel();
            connectedThread = null;
        }
        
        connectThread = new ConnectThread(device);
        connectThread.start();
        setState(STATE_CONNECTING);
    }
    
    // 发送游戏数据
    public void sendGameData(int row, int col, int value) {
        try {
            JSONObject data = new JSONObject();
            data.put("type", "game_move");
            data.put("row", row);
            data.put("col", col);
            data.put("value", value);
            data.put("timestamp", System.currentTimeMillis());
            
            sendMessage(data.toString());
        } catch (JSONException e) {
            Log.e(TAG, "发送游戏数据失败", e);
        }
    }
    
    // 发送聊天消息
    public void sendChatMessage(String message) {
        try {
            JSONObject data = new JSONObject();
            data.put("type", "chat");
            data.put("message", message);
            data.put("timestamp", System.currentTimeMillis());
            
            sendMessage(data.toString());
        } catch (JSONException e) {
            Log.e(TAG, "发送聊天消息失败", e);
        }
    }
    
    // 发送游戏状态
    public void sendGameState(String gameState) {
        try {
            JSONObject data = new JSONObject();
            data.put("type", "game_state");
            data.put("state", gameState);
            data.put("timestamp", System.currentTimeMillis());
            
            sendMessage(data.toString());
        } catch (JSONException e) {
            Log.e(TAG, "发送游戏状态失败", e);
        }
    }
    
    // 发送游戏结果
    public void sendGameResult(String result) {
        Log.d(TAG, "=== 开始发送游戏结果 ===");
        Log.d(TAG, "结果类型: " + result);
        Log.d(TAG, "当前连接状态: " + (connectedThread != null ? "已连接" : "未连接"));
        
        try {
            JSONObject data = new JSONObject();
            data.put("type", "game_result");
            data.put("result", result);
            data.put("timestamp", System.currentTimeMillis());
            
            String message = data.toString();
            Log.d(TAG, "构建的游戏结果消息: " + message);
            Log.d(TAG, "调用sendMessage发送...");
            sendMessage(message);
            Log.d(TAG, "=== 游戏结果消息发送完成 ===");
        } catch (JSONException e) {
            Log.e(TAG, "发送游戏结果失败", e);
        }
    }
    
    // 发送游戏设置
    public void sendGameSettings(int boardSize) {
        try {
            JSONObject data = new JSONObject();
            data.put("type", "game_settings");
            data.put("boardSize", boardSize);
            data.put("timestamp", System.currentTimeMillis());
            
            String message = data.toString();
            Log.d(TAG, "发送游戏设置消息: " + message);
            sendMessage(message);
        } catch (JSONException e) {
            Log.e(TAG, "发送游戏设置失败", e);
        }
    }
    
    // 发送消息
    void sendMessage(String message) {
        Log.d(TAG, "sendMessage被调用，消息长度: " + message.length());
        Log.d(TAG, "消息内容: " + message);
        
        ConnectedThread thread;
        synchronized (this) {
            Log.d(TAG, "当前连接状态: " + connectionState + " (期望: " + STATE_CONNECTED + ")");
            if (connectionState != STATE_CONNECTED) {
                Log.w(TAG, "连接状态不正确，消息发送失败！");
                return;
            }
            thread = connectedThread;
        }
        
        Log.d(TAG, "连接线程: " + (thread != null ? "可用" : "null"));
        if (thread != null) {
            Log.d(TAG, "开始写入消息到蓝牙连接...");
            thread.write(message.getBytes());
            Log.d(TAG, "消息写入完成");
        } else {
            Log.e(TAG, "连接线程为null，无法发送消息");
        }
    }
    
    // 开始设备发现
    @SuppressLint("MissingPermission")
    public void startDiscovery() {
        Log.d(TAG, "开始设备发现");
        discoveredDevices.clear();
        
        if (bluetoothAdapter.isDiscovering()) {
            bluetoothAdapter.cancelDiscovery();
        }
        
        bluetoothAdapter.startDiscovery();
    }
    
    // 停止设备发现
    @SuppressLint("MissingPermission")
    public void stopDiscovery() {
        if (bluetoothAdapter.isDiscovering()) {
            bluetoothAdapter.cancelDiscovery();
        }
    }
    
    // 获取发现的设备列表
    public List<BluetoothDevice> getDiscoveredDevices() {
        return new ArrayList<>(discoveredDevices);
    }
    
    // 停止所有连接
    public synchronized void stop() {
        Log.d(TAG, "停止蓝牙服务");
        
        if (connectThread != null) {
            connectThread.cancel();
            connectThread = null;
        }
        
        if (connectedThread != null) {
            connectedThread.cancel();
            connectedThread = null;
        }
        
        if (acceptThread != null) {
            acceptThread.cancel();
            acceptThread = null;
        }
        
        setState(STATE_NONE);
    }
    
    // 设置连接状态
    private synchronized void setState(int state) {
        Log.d(TAG, "连接状态变化: " + connectionState + " -> " + state);
        connectionState = state;
        
        if (gameServiceListener != null) {
            messageHandler.post(() -> gameServiceListener.onConnectionStateChanged(state));
        }
    }
    
    public int getConnectionState() {
        return connectionState;
    }
    
    // 蓝牙设备发现广播接收器
    private final BroadcastReceiver bluetoothReceiver = new BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            
            if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (device != null && !discoveredDevices.contains(device)) {
                    discoveredDevices.add(device);
                    Log.d(TAG, "发现设备: " + device.getName() + " - " + device.getAddress());
                    
                    if (gameServiceListener != null) {
                        messageHandler.post(() -> gameServiceListener.onDeviceFound(device));
                    }
                }
            } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                Log.d(TAG, "设备发现完成");
            }
        }
    };
    
    // 服务器监听线程
    private class AcceptThread extends Thread {
        private final BluetoothServerSocket serverSocket;
        
        @SuppressLint("MissingPermission")
        public AcceptThread() {
            BluetoothServerSocket tmp = null;
            try {
                tmp = bluetoothAdapter.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SERVICE_UUID);
            } catch (IOException e) {
                Log.e(TAG, "创建服务器Socket失败", e);
            }
            serverSocket = tmp;
        }
        
        @Override
        public void run() {
            Log.d(TAG, "服务器监听线程开始");
            BluetoothSocket socket;
            
            while (connectionState != STATE_CONNECTED) {
                try {
                    socket = serverSocket.accept();
                } catch (IOException e) {
                    Log.e(TAG, "服务器Socket接受连接失败", e);
                    break;
                }
                
                if (socket != null) {
                    synchronized (BluetoothGameService.this) {
                        switch (connectionState) {
                            case STATE_LISTENING:
                            case STATE_CONNECTING:
                                connected(socket);
                                break;
                            case STATE_NONE:
                            case STATE_CONNECTED:
                                try {
                                    socket.close();
                                } catch (IOException e) {
                                    Log.e(TAG, "关闭Socket失败", e);
                                }
                                break;
                        }
                    }
                }
            }
            Log.d(TAG, "服务器监听线程结束");
        }
        
        public void cancel() {
            Log.d(TAG, "取消服务器监听线程");
            try {
                if (serverSocket != null) {
                    serverSocket.close();
                }
            } catch (IOException e) {
                Log.e(TAG, "关闭服务器Socket失败", e);
            }
        }
    }
    
    // 客户端连接线程
    private class ConnectThread extends Thread {
        private final BluetoothSocket socket;

        @SuppressLint("MissingPermission")
        public ConnectThread(BluetoothDevice device) {
            BluetoothSocket tmp = null;
            
            try {
                tmp = device.createRfcommSocketToServiceRecord(SERVICE_UUID);
            } catch (IOException e) {
                Log.e(TAG, "创建客户端Socket失败", e);
            }
            socket = tmp;
        }
        
        @SuppressLint("MissingPermission")
        @Override
        public void run() {
            Log.d(TAG, "客户端连接线程开始");
            bluetoothAdapter.cancelDiscovery();
            
            try {
                socket.connect();
            } catch (IOException e) {
                Log.e(TAG, "连接失败", e);
                try {
                    socket.close();
                } catch (IOException e2) {
                    Log.e(TAG, "关闭Socket失败", e2);
                }
                
                connectionState = STATE_CONNECTION_FAILED;
                if (gameServiceListener != null) {
                    messageHandler.post(() -> {
                        gameServiceListener.onConnectionStateChanged(STATE_CONNECTION_FAILED);
                        gameServiceListener.onError("连接失败: " + e.getMessage());
                    });
                }
                return;
            }
            
            synchronized (BluetoothGameService.this) {
                connectThread = null;
            }
            
            connected(socket);
        }
        
        public void cancel() {
            try {
                if (socket != null) {
                    socket.close();
                }
            } catch (IOException e) {
                Log.e(TAG, "关闭客户端Socket失败", e);
            }
        }
    }
    
    // 已连接通信线程
    private class ConnectedThread extends Thread {
        private final BluetoothSocket socket;
        private final InputStream inputStream;
        private final OutputStream outputStream;
        
        public ConnectedThread(BluetoothSocket socket) {
            Log.d(TAG, "创建连接通信线程");
            this.socket = socket;
            InputStream tmpIn = null;
            OutputStream tmpOut = null;
            
            try {
                tmpIn = socket.getInputStream();
                tmpOut = socket.getOutputStream();
            } catch (IOException e) {
                Log.e(TAG, "获取Socket流失败", e);
            }
            
            inputStream = tmpIn;
            outputStream = tmpOut;
        }
        
        @Override
        public void run() {
            Log.d(TAG, "连接通信线程开始");
            byte[] buffer = new byte[1024];
            int bytes;
            
            while (true) {
                try {
                    bytes = inputStream.read(buffer);
                    String receivedData = new String(buffer, 0, bytes);
                    Log.d(TAG, "收到数据: " + receivedData);
                    
                    handleReceivedData(receivedData);
                    
                } catch (IOException e) {
                    Log.e(TAG, "=== 连接断开检测 ===", e);
                    Log.d(TAG, "设置连接状态为断开: " + STATE_DISCONNECTED);
                    setState(STATE_DISCONNECTED);
                    if (gameServiceListener != null) {
                        Log.d(TAG, "通知监听器连接已断开");
                        messageHandler.post(() -> {
                            gameServiceListener.onConnectionStateChanged(STATE_DISCONNECTED);
                            gameServiceListener.onError("连接断开");
                        });
                    } else {
                        Log.w(TAG, "gameServiceListener为null，无法通知连接断开");
                    }
                    break;
                }
            }
        }
        
        public void write(byte[] bytes) {
            try {
                outputStream.write(bytes);
            } catch (IOException e) {
                Log.e(TAG, "发送数据失败，可能连接已断开", e);
                // 发送失败也可能表示连接断开
                setState(STATE_DISCONNECTED);
                if (gameServiceListener != null) {
                    messageHandler.post(() -> {
                        gameServiceListener.onConnectionStateChanged(STATE_DISCONNECTED);
                        gameServiceListener.onError("发送数据失败，连接可能已断开");
                    });
                }
            }
        }
        
        public void cancel() {
            try {
                if (socket != null) {
                    socket.close();
                }
            } catch (IOException e) {
                Log.e(TAG, "关闭连接Socket失败", e);
            }
        }
    }
    
    // 处理接收到的数据
    private void handleReceivedData(String data) {
        Log.d(TAG, "=== 收到数据 ===");
        Log.d(TAG, "数据内容: " + data);
        Log.d(TAG, "数据长度: " + data.length());
        
        try {
            Log.d(TAG, "开始解析JSON数据...");
            JSONObject jsonData = new JSONObject(data);
            Log.d(TAG, "JSON解析成功");
            String type = jsonData.getString("type");
            Log.d(TAG, "解析出的消息类型: " + type);
            
            Log.d(TAG, "检查gameServiceListener状态: " + (gameServiceListener != null ? "不为null" : "为null"));
            if (gameServiceListener != null) {
                Log.d(TAG, "gameServiceListener不为null，发送到主线程处理");
                messageHandler.post(() -> {
                    Log.d(TAG, "在主线程中处理消息类型: " + type);
                    switch (type) {
                        case "game_move":
                        case "game_state":
                        case "game_result":
                            Log.d(TAG, "处理游戏相关消息: " + type + "，调用onGameDataReceived");
                            gameServiceListener.onGameDataReceived(data);
                            Log.d(TAG, "onGameDataReceived调用完成");
                            break;
                        case "game_settings":
                            Log.d(TAG, "处理游戏设置消息，调用onGameDataReceived");
                            gameServiceListener.onGameDataReceived(data);
                            break;
                        case "NEW_GAME_REQUEST":
                        case "NEW_GAME_ACCEPT":
                        case "NEW_GAME_REJECT":
                            Log.d(TAG, "处理新游戏协议消息: " + type + "，调用onGameDataReceived");
                            gameServiceListener.onGameDataReceived(data);
                            Log.d(TAG, "新游戏协议消息处理完成");
                            break;
                        default:
                            Log.w(TAG, "未知消息类型: " + type);
                            break;
                    }
                });
                Log.d(TAG, "消息已提交到主线程处理");
            } else {
                Log.e(TAG, "gameServiceListener为null，无法处理消息！");
            }
            
        } catch (JSONException e) {
            Log.e(TAG, "解析JSON数据失败: " + e.getMessage(), e);
            Log.e(TAG, "问题数据: " + data);
        } catch (Exception e) {
            Log.e(TAG, "处理接收数据时发生未知错误: " + e.getMessage(), e);
        }
    }
    
    // 建立连接
    private synchronized void connected(BluetoothSocket socket) {
        Log.d(TAG, "已连接");
        
        if (connectThread != null) {
            connectThread.cancel();
            connectThread = null;
        }
        
        if (connectedThread != null) {
            connectedThread.cancel();
            connectedThread = null;
        }
        
        if (acceptThread != null) {
            acceptThread.cancel();
            acceptThread = null;
        }
        
        connectedThread = new ConnectedThread(socket);
        connectedThread.start();
        
        setState(STATE_CONNECTED);
    }
} 