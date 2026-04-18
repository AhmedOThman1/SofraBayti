package com.sofraBayti.ui.fragments.client.home;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import static com.sofraBayti.ui.activities.MainActivity.allergens;
import static com.sofraBayti.ui.activities.MainActivity.categories;
import static com.sofraBayti.ui.activities.MainActivity.cuisines;

import static java.lang.Math.max;

import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.sofraBayti.R;
import com.sofraBayti.adapters.ChefsAdapter;
import com.sofraBayti.adapters.MenuItemsAdapter;
import com.sofraBayti.adapters.OrderAdapter;
import com.sofraBayti.databinding.BottomSheetFilterBinding;
import com.sofraBayti.databinding.FragmentClientHomeBinding;
import com.sofraBayti.models.RecyclerViewTouchListener;
import com.sofraBayti.pojo.CartItem;
import com.sofraBayti.pojo.Chef;
import com.sofraBayti.pojo.Client;
import com.sofraBayti.pojo.MenuItem;
import com.sofraBayti.pojo.Order;
import com.sofraBayti.ui.fragments.LauncherFragment;
import com.sofraBayti.ui.fragments.chef.main.ChefMainFragment;
import com.sofraBayti.ui.fragments.client.main.ClientMainFragment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ClientHomeFragment extends Fragment {
    FragmentClientHomeBinding binding;
    FirebaseUser firebaseUser;
    FirebaseDatabase database;
    DatabaseReference clientsRef, chefsRef, favStoresRef, favDishesRef, menuItemsRef, ordersRef, cartRef;

    ChefsAdapter chefsAdapter;
    ArrayList<Chef> chefs = new ArrayList<>();
    ArrayList<Chef> tempChefs = new ArrayList<>();


    ArrayList<MenuItem> menuItems = new ArrayList<>();
    ArrayList<MenuItem> tempMenuItems = new ArrayList<>();
    MenuItemsAdapter menuItemsAdapter;


    ArrayList<MenuItem> recommendationItems = new ArrayList<>();
    ArrayList<MenuItem> tempRecommendationItems = new ArrayList<>();
    MenuItemsAdapter recommendationItemsAdapter;


    ArrayList<Order> orders = new ArrayList<>();
    ArrayList<Order> tempOrders = new ArrayList<>();
    OrderAdapter ordersAdapter;

    Client client;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentClientHomeBinding.inflate(inflater, container, false);

        ClientMainFragment.mainToolbar.setVisibility(GONE);
        ClientMainFragment.bottomNavigation.setSelectedItemId(R.id.nav_home);
        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();
        ordersRef = database.getReference("Orders");
        clientsRef = database.getReference("Clients").child(firebaseUser.getUid());
        chefsRef = database.getReference("Chefs");
        favStoresRef = FirebaseDatabase.getInstance().getReference("Favorites").child("Chefs").child(firebaseUser.getUid());
        favDishesRef = FirebaseDatabase.getInstance().getReference("Favorites").child("MenuItem").child(firebaseUser.getUid());
        menuItemsRef = database.getReference("MenuItems");
        cartRef = database.getReference("Cart").child(firebaseUser.getUid());

        binding.fav.setOnClickListener(v -> Navigation
                .findNavController(requireActivity(), R.id.nav_client_host_fragment)
                .navigate(R.id.clientShowFavoritesFragment));

        binding.filter.setOnClickListener(v -> showFilterBottomSheet());

        chefsAdapter = new ChefsAdapter(requireContext());
        chefsAdapter.setModels(tempChefs);
        chefsAdapter.setTake70PercentageOfScreen(true);
        binding.chefsRecycler.setAdapter(chefsAdapter);
        binding.chefsRecycler.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));


        menuItemsAdapter = new MenuItemsAdapter(requireContext());
        menuItemsAdapter.setModels(menuItems);
        menuItemsAdapter.setShowChefName(true);
        binding.dishesGrid.setAdapter(menuItemsAdapter);
        binding.dishesGrid.setLayoutManager(new GridLayoutManager(requireContext(), 2));


        recommendationItemsAdapter = new MenuItemsAdapter(requireContext());
        recommendationItemsAdapter.setModels(recommendationItems);
        recommendationItemsAdapter.setShowChefName(true);
        recommendationItemsAdapter.setWidthPercentage(50);
        binding.recommendationsRecycler.setAdapter(recommendationItemsAdapter);
        binding.recommendationsRecycler.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));


        ordersAdapter = new OrderAdapter(requireContext());
        ordersAdapter.setModels(orders);
        binding.historyRecycler.setAdapter(ordersAdapter);

        binding.historyRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));


        binding.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim().toLowerCase();
                filterSearch(query);
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        });

        checkTime();
        getClient();
        //to do Ai Recommendation
        //to do History items

        return binding.getRoot();
    }

    private void checkTime() {
        int currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        binding.greetingText.setText(getString(
                currentHour >= 5 && currentHour <= 12 ?
                        R.string.good_morning :
                        currentHour >= 12 && currentHour <= 18 ?
                                R.string.good_afternoon :
                                R.string.good_evening
        ));
    }


    private void getClient() {
        // Read from the database
        clientsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                client = snapshot.getValue(Client.class);

                Glide.with(requireContext())
                        .load(client.photo)
                        .diskCacheStrategy(DiskCacheStrategy.DATA)
                        .into(binding.picture);
                binding.name.setText(client.name);

                getFavStores();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    ArrayList<String> favIds = new ArrayList<>();

    private void getFavStores() {
        // Read from the database
        favStoresRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                favIds = new ArrayList<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    String id = dataSnapshot.getKey();
                    assert id != null;
                    favIds.add(id);
                }
                getFavDishes();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private void getFavDishes() {
        // Read from the database
        favDishesRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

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
        cartRef.addListenerForSingleValueEvent(new ValueEventListener() {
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
        chefsRef.addValueEventListener(new ValueEventListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                chefs = new ArrayList<>();
                tempChefs = new ArrayList<>();
                chefsIds = new ArrayList<>();
                chefMap = new HashMap<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Chef item = dataSnapshot.getValue(Chef.class);
                    assert item != null;
                    if (item.managerAcceptance!=null&& item.managerAcceptance && item.accountBanned == null) {
                        item.love = favIds.contains(item.id);
                        chefs.add(item);
                        chefMap.put(item.id, item);
                    }
                }
                chefs.sort((a, b) -> b.storefront.rate.compareTo(a.storefront.rate));
                tempChefs.addAll(chefs);
                chefsIds.addAll(chefs.stream().map((a) -> a.id).collect(Collectors.toList()));


                chefsAdapter.setModels(tempChefs);
                chefsAdapter.notifyDataSetChanged();
                binding.chefsLayout.setVisibility(chefs.isEmpty() ? GONE : VISIBLE);

                getMenuItems();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    ArrayList<String> chefsIds = new ArrayList<>();
    double maxPrice = 0;

    void getMenuItems() {
        menuItemsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                menuItems = new ArrayList<>();
                tempMenuItems = new ArrayList<>();
                for (DataSnapshot shot : snapshot.getChildren()) {
                    String chefId = shot.getKey();
                    for (DataSnapshot dataSnapshot : shot.getChildren()) {
                        if (chefsIds.contains(chefId)) {
                            MenuItem item = dataSnapshot.getValue(MenuItem.class);
                            if (item == null) continue;
                            item.love = favIds.contains(item.id);
                            if (cartItems.containsKey(item.id))
                                item.quantity = cartItems.get(item.id).quantity;
                            maxPrice = max(maxPrice, item.price);
                            if (item.available)
                                menuItems.add(item);
                        }
                    }
                }
                tempMenuItems.addAll(menuItems);
                menuItemsAdapter.setModels(tempMenuItems);
                menuItemsAdapter.notifyDataSetChanged();
                binding.dishesLayout.setVisibility(menuItems.isEmpty() ? GONE : VISIBLE);
                getOrders();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    List<Order> userOrders = new ArrayList<>();

    private void getOrders() {
        // Read from the database
        ordersRef.addValueEventListener(new ValueEventListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                orders = new ArrayList<>();
                tempOrders = new ArrayList<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Order order = dataSnapshot.getValue(Order.class);
                    assert order != null;
                    if (!order.clientId.equals(firebaseUser.getUid()))
                        continue;
                    order.chef = chefMap.get(order.chefId);
                    order.client = client;
                    userOrders.add(order);
                    if (order.status == Order.OrderStatus.Completed)
                        orders.add(order);
                }
                tempOrders.addAll(orders);
                binding.historyLayout.setVisibility(orders.isEmpty() ? GONE : VISIBLE);

                ordersAdapter.setModels(tempOrders);
                ordersAdapter.notifyDataSetChanged();

                getAIRecommendations();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }


    void getAIRecommendations() {
        recommendationItems =
                AIRecommendationEngine.generateRecommendations(
                        userOrders,
                        menuItems,
                        favIds
                );
        tempRecommendationItems = new ArrayList<>(recommendationItems);
        binding.recommendedLayout.setVisibility(recommendationItems.isEmpty() ? GONE : VISIBLE);
        recommendationItemsAdapter.setModels(tempRecommendationItems);
        recommendationItemsAdapter.notifyDataSetChanged();

        Log.w("Recon",""+recommendationItems.size());
    }

    float rangeMinPrice = 0;
    float rangeMaxPrice = 0;
    List<String> selectedCategories = new ArrayList<>();
    List<String> selectedCuisines = new ArrayList<>();
    List<String> selectedAllergens = new ArrayList<>();
    String serviceType;

    void showFilterBottomSheet() {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.bottom_sheet_filter, null);
        BottomSheetFilterBinding bottomSheetFilterBinding = BottomSheetFilterBinding.bind(view);
        bottomSheetFilterBinding.rangeSliderPrice.setValueTo(((float) maxPrice));
        if (rangeMaxPrice == 0)
            rangeMaxPrice = ((float) maxPrice);
        bottomSheetFilterBinding.rangeSliderPrice.setValues(rangeMinPrice, rangeMaxPrice);

        BottomSheetDialog bottomSheetDialog =
                new BottomSheetDialog(requireContext(), R.style.TransparentBottomSheetDialog);
        bottomSheetDialog.setContentView(view);


// Make the container background transparent
        View parent = (View) view.getParent();
        parent.setBackgroundColor(Color.TRANSPARENT);


        // Optional: make it expanded by default
        BottomSheetBehavior<?> behavior = BottomSheetBehavior.from((View) view.getParent());
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
        bottomSheetDialog.show();

        List<String> tempCategories = new ArrayList<>();
        tempCategories.add("Any");
        tempCategories.addAll(Arrays.asList(categories));

        List<String> tempCuisines = new ArrayList<>();
        tempCuisines.add("Any");
        tempCuisines.addAll(Arrays.asList(cuisines));

        List<String> tempAllergens = new ArrayList<>();
        tempAllergens.add("None");
        tempAllergens.addAll(Arrays.asList(allergens));

        // Add chips with animation
        addChips(bottomSheetFilterBinding.chipGroupCategories, tempCategories);
        addChips(bottomSheetFilterBinding.chipGroupCuisines, tempCuisines);
        addChips(bottomSheetFilterBinding.chipGroupAllergens, tempAllergens);

        bottomSheetFilterBinding.btnFilter.setOnClickListener(v -> {
            selectedCategories = getSelectedChips(bottomSheetFilterBinding.chipGroupCategories);
            selectedCuisines = getSelectedChips(bottomSheetFilterBinding.chipGroupCuisines);
            selectedAllergens = getSelectedChips(bottomSheetFilterBinding.chipGroupAllergens);
            serviceType = bottomSheetFilterBinding.serviceTypeChips.getCheckedChipId() == R.id.pickup ? getString(R.string.pickup) :
                    bottomSheetFilterBinding.serviceTypeChips.getCheckedChipId() == R.id.delivery ? getString(R.string.delivery) : getString(R.string.both);

            rangeMinPrice = bottomSheetFilterBinding.rangeSliderPrice.getValues().get(0);
            rangeMaxPrice = bottomSheetFilterBinding.rangeSliderPrice.getValues().get(1);


            binding.filter.setImageTintList(ColorStateList.valueOf(requireActivity().getColor(hasFilter() ? R.color.white : R.color.black)));
            binding.filter.setBackgroundTintList(ColorStateList.valueOf(requireActivity().getColor(hasFilter() ? R.color.colorPrimary : R.color.white)));
            // TO DO: Apply filter logic here
            filterSearch(binding.search.getText().toString().trim().toLowerCase());

            bottomSheetDialog.dismiss();
        });

        bottomSheetFilterBinding.btnClear.setOnClickListener(v -> {
            bottomSheetFilterBinding.chipGroupCategories.clearCheck();
            bottomSheetFilterBinding.chipGroupCuisines.clearCheck();
            bottomSheetFilterBinding.chipGroupAllergens.clearCheck();
            bottomSheetFilterBinding.serviceTypeChips.check(R.id.both);
            selectedCategories.clear();
            selectedCuisines.clear();
            selectedAllergens.clear();
            serviceType = getString(R.string.both);
            rangeMaxPrice = ((float) maxPrice);
            rangeMinPrice = 0;

            binding.filter.setImageTintList(ColorStateList.valueOf(requireActivity().getColor(hasFilter() ? R.color.white : R.color.black)));
            binding.filter.setBackgroundTintList(ColorStateList.valueOf(requireActivity().getColor(hasFilter() ? R.color.colorPrimary : R.color.white)));
        });

    }

    private boolean hasFilter() {
        return !selectedCategories.isEmpty() || !selectedCuisines.isEmpty() || !selectedAllergens.isEmpty() || !serviceType.equals(getString(R.string.both)) ||
                rangeMinPrice != 0 || rangeMaxPrice != ((float) maxPrice);
    }

    void filterSearch(String query) {
        ArrayList<Chef> temp = new ArrayList<>();
        ArrayList<MenuItem> tempMenu = new ArrayList<>();
        tempMenuItems = new ArrayList<>();
        tempChefs = new ArrayList<>();
        ArrayList<MenuItem>   tempRecommendation =new ArrayList<>();
        tempOrders = new ArrayList<>();

        if (query.isEmpty()) {
            temp.addAll(chefs);
            tempMenu.addAll(menuItems);
            tempRecommendation.addAll(recommendationItems);
            tempOrders.addAll(orders);
        } else {
            for (int i = 0; i < chefs.size(); i++) {
                if (chefs.get(i).name.toLowerCase().contains(query) ||
                        chefs.get(i).specialty.toLowerCase().contains(query) ||
                        chefs.get(i).storefront.title.toLowerCase().contains(query) ||
                        chefs.get(i).storefront.serviceType.toLowerCase().contains(query) ||
                        chefs.get(i).phone.toLowerCase().contains(query))
                    temp.add(chefs.get(i));
            }
            for (int i = 0; i < menuItems.size(); i++) {
                if (menuItems.get(i).chefName.toLowerCase().contains(query) ||
                        menuItems.get(i).name.toLowerCase().contains(query) ||
                        menuItems.get(i).category.toLowerCase().contains(query) ||
                        menuItems.get(i).cuisine.toLowerCase().contains(query) ||
                        menuItems.get(i).ingredients.toLowerCase().contains(query) ||
                        menuItems.get(i).description.toLowerCase().contains(query))
                    tempMenu.add(menuItems.get(i));
            }
            for (int i = 0; i < orders.size(); i++) {
                if (orders.get(i).client.name.toLowerCase().contains(query) ||
                        orders.get(i).client.phone.toLowerCase().contains(query) ||
                        orders.get(i).items.values().stream().map((a) -> a.name.toLowerCase()).collect(Collectors.toList()).contains(query))
                    tempOrders.add(orders.get(i));
            }
            for (int i = 0; i < recommendationItems.size(); i++) {
                if (recommendationItems.get(i).chefName.toLowerCase().contains(query) ||
                        recommendationItems.get(i).name.toLowerCase().contains(query) ||
                        recommendationItems.get(i).category.toLowerCase().contains(query) ||
                        recommendationItems.get(i).cuisine.toLowerCase().contains(query) ||
                        recommendationItems.get(i).ingredients.toLowerCase().contains(query) ||
                        recommendationItems.get(i).description.toLowerCase().contains(query))
                    tempRecommendation.add(recommendationItems.get(i));
            }
        }

        for (int i = 0; i < temp.size(); i++) {
            if (temp.get(i).storefront.serviceType!=null&&serviceType!=null&&temp.get(i).storefront.serviceType.toLowerCase().contains(serviceType.toLowerCase()))
                tempChefs.add(temp.get(i));
        }

        for (int i = 0; i < tempMenu.size(); i++) {
            if (
                    (selectedCategories.isEmpty() || selectedCategories.contains(tempMenu.get(i).category)) &&
                            (selectedCuisines.isEmpty() || selectedCuisines.contains(tempMenu.get(i).cuisine)) &&
                            (selectedAllergens.isEmpty() || !Collections.disjoint(selectedAllergens, tempMenu.get(i).allergens)) &&
                            (rangeMinPrice == 0 || tempMenu.get(i).price >= rangeMinPrice) &&
                            (rangeMaxPrice == ((float) maxPrice) || tempMenu.get(i).price <= rangeMaxPrice)
            )
                tempMenuItems.add(tempMenu.get(i));
        }


        for (int i = 0; i < tempRecommendation.size(); i++) {
            if (
                    (selectedCategories.isEmpty() || selectedCategories.contains(tempRecommendation.get(i).category)) &&
                            (selectedCuisines.isEmpty() || selectedCuisines.contains(tempRecommendation.get(i).cuisine)) &&
                            (selectedAllergens.isEmpty() || !Collections.disjoint(selectedAllergens, tempRecommendation.get(i).allergens)) &&
                            (rangeMinPrice == 0 || tempRecommendation.get(i).price >= rangeMinPrice) &&
                            (rangeMaxPrice == ((float) maxPrice) || tempRecommendation.get(i).price <= rangeMaxPrice)
            )
                tempRecommendationItems.add(tempRecommendation.get(i));
        }

        chefsAdapter.setModels(tempChefs);
        chefsAdapter.notifyDataSetChanged();

        menuItemsAdapter.setModels(tempMenuItems);
        menuItemsAdapter.notifyDataSetChanged();

        recommendationItemsAdapter.setModels(tempRecommendationItems);
        recommendationItemsAdapter.notifyDataSetChanged();

        ordersAdapter.setModels(tempOrders);
        ordersAdapter.notifyDataSetChanged();
    }

    private void addChips(ChipGroup group, List<String> items) {

        group.removeAllViews();

        for (int i = 0; i < items.size(); i++) {

            String item = items.get(i);

            Chip chip = new Chip(requireContext());

            chip.setText(item);
            chip.setCheckable(true);
            chip.setClickable(true);
            chip.setCheckedIconVisible(false);
            chip.setChipBackgroundColorResource(R.color.light_gray);
            chip.setTextColor(requireActivity().getColor(R.color.black));

            final boolean isFirstChip = i == 0;

            // Default: first chip checked
            if (isFirstChip) {
                chip.setChecked(true);
            }

            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    chip.setChipBackgroundColorResource(R.color.chipCheckedColor);
                    chip.setTextColor(requireActivity().getColor(R.color.colorPrimary));
                } else {
                    chip.setChipBackgroundColorResource(R.color.light_gray);
                    chip.setTextColor(requireActivity().getColor(R.color.black));
                }
                if (isFirstChip && isChecked) {
                    // If first chip selected → uncheck all others
                    for (int j = 0; j < group.getChildCount(); j++) {
                        Chip other = (Chip) group.getChildAt(j);
                        if (other != chip) {
                            other.setChecked(false);
                        }
                    }
                }

                if (!isFirstChip && isChecked) {
                    // If any other chip selected → uncheck first chip
                    Chip firstChip = (Chip) group.getChildAt(0);
                    firstChip.setChecked(false);
                }

                // If user unchecks everything → recheck first chip
                if (!anyChipChecked(group)) {
                    Chip firstChip = (Chip) group.getChildAt(0);
                    firstChip.setChecked(true);
                }
            });

            group.addView(chip);
        }
    }

    private boolean anyChipChecked(ChipGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            Chip chip = (Chip) group.getChildAt(i);
            if (chip.isChecked()) {
                return true;
            }
        }
        return false;
    }

    private List<String> getSelectedChips(ChipGroup group) {
        List<String> selected = new ArrayList<>();
        for (int i = 0; i < group.getChildCount(); i++) {
            Chip chip = (Chip) group.getChildAt(i);
            if (chip.isChecked()) {
                if (!chip.getText().toString().equals("Any") && !chip.getText().toString().equals("None"))
                    selected.add(chip.getText().toString());
            }
        }
        return selected;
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
                    requireActivity().finish();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(this, callback);

    }
}
