package com.sofraBayti.ui.fragments.client.wallet;

import static android.view.View.VISIBLE;
import static com.sofraBayti.ui.activities.MainActivity.formatPrice;
import static com.sofraBayti.ui.activities.MainActivity.openKeyboard;
import static com.sofraBayti.ui.activities.MainActivity.space;
import static com.sofraBayti.ui.fragments.client.main.ClientMainFragment.bottomNavigation;
import static com.sofraBayti.ui.fragments.client.main.ClientMainFragment.mainToolbar;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.sofraBayti.R;
import com.sofraBayti.adapters.PaymentAdapter;
import com.sofraBayti.databinding.DialogClientAddMoneyBinding;
import com.sofraBayti.databinding.DialogUserEditCreditCardBinding;
import com.sofraBayti.databinding.FragmentClientEWalletBinding;
import com.sofraBayti.pojo.Chef;
import com.sofraBayti.pojo.Client;
import com.sofraBayti.pojo.Payment;
import com.sofraBayti.pojo.PaymentCardInfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class ClientEWalletFragment extends Fragment {
    FragmentClientEWalletBinding binding;

    FirebaseUser currentUser;
    FirebaseDatabase database;
    DatabaseReference clientsRef, chefsRef, paymentsRef;

    Client clientItem;

    boolean hide;
    SharedPreferences sharedPreferences;

    ArrayList<Payment> payments = new ArrayList<>();
    ArrayList<Payment> tempPayments = new ArrayList<>();
    PaymentAdapter paymentAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentClientEWalletBinding.inflate(inflater, container, false);


        mainToolbar.setTitle(getString(R.string.wallet));
        mainToolbar.setVisibility(VISIBLE);
        bottomNavigation.setSelectedItemId(R.id.nav_wallet);


        database = FirebaseDatabase.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        clientsRef = database.getReference("Clients").child(currentUser.getUid());
        chefsRef = database.getReference("Chefs");
        paymentsRef = database.getReference("Payments");


        sharedPreferences = requireActivity().getSharedPreferences("shared_prefs", Context.MODE_PRIVATE);

        hide = sharedPreferences.getBoolean("hide", true);


        binding.totalBalance.setOnClickListener(v -> {
            hide = !hide;
            sharedPreferences.edit().putBoolean("hide", hide).apply();
            if (hide)
                binding.totalBalance.setText("$ ******");
            else
                binding.totalBalance.setText(formatPrice(clientItem.totalBalance));

        });

        binding.depositSomeMoney.setOnClickListener(v -> {
            if (clientItem.paymentCardInfo == null) {
                Toast.makeText(requireContext(), "Add your credit card first!", Toast.LENGTH_SHORT).show();
                new Handler().postDelayed(this::showAddCreditCardDialog, 500);
            } else {
                showDepositMoneyDialog();
            }
        });


        binding.creditCardLayout.setOnLongClickListener(v -> {
            PopupMenu popupMenu = new PopupMenu(requireContext(), v);
            popupMenu.getMenu().add("Edit");
            popupMenu.setOnMenuItemClickListener(item -> {
                if (item.getTitle().equals("Edit"))
                    showAddCreditCardDialog();
                return true;
            });
            popupMenu.show();
            return true;
        });

        paymentAdapter = new PaymentAdapter(requireContext());
        paymentAdapter.setModels(tempPayments);
        binding.paymentsRecycler.setAdapter(paymentAdapter);
        binding.paymentsRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tempPayments = new ArrayList<>();
                String query = s.toString().trim().toLowerCase();
                if (query.isEmpty()) {
                    tempPayments = new ArrayList<>();
                    tempPayments.addAll(payments);
                } else for (int i = 0; i < payments.size(); i++) {
                    if (payments.get(i).chef.name.toLowerCase().contains(query) ||
                            payments.get(i).products.stream().map((a) -> a.name).collect(Collectors.toList()).contains(query))
                        tempPayments.add(payments.get(i));
                }

                binding.noResultDesign.noResultDesign.setVisibility(tempPayments.isEmpty() && !payments.isEmpty() ? View.VISIBLE : View.GONE);

                paymentAdapter.setModels(tempPayments);
                paymentAdapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        });


        getCurrentClient();
        //to do add Payments

        return binding.getRoot();
    }


    AlertDialog dialog;

    private void showAddCreditCardDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = requireActivity().getLayoutInflater().inflate(R.layout.dialog_user_edit_credit_card, null);
        DialogUserEditCreditCardBinding dialogBinding = DialogUserEditCreditCardBinding.bind(dialogView);

        if (clientItem.paymentCardInfo != null) {
            dialogBinding.cardNo.getEditText().setText(clientItem.paymentCardInfo.getCard_number());
            dialogBinding.month.getEditText().setText(clientItem.paymentCardInfo.getExpiration_month());
            dialogBinding.year.getEditText().setText(clientItem.paymentCardInfo.getExpiration_year());
            dialogBinding.cvv.getEditText().setText(clientItem.paymentCardInfo.getCvv());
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


                clientsRef.child("paymentCardInfo").setValue(paymentCardInfo);

                Toast.makeText(requireContext(), "Credit card edited successfully!", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        });
        builder.setView(dialogView);
        dialog = builder.create();
        dialog.show();
        dialog.setCanceledOnTouchOutside(false);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    }

    AlertDialog alertDialog;

    private void showDepositMoneyDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = requireActivity().getLayoutInflater().inflate(R.layout.dialog_client_add_money, null);
        DialogClientAddMoneyBinding dialogBinding = DialogClientAddMoneyBinding.bind(dialogView);

        dialogView.findViewById(R.id.deposit).setOnClickListener(v -> {
            if (dialogBinding.moneyAmount.getEditText().getText().toString().trim().isEmpty()) {
                dialogBinding.moneyAmount.setError(getString(R.string.empty));
                dialogBinding.moneyAmount.requestFocus();
                openKeyboard(dialogBinding.moneyAmount.getEditText(), requireActivity());
            } else if (dialogBinding.cvv.getEditText().getText().toString().trim().isEmpty()) {
                dialogBinding.moneyAmount.setError(null);
                dialogBinding.cvv.setError(getString(R.string.empty));
                dialogBinding.cvv.requestFocus();
                openKeyboard(dialogBinding.cvv.getEditText(), requireActivity());
            } else if (!clientItem.paymentCardInfo.getCvv().equals(dialogBinding.cvv.getEditText().getText().toString().trim())) {
                dialogBinding.moneyAmount.setError(null);
                dialogBinding.cvv.setError("Wrong cvv");
                dialogBinding.cvv.requestFocus();
                openKeyboard(dialogBinding.cvv.getEditText(), requireActivity());
            } else {
                dialogBinding.moneyAmount.setError(null);
                dialogBinding.cvv.setError(null);
                clientsRef.child("totalBalance").setValue(clientItem.totalBalance + Double.parseDouble(dialogBinding.moneyAmount.getEditText().getText().toString().trim()));
                Toast.makeText(requireContext(), "Money deposited successfully!", Toast.LENGTH_SHORT).show();
                alertDialog.dismiss();
            }
        });
        builder.setView(dialogView);
        alertDialog = builder.create();
        alertDialog.show();
        alertDialog.setCanceledOnTouchOutside(false);
        alertDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    }

    private void getCurrentClient() {
        // Read from the database
        clientsRef.addValueEventListener(new ValueEventListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                clientItem = snapshot.getValue(Client.class);

                Glide.with(requireContext())
                        .load(clientItem.photo)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .into(binding.buyerImage);

                binding.buyerName.setText(clientItem.name);

                hide = sharedPreferences.getBoolean("hide", true);

                if (hide)
                    binding.totalBalance.setText("$ ******");
                else
                    binding.totalBalance.setText(formatPrice(clientItem.totalBalance));

                if (clientItem.paymentCardInfo != null) {
                    try {

                        binding.first.setText(clientItem.paymentCardInfo.getCard_number().split(" ")[0]);
                        binding.second.setText(clientItem.paymentCardInfo.getCard_number().split(" ")[1]);
                        binding.third.setText(clientItem.paymentCardInfo.getCard_number().split(" ")[2]);
                        binding.fourth.setText(clientItem.paymentCardInfo.getCard_number().split(" ")[3]);

                        binding.expireDate.setText(
                                (clientItem.paymentCardInfo.getExpiration_month().length() == 1 ? "0" : "")
                                        + clientItem.paymentCardInfo.getExpiration_month()
                                        + "/" + clientItem.paymentCardInfo.getExpiration_year()
                        );

                    } catch (Exception ignored) {

                    }

                }
                getChefs();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    Map<String, Chef> chefMap = new HashMap<>();


    private void getChefs() {
        // Read from the database
        chefsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                chefMap = new HashMap<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Chef user = dataSnapshot.getValue(Chef.class);
                    assert user != null;
                    chefMap.put(user.id, user);
                }
                getPayments();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private void getPayments() {
        // Read from the database
        paymentsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                payments = new ArrayList<>();
                tempPayments = new ArrayList<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Payment item = dataSnapshot.getValue(Payment.class);
                    assert item != null;
                    if (item.clientId.equals(currentUser.getUid())) {
                        item.chef = chefMap.get(item.chefId);
                        item.client = clientItem;
                        if (item.ignore == null)
                            payments.add(item);
                    }
                }
                payments.sort((o1, o2) -> o2.date.compareTo(o1.date));
                tempPayments.addAll(payments);
                paymentAdapter.setModels(tempPayments);
                binding.emptyStates.setVisibility(tempPayments.isEmpty() ? View.VISIBLE : View.GONE);
                paymentAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }


}
