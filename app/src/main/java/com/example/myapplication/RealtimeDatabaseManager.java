package com.example.myapplication;

import android.util.Log;
import androidx.annotation.NonNull;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.database.Query;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;

public class RealtimeDatabaseManager {
    // 日志标签
    private static final String TAG = "RealtimeDB";
    // 数据库引用
    private final DatabaseReference mDatabase;
    
    public RealtimeDatabaseManager() {
        // 获取Firebase Realtime Database实例
        mDatabase = FirebaseDatabase.getInstance().getReference();
    }
    
    // 写入数据到Realtime Database
    public void writeMessage(String message) {
        mDatabase.child("messages").push().setValue(message)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "消息写入成功: " + message);
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "消息写入失败", e);
            });
    }
    
    // 写入用户数据
    public void writeUser(String userId, String username, String email) {
        Map<String, Object> user = new HashMap<>();
        user.put("username", username);
        user.put("email", email);
        user.put("timestamp", System.currentTimeMillis());
        
        mDatabase.child("users").child(userId).setValue(user)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "用户数据写入成功: " + username);
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "用户数据写入失败", e);
            });
    }
    
    // 读取消息（实时监听）
    public void listenToMessages() {
        mDatabase.child("messages").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                Log.d(TAG, "收到消息更新，共 " + dataSnapshot.getChildrenCount() + " 条消息");
                for (DataSnapshot messageSnapshot : dataSnapshot.getChildren()) {
                    String message = messageSnapshot.getValue(String.class);
                    Log.d(TAG, "消息: " + message);
                }
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.w(TAG, "监听消息失败", error.toException());
            }
        });
    }
    
    // 读取单个用户数据
    public void getUser(String userId) {
        mDatabase.child("users").child(userId).get()
            .addOnCompleteListener(task -> {
                if (!task.isSuccessful()) {
                    Log.e(TAG, "获取用户数据失败", task.getException());
                } else {
                    DataSnapshot snapshot = task.getResult();
                    if (snapshot.exists()) {
                        Map<String, Object> userData = (Map<String, Object>) snapshot.getValue();
                        Log.d(TAG, "用户数据: " + userData);
                    } else {
                        Log.d(TAG, "用户不存在: " + userId);
                    }
                }
            });
    }
    
    // 更新用户特定字段
    public void updateUserField(String userId, String field, Object value) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("users/" + userId + "/" + field, value);
        
        mDatabase.updateChildren(updates)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "用户字段更新成功: " + field);
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "用户字段更新失败", e);
            });
    }
    

    // 删除数据
    public void deleteMessage(String messageId) {
        mDatabase.child("messages").child(messageId).removeValue()
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "消息删除成功");
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "消息删除失败", e);
            });
    }
    
    // 移除监听器
    public void removeListener(ValueEventListener listener) {
        mDatabase.removeEventListener(listener);
    }
    
    // 清理重复的游戏成绩数据
    public void cleanupDuplicateGameScores() {
        Log.d(TAG, "开始清理重复的游戏成绩数据...");
        
        // 删除整个gameScores节点，因为我们只使用leaderboard
        mDatabase.child("gameScores").removeValue()
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "✅ 重复的gameScores数据已清理");
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "❌ 清理gameScores数据失败", e);
            });
    }

    // ==================== 排行榜相关方法 ====================
    
    /**
     * 保存排行榜记录
     */
    public void saveLeaderboardEntry(String playerId, String playerName, int moves, long timeSeconds, String gameMode) {
        LeaderboardEntry entry = new LeaderboardEntry(playerId, playerName, moves, timeSeconds, gameMode, System.currentTimeMillis());
        
        // 使用推送key来避免重复
        String entryKey = mDatabase.child("leaderboard").push().getKey();
        if (entryKey != null) {
            mDatabase.child("leaderboard").child(entryKey).setValue(entry.toMap())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "排行榜记录保存成功: " + playerName + " - " + moves + "步");
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "排行榜记录保存失败", e);
                });
        }
    }
    
    /**
     * 获取排行榜数据（按步数排序）
     */
    public void getLeaderboard(String gameMode, int limit, LeaderboardCallback callback) {
        Query query = mDatabase.child("leaderboard")
                .orderByChild("moves")
                .limitToFirst(limit);
        
        // 如果指定了游戏模式，需要在客户端过滤
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<LeaderboardEntry> entries = new ArrayList<>();
                for (DataSnapshot entrySnapshot : dataSnapshot.getChildren()) {
                    Map<String, Object> entryMap = (Map<String, Object>) entrySnapshot.getValue();
                    if (entryMap != null) {
                        LeaderboardEntry entry = LeaderboardEntry.fromMap(entryMap, entrySnapshot.getKey());
                        
                        // 如果指定了游戏模式，进行过滤
                        if (gameMode == null || gameMode.equals(entry.getGameMode())) {
                            entries.add(entry);
                        }
                    }
                }
                
                Log.d(TAG, "获取到排行榜数据: " + entries.size() + "条记录");
                callback.onSuccess(entries);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "获取排行榜数据失败", error.toException());
                callback.onFailure(error.toException());
            }
        });
    }
    
    /**
     * 实时监听排行榜变化
     */
    public ValueEventListener listenToLeaderboard(String gameMode, int limit, LeaderboardCallback callback) {
        Query query = mDatabase.child("leaderboard")
                .orderByChild("moves")
                .limitToFirst(limit);
        
        ValueEventListener listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<LeaderboardEntry> entries = new ArrayList<>();
                for (DataSnapshot entrySnapshot : dataSnapshot.getChildren()) {
                    Map<String, Object> entryMap = (Map<String, Object>) entrySnapshot.getValue();
                    if (entryMap != null) {
                        LeaderboardEntry entry = LeaderboardEntry.fromMap(entryMap, entrySnapshot.getKey());
                        
                        // 如果指定了游戏模式，进行过滤
                        if (gameMode == null || gameMode.equals(entry.getGameMode())) {
                            entries.add(entry);
                        }
                    }
                }
                
                Log.d(TAG, "排行榜实时更新: " + entries.size() + "条记录");
                callback.onSuccess(entries);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "排行榜监听失败", error.toException());
                callback.onFailure(error.toException());
            }
        };
        
        query.addValueEventListener(listener);
        return listener;
    }
    
    /**
     * 获取玩家的最佳记录
     */
    public void getPlayerBestScore(String playerId, String gameMode, LeaderboardCallback callback) {
        // 查询玩家的最佳记录
        Query query = mDatabase.child("leaderboard")
                .orderByChild("playerId")
                .equalTo(playerId);
        
                // 添加值事件监听器
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<LeaderboardEntry> playerEntries = new ArrayList<>();
                for (DataSnapshot entrySnapshot : dataSnapshot.getChildren()) {
                    Map<String, Object> entryMap = (Map<String, Object>) entrySnapshot.getValue();
                    if (entryMap != null) {
                        LeaderboardEntry entry = LeaderboardEntry.fromMap(entryMap, entrySnapshot.getKey());
                        
                        // 如果指定了游戏模式，进行过滤
                        if (gameMode == null || gameMode.equals(entry.getGameMode())) {
                            playerEntries.add(entry);
                        }
                    }
                }
                
                // 找出最佳记录（步数最少）
                LeaderboardEntry bestEntry = null;
                for (LeaderboardEntry entry : playerEntries) {
                    if (bestEntry == null || entry.getMoves() < bestEntry.getMoves()) {
                        bestEntry = entry;
                    }
                }
                // 创建结果列表
                List<LeaderboardEntry> result = new ArrayList<>();
                if (bestEntry != null) {
                    result.add(bestEntry);
                }
                
                Log.d(TAG, "获取到玩家最佳记录: " + (bestEntry != null ? bestEntry.getMoves() + "步" : "无记录"));
                callback.onSuccess(result);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "获取玩家最佳记录失败", error.toException());
                callback.onFailure(error.toException());
            }
        });
    }
    
    /**
     * 删除排行榜记录
     */
    public void deleteLeaderboardEntry(String entryKey) {
        mDatabase.child("leaderboard").child(entryKey).removeValue()
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "排行榜记录删除成功");
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "排行榜记录删除失败", e);
            });
    }
    
    /**
     * 排行榜回调接口
     */
    public interface LeaderboardCallback {
        void onSuccess(List<LeaderboardEntry> entries);
        void onFailure(Exception e);
    }
} 