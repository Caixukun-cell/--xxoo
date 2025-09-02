package com.example.myapplication;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class MusicAdapter extends RecyclerView.Adapter<MusicAdapter.MusicViewHolder> {
    private List<MusicItem> musicList;
    private int selectedPosition = -1;
    private OnMusicItemClickListener listener;

    public MusicAdapter() {
        this.musicList = new ArrayList<>();
    }

    @NonNull
    @Override
    public MusicViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_music, parent, false);
        return new MusicViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MusicViewHolder holder, int position) {
        MusicItem item = musicList.get(position);
        holder.musicNameText.setText(item.getName());
        holder.musicPathText.setVisibility(View.GONE); // 隐藏路径文本
        holder.radioButton.setChecked(position == selectedPosition);
        holder.deleteButton.setVisibility(View.GONE); // 隐藏删除按钮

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

    @Override
    public int getItemCount() {
        return musicList.size();
    }

    public void setMusicList(List<MusicItem> musicList) {
        this.musicList = musicList;
        notifyDataSetChanged();
    }

    public void addMusic(MusicItem item) {
        musicList.add(item);
        notifyItemInserted(musicList.size() - 1);
    }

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

    public void setSelectedPosition(int position) {
        int oldPosition = selectedPosition;
        selectedPosition = position;
        notifyItemChanged(oldPosition);
        notifyItemChanged(selectedPosition);
    }

    public int getSelectedPosition() {
        return selectedPosition;
    }

    public void setOnMusicItemClickListener(OnMusicItemClickListener listener) {
        this.listener = listener;
    }

    static class MusicViewHolder extends RecyclerView.ViewHolder {
        RadioButton radioButton;
        TextView musicNameText;
        TextView musicPathText;
        ImageButton deleteButton;

        MusicViewHolder(View itemView) {
            super(itemView);
            radioButton = itemView.findViewById(R.id.musicRadioButton);
            musicNameText = itemView.findViewById(R.id.musicNameText);
            musicPathText = itemView.findViewById(R.id.musicPathText);
            deleteButton = itemView.findViewById(R.id.deleteButton);
        }
    }

    public interface OnMusicItemClickListener {
        void onMusicSelected(MusicItem item);
    }

    public static class MusicItem {
        private final String name;
        private final int resourceId;

        public MusicItem(String name, int resourceId) {
            this.name = name;
            this.resourceId = resourceId;
        }

        public String getName() {
            return name;
        }

        public int getResourceId() {
            return resourceId;
        }
    }
} 