package com.sofraBayti.ui.fragments.chef.main;

import static com.sofraBayti.ui.activities.MainActivity.logout;

import android.graphics.PorterDuff;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.messaging.FirebaseMessaging;
import com.sofraBayti.R;
import com.sofraBayti.databinding.FragmentChefMainBinding;
import com.sofraBayti.databinding.FragmentManagerMainBinding;

import java.util.ArrayList;

import de.hdodenhof.circleimageview.CircleImageView;


public class ChefMainFragment extends Fragment {
    FragmentChefMainBinding binding;


    public static BottomNavigationView bottomNavigation;
    public static Toolbar mainToolbar;
    FirebaseDatabase database;
    DatabaseReference currentChefRef;
    FirebaseUser currentUser;


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentChefMainBinding.inflate(inflater, container, false);


        bottomNavigation = binding.bottomNavigation;
        mainToolbar = binding.toolbar;

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();

        currentChefRef = database.getReference("Chefs").child(currentUser.getUid());


        //TO DO
        bottomNavigation.setOnItemSelectedListener(item -> {
            int currentFragmentId = Navigation.findNavController(requireActivity(), R.id.nav_chef_host_fragment).getCurrentDestination().getId();
            if (item.getItemId() == R.id.nav_orders) {
                if (currentFragmentId != R.id.chefOrdersFragment)
                    Navigation.findNavController(requireActivity(), R.id.nav_chef_host_fragment).navigate(R.id.chefOrdersFragment);
            } else if (item.getItemId() == R.id.nav_menu) {
                if (currentFragmentId != R.id.chefShowMenuItemsFragment)
                {

                    Bundle bundle = new Bundle();
                    bundle.putBoolean("fromBottomNav", true);
                    Navigation.findNavController(requireActivity(), R.id.nav_chef_host_fragment).navigate(R.id.chefShowMenuItemsFragment,bundle);
                }
            } else if (item.getItemId() == R.id.nav_payment) {
                if (currentFragmentId != R.id.chefPaymentStatisticsFragment)
                    Navigation.findNavController(requireActivity(), R.id.nav_chef_host_fragment).navigate(R.id.chefPaymentStatisticsFragment);
            } else if (item.getItemId() == R.id.nav_storefront) {
                if (currentFragmentId != R.id.oneStorefrontFragment)
                    Navigation.findNavController(requireActivity(), R.id.nav_chef_host_fragment).navigate(R.id.oneStorefrontFragment);
            } else if (item.getItemId() == R.id.nav_profile) {
                if (currentFragmentId != R.id.chefEditProfileFragment)
                    Navigation.findNavController(requireActivity(), R.id.nav_chef_host_fragment).navigate(R.id.chefEditProfileFragment);
            }
            return true;
        });

        mainToolbar.getMenu().clear();
        mainToolbar.getMenu().add("Logout");
        mainToolbar.getOverflowIcon().setColorFilter(ContextCompat.getColor(requireContext(), R.color.black), PorterDuff.Mode.SRC_ATOP);
        mainToolbar.setOnMenuItemClickListener(item -> {
            if (item.getTitle().equals("Logout")) {
                logout(requireContext());
                return true;
            }
            return false;
        });

        getUserToken();

        return binding.getRoot();
    }


    private void getUserToken() {
        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Log.w("TAG", "Fetching FCM registration token failed", task.getException());
                        return;
                    }
                    // Get new FCM registration token
                    String token = task.getResult();
                    currentChefRef.child("token").setValue(token);
                });
    }
}
