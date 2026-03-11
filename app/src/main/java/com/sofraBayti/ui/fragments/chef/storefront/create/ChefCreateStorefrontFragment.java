package com.sofraBayti.ui.fragments.chef.storefront.create;

import static android.view.View.GONE;
import static com.sofraBayti.ui.activities.MainActivity.closeKeyboard;
import static com.sofraBayti.ui.activities.MainActivity.openKeyboard;

import android.Manifest;
import android.annotation.SuppressLint;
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
import androidx.appcompat.widget.PopupMenu;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.gson.Gson;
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
import com.sofraBayti.adapters.AddMediaAdapter;
import com.sofraBayti.databinding.FragmentChefCreateStorefrontBinding;
import com.sofraBayti.models.RecyclerViewTouchListener;
import com.sofraBayti.pojo.Storefront;
import com.sofraBayti.pojo.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class ChefCreateStorefrontFragment extends Fragment implements PermissionsListener {

    FragmentChefCreateStorefrontBinding binding;
    FirebaseUser firebaseUser;
    FirebaseDatabase database;
    DatabaseReference storefrontRef;

    StorageReference storefrontsStorageRef;

    int editPos = -1;
    ArrayList<String> mediaItems = new ArrayList<>();
    AddMediaAdapter mediaAdapter;
    Storefront editItem;

    FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();


    PermissionsManager permissionsManager;
    MapboxMap mapboxMap;
    LatLng currentLatLng;

    @SuppressLint("SetTextI18n")
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Mapbox.getInstance(requireContext(), getString(R.string.mapbox_access_token));

        binding = FragmentChefCreateStorefrontBinding.inflate(inflater, container, false);


        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();

        storefrontRef = database.getReference("Chefs").child(firebaseUser.getUid()).child("storefront");
        storefrontsStorageRef = FirebaseStorage.getInstance().getReference("Chefs").child(firebaseUser.getUid()).child("storefront");


        mediaAdapter = new AddMediaAdapter(requireContext());
        mediaAdapter.setModels(mediaItems);
        binding.newMediaRecycler.setAdapter(mediaAdapter);
        binding.newMediaRecycler.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.newMediaRecycler.addOnItemTouchListener(new RecyclerViewTouchListener(requireContext(), binding.newMediaRecycler, new RecyclerViewTouchListener.RecyclerViewClickListener() {
            @Override
            public void onClick(View view, int position) {
                if (position == 0) {
                    checkPermissionAndOpenGal13();
                }
            }

            @Override
            public void onLongClick(View view, int position) {
                if (position != 0) {
                    PopupMenu popupMenu = new PopupMenu(requireContext(), view);
                    popupMenu.getMenu().add("Edit");
                    popupMenu.getMenu().add("Delete");
                    popupMenu.setOnMenuItemClickListener(item -> {
                        if (item.getTitle().equals("Edit")) {
                            editPos = position;
                            checkPermissionAndOpenGal13();
                        } else if (item.getTitle().equals("Delete")) {
                            mediaItems.remove(position - 1);
                            mediaAdapter.notifyDataSetChanged();
                        }
                        return true;
                    });
                    popupMenu.show();
                }
            }
        }));

        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.DOWN | ItemTouchHelper.UP | ItemTouchHelper.START | ItemTouchHelper.END) {

            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int swipeDir) {
                //Remove swiped item from list and notify the RecyclerView
                int position = viewHolder.getAdapterPosition();
                if (position == 0) return;
                mediaItems.remove(position - 1);
                mediaAdapter.notifyDataSetChanged();
            }
        });
        itemTouchHelper.attachToRecyclerView(binding.newMediaRecycler);


        Bundle args = getArguments();
        if (args != null) {
            String json = args.getString("item", "");
            if (!json.isEmpty()) {
                editItem = new Gson().fromJson(json, Storefront.class);
                binding.title.getEditText().setText(editItem.title.trim());
                binding.serviceTypeChips.check(
                        editItem.serviceType.equals(getString(R.string.delivery)) ? R.id.delivery :
                                editItem.serviceType.equals(getString(R.string.pickup)) ? R.id.pickup :
                                        R.id.both
                );
                binding.address.getEditText().setText(editItem.address);
                currentLatLng = new LatLng(editItem.lat, editItem.lng);
                binding.bio.getEditText().setText(editItem.bio.trim());
                binding.topText.setVisibility(GONE);

                mediaItems = new ArrayList<>(editItem.gallery);
                mediaAdapter.setModels(mediaItems);
                mediaAdapter.notifyDataSetChanged();

                binding.create.setText("Edit");
            }

        }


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


        binding.create.setOnClickListener(v -> {
            if (mediaItems.isEmpty()) {
                Toast.makeText(requireContext(), "Pick gallery media first", Toast.LENGTH_SHORT).show();
            } else if (binding.title.getEditText().getText().toString().trim().isEmpty()) {
                binding.title.setError(getString(R.string.empty));
                binding.title.requestFocus();
                openKeyboard(binding.title.getEditText(), requireActivity());
            } else if (binding.bio.getEditText().getText().toString().trim().isEmpty()) {
                binding.title.setError(null);
                binding.bio.setError(getString(R.string.empty));
                binding.bio.requestFocus();
                openKeyboard(binding.bio.getEditText(), requireActivity());
            } else if (binding.address.getEditText().getText().toString().trim().isEmpty()) {
                binding.title.setError(null);
                binding.bio.setError(null);
                binding.address.setError(getResources().getString(R.string.empty));
                binding.address.requestFocus();
                openKeyboard(binding.address.getEditText(), requireActivity());
            } else if (currentLatLng == null) {
                binding.title.setError(null);
                binding.bio.setError(null);
                binding.address.setError(null);
                Toast.makeText(requireContext(), "Pick up your location first!", Toast.LENGTH_SHORT).show();
            } else {
                binding.title.setError(null);
                binding.bio.setError(null);
                binding.address.setError(null);

                closeKeyboard(requireActivity());
                binding.create.setEnabled(false);
                binding.loading.setVisibility(View.VISIBLE);
                id = user.getUid();
                uploadDocs();
            }

        });

        binding.serviceTypeChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            // checkedIds is a List<Integer> of currently selected chip IDs
            for (Integer id : checkedIds) {
                Chip chip = group.findViewById(id);
                if (chip != null) {
                    serviceType = chip.getText().toString();
                    // Use selectedText as needed
                }
            }
        });
        initTags();

        return binding.getRoot();
    }

    String serviceType = "Both";
    ArrayList<String> media = new ArrayList<>();
    String id;

    @SuppressLint("SetTextI18n")
    private void uploadDocs() {
        Log.w("uploadDocs", "^_<");
        media = new ArrayList<>();

        if (!mediaItems.isEmpty()) {
            binding.create.setText("Uploading " + (mediaItems.size() + 1) + " gallery media...");
            for (int i = 0; i < mediaItems.size(); i++) {
                int finalI = i;

                int rand = new Random().nextInt();

                if (editItem != null && editItem.gallery.contains(mediaItems.get(i))) {
                    media.add(mediaItems.get(i));
                    if (media.size() == mediaItems.size()) {
                        createStorefront();
                    }
                } else
                    storefrontsStorageRef.child(id).child(rand + "_media").putFile(Uri.parse(mediaItems.get(i))).addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            storefrontsStorageRef.child(id).child(rand + "_media").getDownloadUrl().addOnSuccessListener(uri -> {
                                Log.w("DoCs", ",NO_PDF," + finalI);
                                media.add(uri.toString());
                                if (media.size() == mediaItems.size()) {
                                    createStorefront();
                                }
                            }).addOnFailureListener(e -> {
                                Toast.makeText(
                                        requireContext(),
                                        "Failed to upload ! Try again." + e.getMessage(),
                                        Toast.LENGTH_LONG
                                ).show();
                                binding.loading.setVisibility(GONE);
                                binding.create.setEnabled(true);
                            });
                        }
                    }).addOnProgressListener(snapshot -> {
                        binding.loading.setVisibility(View.VISIBLE);
                        String progress = String.format(Locale.getDefault(), "%.1f", ((100.0 * snapshot.getBytesTransferred()) / snapshot.getTotalByteCount()));
                        binding.create.setText("Media #" + (finalI + 1) + " -> " + progress + "%");
                    }).continueWith(task -> {
                        binding.loading.setVisibility(GONE);
                        binding.create.setEnabled(true);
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
        } else {
            media = new ArrayList<>(mediaItems);
            createStorefront();
        }
    }


    @SuppressLint("SetTextI18n")
    private void createStorefront() {
        binding.create.setText("Creating Storefront");
        Storefront item = new Storefront();
        item.chefId = id;
        item.title = (binding.title.getEditText().getText().toString().trim());
        item.bio = (binding.bio.getEditText().getText().toString().trim());
        item.tags = getSelectedTags();
        item.serviceType = serviceType;
        item.gallery = new ArrayList<>(media);
        item.address = (binding.address.getEditText().getText().toString().trim());
        item.lat = currentLatLng.getLatitude();
        item.lng = currentLatLng.getLongitude();
        storefrontRef.updateChildren(Storefront.getMap(item));

        //////////////////////////////////////////////////////
        Toast.makeText(
                requireContext(),
                "Uploaded Successfully!",
                Toast.LENGTH_LONG
        ).show();

        binding.loading.setVisibility(GONE);
        //TO DO nav to dashboard
        if(editItem!=null)
            Navigation.findNavController(requireActivity(), R.id.nav_chef_host_fragment).popBackStack();
        else
            Navigation.findNavController(requireActivity(), R.id.nav_host_fragment).navigate(R.id.action_chefCreateStorefrontFragment_to_chefWaitingFragment);
    }

    private void checkPermissionAndOpenGal13() {
        Log.w("HERE", "" + ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable());
        pickMedia.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }


    ActivityResultLauncher<PickVisualMediaRequest> pickMedia =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(), uris -> {
                if (uris != null && !uris.isEmpty()) {
                    Log.w("MEDIA1", "" + mediaItems);
                    if (editPos != -1) {
                        mediaItems.remove(editPos - 1);
                        editPos = -1;
                    }
                    Log.w("MEDIA2", "" + mediaItems);

                    for (Uri uri : uris)
                        mediaItems.add(uri.toString());
                    Log.w("MEDIA3", "" + mediaItems);

                    mediaAdapter.notifyDataSetChanged();

                } else
                    Toast.makeText(requireContext(), "NULL", Toast.LENGTH_SHORT).show();
            });

    List<Tag> tags = new ArrayList<>();

    void initTags() {
        tags.add(new Tag("Burgers", "🍔"));
        tags.add(new Tag("Pizza", "🍕"));
        tags.add(new Tag("Pasta", "🍝"));
        tags.add(new Tag("Sandwiches", "🥪"));
        tags.add(new Tag("Salads", "🥗"));
        tags.add(new Tag("Sushi", "🍣"));
        tags.add(new Tag("Desserts", "🍰"));
        tags.add(new Tag("Cakes", "🎂"));
        tags.add(new Tag("Cookies", "🍪"));
        tags.add(new Tag("BBQ", "🍖"));
        tags.add(new Tag("Seafood", "🦞"));
        tags.add(new Tag("Ice Cream", "🍨"));
        tags.add(new Tag("Drinks", "🥤"));
        tags.add(new Tag("Breakfast", "🥞"));
        tags.add(new Tag("Vegan", "🥬"));
        tags.add(new Tag("Fried Chicken", "🍗"));
        tags.add(new Tag("Tacos", "🌮"));
        tags.add(new Tag("Burritos", "🌯"));
        tags.add(new Tag("Noodles", "🍜"));
        tags.add(new Tag("Dumplings", "🥟"));
        tags.add(new Tag("Ramen", "🍲"));
        tags.add(new Tag("Steak", "🥩"));
        tags.add(new Tag("Hot Dogs", "🌭"));
        tags.add(new Tag("Pancakes", "🥞"));
        tags.add(new Tag("Waffles", "🧇"));
        tags.add(new Tag("Smoothies", "🍹"));
        tags.add(new Tag("Juices", "🧃"));
        tags.add(new Tag("Coffee & Tea", "☕"));
        tags.add(new Tag("Chocolate", "🍫"));
        tags.add(new Tag("Donuts", "🍩"));
        tags.add(new Tag("Macarons", "🫓"));
        tags.add(new Tag("Wraps", "🥙"));
        tags.add(new Tag("Rice Dishes", "🍚"));
        tags.add(new Tag("Curries", "🍛"));
        tags.add(new Tag("Indian Food", "🫔"));
        tags.add(new Tag("Middle Eastern", "🫓"));
        tags.add(new Tag("Mexican Food", "🌮"));
        tags.add(new Tag("Fast Food", "🍟"));
        tags.add(new Tag("Soups", "🥣"));
        tags.add(new Tag("Healthy Bowls", "🥗"));
        tags.add(new Tag("Seafood Platters", "🦀"));
        tags.add(new Tag("Tapas", "🥘"));
        tags.add(new Tag("Grilled Veggies", "🥒"));
        tags.add(new Tag("Sweets & Pastries", "🥮"));
        tags.add(new Tag("Fondue", "🫕"));
        tags.add(new Tag("Bagels", "🥯"));
        tags.add(new Tag("Cheese Platters", "🧀"));
        tags.add(new Tag("Poke Bowls", "🍲"));
        tags.add(new Tag("Fruits", "🍎"));
        tags.add(new Tag("Vegetables", "🥦"));
        tags.add(new Tag("Specialty Diets", "🥗"));
        tags.add(new Tag("Gluten-Free", "🌾❌"));
        tags.add(new Tag("Keto", "🥩🥓"));

        addTags();
    }

    @SuppressLint("SetTextI18n")
    void addTags() {
        for (Tag tag : tags) {
            Chip chip = new Chip(requireContext());
            chip.setText(tag.icon + " " + tag.title);
            chip.setCheckable(true);  // make it selectable
            chip.setClickable(true);
            chip.setPadding(16, 8, 16, 8);

            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                int selectedCount = 0;
                for (int i = 0; i < binding.tagsChips.getChildCount(); i++) {
                    Chip c = (Chip) binding.tagsChips.getChildAt(i);
                    if (c.isChecked()) selectedCount++;
                }
                if (selectedCount > 5) {
                    chip.setChecked(false); // max 5
                    Toast.makeText(requireContext(), "Max 5 tags", Toast.LENGTH_SHORT).show();
                }
            });

            binding.tagsChips.addView(chip);
        }
    }

    List<String> getSelectedTags() {
        List<String> selectedTags = new ArrayList<>();
        for (int i = 0; i < binding.tagsChips.getChildCount(); i++) {
            Chip chip = (Chip) binding.tagsChips.getChildAt(i);
            if (chip.isChecked()) {
                selectedTags.add(chip.getText().toString());
            }
        }
        return selectedTags;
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