package com.example.myspace.adapter;

import android.content.Context;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myspace.R;
import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.data.entity.FolderEntity;
import com.example.myspace.util.Constants;
import com.example.myspace.util.FileUtils;
import com.example.myspace.util.StorageUtils;

import java.util.ArrayList;
import java.util.List;

public class FileAdapter extends RecyclerView.Adapter<FileAdapter.FileViewHolder> {

    public interface OnItemClickListener {
        void onFolderClick(FolderEntity folder);
        void onFileClick(FileEntity file);
        void onOptionsClick(Object item, View view);
    }

    private final Context context;
    private final OnItemClickListener listener;
    private final List<Object> items = new ArrayList<>();
    private boolean isGridMode = false;

    public FileAdapter(Context context, OnItemClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setGridMode(boolean isGrid) {
        this.isGridMode = isGrid;
        notifyDataSetChanged();
    }

    public void setData(List<FolderEntity> folders, List<FileEntity> files) {
        items.clear();
        if (folders != null) items.addAll(folders);
        if (files != null) items.addAll(files);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public FileViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layoutId = isGridMode ? R.layout.item_file_grid : R.layout.item_file_list;
        View view = LayoutInflater.from(context).inflate(layoutId, parent, false);
        return new FileViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FileViewHolder holder, int position) {
        Object item = items.get(position);

        if (item instanceof FolderEntity) {
            FolderEntity folder = (FolderEntity) item;
            holder.tvName.setText(folder.getName());
            holder.tvDetails.setText("Folder");
            holder.ivIcon.setImageResource(R.drawable.ic_folder);
            holder.ivIcon.setColorFilter(context.getColor(R.color.category_documents));

            holder.itemView.setOnClickListener(v -> listener.onFolderClick(folder));
        } else if (item instanceof FileEntity) {
            FileEntity file = (FileEntity) item;
            holder.tvName.setText(file.getName());

            String sizeStr = StorageUtils.formatFileSize(file.getSize());
            String dateStr = DateFormat.format("MMM dd, yyyy", file.getModifiedAt()).toString();
            holder.tvDetails.setText(sizeStr + " • " + dateStr);

            setFileIcon(holder.ivIcon, file);

            holder.itemView.setOnClickListener(v -> listener.onFileClick(file));
        }

        if (holder.ivMore != null) {
            holder.ivMore.setOnClickListener(v -> listener.onOptionsClick(item, v));
        }
    }

    private void setFileIcon(ImageView ivIcon, FileEntity file) {
        String category = FileUtils.getFileCategory(file.getMimeType(), file.getName());
        switch (category) {
            case Constants.CATEGORY_PHOTOS:
                ivIcon.setImageResource(R.drawable.ic_photo);
                ivIcon.setColorFilter(context.getColor(R.color.category_photos));
                break;
            case Constants.CATEGORY_VIDEOS:
                ivIcon.setImageResource(R.drawable.ic_video);
                ivIcon.setColorFilter(context.getColor(R.color.category_videos));
                break;
            case Constants.CATEGORY_DOCUMENTS:
                ivIcon.setImageResource(R.drawable.ic_file_doc);
                ivIcon.setColorFilter(context.getColor(R.color.category_documents));
                break;
            default:
                ivIcon.setImageResource(R.drawable.ic_file_other);
                ivIcon.setColorFilter(context.getColor(R.color.category_other));
                break;
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class FileViewHolder extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvName;
        TextView tvDetails;
        ImageView ivMore;

        public FileViewHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_file_icon);
            tvName = itemView.findViewById(R.id.tv_file_name);
            tvDetails = itemView.findViewById(R.id.tv_file_details);
            ivMore = itemView.findViewById(R.id.iv_more);
        }
    }
}