package com.sofraBayti.ui.fragments.common.orders;

import static com.sofraBayti.ui.fragments.LauncherFragment.type;
import static com.sofraBayti.ui.fragments.client.main.ClientMainFragment.mainToolbar;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.sofraBayti.R;
import com.sofraBayti.adapters.OrdersPagerAdapter;
import com.sofraBayti.databinding.FragmentShowOrdersBinding;
import com.sofraBayti.pojo.Client;
import com.sofraBayti.pojo.Order;
import com.sofraBayti.ui.fragments.chef.main.ChefMainFragment;
import com.sofraBayti.ui.fragments.client.main.ClientMainFragment;

public class ShowOrdersFragment extends Fragment {
    public static TabLayout mainTabLayout;
    FragmentShowOrdersBinding binding;
    int navID;


    FirebaseUser firebaseUser;
    FirebaseDatabase database;
    DatabaseReference ordersRef;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentShowOrdersBinding.inflate(inflater, container, false);
        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();
        ordersRef = database.getReference("Orders");

        switch (type) {
            case "Client":
                ClientMainFragment.mainToolbar.setTitle("Orders");
                ClientMainFragment.mainToolbar.setVisibility(View.VISIBLE);
                ClientMainFragment.bottomNavigation.setSelectedItemId(R.id.nav_orders);
                navID = R.id.nav_client_host_fragment;
                break;
            case "Chef":
                ChefMainFragment.mainToolbar.setTitle("Orders");
                ChefMainFragment.bottomNavigation.setSelectedItemId(R.id.nav_orders);
                navID = R.id.nav_chef_host_fragment;
                break;
        }


        binding.ordersViewPager.setAdapter(new OrdersPagerAdapter(getChildFragmentManager()));

        mainTabLayout = binding.tabs;
        mainTabLayout.setupWithViewPager(binding.ordersViewPager);
        getOrders();

        return binding.getRoot();
    }

    int u = 0, c = 0, d = 0;

    private void getOrders() {
        // Read from the database
        ordersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                if (!isAdded())
                    return;
                u = 0;
                c = 0;
                d = 0;
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Order item = dataSnapshot.getValue(Order.class);
                    if (!item.chefId.equals(firebaseUser.getUid()) && !item.clientId.equals(firebaseUser.getUid()))
                        continue;


                    if (item.status == Order.OrderStatus.Pending) {
                        u++;
                    } else if (item.status == Order.OrderStatus.Preparing || item.status == Order.OrderStatus.Ready || item.status == Order.OrderStatus.OutForDelivery) {
                        c++;
                    } else if (item.status == Order.OrderStatus.Completed || item.status == Order.OrderStatus.Cancelled || item.status == Order.OrderStatus.Rejected)
                        d++;
                }

                Log.w("UCD", u + "," + c + "," + d);

                if (u > 0) {
                    mainTabLayout.getTabAt(0).getOrCreateBadge().setNumber(u);
                    if (!type.equals("Chef")) {
                        mainTabLayout.getTabAt(0).getBadge().setBackgroundColor(getResources().getColor(android.R.color.transparent));
                        mainTabLayout.getTabAt(0).getBadge().setBadgeTextColor(getResources().getColor(R.color.dark));
                    }
                } else
                    mainTabLayout.getTabAt(0).removeBadge();

                if (c > 0) {
                    mainTabLayout.getTabAt(1).getOrCreateBadge().setNumber(c);
                    if (type.equals("Chef")) {
                        mainTabLayout.getTabAt(1).getBadge().setBackgroundColor(getResources().getColor(android.R.color.transparent));
                        mainTabLayout.getTabAt(1).getBadge().setBadgeTextColor(getResources().getColor(R.color.dark));
                    }
                } else
                    mainTabLayout.getTabAt(1).removeBadge();

                if (d > 0) {
                    mainTabLayout.getTabAt(2).getOrCreateBadge().setNumber(d);
                    mainTabLayout.getTabAt(2).getBadge().setBackgroundColor(getResources().getColor(android.R.color.transparent));
                    mainTabLayout.getTabAt(2).getBadge().setBadgeTextColor(getResources().getColor(R.color.dark));
                } else
                    mainTabLayout.getTabAt(2).removeBadge();

            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });

    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // This callback will only be called when MyFragment is at least Started.
        OnBackPressedCallback callback = new OnBackPressedCallback(true /* enabled by default */) {
            @Override
            public void handleOnBackPressed() {
                // Handle the back button event

                if (mainTabLayout.getSelectedTabPosition() == 0)
                    Navigation.findNavController(requireActivity(), navID)
                            .popBackStack();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(this, callback);
    }
}