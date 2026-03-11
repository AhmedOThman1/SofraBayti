package com.sofraBayti.adapters;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static com.sofraBayti.ui.activities.MainActivity.formatPrice;
import static com.sofraBayti.ui.activities.MainActivity.getDiscountedPrice;
import static com.sofraBayti.ui.activities.MainActivity.showMenuItemBottomSheet;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.lifecycle.MutableLiveData;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.sofraBayti.R;
import com.sofraBayti.databinding.OneCartHeaderBinding;
import com.sofraBayti.databinding.OneCartItemBinding;
import com.sofraBayti.pojo.CartHeader;
import com.sofraBayti.pojo.CartItem;
import com.sofraBayti.pojo.CartRow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class CartAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final Context context;
    private ArrayList<CartRow> Models;
    public MutableLiveData<Double> totalPrice = new MutableLiveData<>();
    public MutableLiveData<Integer> count = new MutableLiveData<>();

    public CartAdapter(@NonNull Context context) {
        this.context = context;
        totalPrice.setValue(0.0);
    }

    public void setModels(ArrayList<CartRow> models) {
        Models = models;
        count.setValue(models.size());
    }

    public ArrayList<CartRow> getModels() {
        return Models;
    }

    @Override
    public int getItemViewType(int position) {
        if (Models.get(position) instanceof CartHeader)
            return 0;
        else
            return 1;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        if (viewType == 0) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.one_cart_header, parent, false);
            return new HeaderViewHolder(OneCartHeaderBinding.bind(view));
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.one_cart_item, parent, false);
            return new AdapterViewHolder(OneCartItemBinding.bind(view));
        }
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, @SuppressLint("RecyclerView") int position) {
        if (holder.getItemViewType() == 0) {
            final HeaderViewHolder ViewHolder = (HeaderViewHolder) holder;
            ViewHolder.binding.headerTitle.setMovementMethod(LinkMovementMethod.getInstance());
            ViewHolder.binding.headerTitle.setHighlightColor(Color.TRANSPARENT);

            CartHeader h = (CartHeader) Models.get(position);
            String base = h.chefName + " • " + h.count + " items";

            if (h.serviceType.equals(context.getString(R.string.pickup)))
                ViewHolder.binding.headerTitle.setText(new SpannableString(base + " • Pickup"));
            else if (h.serviceType.equals(context.getString(R.string.delivery)))
                ViewHolder.binding.headerTitle.setText(new SpannableString(base + " • Delivery"));
            else {
                // BOTH
                String text = base + "   Pickup | Delivery";
                SpannableString span = new SpannableString(text);

                int pickupStart = text.indexOf("Pickup");
                int deliveryStart = text.indexOf("Delivery");

                // PICKUP CLICK
                span.setSpan(new ClickableSpan() {
                    @Override
                    public void onClick(View widget) {
                        h.selectedType = context.getString(R.string.pickup);
                        notifyItemChanged(position);
                    }

                    @Override
                    public void updateDrawState(TextPaint ds) {
                        ds.setUnderlineText(false);
                        ds.setFakeBoldText(h.selectedType != null && h.selectedType.equals(context.getString(R.string.pickup)));
                        ds.setColor(
                                h.selectedType != null && h.selectedType.equals(context.getString(R.string.pickup))
                                        ? Color.BLUE
                                        : Color.GRAY
                        );
                    }
                }, pickupStart, pickupStart + 6, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);


                // DELIVERY CLICK
                span.setSpan(new ClickableSpan() {
                    @Override
                    public void onClick(View widget) {

                        h.selectedType = context.getString(R.string.delivery);
                        notifyItemChanged(position);
                    }

                    @Override
                    public void updateDrawState(TextPaint ds) {
                        ds.setUnderlineText(false);
                        ds.setFakeBoldText(h.selectedType != null && h.selectedType.equals(context.getString(R.string.delivery)));
                        ds.setColor(
                                h.selectedType != null && h.selectedType.equals(context.getString(R.string.delivery))
                                        ? Color.BLUE
                                        : Color.GRAY
                        );
                    }
                }, deliveryStart, deliveryStart + 8, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

                ViewHolder.binding.headerTitle.setText(span);
            }
        } else {
            final AdapterViewHolder ViewHolder = (AdapterViewHolder) holder;
            CartItem item = ((CartItem) Models.get(position));

            Glide.with(context)
                    .load(item.imageUrl)
                    .diskCacheStrategy(DiskCacheStrategy.DATA)
                    .into(ViewHolder.binding.productImage);


            ViewHolder.binding.productName.setText(item.name);

            ViewHolder.binding.productPrice.setText(formatPrice(getDiscountedPrice(item.price,item.discountPercent)));
            ViewHolder.binding.productOldPrice.setText(formatPrice(item.price));
            ViewHolder.binding.productOldPrice.setPaintFlags(ViewHolder.binding.productOldPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            ViewHolder.binding.productOldPrice.setVisibility(item.discountPercent>0?VISIBLE:GONE);

            ViewHolder.binding.num.setText("x" + item.quantity);


            ViewHolder.binding.productImage.setOnClickListener(v -> {
                //to do show bottom sheet menu item details
//                showMenuItemBottomSheet(item,context);
            });
            ViewHolder.binding.plus.setOnClickListener(v -> {

                item.quantity++;
                updateQuantityInDb(item);

                totalPrice.setValue(totalPrice.getValue() + getDiscountedPrice(item.price,item.discountPercent));

                ViewHolder.binding.num.setText("x" + item.quantity);

                notifyItemChanged(position);
            });
            ViewHolder.binding.minus.setOnClickListener(v -> {

                item.quantity--;

                if (item.quantity <= 0) {

                    totalPrice.setValue(totalPrice.getValue() - getDiscountedPrice(item.price,item.discountPercent));
                    for (int i = position - 1; i >= 0; i--) {
                        if (Models.get(i) instanceof CartHeader) {
                            CartHeader h = (CartHeader) Models.get(i);
                            h.count--;
                            break;
                        }
                    }

                    removeItemFromDb(item);
                    Models.remove(position);
                    if (Models.size() == 1) Models.clear();

                    count.setValue(getCartCount());

                    notifyDataSetChanged();
                    return;
                }

                updateQuantityInDb(item);

                totalPrice.setValue(totalPrice.getValue() - getDiscountedPrice(item.price,item.discountPercent));

                ViewHolder.binding.num.setText("x" + item.quantity);

                notifyItemChanged(position);
            });
            ViewHolder.binding.remove.setOnClickListener(v -> {

                totalPrice.setValue(
                        totalPrice.getValue() - (getDiscountedPrice(item.price,item.discountPercent) * item.quantity)
                );
                for (int i = position - 1; i >= 0; i--) {
                    if (Models.get(i) instanceof CartHeader) {
                        CartHeader h = (CartHeader) Models.get(i);
                        h.count--;
                        break;
                    }
                }
                removeItemFromDb(item);
                Models.remove(position);
                if (Models.size() == 1) Models.clear();

                count.setValue(getCartCount());
                notifyDataSetChanged();
            });
/*            ViewHolder.binding.plus.setOnClickListener(v -> {
                item.quantity++;
                FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
                DatabaseReference cartRef = FirebaseDatabase.getInstance().getReference("Cart").child(firebaseUser.getUid()).child(item.chefId);
                cartRef.child(item.menuItemId).updateChildren(new HashMap<String, Object>() {{
                    put("quantity", item.quantity);
                }});
                totalPrice.setValue(totalPrice.getValue() + item.price);
                ViewHolder.binding.num.setText("x" + item.quantity);
                this.notifyItemChanged(position);
            });

            ViewHolder.binding.minus.setOnClickListener(v -> {
                item.quantity--;
                FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
                DatabaseReference cartRef = FirebaseDatabase.getInstance().getReference("Cart").child(firebaseUser.getUid()).child(item.chefId);

                if (item.quantity == 0) {
                    totalPrice.setValue(totalPrice.getValue() - item.price);
                    cartRef.child(item.menuItemId).setValue(null);
                    Models.remove(position);
                    count.setValue((int) Models.stream().filter(cartItem -> cartItem instanceof CartItem).count());
                    this.notifyDataSetChanged();
                } else {
                    cartRef.child(item.menuItemId).updateChildren(new HashMap<String, Object>() {{
                        put("quantity", item.quantity);
                    }});
                    totalPrice.setValue(totalPrice.getValue() - item.price);
                    ViewHolder.binding.num.setText("x" + item.quantity);
                    this.notifyItemChanged(position);
                }
            });

            ViewHolder.binding.remove.setOnClickListener(v -> {
                FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
                DatabaseReference cartRef = FirebaseDatabase.getInstance().getReference("Cart").child(firebaseUser.getUid()).child(item.chefId);

                totalPrice.setValue(totalPrice.getValue() - (item.price * item.quantity));
                cartRef.child(item.menuItemId).setValue(null);
                Models.remove(position);
                count.setValue((int) Models.stream().filter(cartItem -> cartItem instanceof CartItem).count());
                this.notifyDataSetChanged();
            });*/
        }
    }

    private DatabaseReference getCartItemRef(CartItem item) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return FirebaseDatabase.getInstance()
                .getReference("Cart")
                .child(user.getUid())
                .child(item.chefId)
                .child(item.menuItemId);
    }

    private void updateQuantityInDb(CartItem item) {
        Map<String, Object> map = new HashMap<>();
        map.put("quantity", item.quantity);
        getCartItemRef(item).updateChildren(map);
    }

    private void removeItemFromDb(CartItem item) {
        getCartItemRef(item).setValue(null);
    }

    private int getCartCount() {
        int c = 0;
        for (Object o : Models)
            if (o instanceof CartItem)
                c++;
        return c;
    }

    @Override
    public int getItemCount() {
        return Models.size();
    }

    static class AdapterViewHolder extends RecyclerView.ViewHolder {
        // views
        OneCartItemBinding binding;

        public AdapterViewHolder(@NonNull OneCartItemBinding binding) {
            super(binding.getRoot());
            // find view by id
            this.binding = binding;
        }
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        // views
        OneCartHeaderBinding binding;

        public HeaderViewHolder(@NonNull OneCartHeaderBinding binding) {
            super(binding.getRoot());
            // find view by id
            this.binding = binding;
        }
    }

}
