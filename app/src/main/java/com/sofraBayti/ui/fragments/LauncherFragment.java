package com.sofraBayti.ui.fragments;

import static com.sofraBayti.ui.activities.MainActivity.showBlockedDialog;

import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.navigation.fragment.FragmentNavigator;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.sofraBayti.R;
import com.sofraBayti.pojo.Chef;
import com.sofraBayti.pojo.Client;

public class LauncherFragment extends Fragment {
    View view;
    FirebaseUser firebaseUser;
    FirebaseDatabase database;
    DatabaseReference clientsRef, chefsRef;

    public static String type;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        view = inflater.inflate(R.layout.fragment_launcher, container, false);

        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();

        if (firebaseUser == null || firebaseUser.getEmail() == null) { // Not login
            new Handler().postDelayed(() -> {
                FragmentNavigator.Extras extras = new FragmentNavigator.Extras.Builder().addSharedElement((ImageView) view.findViewById(R.id.image_splash), "app_img").build();
                Navigation.findNavController(requireActivity(), R.id.nav_host_fragment).navigate(R.id.action_launcherFragment_to_loginFragment, null, null, extras);
            }, 500);
        } else if (firebaseUser.getEmail().contains("@manager.")) { // app@manager.com
            new Handler().postDelayed(() -> {
                type = "Manager";
                Navigation.findNavController(requireActivity(), R.id.nav_host_fragment).navigate(R.id.action_launcherFragment_to_managerMainFragment);
            }, 800);
        } else {
            chefsRef = database.getReference("Chefs").child(firebaseUser.getUid());
            clientsRef = database.getReference("Clients").child(firebaseUser.getUid());
            getChef();
        }
        return view;
    }

    private void getChef() {
        // Read from the database
        chefsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                Chef item = snapshot.getValue(Chef.class);
                if (item == null) {
                    getClient();
                } else if (item.storefront == null) {
                    //TO DO BLOCKED
                    LauncherFragment.type = "Chef";
                    Toast.makeText(requireContext(), "Add your storefront data first!", Toast.LENGTH_SHORT).show();
                    Navigation.findNavController(requireActivity(), R.id.nav_host_fragment).navigate(R.id.action_launcherFragment_to_chefCreateStorefrontFragment);
                }else if (item.managerAcceptance == null) {
                    //TO DO BLOCKED
                    LauncherFragment.type = "Chef";
                    Navigation.findNavController(requireActivity(), R.id.nav_host_fragment).navigate(R.id.action_launcherFragment_to_chefWaitingFragment);
                } else if (item.accountBanned != null) {
                    //TO DO BLOCKED
                    LauncherFragment.type = "Chef";
                    showBlockedDialog(requireActivity());
                } else {//TO DO
                    LauncherFragment.type = "Chef";
                    Navigation.findNavController(requireActivity(), R.id.nav_host_fragment).navigate(R.id.action_launcherFragment_to_chefMainFragment);
                }

            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private void getClient() {
        // Read from the database
        clientsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                Client item = snapshot.getValue(Client.class);
                if (item == null) {
                    FragmentNavigator.Extras extras = new FragmentNavigator.Extras.Builder().addSharedElement(view.findViewById(R.id.image_splash), "app_img").build();
                    Navigation.findNavController(view).navigate(R.id.action_launcherFragment_to_loginFragment, null, null, extras);
                } else if (item.accountBanned != null) {
                    //TO DO BLOCKED
                    LauncherFragment.type = "Client";
                    showBlockedDialog(requireActivity());
                } else {//TO DO
                    LauncherFragment.type = "Client";
                    Navigation.findNavController(requireActivity(), R.id.nav_host_fragment).navigate(R.id.action_launcherFragment_to_clientMainFragment);
                }

            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

}
