package com.sofraBayti.ui.fragments.client.main;

import static com.sofraBayti.ui.activities.MainActivity.logout;

import android.graphics.PorterDuff;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.messaging.FirebaseMessaging;
import com.sofraBayti.R;
import com.sofraBayti.databinding.FragmentClientMainBinding;
import com.sofraBayti.databinding.FragmentClientMainBinding;


public class ClientMainFragment extends Fragment {
    FragmentClientMainBinding binding;


    public static BottomNavigationView bottomNavigation;
    public static Toolbar mainToolbar;
    FirebaseDatabase database;
    DatabaseReference currentClientRef;
    FirebaseUser currentUser;


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentClientMainBinding.inflate(inflater, container, false);


        bottomNavigation = binding.bottomNavigation;
        mainToolbar = binding.toolbar;

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();

        currentClientRef = database.getReference("Clients").child(currentUser.getUid());


        //TO DO
        bottomNavigation.setOnItemSelectedListener(item -> {
            int currentFragmentId = Navigation.findNavController(requireActivity(), R.id.nav_client_host_fragment).getCurrentDestination().getId();
            if (item.getItemId() == R.id.nav_home) {
                if (currentFragmentId != R.id.clientHomeFragment)
                    Navigation.findNavController(requireActivity(), R.id.nav_client_host_fragment).navigate(R.id.clientHomeFragment);
            } else  if (item.getItemId() == R.id.nav_orders) {
                if (currentFragmentId != R.id.showOrdersFragment)
                    Navigation.findNavController(requireActivity(), R.id.nav_client_host_fragment).navigate(R.id.showOrdersFragment);
            } else if (item.getItemId() == R.id.nav_cart) {
                if (currentFragmentId != R.id.clientCartFragment)
                    Navigation.findNavController(requireActivity(), R.id.nav_client_host_fragment).navigate(R.id.clientCartFragment);
            } else if (item.getItemId() == R.id.nav_wallet) {
                if (currentFragmentId != R.id.clientEWalletFragment)
                    Navigation.findNavController(requireActivity(), R.id.nav_client_host_fragment).navigate(R.id.clientEWalletFragment);
            } else if (item.getItemId() == R.id.nav_profile) {
                if (currentFragmentId != R.id.clientEditProfileFragment)
                    Navigation.findNavController(requireActivity(), R.id.nav_client_host_fragment).navigate(R.id.clientEditProfileFragment);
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
                    currentClientRef.child("token").setValue(token);
                });
    }
}
