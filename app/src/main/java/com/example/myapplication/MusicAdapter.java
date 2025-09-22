package com.example.myapplication;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.TextView;
import com.google.android.material.button.MaterialButton;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class MusicAdapter extends RecyclerView.Adapter<MusicAdapter.MusicViewHolder> {
    // 音乐列表
    private List<MusicItem> musicList;
    // 选中位置
    private int selectedPosition = -1;
    // 音乐项点击监听器
    private OnMusicItemClickListener listener;

    // 构造函数
    public MusicAdapter() {
        this.musicList = new ArrayList<>();
    }

    @NonNull
    @Override
    // 创建音乐项视图
    public MusicViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_music, parent, false);
        return new MusicViewHolder(view);
    }

    // 绑定音乐项视图
    @Override
    public void onBindViewHolder(@NonNull MusicViewHolder holder, int position) {
        // 获取音乐项
        MusicItem item = musicList.get(position);
        // 设置音乐项名称
        holder.musicNameText.setText(item.getName());
        // 隐藏路径文本
        holder.musicPathText.setVisibility(View.GONE);
        // 设置选中状态
        holder.radioButton.setChecked(position == selectedPosition);
        // 隐藏删除按钮
        holder.deleteButton.setVisibility(View.GONE);

        // 设置音乐项点击监听器
        holder.itemView.setOnClickListener(v -> {
            int oldPosition = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            notifyItemChanged(oldPosition);
            notifyItemChanged(selectedPosition);
            if (listener != null) {
                listener.onMusicSelected(item);
            }
        });
    }

    // 获取音乐项数量
    @Override
    public int getItemCount() {
        return musicList.size();
    }

    // 设置音乐列表
    @SuppressLint("NotifyDataSetChanged")
    public void setMusicList(List<MusicItem> musicList) {
        this.musicList = musicList;
        notifyDataSetChanged();
    }

    // 添加音乐项
    public void addMusic(MusicItem item) {
        musicList.add(item);
        notifyItemInserted(musicList.size() - 1);
    }

    // 删除音乐项
    public void removeMusic(int position) {
        if (position >= 0 && position < musicList.size()) {
            musicList.remove(position);
            notifyItemRemoved(position);
            if (position == selectedPosition) {
                selectedPosition = -1;
            } else if (position < selectedPosition) {
                selectedPosition--;
            }
        }
    }

    // 设置选中位置
    public void setSelectedPosition(int position) {
        int oldPosition = selectedPosition;
        selectedPosition = position;
        notifyItemChanged(oldPosition);
        notifyItemChanged(selectedPosition);
    }

    // 获取选中位置
    public int getSelectedPosition() {
        return selectedPosition;
    }

    // 设置音乐项点击监听器
    public void setOnMusicItemClickListener(OnMusicItemClickListener listener) {
        this.listener = listener;
    }

    // 音乐项视图
    static class MusicViewHolder extends RecyclerView.ViewHolder {
        // 单选按钮
        RadioButton radioButton;
        // 音乐项名称文本
        TextView musicNameText;
        // 音乐项路径文本
        TextView musicPathText;
        // 删除按钮
        MaterialButton deleteButton;

        // 构造函数
        MusicViewHolder(View itemView) {
            super(itemView);
            radioButton = itemView.findViewById(R.id.musicRadioButton);
            musicNameText = itemView.findViewById(R.id.musicNameText);
            musicPathText = itemView.findViewById(R.id.musicPathText);
            deleteButton = itemView.findViewById(R.id.deleteButton);
        }
    }

    // 音乐项点击监听器
    public interface OnMusicItemClickListener {
        void onMusicSelected(MusicItem item);
    }

    // 音乐项
    public static class MusicItem {
        // 音乐项名称
        private final String name;
        // 音乐项资源ID
        private final int resourceId;

        // 构造函数

        public MusicItem(String name, int resourceId) {
            this.name = name;
            this.resourceId = resourceId;
        }

        // 获取音乐项名称
        public String getName() {
            return name;
        }

        // 获取音乐项资源ID
        public int getResourceId() {
            return resourceId;
        }
    }
} 