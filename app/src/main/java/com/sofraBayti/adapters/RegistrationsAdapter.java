package com.sofraBayti.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.sofraBayti.R;
import com.sofraBayti.databinding.OneRegistrationsItemBinding;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.sofraBayti.pojo.Chef;

import java.util.ArrayList;

public class RegistrationsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final Context context;
    private ArrayList<Chef> Models;

    public RegistrationsAdapter(Context context) {
        this.context = context;
    }

    public void setModels(ArrayList<Chef> models) {
        Models = models;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.one_registrations_item, parent, false);
        return new AdapterViewHolder(OneRegistrationsItemBinding.bind(view));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        final AdapterViewHolder ViewHolder = (AdapterViewHolder) holder;

        Glide.with(context)
                .load(Models.get(position).photo)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(ViewHolder.binding.chefImage);

        ViewHolder.binding.chefName.setText(Models.get(position).name);
        ViewHolder.binding.storeTitle.setText(Models.get(position).storefront.title);

    }

    @Override
    public int getItemCount() {
        return Models.size();
    }

    static class AdapterViewHolder extends RecyclerView.ViewHolder {
        // views
        OneRegistrationsItemBinding binding;

        public AdapterViewHolder(@NonNull OneRegistrationsItemBinding binding) {
            super(binding.getRoot());
            // find view by id
            this.binding = binding;
        }
    }

}
