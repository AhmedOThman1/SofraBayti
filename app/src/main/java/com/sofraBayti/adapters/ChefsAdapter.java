package com.sofraBayti.adapters;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.sofraBayti.R;
import com.sofraBayti.databinding.OneChefItemBinding;
import com.sofraBayti.databinding.OneChefUserItemBinding;
import com.sofraBayti.databinding.OneUserItemBinding;
import com.sofraBayti.pojo.Chef;

import java.util.ArrayList;
import java.util.Locale;

public class ChefsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final Context context;
    private ArrayList<Chef> Models;
    boolean take70PercentageOfScreen = false;

    public ChefsAdapter(@NonNull Context context) {
        this.context = context;
    }

    public void setModels(ArrayList<Chef> models) {
        Models = models;
    }

    public void setTake70PercentageOfScreen(boolean take70PercentageOfScreen) {
        this.take70PercentageOfScreen = take70PercentageOfScreen;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.one_chef_item, parent, false);
        if (take70PercentageOfScreen) {
            ViewGroup.LayoutParams params = view.getLayoutParams();
            params.width = (int) (Resources.getSystem().getDisplayMetrics().widthPixels * 0.75);
            view.setLayoutParams(params);
        }
        return new ChefViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        final ChefViewHolder ViewHolder = (ChefViewHolder) holder;
        Glide.with(context)
                .load(Models.get(position).photo)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(ViewHolder.binding.chefImg);
        Glide.with(context)
                .load(Models.get(position).cover)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(ViewHolder.binding.coverImg);

        ViewHolder.binding.name.setText(Models.get(position).name);
        ViewHolder.binding.specialty.setText(Models.get(position).specialty);
        ViewHolder.binding.rate.setText(String.format(Locale.getDefault(), "%.1f", Models.get(position).storefront.rate));
        ViewHolder.binding.fav.setBackgroundTintList(ColorStateList.valueOf(context.getColor(Models.get(position).love != null && Models.get(position).love ? R.color.red : R.color.white)));
        ViewHolder.binding.fav.setImageTintList(ColorStateList.valueOf(context.getColor(Models.get(position).love != null && Models.get(position).love ? R.color.white : R.color.red)));
        ViewHolder.binding.fav.setOnClickListener(v -> {
            //TO DO fav
            FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
            DatabaseReference favStoresRef = FirebaseDatabase.getInstance().getReference("Favorites").child("Chefs").child(firebaseUser.getUid());
            if (Models.get(position).love != null && Models.get(position).love) {
                favStoresRef.child(Models.get(position).id).setValue(null);
                Models.get(position).love = false;
            } else if (Models.get(position).love != null && !Models.get(position).love) {
                favStoresRef.child(Models.get(position).id).setValue(true);
                Models.get(position).love = true;
            }

            ViewHolder.binding.fav.setBackgroundTintList(ColorStateList.valueOf(context.getColor(Models.get(position).love != null && Models.get(position).love ? R.color.red : R.color.white)));
            ViewHolder.binding.fav.setImageTintList(ColorStateList.valueOf(context.getColor(Models.get(position).love != null && Models.get(position).love ? R.color.white : R.color.red)));
        });
        ViewHolder.binding.getRoot().setOnClickListener(v -> {
            Bundle bundle = new Bundle();
            bundle.putString("id", Models.get(position).id);
            Navigation.findNavController((Activity) context, R.id.nav_client_host_fragment)
                    .navigate(R.id.action_clientHomeFragment_to_oneStorefrontFragment, bundle);
        });
    }

    @Override
    public int getItemCount() {
        return Models.size();
    }

    static class ChefViewHolder extends RecyclerView.ViewHolder {
        // views
        OneChefItemBinding binding;

        public ChefViewHolder(@NonNull View itemView) {
            super(itemView);
            // find view by id
            binding = OneChefItemBinding.bind(itemView);
        }
    }


}
