package com.sofraBayti.ui.fragments.manager.registrationRequests;


import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.sofraBayti.NewFCM.NotificationSender;
import com.sofraBayti.R;
import com.sofraBayti.databinding.FragmentManagerOnePendingRequestBinding;
import com.sofraBayti.pojo.Chef;
import com.sofraBayti.ui.activities.MainActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.gson.Gson;
import com.sofraBayti.ui.fragments.common.oneStore.OneStorefrontFragment;

public class ManagerOnePendingRequestFragment extends Fragment {
    FragmentManagerOnePendingRequestBinding binding;

    FirebaseUser currentUser;

    FirebaseDatabase database;
    DatabaseReference chefRef;

    Chef chef;

    @SuppressLint("SetTextI18n")
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentManagerOnePendingRequestBinding.inflate(inflater, container, false);

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();


        Bundle args = getArguments();
        if (args != null) {
            String json = args.getString("item", "");
            if (!json.isEmpty()) {
                chef = new Gson().fromJson(json, Chef.class);
                chefRef = database.getReference("Chefs").child(chef.id);

                Glide.with(requireContext())
                        .load(chef.photo)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .into(binding.photo);

                Glide.with(requireContext())
                        .load(chef.cover)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .into(binding.coverImg);

                binding.name.setText(chef.name);
                binding.specialty.setText(chef.specialty);
                binding.phone.setText(chef.phone);
                binding.email.setText(chef.email);


                //Menu
                OneStorefrontFragment storefrontFragment = new OneStorefrontFragment(chef.id);

                getChildFragmentManager().beginTransaction()
                        .replace(R.id.store_layout, storefrontFragment)
                        .commit();
                //

            }
        }


        binding.phone.setOnClickListener(v -> {
            Intent phoneIntent = new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel",
                    chef.phone,
                    null));
            startActivity(phoneIntent);
        });


        binding.email.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SENDTO);
            intent.setData(Uri.parse("mailto:")); // only email apps should handle this
            intent.putExtra(Intent.EXTRA_EMAIL, chef.email.split(" "));
            intent.putExtra(Intent.EXTRA_SUBJECT, "I'm get This email address from " + getString(R.string.app_name) + " App");
            startActivity(intent);
        });

        binding.accept.setOnClickListener(v -> {
            chefRef.child("managerAcceptance").setValue(true);
            Navigation.findNavController(requireActivity(), R.id.nav_manager_host_fragment)
                    .popBackStack();

            NotificationSender.sendNotification(
                    requireContext(),
                    chef.token,
                    "Welcome to the app!",
                    "Your registration request has been accepted!"
            );
            //TO DO notify
        });


        binding.decline.setOnClickListener(v -> {
            chefRef.child("managerAcceptance").setValue(false);
            Navigation.findNavController(requireActivity(), R.id.nav_manager_host_fragment)
                    .popBackStack();

            NotificationSender.sendNotification(
                    requireContext(),
                    chef.token,
                    "We are Sorry you can't join the app!",
                    "Your registration request has been declined!"
            );
            //TO DO notify
        });


        return binding.getRoot();
    }


}
