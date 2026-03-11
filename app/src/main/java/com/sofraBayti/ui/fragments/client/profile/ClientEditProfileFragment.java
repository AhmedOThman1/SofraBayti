package com.sofraBayti.ui.fragments.client.profile;

import static com.sofraBayti.ui.activities.MainActivity.closeKeyboard;
import static com.sofraBayti.ui.activities.MainActivity.openKeyboard;
import static com.sofraBayti.ui.fragments.client.main.ClientMainFragment.mainToolbar;

import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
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
import com.sofraBayti.databinding.FragmentClientEditProfileBinding;
import com.sofraBayti.pojo.Client;
import com.sofraBayti.ui.fragments.client.main.ClientMainFragment;

import java.util.List;

public class ClientEditProfileFragment extends Fragment implements PermissionsListener {
    FragmentClientEditProfileBinding binding;
    FirebaseUser firebaseUser;
    FirebaseDatabase database;
    DatabaseReference clientsRef;
    StorageReference clientsStorageRef;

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
        binding = FragmentClientEditProfileBinding.inflate(inflater, container, false);
        mainToolbar.setTitle(getString(R.string.edit_profile));
        mainToolbar.setVisibility(View.VISIBLE);
        ClientMainFragment.bottomNavigation.setSelectedItemId(R.id.nav_profile);

        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();

        clientsRef = database.getReference("Clients").child(firebaseUser.getUid());
        clientsStorageRef = FirebaseStorage.getInstance().getReference("Clients");


        binding.mapView.onCreate(savedInstanceState);
        binding.mapView.getMapAsync(mapboxMap1 -> {
            mapboxMap = mapboxMap1;
            mapboxMap.setStyle(Style.SATELLITE_STREETS, this::enableLocationComponent);
            mapboxMap.getUiSettings().setAttributionEnabled(false);
            mapboxMap.getUiSettings().setLogoEnabled(false);
            mapboxMap.getUiSettings().setCompassEnabled(false);
            if (currentLatLng != null)
                try {
                    mapboxMap.addMarker(new MarkerOptions()
                            .position(currentLatLng));
                    mapboxMap.animateCamera(
                            CameraUpdateFactory.newCameraPosition(
                                    new CameraPosition.Builder()
                                            .target(currentLatLng)
                                            .zoom(16)
                                            .bearing(0)   // direction
                                            .build()
                            ),
                            1500
                    );
                } catch (Exception e) {
                    e.printStackTrace();
                }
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

        binding.editProfile.setOnClickListener(v -> {
            if (binding.name.getEditText().getText().toString().isEmpty()) {
                binding.name.setError(getResources().getString(R.string.empty));
                binding.name.requestFocus();
                openKeyboard(binding.name.getEditText(), requireActivity());
            } else if (binding.phone.getEditText().getText().toString().isEmpty()) {
                binding.name.setError(null);
                binding.phone.setError(getResources().getString(R.string.empty));
                binding.phone.requestFocus();
                openKeyboard(binding.phone.getEditText(), requireActivity());
            } else if (binding.address.getEditText().getText().toString().trim().isEmpty()) {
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
            } else if (ImageUri == null) {
                binding.name.setError(null);
                binding.phone.setError(null);
                Toast.makeText(
                        requireContext(),
                        "Upload photo first",
                        Toast.LENGTH_SHORT
                ).show();
            } else if (!binding.currentPassword.getEditText().getText().toString().trim().isEmpty() &&
                    binding.newPassword.getEditText().getText().toString().trim().isEmpty()) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.currentPassword.setError(null);
                binding.newPassword.setError(getResources().getString(R.string.empty));
                binding.newPassword.requestFocus();
                openKeyboard(binding.newPassword.getEditText(), requireActivity());
            } else if (binding.currentPassword.getEditText().getText().toString().trim().isEmpty() &&
                    !binding.newPassword.getEditText().getText().toString().trim().isEmpty()) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.newPassword.setError(null);
                binding.currentPassword.setError(getResources().getString(R.string.empty));
                binding.currentPassword.requestFocus();
                openKeyboard(binding.currentPassword.getEditText(), requireActivity());
            } else if (!binding.currentPassword.getEditText().getText().toString().trim().isEmpty() &&
                    binding.newPassword.getEditText().getText().toString().trim().length() < 6) {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.newPassword.setError(null);
                binding.currentPassword.setError(getResources().getString(R.string.can_not_be_less_than_6));
                binding.currentPassword.requestFocus();
                openKeyboard(binding.currentPassword.getEditText(), requireActivity());
            } else {
                binding.name.setError(null);
                binding.phone.setError(null);
                binding.currentPassword.setError(null);
                binding.newPassword.setError(null);
                binding.editProfile.setEnabled(false);
                binding.loading.setVisibility(View.VISIBLE);
                editProfile();
            }
        });

        binding.userImg.setOnClickListener(v -> checkPermissionAndOpenGal13());
        binding.camImg.setOnClickListener(v -> checkPermissionAndOpenGal13());

        getCurrentUser();

        return binding.getRoot();
    }

    Client client;

    private void getCurrentUser() {
        clientsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                client = snapshot.getValue(Client.class);
                assert client != null;

                ImageUri = Uri.parse(client.photo);
                Glide.with(requireContext())
                        .load(client.photo)
                        .diskCacheStrategy(DiskCacheStrategy.DATA)
                        .into(binding.userImg);

                binding.name.getEditText().setText(client.name);
                binding.phone.getEditText().setText(client.phone);
                binding.address.getEditText().setText(client.address);
                currentLatLng = new LatLng(client.lat, client.lng);
                try {
                    mapboxMap.addMarker(new MarkerOptions()
                            .position(currentLatLng));
                    mapboxMap.animateCamera(
                            CameraUpdateFactory.newCameraPosition(
                                    new CameraPosition.Builder()
                                            .target(currentLatLng)
                                            .zoom(16)
                                            .tilt(30)     // optional tilt
                                            .bearing(0)   // direction
                                            .build()
                            ),
                            1500
                    );
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }


    private void editProfile() {

        if (binding.currentPassword.getEditText().getText().toString().trim().isEmpty() && binding.newPassword.getEditText().getText().toString().trim().isEmpty()) {

            if (!ImageUri.equals(Uri.parse(client.photo))) {
                changePhoto();
            } else {
                UserProfileChangeRequest profileUpdates =
                        new UserProfileChangeRequest.Builder().setDisplayName(binding.name.getEditText().getText().toString().trim()).build();

                firebaseUser.updateProfile(profileUpdates).addOnCompleteListener(task -> {
                    client.phone = (binding.phone.getEditText().getText().toString().trim());
                    client.name = (binding.name.getEditText().getText().toString().trim());
                    client.address = (binding.address.getEditText().getText().toString().trim());
                    client.lat = currentLatLng.getLatitude();
                    client.lng = currentLatLng.getLongitude();
                    clientsRef.setValue(client);
                    closeKeyboard(requireActivity());
                    Toast.makeText(requireContext(), "Your data has been modified successfully", Toast.LENGTH_SHORT).show();
                    Navigation.findNavController(requireActivity(), R.id.nav_client_host_fragment).popBackStack();
                });
            }

        } else {
            changePassword();
        }

    }

    private void changePassword() {
        AuthCredential authCredential = EmailAuthProvider.getCredential(client.email, binding.currentPassword.getEditText().getText().toString().trim());

        firebaseUser.reauthenticate(authCredential).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                firebaseUser.updatePassword(binding.newPassword.getEditText().getText().toString().trim()).addOnCompleteListener(task1 -> {
                    if (task1.isSuccessful()) {
                        if (!ImageUri.equals(firebaseUser.getPhotoUrl())) {
                            changePhoto();
                        } else {
                            UserProfileChangeRequest profileUpdates =
                                    new UserProfileChangeRequest.Builder().setDisplayName(binding.name.getEditText().getText().toString().trim()).build();

                            firebaseUser.updateProfile(profileUpdates).addOnCompleteListener(task2 -> {
                                client.name = (binding.name.getEditText().getText().toString().trim());
                                client.phone = (binding.phone.getEditText().getText().toString().trim());
                                client.address = (binding.address.getEditText().getText().toString().trim());
                                client.lat = currentLatLng.getLatitude();
                                client.lng = currentLatLng.getLongitude();
                                clientsRef.setValue(client);
                                closeKeyboard(requireActivity());
                                Toast.makeText(requireContext(), "Your data has been modified successfully", Toast.LENGTH_SHORT).show();
                                Navigation.findNavController(requireActivity(), R.id.nav_client_host_fragment).popBackStack();
                            });
                        }
                    } else {
                        binding.loading.setVisibility(View.GONE);
                        binding.editProfile.setEnabled(true);
                        Toast.makeText(requireContext(), "Failed, try again!", Toast.LENGTH_SHORT).show();
                    }
                }).addOnFailureListener(e -> {
                    binding.loading.setVisibility(View.GONE);
                    binding.editProfile.setEnabled(true);
                    Toast.makeText(requireContext(), "Failed, try again!", Toast.LENGTH_SHORT).show();
                });
            }
        }).addOnFailureListener(e -> {
            binding.loading.setVisibility(View.GONE);
            binding.editProfile.setEnabled(true);
            Toast.makeText(requireContext(), "make sure that the current password is correct", Toast.LENGTH_SHORT).show();
        });

    }

    private void changePhoto() {
        clientsStorageRef.child(client.id).putFile(ImageUri).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                clientsStorageRef.child(client.id).getDownloadUrl().addOnSuccessListener(uri -> {
                            UserProfileChangeRequest profileUpdates =
                                    new UserProfileChangeRequest.Builder()
                                            .setDisplayName(binding.name.getEditText().getText().toString().trim())
                                            .setPhotoUri(uri).build();

                            firebaseUser.updateProfile(profileUpdates).addOnCompleteListener(task1 -> {
                                client.phone = (binding.phone.getEditText().getText().toString().trim());
                                client.name = (binding.name.getEditText().getText().toString().trim());
                                client.photo = (uri.toString());
                                client.address = (binding.address.getEditText().getText().toString().trim());
                                client.lat = currentLatLng.getLatitude();
                                client.lng = currentLatLng.getLongitude();
                                clientsRef.setValue(client);
                                Toast.makeText(requireContext(), "Your data has been modified successfully", Toast.LENGTH_SHORT).show();
                                closeKeyboard(requireActivity());
                                Navigation.findNavController(requireActivity(), R.id.nav_client_host_fragment).popBackStack();

                            });
                        }
                ).addOnFailureListener(e -> {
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
        }).continueWith(task -> {
            binding.loading.setVisibility(View.GONE);
            binding.editProfile.setEnabled(true);
            if (!task.isSuccessful()) {
                Toast.makeText(
                        requireContext(),
                        "Failed to upload! Try again.",
                        Toast.LENGTH_LONG
                ).show();
            }
            return task;
        });
    }

    ActivityResultLauncher<PickVisualMediaRequest> pickMedia =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    ImageUri = uri;
                    Glide.with(requireActivity())
                            .load(ImageUri)
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .into(binding.userImg);
                } else
                    Toast.makeText(requireContext(), "NULL", Toast.LENGTH_SHORT).show();
            });

    private void checkPermissionAndOpenGal13() {
        Log.w("HERE", "" + ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable());
        pickMedia.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }


    /// /////////////////////////////////////////////////////////////////////////////////////////////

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
            if (currentLatLng == null)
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