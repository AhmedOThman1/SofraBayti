package com.sofraBayti.adapters;


import static com.sofraBayti.ui.activities.MainActivity.formatPrice;
import static com.sofraBayti.ui.activities.MainActivity.getDiscountedPrice;
import static com.sofraBayti.ui.activities.MainActivity.openKeyboard;
import static com.sofraBayti.ui.activities.MainActivity.space;
import static com.sofraBayti.ui.fragments.LauncherFragment.type;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.gson.Gson;
import com.sofraBayti.NewFCM.NotificationSender;
import com.sofraBayti.R;
import com.sofraBayti.databinding.DialogUserEditCreditCardBinding;
import com.sofraBayti.databinding.OneOrderItemBinding;
import com.sofraBayti.pojo.CartItem;
import com.sofraBayti.pojo.MenuItem;
import com.sofraBayti.pojo.Order;
import com.sofraBayti.pojo.Payment;
import com.sofraBayti.pojo.PaymentCardInfo;
import com.sofraBayti.ui.activities.MainActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import de.hdodenhof.circleimageview.CircleImageView;

public class OrderAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final Context context;
    private ArrayList<Order> Models;
    Map<String, MenuItem> menuItemsMap = new HashMap<>();
    double managerPercentage;

    public OrderAdapter(@NonNull Context context) {
        this.context = context;
    }

    public void setModels(ArrayList<Order> models) {
        Models = models;
    }

    public void setMenuItemsMap(Map<String, MenuItem> menuItemsMap) {
        this.menuItemsMap = menuItemsMap;
    }

    public void setManagerPercentage(double managerPercentage) {
        this.managerPercentage = managerPercentage;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.one_order_item, parent, false);
        return new AdapterViewHolder(OneOrderItemBinding.bind(view));
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, @SuppressLint("RecyclerView") int position) {
        final AdapterViewHolder ViewHolder = (AdapterViewHolder) holder;

        Glide.with(context)
                .load(type.equals("Client") ?
                        Models.get(position).chef.storefront.gallery.get(0) :
                        Models.get(position).client.photo)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(ViewHolder.binding.clientImage);

        ViewHolder.binding.clientName.setText(type.equals("Client") ?
                Models.get(position).chef.storefront.title :
                Models.get(position).client.name);
        ViewHolder.binding.status.setText(Models.get(position).status.name());

        //TO DO BODY
        Map<String, CartItem> items = Models.get(position).items;
        List<CartItem> list = new ArrayList<>(items.values());
        SpannableStringBuilder body = new SpannableStringBuilder(
                type.equals("Client") ? "You order " :
                        "Order ");
        for (int i = 0; i < list.size(); i++) {
            CartItem item = list.get(i);
            if (i != 0 && i != list.size() - 1)
                body.append(", ");
            else if (i != 0)
                body.append(" and ");
            int start = body.length();
            body.append(item.quantity + "X " + item.name);
            int end = body.length();
            final int clickedIndex = i;
            body.setSpan(new ClickableSpan() {
                @Override
                public void onClick(View widget) {
//                    onItemClicked(list.get(clickedIndex));
                    //to do show item details
                    CartItem item = list.get(clickedIndex);
                    String msg = item.quantity + " × " +
                            item.name +
                            "  •  Total: " +
                            formatPrice(getDiscountedPrice(item.price,item.discountPercent) * item.quantity);
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show();
                }

                @Override
                public void updateDrawState(TextPaint ds) {
                    ds.setUnderlineText(false);
                    ds.setColor(context.getColor(R.color.colorPrimary)); // change if you want highlight color
                    ds.setFakeBoldText(true);
                }
            }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        body.append(" with price of " + formatPrice(Models.get(position).totalPrice));

        ViewHolder.binding.requestBody.setText(body);
        ViewHolder.binding.requestBody.setMovementMethod(LinkMovementMethod.getInstance());
        ViewHolder.binding.requestBody.setHighlightColor(Color.TRANSPARENT);

        long days = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - Models.get(position).createdAt);
        long hours = TimeUnit.MILLISECONDS.toHours(System.currentTimeMillis() - Models.get(position).createdAt);
        long minutes = TimeUnit.MILLISECONDS.toMinutes(System.currentTimeMillis() - Models.get(position).createdAt);

        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(Models.get(position).createdAt);
        String temp = days < 1 ? (hours < 1 ?
                (minutes < 1 ? "Just now" : minutes + " minutes ago") : hours + " hours ago") :
                days == 1 ? "Yesterday" :
                        days < 5 ? days + " days ago" :
                                days < 300 ?
                                        new SimpleDateFormat("d MMMM", Locale.getDefault()).format(calendar.getTimeInMillis())
                                        : new SimpleDateFormat("d MMM yy", Locale.getDefault()).format(calendar.getTimeInMillis());

        ViewHolder.binding.uploadDate.setText(temp);

        ViewHolder.binding.reorder.setVisibility(
                type.equals("Client") && (
                        Models.get(position).status == Order.OrderStatus.Completed ||
                                Models.get(position).status == Order.OrderStatus.Cancelled)
                        ? View.VISIBLE : View.GONE);
        ViewHolder.binding.reorder.setOnClickListener(v -> showPaymentDialog(Models.get(position)));

        ViewHolder.binding.getRoot().setOnClickListener(v -> {
            Bundle bundle = new Bundle();
            Log.w("#Chef",""+Models.get(position).chef);
            bundle.putString("item", new Gson().toJson(Models.get(position)));
            Navigation.findNavController(((Activity) context), type.equals("Client") ? R.id.nav_client_host_fragment : R.id.nav_chef_host_fragment)
                    .navigate(R.id.showOneOrderFragment, bundle);
        });

        ViewHolder.binding.acceptRejectLayout.setVisibility(type.equals("Chef") && Models.get(position).status == Order.OrderStatus.Pending ? View.VISIBLE : View.GONE);
        ViewHolder.binding.accept.setOnClickListener(v -> {
            Models.get(position).status = Order.OrderStatus.Preparing;
            DatabaseReference ordersRef = FirebaseDatabase.getInstance().getReference("Orders");
            ordersRef.child(Models.get(position).id).child("status").setValue(Models.get(position).status);

            DatabaseReference paymentsRef = FirebaseDatabase.getInstance().getReference("Payments");
            paymentsRef.child(Models.get(position).paymentId).child("ignore").setValue(null);
        });
        ViewHolder.binding.reject.setOnClickListener(v -> {
            Models.get(position).status = Order.OrderStatus.Rejected;
            DatabaseReference ordersRef = FirebaseDatabase.getInstance().getReference("Orders");
            ordersRef.child(Models.get(position).id).child("status").setValue(Models.get(position).status);

            //// Total Balance
            Double newBalance = Models.get(position).client.totalBalance + Models.get(position).totalPrice;
            DatabaseReference currentUserRef = FirebaseDatabase.getInstance().getReference("Clients").child(Models.get(position).client.id);
            currentUserRef.child("totalBalance").setValue(newBalance);
            //////////////////////
        });
    }


    AlertDialog dialog;

    @SuppressLint("SetTextI18n")
    private void showPaymentDialog(Order order) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View dialogView = ((Activity) context).getLayoutInflater().inflate(R.layout.dialog_user_edit_credit_card, null);
        DialogUserEditCreditCardBinding dialogBinding = DialogUserEditCreditCardBinding.bind(dialogView);

        dialogBinding.editCreditCard.setText("Pay " + formatPrice(order.totalPrice));

        if (order.client.paymentCardInfo != null) {
            dialogBinding.cardNo.getEditText().setText(order.client.paymentCardInfo.getCard_number());
            dialogBinding.month.getEditText().setText(order.client.paymentCardInfo.getExpiration_month());
            dialogBinding.year.getEditText().setText(order.client.paymentCardInfo.getExpiration_year());
            dialogBinding.cvv.getEditText().setText(order.client.paymentCardInfo.getCvv());
        }

        dialogBinding.cardNo.getEditText().addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void afterTextChanged(Editable s) {

                if (s.length() > 0 && (s.length() % 5) == 0) {
                    Log.w("TAG", "afterTextChanged: " + s.length() + "," + (s.length() % 5));
                    final char c = s.charAt(s.length() - 1);
                    if (space == c) {
                        // Remove spacing char
                        s.delete(s.length() - 1, s.length());
                    } else
                        // Insert char where needed.
                        s.insert(s.length() - 1, String.valueOf(space));
                }
            }
        });

        dialogBinding.month.getEditText().addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void afterTextChanged(Editable editable) {
                if (editable.length() == 1 && Integer.parseInt(editable.toString()) > 1) {
                    editable.insert(editable.length() - 1, "0");
                    dialogBinding.year.requestFocus();
                }

            }
        });


        dialogView.findViewById(R.id.edit_credit_card).setOnClickListener(v -> {
            if (dialogBinding.cardNo.getEditText().getText().toString().trim().isEmpty()) {
                dialogBinding.cardNo.setError(context.getString(R.string.empty));
                dialogBinding.cardNo.requestFocus();
                openKeyboard(dialogBinding.cardNo.getEditText(), ((Activity) context));
            } else if (dialogBinding.cardNo.getEditText().getText().toString().trim().length() != 19) {
                dialogBinding.cardNo.setError(context.getString(R.string.card_error));
                dialogBinding.cardNo.requestFocus();
                openKeyboard(dialogBinding.cardNo.getEditText(), ((Activity) context));
            } else if (dialogBinding.month.getEditText().getText().toString().trim().isEmpty()) {
                dialogBinding.cardNo.setError(null);
                dialogBinding.month.setError(context.getString(R.string.empty));
                dialogBinding.month.requestFocus();
                openKeyboard(dialogBinding.month.getEditText(), ((Activity) context));
            } else if (dialogBinding.year.getEditText().getText().toString().trim().isEmpty()) {
                dialogBinding.cardNo.setError(null);
                dialogBinding.month.setError(null);
                dialogBinding.year.setError(context.getString(R.string.empty));
                dialogBinding.year.requestFocus();
                openKeyboard(dialogBinding.year.getEditText(), ((Activity) context));
            } else if (dialogBinding.cvv.getEditText().getText().toString().trim().isEmpty()) {
                dialogBinding.cardNo.setError(null);
                dialogBinding.month.setError(null);
                dialogBinding.year.setError(null);
                dialogBinding.cvv.setError(context.getString(R.string.empty));
                dialogBinding.cvv.requestFocus();
                openKeyboard(dialogBinding.cvv.getEditText(), ((Activity) context));
            }
            else {
                dialogBinding.cardNo.setError(null);
                dialogBinding.month.setError(null);
                dialogBinding.year.setError(null);
                dialogBinding.cvv.setError(null);
                FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
                FirebaseDatabase database = FirebaseDatabase.getInstance();
                DatabaseReference currentUserRef = database.getReference("Clients").child(firebaseUser.getUid());
                DatabaseReference cartRef = database.getReference("Cart").child(firebaseUser.getUid());
                DatabaseReference ordersRef = database.getReference("Orders");
                DatabaseReference paymentsRef = database.getReference("Payments");

                // payment info
                PaymentCardInfo paymentCardInfo = new PaymentCardInfo();
                paymentCardInfo.setCard_number(dialogBinding.cardNo.getEditText().getText().toString().trim());
                paymentCardInfo.setExpiration_month(dialogBinding.month.getEditText().getText().toString().trim());
                paymentCardInfo.setExpiration_year(dialogBinding.year.getEditText().getText().toString().trim());
                paymentCardInfo.setCvv(dialogBinding.cvv.getEditText().getText().toString().trim());
                currentUserRef.child("paymentCardInfo").setValue(paymentCardInfo);
                ////

                //// Total Balance
                Double newBalance = order.client.totalBalance - order.totalPrice;
                currentUserRef.child("totalBalance").setValue(newBalance);
                //////////////////////

            //TO DO get the current items with the realTime price and the current total price
               ArrayList<CartItem> cartItems = new ArrayList<>();
                for(CartItem cartItem:order.items.values()){
                    MenuItem menuItem = menuItemsMap.get(cartItem.menuItemId);
                    if(menuItem==null)continue;
                    CartItem cart = new CartItem(
                            menuItem.id,
                            menuItem.chefId,
                            menuItem.chefName,
                            menuItem.name,
                            menuItem.category,
                            menuItem.discountPercent,
                            menuItem.price,
                            cartItem.quantity,
                            menuItem.photos.get(0)
                    );
                    cartItems.add(cart);
                }
                // to do update the top section to get the current total price by reading from firebase real-time database,
                //  note that each item inside order.items values is a CartItem object that has menuItemId and we can get this cart item price from this path
                //  "MenuItems".child(order.chefId).child(cartItem.menuItemId).child("price").getValue();


                    double totalPrice = 0;
                    StringBuilder stringBuilder = new StringBuilder("Order ");
                    for (int i = 0; i < cartItems.size(); i++) {
                        //product = entry.getValue().get(i)
                        totalPrice += cartItems.get(i).quantity * getDiscountedPrice(cartItems.get(i).price,cartItems.get(i).discountPercent);

                        if (i != 0 && i != cartItems.size() - 1) {
                            stringBuilder.append(", ");
                        } else if (i != 0 && i == cartItems.size() - 1) {
                            stringBuilder.append(" and ");
                        }
                        stringBuilder.append(cartItems.get(i).quantity)
                                .append(" piece")
                                .append(cartItems.get(i).quantity > 1 ? "s" : "")
                                .append(" of ")
                                .append(cartItems.get(i).name);
                    }

                    Payment item = new Payment();
                    item.id = paymentsRef.push().getKey();
                    item.chefId = order.chefId;
                    item.clientId = firebaseUser.getUid();
                    item.date = System.currentTimeMillis();
                    item.products = cartItems;
                    item.totalPrice = totalPrice;
                    item.ignore = true;
                    item.moneyThatManagerEarned = (Double.parseDouble(String.format(Locale.getDefault(), "%.2f", (totalPrice * managerPercentage) / 100.0)));
                    paymentsRef.child(item.id).setValue(item);

                    //TO DO create order
                    order.id = ordersRef.push().getKey();
                    order.paymentId = item.id;
                    order.createdAt = System.currentTimeMillis();
                    order.items = cartItems.stream()
                            .collect(Collectors.toMap(c -> c.menuItemId, c -> c));
                    order.totalPrice = totalPrice;
                    order.status = Order.OrderStatus.Pending;
                    order.address = order.client.address;
                    order.lat = order.client.lat;
                    order.lng = order.client.lng;
                    ordersRef.child(order.id).setValue(order);

                    //TO DO Notify
                NotificationSender.sendNotification(
                        context,
                        order.chef.token,
                            order.client.name + "",
                            stringBuilder.toString());

                cartRef.setValue(null);
                Toast.makeText(context, "Order sent successfully!", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        });
        builder.setView(dialogView);
        dialog = builder.create();
        dialog.show();
        dialog.setCanceledOnTouchOutside(false);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    }


    @Override
    public int getItemCount() {
        return Models.size();
    }

    static class AdapterViewHolder extends RecyclerView.ViewHolder {
        // views
        OneOrderItemBinding binding;

        public AdapterViewHolder(@NonNull OneOrderItemBinding binding) {
            super(binding.getRoot());
            // find view by id
            this.binding = binding;
        }
    }

}
