package com.sofraBayti.adapters;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static com.sofraBayti.ui.activities.MainActivity.formatPrice;
import static com.sofraBayti.ui.activities.MainActivity.getDiscountedPrice;
import static com.sofraBayti.ui.activities.MainActivity.showMenuItemBottomSheet;
import static com.sofraBayti.ui.fragments.LauncherFragment.type;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.sofraBayti.R;
import com.sofraBayti.databinding.OneMenuItemItemBinding;
import com.sofraBayti.pojo.CartItem;
import com.sofraBayti.pojo.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MenuItemsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private Context context;
    private List<MenuItem> models = new ArrayList<>();
    private boolean showChefName = false;
    private int widthPercentage =0;

    private static final int TYPE_ADD = 0;
    private static final int TYPE_ITEM = 1;

    public MenuItemsAdapter(Context context) {
        this.context = context;
    }

    public void setModels(ArrayList<MenuItem> list) {
        models = list;
        notifyDataSetChanged();
    }

    public void setWidthPercentage(int widthPercentage) {
        this.widthPercentage = widthPercentage;
    }

    public void setShowChefName(boolean show) {
        showChefName = show;
    }

    @Override
    public int getItemCount() {
        return models.size() + (type.equals("Chef") ? 1 : 0);
    }

    @Override
    public int getItemViewType(int position) {
        if (position == 0 && type.equals("Chef"))
            return TYPE_ADD;
        return TYPE_ITEM;
    }

    // =========================
    // CREATE HOLDER
    // =========================

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        LayoutInflater inflater = LayoutInflater.from(context);

        if (viewType == TYPE_ADD) {
            View view = inflater.inflate(R.layout.one_add_menu_item, parent, false);
            return new AddHolder(view);
        }

        OneMenuItemItemBinding binding =
                OneMenuItemItemBinding.inflate(inflater, parent, false);
        if (widthPercentage>0) {
            ViewGroup.LayoutParams params = binding.getRoot().getLayoutParams();
            params.width = (int) (Resources.getSystem().getDisplayMetrics().widthPixels * 0.65);
            binding.getRoot().setLayoutParams(params);
        }
        return new ItemHolder(binding);
    }

    // =========================
    // BIND HOLDER
    // =========================

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {

        if (getItemViewType(position) == TYPE_ADD)
            return;

        ItemHolder h = (ItemHolder) holder;

        MenuItem item = models.get(type.equals("Chef") ? position - 1 : position);

        h.binding.getRoot().setCardBackgroundColor(context.getColor(item.available?R.color.white:R.color.light_red));

        if (!item.photos.isEmpty())
            Glide.with(context)
                    .load(item.photos.get(0))
                    .diskCacheStrategy(DiskCacheStrategy.DATA)
                    .into(h.binding.image);

        h.binding.title.setText(item.name);
        h.binding.price.setText(formatPrice(getDiscountedPrice(item.price,item.discountPercent)));
        h.binding.oldPrice.setText(formatPrice(item.price));
        h.binding.oldPrice.setVisibility(item.discountPercent>0?VISIBLE:GONE);
        h.binding.oldPrice.setPaintFlags(h.binding.oldPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        h.binding.rate.setText(String.format(Locale.getDefault(), "%.1f", item.rate));

        // FAVORITE BUTTON
        updateFavUI(h, item);

        h.binding.fav.setOnClickListener(v -> {

            if (!type.equals("Client")) return;

            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            DatabaseReference ref = FirebaseDatabase.getInstance()
                    .getReference("Favorites")
                    .child("MenuItem")
                    .child(user.getUid());

            if (item.love != null && item.love) {
                ref.child(item.id).setValue(null);
                item.love = false;
            } else {
                ref.child(item.id).setValue(true);
                item.love = true;
            }

            updateFavUI(h, item);
        });

        // CHEF NAME
        h.binding.chefName.setVisibility(showChefName ? VISIBLE : GONE);
        h.binding.chefName.setText(item.chefName);

        // ADD TO CART
        h.binding.addToCart.setOnClickListener(v -> {

            if (!type.equals("Client")) return;

            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

            DatabaseReference cartRef =
                    FirebaseDatabase.getInstance()
                            .getReference("Cart")
                            .child(user.getUid())
                            .child(item.chefId);
            item.quantity =(item.quantity == null ? 1 : item.quantity + 1);
            CartItem cartItem = new CartItem(
                    item.id,
                    item.chefId,
                    item.chefName,
                    item.name,
                    item.category,
                    item.discountPercent,
                    item.price,
                    item.quantity,
                    item.photos.get(0)
            );

            cartRef.child(item.id).updateChildren(cartItem.getMap());
            Toast.makeText(context, "Added to cart\n"+item.name+": " +item.quantity+"x", Toast.LENGTH_SHORT).show();
        });

        // SHOW BOTTOM SHEET
        h.binding.getRoot().setOnClickListener(v -> {
            showMenuItemBottomSheet(context,item);
        });
    }

    // =========================
    // HELPERS
    // =========================

    private void updateFavUI(ItemHolder h, MenuItem item) {

        boolean loved = item.love != null && item.love;

        h.binding.fav.setBackgroundTintList(
                ColorStateList.valueOf(
                        context.getColor(loved ? R.color.red : R.color.white)));

        h.binding.fav.setImageTintList(
                ColorStateList.valueOf(
                        context.getColor(loved ? R.color.white : R.color.red)));
    }

    // =========================
    // HOLDERS
    // =========================

    static class AddHolder extends RecyclerView.ViewHolder {
        public AddHolder(@NonNull View itemView) {
            super(itemView);
        }
    }

    static class ItemHolder extends RecyclerView.ViewHolder {
        OneMenuItemItemBinding binding;

        public ItemHolder(OneMenuItemItemBinding b) {
            super(b.getRoot());
            binding = b;
        }
    }
}