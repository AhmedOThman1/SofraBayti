package com.sofraBayti.adapters;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.sofraBayti.R;
import com.sofraBayti.databinding.OneChefUserItemBinding;
import com.sofraBayti.databinding.OneUserItemBinding;
import com.sofraBayti.pojo.Chef;

import java.util.ArrayList;

public class UsersAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final Context context;
    private ArrayList<Chef> Models;

    public UsersAdapter(@NonNull Context context) {
        this.context = context;
    }

    public void setModels(ArrayList<Chef> models) {
        Models = models;
    }

    @Override
    public int getItemViewType(int position) {
        return Models.get(position).specialty == null ? 0 : 1;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == 0) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.one_user_item, parent, false);
            return new AdapterViewHolder(view);
        } else if (viewType == 1) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.one_chef_user_item, parent, false);
            return new ChefViewHolder(view);
        }
        return null;
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {

        if (holder.getItemViewType() == 0) {
            final AdapterViewHolder ViewHolder = (AdapterViewHolder) holder;

            Glide.with(context)
                    .load(Models.get(position).photo)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .into(ViewHolder.binding.userImage);

            ViewHolder.binding.userName.setText(Models.get(position).name);
            ViewHolder.binding.phone.setText(Models.get(position).phone);
            ViewHolder.binding.blocked.setVisibility(Models.get(position).accountBanned == null ? View.GONE : View.VISIBLE);
        } else if (holder.getItemViewType() == 1) {

            final ChefViewHolder ViewHolder = (ChefViewHolder) holder;
            Glide.with(context)
                    .load(Models.get(position).photo)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .into(ViewHolder.binding.userImage);

            ViewHolder.binding.userName.setText(Models.get(position).name);

            ViewHolder.binding.companyRating.setRating(Models.get(position).storefront.rate.floatValue());

            String review_count = "| " + Models.get(position).storefront.rateCount + " reviews";
            ViewHolder.binding.rateCount.setText(review_count);
            ViewHolder.binding.blocked.setVisibility(Models.get(position).accountBanned == null ? View.GONE : View.VISIBLE);
        }

    }

    @Override
    public int getItemCount() {
        return Models.size();
    }


    static class AdapterViewHolder extends RecyclerView.ViewHolder {
        // views
        OneUserItemBinding binding;

        public AdapterViewHolder(@NonNull View itemView) {
            super(itemView);
            // find view by id
            binding = OneUserItemBinding.bind(itemView);
        }
    }

    static class ChefViewHolder extends RecyclerView.ViewHolder {
        // views
        OneChefUserItemBinding binding;

        public ChefViewHolder(@NonNull View itemView) {
            super(itemView);
            // find view by id
            binding = OneChefUserItemBinding.bind(itemView);
        }
    }


}
