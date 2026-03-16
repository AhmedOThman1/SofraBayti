package com.sofraBayti.ui.fragments.client.cart;

import static com.sofraBayti.ui.activities.MainActivity.formatPrice;
import static com.sofraBayti.ui.activities.MainActivity.getDiscountedPrice;
import static com.sofraBayti.ui.activities.MainActivity.openKeyboard;
import static com.sofraBayti.ui.activities.MainActivity.space;
import static com.sofraBayti.ui.fragments.client.main.ClientMainFragment.mainToolbar;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.sofraBayti.NewFCM.NotificationSender;
import com.sofraBayti.R;
import com.sofraBayti.adapters.CartAdapter;
import com.sofraBayti.databinding.DialogUserEditCreditCardBinding;
import com.sofraBayti.databinding.FragmentClientCartBinding;
import com.sofraBayti.pojo.CartHeader;
import com.sofraBayti.pojo.CartItem;
import com.sofraBayti.pojo.CartRow;
import com.sofraBayti.pojo.Chef;
import com.sofraBayti.pojo.Client;
import com.sofraBayti.pojo.Order;
import com.sofraBayti.pojo.Payment;
import com.sofraBayti.pojo.PaymentCardInfo;
import com.sofraBayti.ui.activities.MainActivity;
import com.sofraBayti.ui.fragments.client.main.ClientMainFragment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class ClientCartFragment extends Fragment {

    FragmentClientCartBinding binding;
    FirebaseUser firebaseUser;
    FirebaseDatabase database;
    DatabaseReference chefsRef, currentUserRef, cartRef, ordersRef, paymentsRef, managerPercentageRef;

    ArrayList<CartRow> cartItems = new ArrayList<>();
    ArrayList<CartRow> tempCartItems = new ArrayList<>();
    CartAdapter cartAdapter;

    double totalPrice = 0;

    Map<String, String> serviceType = new HashMap<>();

    @SuppressLint("SetTextI18n")
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentClientCartBinding.inflate(inflater, container, false);

        mainToolbar.setTitle(R.string.cart);
        mainToolbar.setVisibility(View.VISIBLE);
        ClientMainFragment.bottomNavigation.setSelectedItemId(R.id.nav_cart);

        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();
        chefsRef = database.getReference("Chefs");
        currentUserRef = database.getReference("Clients").child(firebaseUser.getUid());
        cartRef = database.getReference("Cart").child(firebaseUser.getUid());
        ordersRef = database.getReference("Orders");
        paymentsRef = database.getReference("Payments");
        managerPercentageRef = database.getReference("managerPercentage");

        cartAdapter = new CartAdapter(requireContext());
        cartAdapter.setModels(cartItems);
        binding.cartRecycler.setAdapter(cartAdapter);
        binding.cartRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));

        binding.checkout.setOnClickListener(v -> {
            totalPrice = 0;
            tempCartItems = new ArrayList<>();
            serviceType = new HashMap<>();
            for (int i = 0; i < cartItems.size(); i++) {
                if (cartItems.get(i) instanceof CartHeader) {
                    if (((CartHeader) cartItems.get(i)).serviceType.equals(requireContext().getString(R.string.both)) && ((CartHeader) cartItems.get(i)).selectedType == null) {
                        Toast.makeText(requireContext(), "Please choose delivery method for " + ((CartHeader) cartItems.get(i)).chefName, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    serviceType.put(((CartHeader) cartItems.get(i)).chefId,
                            ((CartHeader) cartItems.get(i)).serviceType.equals(requireContext().getString(R.string.both)) ?
                                    ((CartHeader) cartItems.get(i)).selectedType :
                                    ((CartHeader) cartItems.get(i)).serviceType
                    );
                }
                if (cartItems.get(i) instanceof CartItem && ((CartItem) cartItems.get(i)).quantity > 0) {
                    totalPrice += (getDiscountedPrice(((CartItem) cartItems.get(i)).price,((CartItem) cartItems.get(i)).discountPercent) * ((CartItem) cartItems.get(i)).quantity);
                    tempCartItems.add(cartItems.get(i));
                }
            }
            if (tempCartItems.isEmpty())
                Toast.makeText(requireContext(), "Select some products first!", Toast.LENGTH_SHORT).show();
            else if (currentUserItem.totalBalance < totalPrice)
                Toast.makeText(requireContext(), "You don't have that amount of money in your wallet!", Toast.LENGTH_LONG).show();
            else
                showPaymentDialog();

        });


        cartAdapter.totalPrice.observe(requireActivity(), price -> {
            totalPrice = price;
            binding.totalPrice.setText(formatPrice(totalPrice));
        });

        cartAdapter.count.observe(requireActivity(), count -> {
//            binding.totalItemsNum.setText("Total: (" + count + " items)");
            binding.emptyStates.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
        });

        getChefs();

        return binding.getRoot();
    }


    Map<String, Chef> userItemMap = new HashMap<>();


    private void getChefs() {
        // Read from the database
        chefsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                userItemMap = new HashMap<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Chef user = dataSnapshot.getValue(Chef.class);
                    assert user != null;
                    userItemMap.put(user.id, user);
                }
                getCurrentUser();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    Client currentUserItem;

    private void getCurrentUser() {
        // Read from the database
        currentUserRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                currentUserItem = snapshot.getValue(Client.class);
                getManagerPercentage();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    Double managerPercentage;

    @SuppressLint("SetTextI18n")
    private void getManagerPercentage() {
        // Read from the database
        managerPercentageRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                managerPercentage = snapshot.getValue(Double.class);
                if (managerPercentage == null) managerPercentage = 0.0;

                getCart();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private void getCart() {
        // Read from the database
        cartRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                cartItems = new ArrayList<>();
                totalPrice = 0;
                for (DataSnapshot shot : snapshot.getChildren()) {
                    String chefId = shot.getKey();
                    cartItems.add(new CartHeader(chefId, userItemMap.get(chefId).name, (int) shot.getChildrenCount(), userItemMap.get(chefId).storefront.serviceType));
                    for (DataSnapshot dataSnapshot : shot.getChildren()) {
                        CartItem cartItem = dataSnapshot.getValue(CartItem.class);
                        assert cartItem != null;
                        totalPrice += (cartItem.quantity * getDiscountedPrice(cartItem.price,cartItem.discountPercent));
                        cartItems.add(cartItem);
                    }
                }

                binding.totalPrice.setText(formatPrice(totalPrice));
                cartAdapter.totalPrice.setValue(totalPrice);


//                binding.totalItemsNum.setText("Total: (" + (int) cartItems.stream().filter(cartItem -> cartItem instanceof CartItem).count() + " items)");
                cartAdapter.setModels(cartItems);
                binding.emptyStates.setVisibility(cartItems.isEmpty() ? View.VISIBLE : View.GONE);
                cartAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }


    AlertDialog dialog;

    @SuppressLint("SetTextI18n")
    private void showPaymentDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = requireActivity().getLayoutInflater().inflate(R.layout.dialog_user_edit_credit_card, null);
        DialogUserEditCreditCardBinding dialogBinding = DialogUserEditCreditCardBinding.bind(dialogView);

        dialogBinding.editCreditCard.setText("Pay " + formatPrice(totalPrice));

        if (currentUserItem.paymentCardInfo != null) {
            dialogBinding.cardNo.getEditText().setText(currentUserItem.paymentCardInfo.getCard_number());
            dialogBinding.month.getEditText().setText(currentUserItem.paymentCardInfo.getExpiration_month());
            dialogBinding.year.getEditText().setText(currentUserItem.paymentCardInfo.getExpiration_year());
            dialogBinding.cvv.getEditText().setText(currentUserItem.paymentCardInfo.getCvv());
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
                dialogBinding.cardNo.setError(getString(R.string.empty));
                dialogBinding.cardNo.requestFocus();
                openKeyboard(dialogBinding.cardNo.getEditText(), requireActivity());
            } else if (dialogBinding.cardNo.getEditText().getText().toString().trim().length() != 19) {
                dialogBinding.cardNo.setError(getString(R.string.card_error));
                dialogBinding.cardNo.requestFocus();
                openKeyboard(dialogBinding.cardNo.getEditText(), requireActivity());
            } else if (dialogBinding.month.getEditText().getText().toString().trim().isEmpty()) {
                dialogBinding.cardNo.setError(null);
                dialogBinding.month.setError(getString(R.string.empty));
                dialogBinding.month.requestFocus();
                openKeyboard(dialogBinding.month.getEditText(), requireActivity());
            } else if (dialogBinding.year.getEditText().getText().toString().trim().isEmpty()) {
                dialogBinding.cardNo.setError(null);
                dialogBinding.month.setError(null);
                dialogBinding.year.setError(getString(R.string.empty));
                dialogBinding.year.requestFocus();
                openKeyboard(dialogBinding.year.getEditText(), requireActivity());
            } else if (dialogBinding.cvv.getEditText().getText().toString().trim().isEmpty()) {
                dialogBinding.cardNo.setError(null);
                dialogBinding.month.setError(null);
                dialogBinding.year.setError(null);
                dialogBinding.cvv.setError(getString(R.string.empty));
                dialogBinding.cvv.requestFocus();
                openKeyboard(dialogBinding.cvv.getEditText(), requireActivity());
            } else {
                dialogBinding.cardNo.setError(null);
                dialogBinding.month.setError(null);
                dialogBinding.year.setError(null);
                dialogBinding.cvv.setError(null);

                // payment info
                PaymentCardInfo paymentCardInfo = new PaymentCardInfo();
                paymentCardInfo.setCard_number(dialogBinding.cardNo.getEditText().getText().toString().trim());
                paymentCardInfo.setExpiration_month(dialogBinding.month.getEditText().getText().toString().trim());
                paymentCardInfo.setExpiration_year(dialogBinding.year.getEditText().getText().toString().trim());
                paymentCardInfo.setCvv(dialogBinding.cvv.getEditText().getText().toString().trim());
                currentUserRef.child("paymentCardInfo").setValue(paymentCardInfo);
                ////

                //// Total Balance
                Double newBalance = currentUserItem.totalBalance - totalPrice;
                currentUserRef.child("totalBalance").setValue(newBalance);
                //////////////////////

                Map<String, ArrayList<CartItem>> map = new HashMap<>();
                for (int i = 0; i < tempCartItems.size(); i++) {
                    map.computeIfAbsent(((CartItem) tempCartItems.get(i)).chefId, k -> new ArrayList<>());
                    map.get(((CartItem) tempCartItems.get(i)).chefId).add(((CartItem) tempCartItems.get(i)));
                }

                for (Map.Entry<String, ArrayList<CartItem>> entry : map.entrySet()) {
                    String chefId = entry.getKey();
                    double totalPrice = 0;
                    StringBuilder stringBuilder = new StringBuilder("Order ");
                    for (int i = 0; i < entry.getValue().size(); i++) {
                        //product = entry.getValue().get(i)
                        entry.getValue().get(i).map = null;
                        totalPrice += entry.getValue().get(i).quantity * getDiscountedPrice(entry.getValue().get(i).price,entry.getValue().get(i).discountPercent);

                        if (i != 0 && i != entry.getValue().size() - 1) {
                            stringBuilder.append(", ");
                        } else if (i != 0 && i == entry.getValue().size() - 1) {
                            stringBuilder.append(" and ");
                        }
                        stringBuilder.append(entry.getValue().get(i).quantity)
                                .append(" piece")
                                .append(entry.getValue().get(i).quantity > 1 ? "s" : "")
                                .append(" of ")
                                .append(entry.getValue().get(i).name);
                    }

                    Payment item = new Payment();
                    item.id = paymentsRef.push().getKey();
                    item.chefId = chefId;
                    item.clientId = firebaseUser.getUid();
                    item.date = System.currentTimeMillis();
                    item.products = entry.getValue();
                    item.totalPrice = totalPrice;
                    item.ignore = true;
                    item.moneyThatManagerEarned = (Double.parseDouble(String.format(Locale.getDefault(), "%.2f", (totalPrice * managerPercentage) / 100.0)));
                    paymentsRef.child(item.id).setValue(item);

                    //TO DO create order
                    Order order = new Order();
                    order.id = ordersRef.push().getKey();
                    order.paymentId = item.id;
                    order.chefId = chefId;
                    order.clientId = firebaseUser.getUid();
                    order.createdAt = System.currentTimeMillis();
                    order.items = entry.getValue().stream()
                            .collect(Collectors.toMap(c -> c.menuItemId, c -> c));
                    order.totalPrice = totalPrice;
                    order.status = Order.OrderStatus.Pending;
                    order.serviceType = serviceType.get(chefId);
                    //to do add client address and lat and lng
                    order.address = currentUserItem.address;
                    order.lat = currentUserItem.lat;
                    order.lng = currentUserItem.lng;
                    ordersRef.child(order.id).setValue(order);

                    //TO DO Notify
                    NotificationSender.sendNotification(
                            requireContext(),
                            Objects.requireNonNull(userItemMap.get(chefId)).token,
                            currentUserItem.name + "",
                            stringBuilder.toString());
                }

                cartRef.setValue(null);
                Toast.makeText(requireContext(), "Order sent successfully!", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                ClientMainFragment.bottomNavigation.setSelectedItemId(R.id.nav_orders);
            }
        });
        builder.setView(dialogView);
        dialog = builder.create();
        dialog.show();
        dialog.setCanceledOnTouchOutside(false);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    }


}