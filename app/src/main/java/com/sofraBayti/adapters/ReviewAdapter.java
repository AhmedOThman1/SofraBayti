package com.sofraBayti.adapters;

import androidx.annotation.NonNull;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.sofraBayti.R;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.sofraBayti.pojo.Review;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import de.hdodenhof.circleimageview.CircleImageView;

public class ReviewAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final Context context;
    private ArrayList<Review> Models = new ArrayList<>();

    public ReviewAdapter(@NonNull Context context) {
        this.context = context;
    }

    public void setModels(ArrayList<Review> models) {
        Models = models;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.one_review_item, parent, false);
        return new ReviewViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {

        final ReviewViewHolder ViewHolder = (ReviewViewHolder) holder;

        ViewHolder.review_body.setText(Models.get(position).reviewBody);

        ViewHolder.rate.setRating(Models.get(position).review.floatValue());
        ViewHolder.rate.setIsIndicator(true);

        ViewHolder.review_writer_name.setText(Models.get(position).user.name);

        Glide.with(context)
                .load(Models.get(position).user.photo)
                .diskCacheStrategy(DiskCacheStrategy.DATA)
                .into(ViewHolder.user_img);

        long days = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - Models.get(position).reviewDate);
        long hours = TimeUnit.MILLISECONDS.toHours(System.currentTimeMillis() - Models.get(position).reviewDate);
        long minutes = TimeUnit.MILLISECONDS.toMinutes(System.currentTimeMillis() - Models.get(position).reviewDate);

        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(Models.get(position).reviewDate);
        String temp = days < 1 ? (hours < 1 ?
                (minutes < 1 ? "Just now" : minutes + " minutes ago") : hours + " hours ago") :
                days == 1 ? "Yesterday" :
                        days < 5 ? days + " days ago" :
                                days < 300 ?
                                        new SimpleDateFormat("d MMMM", Locale.getDefault()).format(calendar.getTimeInMillis())
                                        : new SimpleDateFormat("d MMM yy", Locale.getDefault()).format(calendar.getTimeInMillis());

        ViewHolder.review_date.setText(temp);
    }

    @Override
    public int getItemCount() {
        return Models.size();
    }

    static class ReviewViewHolder extends RecyclerView.ViewHolder {
        TextView review_body, review_date, review_writer_name;
        RatingBar rate;
        CircleImageView user_img;

        public ReviewViewHolder(@NonNull View itemView) {
            super(itemView);
            review_body = itemView.findViewById(R.id.review_body);
            rate = itemView.findViewById(R.id.rate);
            review_date = itemView.findViewById(R.id.review_date);
            review_writer_name = itemView.findViewById(R.id.review_writer_name);
            user_img = itemView.findViewById(R.id.user_img);
        }
    }

}
