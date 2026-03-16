package com.sofraBayti.ui.fragments.auth;


import static com.sofraBayti.ui.activities.MainActivity.openKeyboard;

import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.sofraBayti.NewFCM.NotificationSender;
import com.sofraBayti.R;
import com.sofraBayti.databinding.FragmentChefSignUpBinding;
import com.sofraBayti.pojo.Chef;
import com.sofraBayti.ui.activities.MainActivity;
import com.sofraBayti.ui.fragments.LauncherFragment;

import java.util.ArrayList;

public class ChefSignUpFragment extends Fragment {
    FragmentChefSignUpBinding binding;

    FirebaseDatabase database;
    DatabaseReference chefsRef, managerTokensRef;
    StorageReference chefsStorageRef;

    FirebaseAuth mAuth;
    Uri CoverUri, ImageUri;


    ArrayList<String> managerTokens = new ArrayList<>();


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {


        binding = FragmentChefSignUpBinding.inflate(inflater, container, false);

        mAuth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();
        chefsRef = database.getReference("Chefs");
        chefsStorageRef = FirebaseStorage.getInstance().getReference("Chefs");
        managerTokensRef = database.getReference("Manager Tokens");


        binding.signUp.setOnClickListener(v -> {
            if (binding.name.getEditText().getText().toString().trim().isEmpty()) {
                binding.name.setError(getResources().getString(R.string.empty));
                binding.name.requestFocus();
                openKeyboard(binding.name.getEditText(), requireActivity());
            } else if (binding.phone.getEditText().getText().toString().trim().isEmpty()) {
                binding.name.setError(null);
                binding.phone.setError(getResources().getString(R.string.empty));
                binding.phone.requestFocus();
                openKeyboard(binding.phone.getEditText(), requireActivity());
            } else if (!Patterns.PHONE.matcher(
                    binding.phone.getEditText().getText().toString().trim()
            ).matches()) {
                binding.name.setError(null);
                binding.phone.setError(getResources().getString(R.string.phone_not_valid));
                binding.phone.requestFocus();
                openKeyboard(binding.phone.getEditText(), requireActivity());
            } else if (binding.specialty.getEditText().getText().toString().trim().isEmpty()) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.specialty.setError(getResources().getString(R.string.empty));
                binding.specialty.requestFocus();
                openKeyboard(binding.specialty.getEditText(), requireActivity());
            } else if (binding.email.getEditText().getText().toString().trim().isEmpty()) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.specialty.setError(null);
                binding.email.setError(getResources().getString(R.string.empty));
                binding.email.requestFocus();
                openKeyboard(binding.email.getEditText(), requireActivity());
            } else if (!Patterns.EMAIL_ADDRESS.matcher(binding.email.getEditText().getText().toString().trim())
                    .matches()) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.specialty.setError(null);
                binding.email.setError(getResources().getString(R.string.email_not_valid));
                binding.email.requestFocus();
                openKeyboard(binding.email.getEditText(), requireActivity());
            } else if (binding.password.getEditText().getText().toString().trim().isEmpty()) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.specialty.setError(null);
                binding.email.setError(null);
                binding.password.setError(getResources().getString(R.string.empty));
                binding.password.requestFocus();
                openKeyboard(binding.password.getEditText(), requireActivity());
            } else if (binding.password.getEditText().getText().toString().trim().length() < 6) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.specialty.setError(null);
                binding.email.setError(null);
                binding.password.setError(getResources().getString(R.string.can_not_be_less_than_6));
                binding.password.requestFocus();
                openKeyboard(binding.password.getEditText(), requireActivity());
            } else if (ImageUri == null) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.specialty.setError(null);
                binding.email.setError(null);
                binding.password.setError(null);
                Toast.makeText(
                        requireContext(),
                        "Upload profile picture first",
                        Toast.LENGTH_SHORT
                ).show();
            } else if (CoverUri == null) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.specialty.setError(null);
                binding.email.setError(null);
                binding.password.setError(null);
                Toast.makeText(
                        requireContext(),
                        "Upload cover image first",
                        Toast.LENGTH_SHORT
                ).show();
            } else {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.specialty.setError(null);
                binding.email.setError(null);
                binding.password.setError(null);
                binding.loading.setVisibility(View.VISIBLE);
                binding.signUp.setEnabled(false);

                createNewAccount(
                        binding.email.getEditText().getText().toString().trim(),
                        binding.password.getEditText().getText().toString().trim());
            }
        });


        binding.alreadyHaveAnAccountLogin.setOnClickListener(v ->
                Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                        .popBackStack());

        binding.photo.setOnClickListener(v -> checkPermissionAndOpenGal13(true));
        binding.coverImg.setOnClickListener(v -> checkPermissionAndOpenGal13(false));

        getManagerTokens();

        return binding.getRoot();
    }

    FirebaseUser firebaseUser;

    private void createNewAccount(String email, String password) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(
                        requireActivity(), task -> {
                            if (task.isSuccessful()) {
                                firebaseUser = mAuth.getCurrentUser();
                                uploadImage(0);
                            } else {
                                binding.loading.setVisibility(View.GONE);
                                binding.signUp.setEnabled(true);
                                Toast.makeText(
                                        requireContext(), "Authentication failed.",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        });
    }

    String picture, cover;

    private void uploadImage(int state) {
        chefsStorageRef.child(firebaseUser.getUid() + (state == 0 ? "_picture" : "_cover"))
                .putFile(state == 0 ? ImageUri : CoverUri).addOnCompleteListener(task2 -> {
                    if (task2.isSuccessful()) {
                        chefsStorageRef.child(firebaseUser.getUid() + (state == 0 ? "_picture" : "_cover"))
                                .getDownloadUrl().addOnSuccessListener(uri -> {
                                    if (state == 0)
                                        picture = uri.toString();
                                    else if (state == 1)
                                        cover = uri.toString();


                                    if (state == 0)
                                        uploadImage(1);
                                    else {
                                        UserProfileChangeRequest profileUpdates =
                                                new UserProfileChangeRequest.Builder()
                                                        .setDisplayName(
                                                                binding.name.getEditText().getText().toString().trim()
                                                        )
                                                        .setPhotoUri(Uri.parse(picture)).build();

                                        firebaseUser.updateProfile(profileUpdates).addOnCompleteListener(
                                                task1 -> uploadChefData()
                                        );

                                    }


                                }).addOnFailureListener(e -> {
                                    Toast.makeText(
                                            requireContext(),
                                            "Failed to upload ! Try again." + e.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show();
                                    binding.loading.setVisibility(View.GONE);
                                    binding.signUp.setEnabled(true);

                                });
                    }
                }).addOnProgressListener(snapshot -> {
                    binding.loading.setVisibility(View.VISIBLE);
                }).continueWith(task3 -> {
                    binding.loading.setVisibility(View.GONE);
                    if (!task3.isSuccessful()) {
                        Toast.makeText(
                                requireContext(),
                                "Failed to upload! Try again.",
                                Toast.LENGTH_LONG
                        ).show();
                        binding.signUp.setEnabled(true);
                    }
                    return task3;
                });
    }

    private void uploadChefData() {
        Chef chef = new Chef();
        chef.id = (firebaseUser.getUid());
        chef.photo = (picture);
        chef.cover = (cover);
        chef.name = (binding.name.getEditText().getText().toString().trim());
        chef.phone = (binding.phone.getEditText().getText().toString().trim());
        chef.specialty = (binding.specialty.getEditText().getText().toString().trim());
        chef.email = (firebaseUser.getEmail());
        chefsRef.child(chef.id).setValue(chef);


        for (String token : managerTokens)
            NotificationSender.sendNotification(
                    requireContext(),
                    token,
                    "Registration request",
                    "" + chef.name +
                            " sent a registration request to join the app.");

        LauncherFragment.type = "Chef";
        binding.loading.setVisibility(View.GONE);
        Navigation.findNavController(requireActivity(), R.id.nav_host_fragment).navigate(R.id.action_chefSignUpFragment_to_chefCreateStorefrontFragment);//TO DO HERE
    }


    ActivityResultLauncher<PickVisualMediaRequest> pickPhotoMedia =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {

                    ImageUri = uri;
                    Glide.with(requireActivity())
                            .load(ImageUri)
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .into(binding.photo);

                } else
                    Toast.makeText(requireContext(), "NULL", Toast.LENGTH_SHORT).show();
            });
    ActivityResultLauncher<PickVisualMediaRequest> pickCoverMedia =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    CoverUri = uri;
                    Glide.with(requireActivity())
                            .load(CoverUri)
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .into(binding.coverImg);
                } else
                    Toast.makeText(requireContext(), "NULL", Toast.LENGTH_SHORT).show();
            });

    private void checkPermissionAndOpenGal13(boolean state) {
        lastState = state;
        Log.w("HERE", "" + ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable());
        if (lastState) {
            pickPhotoMedia.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        } else {
            pickCoverMedia.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        }

    }

    Boolean lastState;


    private void getManagerTokens() {
        // Read from the database
        managerTokensRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                managerTokens = new ArrayList<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    String item = dataSnapshot.getValue(String.class);
                    assert item != null;
                    managerTokens.add(item);
                }

            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

}
