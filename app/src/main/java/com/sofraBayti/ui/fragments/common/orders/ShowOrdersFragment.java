package com.sofraBayti.ui.fragments.common.orders;

import static com.sofraBayti.ui.fragments.LauncherFragment.type;
import static com.sofraBayti.ui.fragments.client.main.ClientMainFragment.mainToolbar;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.android.material.tabs.TabLayout;
import com.sofraBayti.R;
import com.sofraBayti.adapters.OrdersPagerAdapter;
import com.sofraBayti.databinding.FragmentShowOrdersBinding;
import com.sofraBayti.pojo.Client;
import com.sofraBayti.ui.fragments.chef.main.ChefMainFragment;
import com.sofraBayti.ui.fragments.client.main.ClientMainFragment;

public class ShowOrdersFragment extends Fragment {
    public static TabLayout mainTabLayout;
    FragmentShowOrdersBinding binding;
int navID;
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentShowOrdersBinding.inflate(inflater, container, false);

        switch (type){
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


        return binding.getRoot();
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