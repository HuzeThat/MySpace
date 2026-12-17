package com.example.myspace.adapter;

import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.myspace.R;
import com.example.myspace.data.entity.FileEntity;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MediaAdapter extends RecyclerView.Adapter<MediaAdapter.MediaViewHolder> {

    public interface OnMediaClickListener {
        void onMediaClick(FileEntity file);
    }

    private final Context context;
    private final OnMediaClickListener listener;
    private List<FileEntity> mediaList = new ArrayList<>();

    public MediaAdapter(Context context, OnMediaClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setData(List<FileEntity> files) {
        this.mediaList = files != null ? files : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MediaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_media, parent, false);
        return new MediaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MediaViewHolder holder, int position) {
        FileEntity file = mediaList.get(position);

        Object imageSource = null;
        if (file.getUri() != null && !file.getUri().isEmpty()) {
            try {
                imageSource = Uri.parse(file.getUri());
            } catch (Exception ignored) {
            }
        }
        if (imageSource == null && file.getPath() != null && !file.getPath().isEmpty()) {
            File f = new File(file.getPath());
            if (f.exists()) {
                imageSource = f;
            }
        }

        Glide.with(context)
                .load(imageSource)
                .placeholder(R.drawable.ic_photo)
                .error(R.drawable.ic_photo)
                .fallback(R.drawable.ic_photo)
                .centerCrop()
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(holder.ivThumbnail);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onMediaClick(file);
        });
    }

    @Override
    public int getItemCount() {
        return mediaList.size();
    }

    static class MediaViewHolder extends RecyclerView.ViewHolder {
        ImageView ivThumbnail;

        public MediaViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumbnail = itemView.findViewById(R.id.iv_media_thumbnail);
        }
    }
}