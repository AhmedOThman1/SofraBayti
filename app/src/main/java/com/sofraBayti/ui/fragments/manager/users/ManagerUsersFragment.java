package com.sofraBayti.ui.fragments.manager.users;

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
import com.sofraBayti.adapters.UsersPagerAdapter;
import com.sofraBayti.databinding.FragmentManagerUsersBinding;
import com.sofraBayti.ui.fragments.manager.main.ManagerMainFragment;

public class ManagerUsersFragment extends Fragment {
    public static TabLayout mainTabLayout;
    FragmentManagerUsersBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentManagerUsersBinding.inflate(inflater, container, false);


        ManagerMainFragment.mainToolbar.setTitle("Users");
        ManagerMainFragment.bottomNavigation.setSelectedItemId(R.id.nav_users);

        binding.usersViewPager.setAdapter(new UsersPagerAdapter(getChildFragmentManager()));

        mainTabLayout = binding.tabs;
        mainTabLayout.setupWithViewPager(binding.usersViewPager);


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
                    requireActivity().finish();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(this, callback);
    }
}