package com.example.myapplication;

import android.annotation.SuppressLint;

import androidx.annotation.NonNull;

import java.util.HashMap;
import java.util.Map;

/**
 * 排行榜条目类 - 适配Firebase Realtime Database
 */
public class LeaderboardEntry {
    // 玩家ID
    private String playerId;
    // 玩家名称
    private String playerName;
    // 移动次数
    private int moves;
    // 时间秒
    private long timeSeconds;
    // 游戏模式
    private String gameMode;
    // 时间戳
    private long timestamp;
    // Firebase数据库的key
    private String key; // Firebase数据库的key

    // 默认构造函数（Firebase需要）
    public LeaderboardEntry() {
    }

    // 完整构造函数
    public LeaderboardEntry(String playerId, String playerName, int moves, long timeSeconds, String gameMode, long timestamp) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.moves = moves;
        this.timeSeconds = timeSeconds;
        this.gameMode = gameMode;
        this.timestamp = timestamp;
    }

    // 获取玩家ID
    public String getPlayerId() {
        return playerId;
    }

    // 设置玩家ID
    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }

    // 获取玩家名称
    public String getPlayerName() {
        return playerName;
    }

    // 设置玩家名称
    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    // 获取移动次数
    public int getMoves() {
        return moves;
    }

    // 设置移动次数
    public void setMoves(int moves) {
        this.moves = moves;
    }

    // 获取时间秒
    public long getTimeSeconds() {
        return timeSeconds;
    }

    // 设置时间秒
    public void setTimeSeconds(long timeSeconds) {
        this.timeSeconds = timeSeconds;
    }

    // 获取游戏模式
    public String getGameMode() {
        return gameMode;
    }

    // 设置游戏模式
    public void setGameMode(String gameMode) {
        this.gameMode = gameMode;
    }

    // 获取时间戳
    public long getTimestamp() {
        return timestamp;
    }

    // 设置时间戳
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    // 获取Firebase数据库的key
    public String getKey() {
        return key;
    }

    // 设置Firebase数据库的key
    public void setKey(String key) {
        this.key = key;
    }

    /**
     * 转换为Firebase Map格式
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("playerId", playerId);
        map.put("playerName", playerName);
        map.put("moves", moves);
        map.put("timeSeconds", timeSeconds);
        map.put("gameMode", gameMode);
        map.put("timestamp", timestamp);
        return map;
    }

    /**
     * 从Firebase Map创建对象
     */
    public static LeaderboardEntry fromMap(Map<String, Object> map, String key) {
        LeaderboardEntry entry = new LeaderboardEntry();
        entry.setKey(key);
        entry.setPlayerId((String) map.get("playerId"));
        entry.setPlayerName((String) map.get("playerName"));
        
        // 安全地处理数字类型转换
        Object movesObj = map.get("moves");
        if (movesObj instanceof Long) {
            entry.setMoves(((Long) movesObj).intValue());
        } else if (movesObj instanceof Integer) {
            entry.setMoves((Integer) movesObj);
        }
        
        Object timeObj = map.get("timeSeconds");
        if (timeObj instanceof Long) {
            entry.setTimeSeconds((Long) timeObj);
        }
        
        entry.setGameMode((String) map.get("gameMode"));
        
        Object timestampObj = map.get("timestamp");
        if (timestampObj instanceof Long) {
            entry.setTimestamp((Long) timestampObj);
        }
        
        return entry;
    }

    /**
     * 获取格式化的时间字符串
     */
    @SuppressLint("DefaultLocale")
    public String getFormattedTime() {
        long minutes = timeSeconds / 60;
        long seconds = timeSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    /**
     * 获取排名显示文本
     */
    @SuppressLint("DefaultLocale")
    public String getRankDisplay(int rank) {
        return String.format("#%d %s - %d步 (%s)", 
            rank, playerName, moves, getFormattedTime());
    }

    @NonNull
    @Override
    public String toString() {
        return "LeaderboardEntry{" +
                "playerId=''" + playerId + '\'' +
                ", playerName=''" + playerName + '\'' +
                ", moves=" + moves +
                ", timeSeconds=" + timeSeconds +
                ", gameMode=''" + gameMode + '\'' +
                ", timestamp=" + timestamp +
                "}";
    }
}