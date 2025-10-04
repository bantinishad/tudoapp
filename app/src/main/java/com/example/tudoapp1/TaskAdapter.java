package com.example.tudoapp1;


import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskVH> {

    private List<TaskModel> list;

    public TaskAdapter(List<TaskModel> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public TaskVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
        return new TaskVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskVH holder, int position) {
        TaskModel t = list.get(position);
        holder.tvTitle.setText(t.getTitle());
        holder.tvDesc.setText(t.getDescription());

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault());
        String dateStr = sdf.format(new Date(t.getTimestamp()));
        holder.tvDate.setText(dateStr);
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class TaskVH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDesc, tvDate;
        public TaskVH(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDesc = itemView.findViewById(R.id.tvDesc);
            tvDate = itemView.findViewById(R.id.tvDate);
        }
    }

    public void updateList(List<TaskModel> newList) {
        this.list = newList;
        notifyDataSetChanged();
    }
}
