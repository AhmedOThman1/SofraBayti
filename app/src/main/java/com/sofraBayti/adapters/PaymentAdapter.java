package com.sofraBayti.adapters;


import static com.sofraBayti.ui.activities.MainActivity.formatPrice;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.sofraBayti.R;
import com.sofraBayti.pojo.Payment;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import de.hdodenhof.circleimageview.CircleImageView;

public class PaymentAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final Context context;
    private ArrayList<Payment> Models;

    public PaymentAdapter(@NonNull Context context) {
        this.context = context;
    }

    public void setModels(ArrayList<Payment> models) {
        Models = models;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.one_notification_item, parent, false);
        return new AdapterViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        final AdapterViewHolder ViewHolder = (AdapterViewHolder) holder;

        Glide.with(context)
                .load(Models.get(position).client.photo)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(ViewHolder.big_image);

        ViewHolder.user_name.setText(Models.get(position).client.name);

        Glide.with(context)
                .load(Models.get(position).chef.photo)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(ViewHolder.small_image);

        ViewHolder.small_image.setOnClickListener(v ->
                Toast.makeText(context, "Chef: " + Models.get(position).chef.name+"\nStorefront: "+ Models.get(position).chef.storefront.title, Toast.LENGTH_SHORT).show());

        //TO DO BODY
        StringBuilder body = new StringBuilder("Paid "
                + formatPrice(Models.get(position).totalPrice)
                + " for the purchase of ");
        for (int i = 0; i < Models.get(position).products.size(); i++) {
            if (i != 0 && i != Models.get(position).products.size() - 1) {
                body.append(", ");
            } else if (i != 0 && i == Models.get(position).products.size() - 1) {
                body.append(" and ");
            }
            body.append(Models.get(position).products.get(i).quantity)
                    .append(" piece")
                    .append(Models.get(position).products.get(i).quantity > 1 ? "s" : "")
                    .append(" of ")
                    .append(Models.get(position).products.get(i).name);

        }
        body.append(".");

        ViewHolder.notification_body.setText(body.toString());

        long days = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - Models.get(position).date);
        long hours = TimeUnit.MILLISECONDS.toHours(System.currentTimeMillis() - Models.get(position).date);
        long minutes = TimeUnit.MILLISECONDS.toMinutes(System.currentTimeMillis() - Models.get(position).date);

        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(Models.get(position).date);
        String temp = days < 1 ? (hours < 1 ?
                (minutes < 1 ? "Just now" : minutes + " minutes ago") : hours + " hours ago") :
                days == 1 ? "Yesterday" :
                        days < 5 ? days + " days ago" :
                                days < 300 ?
                                        new SimpleDateFormat("d MMMM", Locale.getDefault()).format(calendar.getTimeInMillis())
                                        : new SimpleDateFormat("d MMM yy", Locale.getDefault()).format(calendar.getTimeInMillis());

        ViewHolder.notification_date.setText(temp);


    }

    @Override
    public int getItemCount() {
        return Models.size();
    }

    static class AdapterViewHolder extends RecyclerView.ViewHolder {
        // views
        CircleImageView big_image, small_image;
        TextView user_name, notification_body, notification_date;

        public AdapterViewHolder(@NonNull View itemView) {
            super(itemView);
            // find view by id
            big_image = itemView.findViewById(R.id.big_image);
            small_image = itemView.findViewById(R.id.small_image);
            user_name = itemView.findViewById(R.id.user_name);
            notification_body = itemView.findViewById(R.id.notification_body);
            notification_date = itemView.findViewById(R.id.notification_date);
        }
    }

}
