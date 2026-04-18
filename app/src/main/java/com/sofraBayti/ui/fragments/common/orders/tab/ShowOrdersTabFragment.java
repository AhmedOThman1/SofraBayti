package com.sofraBayti.ui.fragments.common.orders.tab;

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
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.sofraBayti.R;
import com.sofraBayti.adapters.OrderAdapter;
import com.sofraBayti.databinding.FragmentShowOrdersTabBinding;
import com.sofraBayti.models.RecyclerViewTouchListener;
import com.sofraBayti.pojo.Chef;
import com.sofraBayti.pojo.Client;
import com.sofraBayti.pojo.MenuItem;
import com.sofraBayti.pojo.Order;
import com.sofraBayti.ui.fragments.LauncherFragment;
import com.sofraBayti.ui.fragments.chef.main.ChefMainFragment;
import com.sofraBayti.ui.fragments.client.main.ClientMainFragment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class ShowOrdersTabFragment extends Fragment {

    FragmentShowOrdersTabBinding binding;
    FirebaseUser firebaseUser;
    FirebaseDatabase database;
    DatabaseReference clientsRef, chefsRef, ordersRef, menuItemsRef, managerPercentageRef;
    ArrayList<Order> orders = new ArrayList<>();
    ArrayList<Order> tempOrders = new ArrayList<>();
    OrderAdapter ordersAdapter;

    int type;

    public ShowOrdersTabFragment(int type) {
        this.type = type;
    }

    public ShowOrdersTabFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentShowOrdersTabBinding.inflate(inflater, container, false);

        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();
        ordersRef = database.getReference("Orders");
        clientsRef = database.getReference("Clients");
        chefsRef = database.getReference("Chefs");
        menuItemsRef = database.getReference("MenuItems");
        managerPercentageRef = database.getReference("managerPercentage");

        ordersAdapter = new OrderAdapter(requireContext());
        ordersAdapter.setModels(orders);
        binding.ordersRecycler.setAdapter(ordersAdapter);

        binding.ordersRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));


        binding.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tempOrders = new ArrayList<>();
                String query = s.toString().trim().toLowerCase();
                if (query.isEmpty()) {
                    tempOrders = new ArrayList<>();
                    tempOrders.addAll(orders);
                } else for (int i = 0; i < orders.size(); i++) {
                    if (orders.get(i).client.name.toLowerCase().contains(query) ||
                            orders.get(i).client.phone.toLowerCase().contains(query) ||
                            orders.get(i).items.values().stream().map((a) -> a.name.toLowerCase()).collect(Collectors.toList()).contains(query))
                        tempOrders.add(orders.get(i));
                }


                binding.noResultDesign.noResultDesign.setVisibility(tempOrders.isEmpty() && !orders.isEmpty() ? View.VISIBLE : View.GONE);

                ordersAdapter.setModels(tempOrders);
                ordersAdapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        });

        getClients();
        return binding.getRoot();
    }

    Map<String, Client> clientMap = new HashMap<>();

    private void getClients() {
        // Read from the database
        clientsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                clientMap = new HashMap<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Client item = dataSnapshot.getValue(Client.class);
                    assert item != null;
                    clientMap.put(item.id, item);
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
                getOrders();
                getManagerPercentage();
                getMenuItems();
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

                ordersAdapter.setManagerPercentage(managerPercentage);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    Map<String, MenuItem> menuItemsMap = new HashMap<>();

    private void getMenuItems() {

        // Read from the database
        menuItemsRef.addValueEventListener(new ValueEventListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                menuItemsMap = new HashMap<>();
                for (DataSnapshot shot : snapshot.getChildren()) {
                    for (DataSnapshot dataSnapshot : shot.getChildren()) {
                        MenuItem item = dataSnapshot.getValue(MenuItem.class);
                        menuItemsMap.put(item.id, item);
                    }
                }

                ordersAdapter.setMenuItemsMap(menuItemsMap);
                ordersAdapter.notifyDataSetChanged();

            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private void getOrders() {
        // Read from the database
        ordersRef.addValueEventListener(new ValueEventListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                orders = new ArrayList<>();
                tempOrders = new ArrayList<>();
                int num = 0;
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Order order = dataSnapshot.getValue(Order.class);
                    assert order != null;
                    if (!order.chefId.equals(firebaseUser.getUid()) && !order.clientId.equals(firebaseUser.getUid()))
                        continue;
                    order.chef = chefMap.get(order.chefId);
                    order.client = clientMap.get(order.clientId);
                    if (order.status == Order.OrderStatus.Pending) {
                        if (order.chefId.equals(firebaseUser.getUid())) num++;
                        if (type == 0)
                            orders.add(order);
                    } else if (order.status == Order.OrderStatus.Preparing || order.status == Order.OrderStatus.Ready || order.status == Order.OrderStatus.OutForDelivery) {
                        if (order.chefId.equals(firebaseUser.getUid())) num++;
                        else if (order.clientId.equals(firebaseUser.getUid()) && (order.status == Order.OrderStatus.Ready || order.status == Order.OrderStatus.OutForDelivery))
                            num++;
                        if (type == 1)
                            orders.add(order);
                    } else if (order.status == Order.OrderStatus.Completed || order.status == Order.OrderStatus.Cancelled || order.status == Order.OrderStatus.Rejected) {
                        if (type == 2)
                            orders.add(order);
                    }
                }
                orders.sort(Comparator.comparingLong((Order order) -> order.createdAt).reversed());
                tempOrders.addAll(orders);
                binding.emptyStates.setVisibility(tempOrders.isEmpty() ? View.VISIBLE : View.GONE);
                binding.search.setVisibility(tempOrders.isEmpty() ? View.GONE : View.VISIBLE);

                if (num > 0) {
                    (LauncherFragment.type.equals("Chef") ? ChefMainFragment.bottomNavigation : ClientMainFragment.bottomNavigation)
                            .getOrCreateBadge(R.id.nav_orders)
                            .setNumber(num);
                    (LauncherFragment.type.equals("Chef") ? ChefMainFragment.bottomNavigation : ClientMainFragment.bottomNavigation)
                            .getOrCreateBadge(R.id.nav_orders)
                            .setMaxCharacterCount(2);
                } else
                    (LauncherFragment.type.equals("Chef") ? ChefMainFragment.bottomNavigation : ClientMainFragment.bottomNavigation)
                            .removeBadge(R.id.nav_orders);

                ordersAdapter.setModels(tempOrders);
                ordersAdapter.notifyDataSetChanged();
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
                    Navigation.findNavController(requireActivity(),
                                    (LauncherFragment.type.equals("Chef") ? R.id.nav_chef_host_fragment : R.id.nav_client_host_fragment))
                            .popBackStack();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(this, callback);

    }
}