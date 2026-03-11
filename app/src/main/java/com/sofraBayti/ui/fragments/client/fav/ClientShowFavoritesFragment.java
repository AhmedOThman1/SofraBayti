package com.sofraBayti.ui.fragments.client.fav;

import static com.sofraBayti.ui.fragments.client.main.ClientMainFragment.mainToolbar;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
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
import com.sofraBayti.databinding.FragmentClientFavoritesBinding;
import com.sofraBayti.models.RecyclerViewTouchListener;
import com.sofraBayti.pojo.Chef;
import com.sofraBayti.pojo.MenuItem;

import java.util.ArrayList;

public class ClientShowFavoritesFragment extends Fragment {
    FragmentClientFavoritesBinding binding;
    FirebaseUser firebaseUser;
    FirebaseDatabase database;
    DatabaseReference chefsRef, favStoresRef, favDishesRef, menuItemsRef;

    ChefsAdapter chefsAdapter;
    ArrayList<Chef> chefs = new ArrayList<>();
    ArrayList<Chef> tempChefs = new ArrayList<>();


    ArrayList<MenuItem> menuItems = new ArrayList<>();
    ArrayList<MenuItem> tempMenuItems = new ArrayList<>();
    MenuItemsAdapter menuItemsAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentClientFavoritesBinding.inflate(inflater, container, false);

        mainToolbar.setTitle(getString(R.string.favorites));
        mainToolbar.setVisibility(View.VISIBLE);

        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();
        chefsRef = database.getReference("Chefs");
        favStoresRef = FirebaseDatabase.getInstance().getReference("Favorites").child("Chefs").child(firebaseUser.getUid());
        favDishesRef = FirebaseDatabase.getInstance().getReference("Favorites").child("MenuItem").child(firebaseUser.getUid());
        menuItemsRef = database.getReference("MenuItems");

        chefsAdapter = new ChefsAdapter(requireContext());
        chefsAdapter.setModels(tempChefs);
        binding.chefsRecycler.setAdapter(chefsAdapter);
        binding.chefsRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));


        menuItemsAdapter = new MenuItemsAdapter(requireContext());
        menuItemsAdapter.setModels(menuItems);
        menuItemsAdapter.setShowChefName(true);
        binding.dishesGrid.setAdapter(menuItemsAdapter);
        binding.dishesGrid.setLayoutManager(new GridLayoutManager(requireContext(), 2));
//        binding.dishesGrid.addOnItemTouchListener(new RecyclerViewTouchListener(requireContext(), binding.dishesGrid, new RecyclerViewTouchListener.RecyclerViewClickListener() {
//            @Override
//            public void onClick(View view, int position) {
//                //TODO show one menu item bottom sheet
//            }
//
//            @Override
//            public void onLongClick(View view, int position) {
//
//            }
//        }));

        binding.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tempChefs = new ArrayList<>();
                tempMenuItems = new ArrayList<>();

                String query = s.toString().trim().toLowerCase();
                if (query.isEmpty()) {
                    tempChefs.addAll(chefs);
                    tempMenuItems.addAll(menuItems);
                } else {
                    for (int i = 0; i < chefs.size(); i++) {
                        if (chefs.get(i).name.toLowerCase().contains(query) ||
                                chefs.get(i).specialty.toLowerCase().contains(query) ||
                                chefs.get(i).storefront.title.toLowerCase().contains(query) ||
                                chefs.get(i).storefront.serviceType.toLowerCase().contains(query) ||
                                chefs.get(i).phone.toLowerCase().contains(query))
                            tempChefs.add(chefs.get(i));
                    }
                    for (int i = 0; i < menuItems.size(); i++) {
                        if (menuItems.get(i).chefName.toLowerCase().contains(query) ||
                                menuItems.get(i).name.toLowerCase().contains(query) ||
                                menuItems.get(i).category.toLowerCase().contains(query) ||
                                menuItems.get(i).cuisine.toLowerCase().contains(query) ||
                                menuItems.get(i).ingredients.toLowerCase().contains(query) ||
                                menuItems.get(i).description.toLowerCase().contains(query))
                            menuItems.add(menuItems.get(i));
                    }
                }
                chefsAdapter.setModels(tempChefs);
                chefsAdapter.notifyDataSetChanged();

                menuItemsAdapter.setModels(tempMenuItems);
                menuItemsAdapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        });


        getFavStores();

        return binding.getRoot();
    }


    ArrayList<String> favIds = new ArrayList<>();

    private void getFavStores() {
        // Read from the database
        favStoresRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                favIds = new ArrayList<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    String id = dataSnapshot.getKey();
                    assert id != null;
                    favIds.add(id);
                }
                Log.w("FavIds",favIds.size()+"," + favIds.toString());
                getFavDishes();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private void getFavDishes() {
        // Read from the database
        favDishesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    String id = dataSnapshot.getKey();
                    assert id != null;
                    favIds.add(id);
                }
                getChefs();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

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
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Chef item = dataSnapshot.getValue(Chef.class);
                    assert item != null;
                    item.love = favIds.contains(item.id);
                    Log.w("Chef: ", "'" +item.id+"'" + item.name + ": " + item.love);
                    if (item.managerAcceptance != null && item.managerAcceptance && item.accountBanned == null) {
                        chefsIds.add(item.id);
                        if (item.love) {
                            chefs.add(item);
                        }
                    }
                }
                chefs.sort((a, b) -> b.storefront.rate.compareTo(a.storefront.rate));
                tempChefs.addAll(chefs);
                binding.favChefs.setVisibility(!chefs.isEmpty() ? View.VISIBLE : View.GONE);

                chefsAdapter.setModels(tempChefs);
                chefsAdapter.notifyDataSetChanged();

                getMenuItems();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    ArrayList<String> chefsIds = new ArrayList<>();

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
                            item.love = favIds.contains(item.id);
                            if (item.love&&item.available) {
                                menuItems.add(item);
                            }
                        }
                    }
                }
                tempMenuItems.addAll(menuItems);
                binding.favDishes.setVisibility(!menuItems.isEmpty() ? View.VISIBLE : View.GONE);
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
                    Navigation.findNavController(requireActivity(), R.id.nav_client_host_fragment).popBackStack();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(this, callback);

    }
}
