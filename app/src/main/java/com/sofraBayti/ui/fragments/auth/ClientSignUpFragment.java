package com.sofraBayti.ui.fragments.auth;


import static com.sofraBayti.ui.activities.MainActivity.openKeyboard;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.mapbox.android.core.permissions.PermissionsListener;
import com.mapbox.android.core.permissions.PermissionsManager;
import com.mapbox.mapboxsdk.Mapbox;
import com.mapbox.mapboxsdk.annotations.Marker;
import com.mapbox.mapboxsdk.annotations.MarkerOptions;
import com.mapbox.mapboxsdk.camera.CameraPosition;
import com.mapbox.mapboxsdk.camera.CameraUpdateFactory;
import com.mapbox.mapboxsdk.geometry.LatLng;
import com.mapbox.mapboxsdk.location.LocationComponent;
import com.mapbox.mapboxsdk.location.LocationComponentActivationOptions;
import com.mapbox.mapboxsdk.location.LocationComponentOptions;
import com.mapbox.mapboxsdk.location.modes.CameraMode;
import com.mapbox.mapboxsdk.location.modes.RenderMode;
import com.mapbox.mapboxsdk.maps.MapboxMap;
import com.mapbox.mapboxsdk.maps.Style;
import com.sofraBayti.R;
import com.sofraBayti.pojo.Client;
import com.sofraBayti.ui.fragments.LauncherFragment;
import com.sofraBayti.databinding.FragmentClientSignUpBinding;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class ClientSignUpFragment extends Fragment implements PermissionsListener {
    FragmentClientSignUpBinding binding;

    FirebaseDatabase database;
    DatabaseReference clientsRef;
    StorageReference clientsStorageRef;

    FirebaseAuth mAuth;
    Uri ImageUri;


    PermissionsManager permissionsManager;
    MapboxMap mapboxMap;
    LatLng currentLatLng;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        Mapbox.getInstance(requireContext(), getString(R.string.mapbox_access_token));
        binding = FragmentClientSignUpBinding.inflate(inflater, container, false);

        mAuth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();
        clientsRef = database.getReference("Clients");
        clientsStorageRef = FirebaseStorage.getInstance().getReference("Clients");


        binding.mapView.onCreate(savedInstanceState);
        binding.mapView.getMapAsync(mapboxMap1 -> {
            mapboxMap = mapboxMap1;
            mapboxMap.setStyle(Style.SATELLITE_STREETS, this::enableLocationComponent);
            mapboxMap.getUiSettings().setAttributionEnabled(false);
            mapboxMap.getUiSettings().setLogoEnabled(false);
            mapboxMap.getUiSettings().setCompassEnabled(false);
            if (currentLatLng != null)
                mapboxMap.addMarker(new MarkerOptions()
                        .position(currentLatLng));

            mapboxMap.animateCamera(CameraUpdateFactory.newCameraPosition(new CameraPosition.Builder().target(currentLatLng).zoom(12).build()), 1000);
//            mapboxMap.setCameraPosition(new CameraPosition.Builder().target(currentLatLng).zoom(12).build());
            mapboxMap.addOnMapClickListener(point -> {
                for (Marker marker : mapboxMap.getMarkers()) {
                    mapboxMap.removeMarker(marker);
                }
                mapboxMap.addMarker(new MarkerOptions()
                        .position(point));
                currentLatLng = point;
                return true;
            });
        });

        binding.mapView.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_MOVE:
                    binding.scroll.requestDisallowInterceptTouchEvent(true);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    binding.scroll.requestDisallowInterceptTouchEvent(false);
                    break;
            }
            return binding.mapView.onTouchEvent(event);
        });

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
            }  else if (binding.address.getEditText().getText().toString().trim().isEmpty()) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.address.setError(getResources().getString(R.string.empty));
                binding.address.requestFocus();
                openKeyboard(binding.address.getEditText(), requireActivity());
            } else if (currentLatLng == null) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.address.setError(null);
                Toast.makeText(requireContext(), "Pick up your location first!", Toast.LENGTH_SHORT).show();
            }else if (binding.email.getEditText().getText().toString().trim().isEmpty()) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.address.setError(null);
                binding.email.setError(getResources().getString(R.string.empty));
                binding.email.requestFocus();
                openKeyboard(binding.email.getEditText(), requireActivity());
            } else if (!Patterns.EMAIL_ADDRESS.matcher(binding.email.getEditText().getText().toString().trim())
                    .matches()) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.address.setError(null);
                binding.email.setError(getResources().getString(R.string.email_not_valid));
                binding.email.requestFocus();
                openKeyboard(binding.email.getEditText(), requireActivity());
            } else if (binding.password.getEditText().getText().toString().trim().isEmpty()) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.address.setError(null);
                binding.email.setError(null);
                binding.password.setError(getResources().getString(R.string.empty));
                binding.password.requestFocus();
                openKeyboard(binding.password.getEditText(), requireActivity());
            } else if (binding.password.getEditText().getText().toString().trim().length() < 6) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.address.setError(null);
                binding.email.setError(null);
                binding.password.setError(getResources().getString(R.string.can_not_be_less_than_6));
                binding.password.requestFocus();
                openKeyboard(binding.password.getEditText(), requireActivity());
            } else if (ImageUri == null) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.address.setError(null);
                binding.email.setError(null);
                binding.password.setError(null);
                Toast.makeText(
                        requireContext(),
                        "Upload profile picture first",
                        Toast.LENGTH_SHORT
                ).show();
            } else {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.address.setError(null);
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

        binding.photo.setOnClickListener(v -> checkPermissionAndOpenGal13());

        return binding.getRoot();
    }


    FirebaseUser user;

    private void createNewAccount(String email, String password) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(
                        requireActivity(), task -> {
                            if (task.isSuccessful()) {
                                user = mAuth.getCurrentUser();
                                uploadImage();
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

    String picture;

    private void uploadImage() {
        clientsStorageRef.child(user.getUid() + ("_picture"))
                .putFile(ImageUri).addOnCompleteListener(task2 -> {
                    if (task2.isSuccessful()) {
                        clientsStorageRef.child(user.getUid() + ("_picture"))
                                .getDownloadUrl().addOnSuccessListener(uri -> {
                                    picture = uri.toString();
                                    UserProfileChangeRequest profileUpdates =
                                            new UserProfileChangeRequest.Builder()
                                                    .setDisplayName(binding.name.getEditText().getText().toString().trim())
                                                    .setPhotoUri(Uri.parse(picture)).build();
                                    user.updateProfile(profileUpdates).addOnCompleteListener(task1 -> updateClientData());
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
                    binding.signUp.setEnabled(true);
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

    private void updateClientData() {
        Client userItem = new Client();
        userItem.id = (user.getUid());
        userItem.photo = (picture);
        userItem.name = (binding.name.getEditText().getText().toString().trim());
        userItem.address = (binding.address.getEditText().getText().toString().trim());
        userItem.lat = currentLatLng.getLatitude();
        userItem.lng = currentLatLng.getLongitude();
        userItem.phone = (binding.phone.getEditText().getText().toString().trim());
        userItem.email = (user.getEmail());
        clientsRef.child(userItem.id).setValue(userItem);

        navigateToClientMainFragment();
    }

    private void navigateToClientMainFragment() {
        binding.loading.setVisibility(View.GONE);
        binding.signUp.setEnabled(true);
        LauncherFragment.type = "Client";//to do
        Navigation.findNavController(requireActivity(), R.id.nav_host_fragment).navigate(R.id.action_clientSignUpFragment_to_clientMainFragment);//TO DO HERE
    }


    ActivityResultLauncher<PickVisualMediaRequest> pickMedia =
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

    private void checkPermissionAndOpenGal13() {
        Log.w("HERE", "" + ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable());
        pickMedia.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }



    ////////////////////////////////////////////////////////////////////////////////////////////////

    //


    private void enableLocationComponent(@NonNull Style loadedMapStyle) {

// Check if permissions are enabled and if not request
        if (PermissionsManager.areLocationPermissionsGranted(requireContext())) {

// Create and customize the LocationComponent's options
            LocationComponentOptions customLocationComponentOptions = LocationComponentOptions.builder(requireContext())
                    .elevation(5)
                    .accuracyAlpha(.6f)
                    .accuracyColor(getResources().getColor(R.color.colorSecondary))
                    .build();

// Get an instance of the component
            LocationComponent locationComponent = mapboxMap.getLocationComponent();

            LocationComponentActivationOptions locationComponentActivationOptions =
                    LocationComponentActivationOptions.builder(requireContext(), loadedMapStyle)
                            .locationComponentOptions(customLocationComponentOptions)
                            .build();

// Activate with options
            locationComponent.activateLocationComponent(locationComponentActivationOptions);

// Enable to make component visible
            if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                    ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

                permissionsManager = new PermissionsManager(this);
                permissionsManager.requestLocationPermissions(requireActivity());

                // TO DO: Consider calling
                //    ActivityCompat#requestPermissions
                // here to request the missing permissions, and then overriding
                //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                //                                          int[] grantResults)
                // to handle the case where the user grants the permission. See the documentation
                // for ActivityCompat#requestPermissions for more details.

                return;
            }
            locationComponent.setLocationComponentEnabled(true);

// Set the component's camera mode
            locationComponent.setCameraMode(CameraMode.TRACKING);

// Set the component's render mode
            locationComponent.setRenderMode(RenderMode.COMPASS);

// Add the location icon click listener
//            locationComponent.addOnLocationClickListener(this);

// Add the camera tracking listener. Fires if the map camera is manually moved.
//            locationComponent.addOnCameraTrackingChangedListener(this);


        } else {
            permissionsManager = new PermissionsManager(this);
            permissionsManager.requestLocationPermissions(requireActivity());
        }
    }


    @Override
    public void onExplanationNeeded(List<String> permissionsToExplain) {

    }

    @Override
    public void onPermissionResult(boolean granted) {
        if (granted) {
            mapboxMap.getStyle(this::enableLocationComponent);
        } else {
            Toast.makeText(requireContext(), "Location permission not granted", Toast.LENGTH_LONG).show();
        }
    }


    @Override
    public void onStart() {
        super.onStart();
        binding.mapView.onStart();
    }

    @Override
    public void onResume() {
        super.onResume();
        binding.mapView.onResume();

    }

    @Override
    public void onPause() {
        super.onPause();
        binding.mapView.onPause();
    }

    @Override
    public void onStop() {
        super.onStop();
        binding.mapView.onStop();

    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        binding.mapView.onSaveInstanceState(outState);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        binding.mapView.onDestroy();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        binding.mapView.onLowMemory();
    }
    ////////////////////////////////////////////////////////////////////////////////////////////////
}