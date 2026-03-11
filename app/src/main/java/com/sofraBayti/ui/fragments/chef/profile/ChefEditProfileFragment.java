package com.sofraBayti.ui.fragments.chef.profile;


import static com.sofraBayti.ui.activities.MainActivity.openKeyboard;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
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
import com.sofraBayti.R;
import com.sofraBayti.databinding.FragmentChefEditProfileBinding;
import com.sofraBayti.pojo.Chef;
import com.sofraBayti.ui.fragments.chef.main.ChefMainFragment;

public class ChefEditProfileFragment extends Fragment {
    FragmentChefEditProfileBinding binding;

    FirebaseUser firebaseUser;
    FirebaseDatabase database;
    DatabaseReference chefsRef;
    StorageReference chefsStorageRef;

    Uri ImageUri, CoverUri;

    Chef chefItem;

    @SuppressLint("ClickableViewAccessibility")
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentChefEditProfileBinding.inflate(inflater, container, false);

        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();
        chefsRef = database.getReference("Chefs").child(firebaseUser.getUid());
        chefsStorageRef = FirebaseStorage.getInstance().getReference("Chefs");

        ChefMainFragment.mainToolbar.setTitle(getString(R.string.edit_profile));

        binding.editProfile.setOnClickListener(v -> {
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
            } else if (ImageUri == null) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.specialty.setError(null);
                Toast.makeText(
                        requireContext(),
                        "Upload profile picture first",
                        Toast.LENGTH_SHORT
                ).show();
            } else if (CoverUri == null) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.specialty.setError(null);
                Toast.makeText(
                        requireContext(),
                        "Upload cover image first",
                        Toast.LENGTH_SHORT
                ).show();
            } else {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.specialty.setError(null);
                binding.loading.setVisibility(View.VISIBLE);
                binding.editProfile.setEnabled(false);

                if (ImageUri.equals(Uri.parse(picture)) && CoverUri.equals(Uri.parse(cover))) {
                    uploadChefData();
                } else
                    uploadImage(ImageUri.equals(Uri.parse(picture)) ? 1 : 0);
            }
        });

        //TO DO MAP
        binding.changePassword.setOnClickListener(v -> showChangePasswordDialog());

        binding.photo.setOnClickListener(v -> checkPermissionAndOpenGal13(true));
        binding.coverImg.setOnClickListener(v -> checkPermissionAndOpenGal13(false));

        getCurrentChef();

        return binding.getRoot();
    }

    private void uploadChefData() {

        binding.loading.setVisibility(View.GONE);

        chefItem.photo = (picture);
        chefItem.cover = (cover);
        chefItem.name = (binding.name.getEditText().getText().toString().trim());
        chefItem.phone = (binding.phone.getEditText().getText().toString().trim());
        chefItem.specialty = (binding.specialty.getEditText().getText().toString().trim());
        chefsRef.setValue(chefItem);
        Toast.makeText(requireContext(), "Edited Successfully!", Toast.LENGTH_SHORT).show();
        Navigation.findNavController(requireActivity(), R.id.nav_chef_host_fragment).popBackStack();

    }

    AlertDialog alertDialog;

    private void showChangePasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = getLayoutInflater().inflate(R.layout.dialog_change_password, null);
        TextInputLayout current_password = view.findViewById(R.id.current_password),
                new_password = view.findViewById(R.id.new_password);
        ProgressBar loading = view.findViewById(R.id.loading);

        view.findViewById(R.id.change_password).setOnClickListener(v -> {
            if (current_password.getEditText().getText().toString().trim().isEmpty()) {
                current_password.setError(getResources().getString(R.string.empty));
                current_password.requestFocus();
                openKeyboard(current_password.getEditText(), requireActivity());
            } else if (new_password.getEditText().getText().toString().trim().isEmpty()) {
                current_password.setError(null);
                new_password.setError(getResources().getString(R.string.empty));
                new_password.requestFocus();
                openKeyboard(new_password.getEditText(), requireActivity());
            } else if (current_password.getEditText().getText().toString().trim().length() < 6) {
                new_password.setError(null);
                current_password.setError(getResources().getString(R.string.can_not_be_less_than_6));
                current_password.requestFocus();
                openKeyboard(current_password.getEditText(), requireActivity());
            } else {
                current_password.setError(null);
                new_password.setError(null);
                loading.setVisibility(View.VISIBLE);

                AuthCredential authCredential = EmailAuthProvider.getCredential(chefItem.email, current_password.getEditText().getText().toString().trim());

                firebaseUser.reauthenticate(authCredential).addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        firebaseUser.updatePassword(new_password.getEditText().getText().toString().trim()).addOnCompleteListener(task1 -> {
                            if (task1.isSuccessful()) {
                                Toast.makeText(requireContext(), "Password changed successfully!", Toast.LENGTH_SHORT).show();
                                loading.setVisibility(View.GONE);
                                alertDialog.dismiss();
                            } else {
                                loading.setVisibility(View.GONE);
                                Toast.makeText(requireContext(), "Failed, try again!", Toast.LENGTH_SHORT).show();
                            }
                        }).addOnFailureListener(e -> {
                            loading.setVisibility(View.GONE);
                            Toast.makeText(requireContext(), "Failed, try again!", Toast.LENGTH_SHORT).show();
                        });
                    }
                }).addOnFailureListener(e -> {
                    loading.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "make sure that the current password is correct", Toast.LENGTH_SHORT).show();
                });

            }
        });

        builder.setView(view);
        alertDialog = builder.create();
        alertDialog.show();
        alertDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    }


    private void getCurrentChef() {
        // Read from the database
        chefsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                chefItem = snapshot.getValue(Chef.class);
                assert chefItem != null;
                picture = chefItem.photo;
                cover = chefItem.cover;

                CoverUri = Uri.parse(cover);
                ImageUri = Uri.parse(picture);

                Glide.with(requireContext())
                        .load(picture)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .into(binding.photo);

                Glide.with(requireContext())
                        .load(cover)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .into(binding.coverImg);

                binding.name.getEditText().setText(chefItem.name);
                binding.phone.getEditText().setText(chefItem.phone);
                binding.specialty.getEditText().setText(chefItem.specialty);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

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
                                    binding.editProfile.setEnabled(true);

                                });
                    }
                }).addOnProgressListener(snapshot -> {
                    binding.loading.setVisibility(View.VISIBLE);
                }).continueWith(task3 -> {
                    binding.loading.setVisibility(View.GONE);
                    binding.editProfile.setEnabled(true);
                    if (!task3.isSuccessful()) {
                        Toast.makeText(
                                requireContext(),
                                "Failed to upload! Try again.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                    return task3;
                });
    }


    Boolean lastState;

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

    private void checkPermissionAndOpenGal13(Boolean state) {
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

}
