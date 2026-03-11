package com.sofraBayti.ui.fragments.auth;

import static com.sofraBayti.ui.activities.MainActivity.logout;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.messaging.FirebaseMessaging;
import com.sofraBayti.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.sofraBayti.databinding.FragmentChefWaitingBinding;
import com.sofraBayti.pojo.Chef;

public class ChefWaitingFragment extends Fragment {
    FragmentChefWaitingBinding binding;
    FirebaseUser firebaseUser;
    FirebaseDatabase database;
    DatabaseReference chefsRef;


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentChefWaitingBinding.inflate(inflater, container, false);

        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();

        binding.logout.setOnClickListener(v -> logout(requireContext()));

        chefsRef = database.getReference("Chefs").child(firebaseUser.getUid());
        getCurrentUser();


        return binding.getRoot();
    }


    private void getCurrentUser() {
        // Read from the database
        chefsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                Chef item = snapshot.getValue(Chef.class);
                if (item != null && item.managerAcceptance != null && item.accountBanned == null) {
                    //TO DO
                    Navigation.findNavController(requireActivity(), R.id.nav_host_fragment).navigate(R.id.action_chefWaitingFragment_to_chefMainFragment);
                    chefsRef.removeEventListener(this);
                }

                getUserToken();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private void getUserToken() {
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
                    chefsRef.child("token").setValue(token);
                    // Log and toast
                });
        // [END log_reg_token]
    }
}
