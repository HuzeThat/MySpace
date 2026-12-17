package com.example.myspace.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myspace.R;
import com.example.myspace.data.entity.BackupEntity;
import com.example.myspace.util.StorageUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BackupAdapter extends RecyclerView.Adapter<BackupAdapter.BackupViewHolder> {

    public interface OnBackupClickListener {
        void onBackupClick(BackupEntity backup);
        void onRestoreClick(BackupEntity backup);
    }

    private final Context context;
    private final OnBackupClickListener listener;
    private List<BackupEntity> backupList = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault());

    public BackupAdapter(Context context, OnBackupClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setData(List<BackupEntity> backups) {
        this.backupList = backups != null ? backups : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BackupViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_backup_point, parent, false);
        return new BackupViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BackupViewHolder holder, int position) {
        BackupEntity backup = backupList.get(position);
        holder.tvName.setText(backup.getName());
        holder.tvDetails.setText(backup.getFileCount() + " files • " + StorageUtils.formatFileSize(backup.getSize()));
        holder.tvDate.setText(dateFormat.format(new Date(backup.getCreatedAt())));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onBackupClick(backup);
        });

        holder.btnRestore.setOnClickListener(v -> {
            if (listener != null) listener.onRestoreClick(backup);
        });
    }

    @Override
    public int getItemCount() {
        return backupList.size();
    }

    static class BackupViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvDetails, tvDate;
        View btnRestore;

        public BackupViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_backup_name);
            tvDetails = itemView.findViewById(R.id.tv_backup_details);
            tvDate = itemView.findViewById(R.id.tv_backup_date);
            btnRestore = itemView.findViewById(R.id.btn_restore);
        }
    }
}