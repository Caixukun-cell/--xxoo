package com.example.myapplication;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;

// 排行榜活动
public class LeaderboardActivity extends AppCompatActivity {
    // 标签
    private static final String TAG = "LeaderboardActivity";
    
    // 按钮
    private Button btnBack, btnRefresh;
    // 全局按钮
    private Button btnGlobal, btnSingle, btnMultiplayer;
    // 进度条
    private ProgressBar progressBar;
    // 排行榜容器
    private LinearLayout leaderboardContainer;
    // 信息文本
    private TextView tvInfo;
    
    // 实时数据库管理器
    private RealtimeDatabaseManager databaseManager;
    // 当前模式
    private String currentMode = "global"; // "global", "single", "multiplayer"
    
    // 重写onCreate方法
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // 调用父类onCreate方法
        super.onCreate(savedInstanceState);
        // 设置布局
        setContentView(R.layout.activity_leaderboard);
        
        // 初始化视图
        initViews();
        // 初始化Firebase
        initFirebase();
        // 设置监听器
        setupListeners();
        
        // 默认加载全球排行榜
        loadLeaderboard("global");
    }
    
    // 初始化视图
    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        btnRefresh = findViewById(R.id.btnRefresh);
        btnGlobal = findViewById(R.id.btnGlobal);
        btnSingle = findViewById(R.id.btnSingle);
        btnMultiplayer = findViewById(R.id.btnMultiplayer);
        progressBar = findViewById(R.id.progressBar);
        leaderboardContainer = findViewById(R.id.leaderboardContainer);
        tvInfo = findViewById(R.id.tvInfo);
    }
    
    // 初始化Firebase
    private void initFirebase() {
        databaseManager = new RealtimeDatabaseManager();
    }
    
    // 设置监听器
    private void setupListeners() {
        // 返回按钮
        btnBack.setOnClickListener(v -> finish());
        // 刷新按钮
        btnRefresh.setOnClickListener(v -> {
            loadLeaderboard(currentMode);
        });
        // 全局按钮
        btnGlobal.setOnClickListener(v -> {
            loadLeaderboard("global");
        });
        // 单人按钮
        btnSingle.setOnClickListener(v -> {
            loadLeaderboard("single");
        });
        // 多人按钮
        btnMultiplayer.setOnClickListener(v -> {
            loadLeaderboard("multiplayer");
        });
    }
    
    // 加载排行榜
    private void loadLeaderboard(String mode) {
        currentMode = mode;
        updateTabUI(mode);
        showLoading(true);
        // 排行榜回调
        RealtimeDatabaseManager.LeaderboardCallback callback = 
            new RealtimeDatabaseManager.LeaderboardCallback() {
                @Override
                // 成功回调
                public void onSuccess(List<LeaderboardEntry> entries) {
                    runOnUiThread(() -> {
                        // 显示加载状态
                        showLoading(false);
                        // 显示排行榜
                        displayLeaderboard(entries, mode);
                    });
                }
                // 失败回调
                @Override
                public void onFailure(Exception e) {
                    runOnUiThread(() -> {
                        showLoading(false);
                        Toast.makeText(LeaderboardActivity.this, 
                                     "获取排行榜失败: " + e.getMessage(), 
                                     Toast.LENGTH_LONG).show();
                        showEmptyState(mode);
                    });
                }
            };
        
        switch (mode) {
            case "global":
                // 获取所有模式的排行榜
                databaseManager.getLeaderboard(null, 50, callback);
                break;
            case "single":
                // 获取单人模式排行榜
                databaseManager.getLeaderboard("single", 50, callback);
                break;
            case "multiplayer":
                // 获取多人模式排行榜
                databaseManager.getLeaderboard("multiplayer", 50, callback);
                break;
        }
    }
    
    // 更新标签UI
    private void updateTabUI(String activeMode) {
        // 重置所有按钮
        resetTabButton(btnGlobal);
        resetTabButton(btnSingle);
        resetTabButton(btnMultiplayer);
        
        // 激活当前按钮
        switch (activeMode) {
            case "global":
                activateTabButton(btnGlobal);
                tvInfo.setText("🌍 全球排行榜 - 所有玩家的最佳成绩");
                break;
            case "single":
                activateTabButton(btnSingle);
                tvInfo.setText("👤 单人模式 - 仅显示单人游戏成绩");
                break;
            case "multiplayer":
                activateTabButton(btnMultiplayer);
                tvInfo.setText("👥 多人模式 - 仅显示多人游戏成绩");
                break;
        }
    }
    
    // 重置标签按钮
    private void resetTabButton(Button button) {
        button.setBackgroundTintList(getColorStateList(android.R.color.darker_gray));
        button.setTextColor(getColor(R.color.md_theme_onSecondary));
    }
    
    // 激活标签按钮
    private void activateTabButton(Button button) {
        button.setBackgroundTintList(getColorStateList(android.R.color.holo_orange_dark));
        button.setTextColor(getColor(android.R.color.white));
    }
    
    // 显示加载状态
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        leaderboardContainer.setVisibility(show ? View.GONE : View.VISIBLE);
    }
    
    // 显示排行榜
    private void displayLeaderboard(List<LeaderboardEntry> entries, String mode) {
        leaderboardContainer.removeAllViews();
        
        // 如果排行榜为空
        if (entries.isEmpty()) {
            showEmptyState(mode);
            return;
        }
        
        // 遍历排行榜
        for (int i = 0; i < entries.size(); i++) {
            // 获取排行榜项
            LeaderboardEntry entry = entries.get(i);
            // 创建排行榜项视图
            View itemView = createLeaderboardItem(i + 1, entry);
            // 添加排行榜项视图
            leaderboardContainer.addView(itemView);
        }
    }
    
    // 创建排行榜项视图
    private View createLeaderboardItem(int rank, LeaderboardEntry entry) {
        // 创建排行榜项布局
        LinearLayout itemLayout = new LinearLayout(this);
        // 设置布局方向
        itemLayout.setOrientation(LinearLayout.HORIZONTAL);
        // 设置内边距
        itemLayout.setPadding(16, 12, 16, 12);
        // 设置背景
        itemLayout.setBackgroundResource(android.R.drawable.list_selector_background);
        
        // 创建排名文本
        TextView tvRank = new TextView(this);
        // 设置排名文本
        tvRank.setText(getRankEmoji(rank) + " " + rank);
        // 设置排名文本大小
        tvRank.setTextSize(16);
        // 设置排名文本颜色
        tvRank.setTextColor(getRankColor(rank));
        tvRank.setLayoutParams(new LinearLayout.LayoutParams(0, 
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        
        // 玩家信息
        TextView tvPlayer = new TextView(this);
        tvPlayer.setText(entry.getPlayerName());
        tvPlayer.setTextSize(16);
        tvPlayer.setTextColor(getColor(android.R.color.black));
        tvPlayer.setLayoutParams(new LinearLayout.LayoutParams(0, 
                LinearLayout.LayoutParams.WRAP_CONTENT, 2f));
        
        // 成绩信息 (显示步数和时间)
        TextView tvScore = new TextView(this);
        tvScore.setText(String.format("🎯 %d步 ⏱️ %s", entry.getMoves(), entry.getFormattedTime()));
        tvScore.setTextSize(14);
        tvScore.setTextColor(getColor(android.R.color.darker_gray));
        tvScore.setLayoutParams(new LinearLayout.LayoutParams(0, 
                LinearLayout.LayoutParams.WRAP_CONTENT, 2f));
        
        // 添加排行榜项视图
        itemLayout.addView(tvRank);
        itemLayout.addView(tvPlayer);
        itemLayout.addView(tvScore);
        
        return itemLayout;
    }
    
    // 获取排名表情
    private String getRankEmoji(int rank) {
        switch (rank) {
            case 1: return "🥇";
            case 2: return "🥈";
            case 3: return "🥉";
            default: return "📍";
        }
    }
    
    // 获取排名颜色
    private int getRankColor(int rank) {
        switch (rank) {
            case 1: return getColor(android.R.color.holo_orange_dark);
            case 2: return getColor(android.R.color.darker_gray);
            case 3: return getColor(android.R.color.holo_orange_light);
            default: return getColor(android.R.color.black);
        }
    }
    
    // 显示空状态
    private void showEmptyState(String mode) {
        leaderboardContainer.removeAllViews();
        
        TextView emptyView = new TextView(this);
        String message;
        switch (mode) {
            case "single":
                message = "🎮 还没有单人模式的成绩\n快去玩几局单人游戏吧！";
                break;
            case "multiplayer":
                message = "👥 还没有多人模式的成绩\n邀请朋友一起来对战吧！";
                break;
            default:
                message = "🏆 排行榜暂时为空\n成为第一个上榜的玩家吧！";
                break;
        }
        
        // 设置空状态文本
        emptyView.setText(message);
        // 设置空状态文本大小
        emptyView.setTextSize(18);
        // 设置空状态文本颜色
        emptyView.setTextColor(getColor(android.R.color.darker_gray));
        // 设置空状态文本居中
        emptyView.setGravity(android.view.Gravity.CENTER);
        // 设置空状态内边距
        emptyView.setPadding(32, 64, 32, 64);
        // 添加空状态视图
        leaderboardContainer.addView(emptyView);
    }
} 