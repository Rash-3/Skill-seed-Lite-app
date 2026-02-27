package com.example.skillseedlite.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.skillseedlite.R;
import com.example.skillseedlite.model.CommandItem;

import java.util.List;

public class CommandAdapter extends RecyclerView.Adapter<CommandAdapter.CommandViewHolder> {
    private List<CommandItem> commandList;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(CommandItem item);
    }

    public CommandAdapter(List<CommandItem> commandList) {
        this.commandList = commandList;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public CommandViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_command, parent, false);
        return new CommandViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CommandViewHolder holder, int position) {
        CommandItem item = commandList.get(position);
        holder.icon.setImageResource(item.getIconResId());
        holder.title.setText(item.getTitle());
        
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return commandList.size();
    }

    public static class CommandViewHolder extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView title;

        public CommandViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.ivCommandIcon);
            title = itemView.findViewById(R.id.tvCommandTitle);
        }
    }
}
