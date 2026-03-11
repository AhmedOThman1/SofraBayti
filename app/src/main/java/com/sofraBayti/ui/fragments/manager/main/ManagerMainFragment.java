package com.sofraBayti.ui.fragments.manager.main;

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
import com.sofraBayti.databinding.FragmentManagerMainBinding;

import java.util.ArrayList;

import de.hdodenhof.circleimageview.CircleImageView;


public class ManagerMainFragment extends Fragment {
    FragmentManagerMainBinding binding;


    public static BottomNavigationView bottomNavigation;
    public static Toolbar mainToolbar;
    public static CircleImageView chatUserImg;
    public static TextView chatUserName;
    public static ConstraintLayout chatTopLayout;

    FirebaseDatabase database;
    DatabaseReference managerTokensRef;
    ArrayList<String> managerTokens = new ArrayList<>();

    FirebaseUser currentUser;


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentManagerMainBinding.inflate(inflater, container, false);


        bottomNavigation = binding.bottomNavigation;
        mainToolbar = binding.toolbar;
        chatUserImg = binding.chatUserImg;
        chatUserName = binding.chatUserName;
        chatTopLayout = binding.chatTopLayout;

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();
        managerTokensRef = database.getReference("Manager Tokens");


        bottomNavigation.setOnItemSelectedListener(item -> {
            int currentFragmentId = Navigation.findNavController(requireActivity(), R.id.nav_manager_host_fragment).getCurrentDestination().getId();
            if (item.getItemId() == R.id.nav_users) {
                if (currentFragmentId != R.id.managerUsersFragment)
                    Navigation.findNavController(requireActivity(), R.id.nav_manager_host_fragment).navigate(R.id.managerUsersFragment);
            } else if (item.getItemId() == R.id.nav_requests) {
                if (currentFragmentId != R.id.managerRegistrationRequestsFragment)
                    Navigation.findNavController(requireActivity(), R.id.nav_manager_host_fragment).navigate(R.id.managerRegistrationRequestsFragment);
            } else if (item.getItemId() == R.id.nav_payment) {
                if (currentFragmentId != R.id.managerPaymentStatisticsFragment)
                    Navigation.findNavController(requireActivity(), R.id.nav_manager_host_fragment).navigate(R.id.managerPaymentStatisticsFragment);
            } else if (item.getItemId() == R.id.nav_logout) {
                logout(requireActivity());
                return false;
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

        getManagerTokens();

        return binding.getRoot();
    }


    void getManagerTokens() {
        managerTokensRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                managerTokens = new ArrayList<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    String token = dataSnapshot.getValue(String.class);
                    managerTokens.add(token);
                }
                getManagerCurrentToken();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }


    private void getManagerCurrentToken() {
        // Get token
        // [START log_reg_token]
        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Log.w("TAG", "Fetching FCM registration token failed", task.getException());
                        return;
                    }

                    // Get new FCM registration token
                    String token = task.getResult();
                    if (!managerTokens.contains(token)) {
                        String child = managerTokensRef.push().getKey();
                        assert child != null;
                        managerTokensRef.child(child).setValue(token);
                    }
                    // Log and toast
                });
        // [END log_reg_token]
    }
}
