package com.sofraBayti.adapters;

import static com.sofraBayti.ui.fragments.LauncherFragment.type;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.sofraBayti.R;
import com.sofraBayti.databinding.OneChefItemBinding;
import com.sofraBayti.databinding.OneNewDocItemBinding;

import java.util.ArrayList;
import java.util.List;

public class GalleryAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private Context context;
    private List<String> Models;

    public GalleryAdapter(Context context) {
        this.context = context;
    }

    public void setModels(ArrayList<String> models) {
        Models = models;
    }

    @Override
    public int getItemViewType(int position) {
        return position == 0 && type.equals("Chef") ? 0 : 1;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        if (viewType == 1) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.one_new_doc_item, parent, false);
            return new AddMediaAdapter.ImageViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.one_new_doc_add_item, parent, false);
            return new AddMediaAdapter.TempViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {

        if (holder.getItemViewType() == 1) {
            final AddMediaAdapter.ImageViewHolder ViewHolder = (AddMediaAdapter.ImageViewHolder) holder;
            Glide.with(context)
                    .load(Models.get(type.equals("Chef")?position - 1:position))
                    .diskCacheStrategy(DiskCacheStrategy.DATA)
                    .into(ViewHolder.doc_image);
        }
    }


    public int getItemCount() {
        return Models.size()+ (type.equals("Chef")?1:0);
    }

    static class ImageViewHolder extends RecyclerView.ViewHolder {
        // views
        ImageView doc_image;

        public ImageViewHolder(@NonNull View itemView) {
            super(itemView);
            // find view by id
            doc_image = itemView.findViewById(R.id.doc_image);
        }
    }

    static class TempViewHolder extends RecyclerView.ViewHolder {
        // views
        public TempViewHolder(@NonNull View itemView) {
            super(itemView);
            // find view by id
        }
    }



}