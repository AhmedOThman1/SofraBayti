package com.sofraBayti.ui.fragments.common.menu;

import static com.sofraBayti.ui.activities.MainActivity.formatPrice;
import static com.sofraBayti.ui.activities.MainActivity.getDiscountedPrice;
import static com.sofraBayti.ui.activities.MainActivity.openKeyboard;
import static com.sofraBayti.ui.activities.MainActivity.space;
import static com.sofraBayti.ui.fragments.LauncherFragment.type;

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

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.PopupMenu;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.gson.Gson;
import com.sofraBayti.R;
import com.sofraBayti.adapters.MenuItemsAdapter;
import com.sofraBayti.databinding.DialogChefAddDiscountBinding;
import com.sofraBayti.databinding.DialogUserBlockedBinding;
import com.sofraBayti.databinding.FragmentChefMenuItemsBinding;
import com.sofraBayti.models.RecyclerViewTouchListener;
import com.sofraBayti.pojo.CartItem;
import com.sofraBayti.pojo.MenuItem;
import com.sofraBayti.ui.fragments.chef.main.ChefMainFragment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class ShowMenuItemsFragment extends Fragment {

    FragmentChefMenuItemsBinding binding;
    FirebaseDatabase database;
    FirebaseUser firebaseUser;

    DatabaseReference cartRef, favDishesRef, menuItemsRef;
    ArrayList<MenuItem> menuItems = new ArrayList<>();
    ArrayList<MenuItem> tempMenuItems = new ArrayList<>();
    MenuItemsAdapter menuItemsAdapter;
    String chefId;

    public ShowMenuItemsFragment() {
    }

    int navId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentChefMenuItemsBinding.inflate(inflater, container, false);
        ViewGroup.LayoutParams params = binding.menuItemsGrid.getLayoutParams();
        params.height = ViewGroup.LayoutParams.MATCH_PARENT;

        if (type.equals("Manager")) navId = R.id.nav_manager_host_fragment;
        else if (type.equals("Chef")) {
            navId = R.id.nav_chef_host_fragment;
            if (getArguments() != null && getArguments().getBoolean("fromBottomNav", false)) {
                ChefMainFragment.mainToolbar.setTitle(R.string.menu);
                ChefMainFragment.bottomNavigation.setSelectedItemId(R.id.nav_menu);
                if (params instanceof ConstraintLayout.LayoutParams) {
                    ConstraintLayout.LayoutParams layoutParams = (ConstraintLayout.LayoutParams) params;
                    layoutParams.height = 0; // 0dp makes it match constraints
                    layoutParams.topToBottom = binding.search.getId(); // constraint to search bar
                    layoutParams.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID; // constraint to parent bottom
                    binding.menuItemsGrid.setLayoutParams(layoutParams);
                }
            }
        } else if (type.equals("Client")) navId = R.id.nav_client_host_fragment;
        binding.menuItemsGrid.setLayoutParams(params);

        database = FirebaseDatabase.getInstance();
        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        Log.w("args", "a:" + getArguments());
        if (getArguments() != null) {
            Log.w("chefId", "#" + getArguments().getString("chefId"));
            chefId = getArguments().getString("chefId");
        }
        if (chefId == null) chefId = firebaseUser.getUid();
        menuItemsRef = database.getReference("MenuItems").child(chefId);
        favDishesRef = FirebaseDatabase.getInstance().getReference("Favorites").child("MenuItem").child(firebaseUser.getUid());
        cartRef = database.getReference("Cart").child(firebaseUser.getUid());

        menuItemsAdapter = new MenuItemsAdapter(requireContext());
        menuItemsAdapter.setModels(menuItems);
        binding.menuItemsGrid.setAdapter(menuItemsAdapter);
        binding.menuItemsGrid.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.menuItemsGrid.addOnItemTouchListener(new RecyclerViewTouchListener(requireContext(), binding.menuItemsGrid, new RecyclerViewTouchListener.RecyclerViewClickListener() {
            @Override
            public void onClick(View view, int position) {
                if (position == 0 && type.equals("Chef")) {
                    // ➕ Add new Dish
                    Navigation.findNavController(requireActivity(), R.id.nav_chef_host_fragment)
                            .navigate(R.id.action_chefShowMenuItemsFragment_to_chefAddMenuItemFragment);
                } else {
                    //TO DO show one menu item bottom sheet
                }
            }

            @Override
            public void onLongClick(View view, int position) {
                if (type.equals("Chef")) {
                    PopupMenu popupMenu = new PopupMenu(requireContext(), view);
                    popupMenu.getMenu().add("Edit");
                    if (tempMenuItems.get(position - 1).available)
                        popupMenu.getMenu().add("Hide");
                    else
                        popupMenu.getMenu().add("Available");

                    if (tempMenuItems.get(position - 1).discountPercent > 0)
                        popupMenu.getMenu().add("Remove Discount");
                    else
                        popupMenu.getMenu().add("Add Discount");

                    popupMenu.setOnMenuItemClickListener(item -> {
                        if (item.getTitle().equals("Edit")) {
                            Bundle bundle = new Bundle();
                            bundle.putString("item", new Gson().toJson(tempMenuItems.get(position - 1)));
                            Navigation.findNavController(requireActivity(), R.id.nav_chef_host_fragment)
                                    .navigate(R.id.action_chefShowMenuItemsFragment_to_chefAddMenuItemFragment, bundle);
                        } else if (item.getTitle().equals("Available")) {
                            tempMenuItems.get(position - 1).available = true;
                            menuItemsRef.child(tempMenuItems.get(position - 1).id).child("available").setValue(true);
                        } else if (item.getTitle().equals("Hide")) {
                            tempMenuItems.get(position - 1).available = false;
                            menuItemsRef.child(tempMenuItems.get(position - 1).id).child("available").setValue(false);
                        } else if (item.getTitle().equals("Remove Discount")) {
                            tempMenuItems.get(position - 1).discountPercent = 0;
                            menuItemsRef.child(tempMenuItems.get(position - 1).id).child("discountPercent").setValue(0);
                        } else if (item.getTitle().equals("Add Discount")) {
                            showAddDiscountDialog(position - 1);
                        }
                        return true;
                    });
                    popupMenu.show();
                }
            }
        }));


        binding.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tempMenuItems = new ArrayList<>();
                String query = s.toString().trim().toLowerCase();
                if (query.isEmpty()) {
                    tempMenuItems = new ArrayList<>();
                    tempMenuItems.addAll(menuItems);
                } else for (int i = 0; i < menuItems.size(); i++) {
                    if (menuItems.get(i).name.toLowerCase().contains(query) ||
                            menuItems.get(i).description.toLowerCase().contains(query) ||
                            menuItems.get(i).ingredients.toLowerCase().contains(query) ||
                            menuItems.get(i).category.toLowerCase().contains(query) ||
                            menuItems.get(i).cuisine.toLowerCase().contains(query) ||
                            menuItems.get(i).allergens.contains(query))
                        tempMenuItems.add(menuItems.get(i));
                }


                binding.noResultDesign.noResultDesign.setVisibility(tempMenuItems.isEmpty() && !menuItems.isEmpty() ? View.VISIBLE : View.GONE);

                menuItemsAdapter.setModels(tempMenuItems);
                menuItemsAdapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        });

        getFavDishes();

        return binding.getRoot();
    }

    void showAddDiscountDialog(int index) {
        View vv = requireActivity().getLayoutInflater().inflate(R.layout.dialog_chef_add_discount, null);
        AlertDialog dialog = new AlertDialog.Builder(requireActivity()).setView(vv).create();
        DialogChefAddDiscountBinding binding = DialogChefAddDiscountBinding.bind(vv);
        binding.percentage.getEditText().addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @SuppressLint("SetTextI18n")
            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                String query = charSequence.toString().trim().toLowerCase();
                if (query.isEmpty())
                    tempMenuItems.get(index).discountPercent = 0;
                else
                    tempMenuItems.get(index).discountPercent = Integer.parseInt(query);
                binding.text.setText("The original price of the " + tempMenuItems.get(index).name + " is " +
                        formatPrice(tempMenuItems.get(index).price) +
                        ". After applying a " +
                        tempMenuItems.get(index).discountPercent +
                        "%" +
                        " discount, the final price is " + getDiscountedPrice(tempMenuItems.get(index).price, tempMenuItems.get(index).discountPercent));

            }

            @Override
            public void afterTextChanged(Editable editable) {

            }
        });

        binding.addDiscount.setOnClickListener(v -> {
            if (binding.percentage.getEditText().getText().toString().trim().isEmpty()) {
                binding.percentage.setError(getString(R.string.empty));
                binding.percentage.getEditText().requestFocus();
                openKeyboard(binding.percentage.getEditText(), requireActivity());
            } else {
                binding.percentage.setError(null);
                tempMenuItems.get(index).discountPercent = Integer.parseInt(binding.percentage.getEditText().getText().toString().trim());
                menuItemsRef.child(tempMenuItems.get(index).id).child("discountPercent").setValue(tempMenuItems.get(index).discountPercent);
                dialog.dismiss();
            }
        });

        dialog.show();
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    }

    ArrayList<String> favIds = new ArrayList<>();

    private void getFavDishes() {
        // Read from the database
        favDishesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                favIds = new ArrayList<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    String id = dataSnapshot.getKey();
                    assert id != null;
                    favIds.add(id);
                }
                getCart();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    Map<String, CartItem> cartItems = new HashMap<>();

    private void getCart() {
        // Read from the database
        cartRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                cartItems = new HashMap<>();
                for (DataSnapshot shot : snapshot.getChildren()) {
                    for (DataSnapshot dataSnapshot : shot.getChildren()) {
                        String ItemId = dataSnapshot.getKey();
                        CartItem item = dataSnapshot.getValue(CartItem.class);
                        cartItems.put(ItemId, item);
                    }
                }
                getMenuItems();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private void getMenuItems() {
        // Read from the database
        menuItemsRef.addValueEventListener(new ValueEventListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                menuItems = new ArrayList<>();
                tempMenuItems = new ArrayList<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    MenuItem item = dataSnapshot.getValue(MenuItem.class);
                    Log.w("MenuItem: ", "" + item.name + ": " + item.love);
//                    if (item == null) continue;
                    item.love = favIds.contains(item.id);
                    if (cartItems.containsKey(item.id))
                        item.quantity = cartItems.get(item.id).quantity;
                    if (item.available || type.equals("Chef"))
                        menuItems.add(item);
                }
                tempMenuItems.addAll(menuItems);
                binding.emptyStates.setVisibility(tempMenuItems.isEmpty() ? View.VISIBLE : View.GONE);
                binding.search.setVisibility(tempMenuItems.isEmpty() ? View.GONE : View.VISIBLE);

                menuItemsAdapter.setModels(tempMenuItems);
                menuItemsAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }


    @SuppressLint("SetTextI18n")
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // This callback will only be called when MyFragment is at least Started.
        OnBackPressedCallback callback = new OnBackPressedCallback(true /* enabled by default */) {
            @Override
            public void handleOnBackPressed() {
                // Handle the back button event
                if (!binding.search.getText().toString().trim().isEmpty())
                    binding.search.setText("");
                else
                    Navigation.findNavController(requireActivity(), navId).popBackStack();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(this, callback);

    }
}