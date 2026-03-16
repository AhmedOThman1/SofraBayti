package com.sofraBayti.ui.fragments.common.oneStore;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static com.sofraBayti.ui.activities.MainActivity.addChip;
import static com.sofraBayti.ui.activities.MainActivity.previewImage;
import static com.sofraBayti.ui.fragments.LauncherFragment.type;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.material.chip.Chip;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.gson.Gson;
import com.mapbox.mapboxsdk.Mapbox;
import com.mapbox.mapboxsdk.annotations.Marker;
import com.mapbox.mapboxsdk.annotations.MarkerOptions;
import com.mapbox.mapboxsdk.camera.CameraPosition;
import com.mapbox.mapboxsdk.camera.CameraUpdateFactory;
import com.mapbox.mapboxsdk.geometry.LatLng;
import com.mapbox.mapboxsdk.maps.MapboxMap;
import com.mapbox.mapboxsdk.maps.Style;
import com.sofraBayti.NewFCM.NotificationSender;
import com.sofraBayti.R;
import com.sofraBayti.adapters.GalleryAdapter;
import com.sofraBayti.adapters.ReviewAdapter;
import com.sofraBayti.databinding.DialogNewReviewBinding;
import com.sofraBayti.databinding.DialogShowOneMediaBinding;
import com.sofraBayti.databinding.FragmentOneStorefrontBinding;
import com.sofraBayti.models.RecyclerViewTouchListener;
import com.sofraBayti.pojo.Chef;
import com.sofraBayti.pojo.Client;
import com.sofraBayti.pojo.Review;
import com.sofraBayti.pojo.Storefront;
import com.sofraBayti.ui.fragments.chef.main.ChefMainFragment;
import com.sofraBayti.ui.fragments.common.menu.ShowMenuItemsFragment;
import com.sofraBayti.ui.activities.MainActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;


public class OneStorefrontFragment extends Fragment {

    FragmentOneStorefrontBinding binding;
    FirebaseUser firebaseUser;
    FirebaseDatabase database;
    DatabaseReference storefrontRef, chefsRef, clientsRef, favStoresRef, evaluationsRef, currentClientCartRef;
    StorageReference storefrontsStorageRef;
    Chef currentChef;
    Storefront currentStorefront;
    int navId;


    GalleryAdapter galleryAdapter;
    ArrayList<String> galleryItems = new ArrayList<>();

    ArrayList<Review> reviewItems = new ArrayList<>();
    ArrayList<Review> tempReviewItems = new ArrayList<>();
    ReviewAdapter reviewAdapter;

    Bundle savedInstanceState;
    MapboxMap mapboxMap;

    int selectedTab = 0;

    String chefId;

    public OneStorefrontFragment() {
    }

    public OneStorefrontFragment(String chefId) {
        this.chefId = chefId;
    }

    @SuppressLint("SetTextI18n")
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        Mapbox.getInstance(requireContext(), getString(R.string.mapbox_access_token));
        binding = FragmentOneStorefrontBinding.inflate(inflater, container, false);

        this.savedInstanceState = savedInstanceState;

        switch (type) {
            case "Chef":
                //TO DO
                navId = R.id.nav_chef_host_fragment;
                ChefMainFragment.mainToolbar.setTitle(R.string.my_storefront);
                ChefMainFragment.bottomNavigation.setSelectedItemId(R.id.nav_storefront);
                binding.fav.setVisibility(GONE);
                binding.back.setVisibility(GONE);
                binding.edit.setVisibility(VISIBLE);
                selectedTab = 0;
                changeSelectedTab(binding.menuTab);
                break;
            case "Manager":
                //TO DO
                navId = R.id.nav_manager_host_fragment;
                binding.fav.setVisibility(GONE);
                binding.back.setVisibility(GONE);
                binding.edit.setVisibility(GONE);
                binding.reviewsTab.setVisibility(GONE);
                binding.menuTab.setVisibility(GONE);
//                binding.scroll.setNestedScrollingEnabled(false);
//                binding.scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
//                binding.scroll.getViewTreeObserver().addOnGlobalLayoutListener(() ->
//                        binding.scroll.requestLayout()
//                );
                selectedTab = 1;
                changeSelectedTab(binding.aboutTab);
                break;
            case "Client":
                //TO DO
                navId = R.id.nav_client_host_fragment;
                binding.edit.setVisibility(GONE);
                binding.fav.setVisibility(VISIBLE);
                selectedTab = 0;
                changeSelectedTab(binding.menuTab);
                break;
        }

        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();
        clientsRef = database.getReference("Clients");
        favStoresRef = database.getReference("Favorites").child("Chefs").child(firebaseUser.getUid());
        currentClientCartRef = database.getReference("Cart").child(firebaseUser.getUid());
        storefrontsStorageRef = FirebaseStorage.getInstance().getReference("Chefs").child(firebaseUser.getUid()).child("storefront");

        Bundle args = getArguments();
        if (args != null) {
            String json = args.getString("item", "");
            if (!json.isEmpty()) {
                currentStorefront = new Gson().fromJson(json, Storefront.class);
                storefrontRef = database.getReference("Chefs").child(currentStorefront.chefId).child("storefront");
                evaluationsRef = database.getReference("Evaluations").child(currentStorefront.chefId);
                chefsRef = database.getReference("Chefs").child(currentStorefront.chefId);
                init();
                initMenuFragment(currentStorefront.chefId);
            } else {
                String storeId = args.getString("id", "");
                if (!storeId.isEmpty()) {
                    storefrontRef = database.getReference("Chefs").child(storeId).child("storefront");
                    evaluationsRef = database.getReference("Evaluations").child(storeId);
                    chefsRef = database.getReference("Chefs").child(storeId);
                    initMenuFragment(storeId);
                } else {
                    storefrontRef = database.getReference("Chefs").child(firebaseUser.getUid()).child("storefront");
                    evaluationsRef = database.getReference("Evaluations").child(firebaseUser.getUid());
                    chefsRef = database.getReference("Chefs").child(firebaseUser.getUid());
                    initMenuFragment(firebaseUser.getUid());
                }
            }
            getChef();
        } else {
            if (chefId == null) chefId = firebaseUser.getUid();
            storefrontRef = database.getReference("Chefs").child(chefId).child("storefront");
            evaluationsRef = database.getReference("Evaluations").child(chefId);
            chefsRef = database.getReference("Chefs").child(chefId);
            initMenuFragment(chefId);
            getChef();
        }

        binding.back.setOnClickListener(v -> Navigation.findNavController(requireActivity(), navId).popBackStack());
        binding.edit.setOnClickListener(v -> {
            Bundle bundle = new Bundle();
            bundle.putString("item", new Gson().toJson(currentStorefront));
            Navigation.findNavController(requireActivity(), navId).navigate(R.id.chefCreateStorefrontFragment, bundle);
        });

        binding.fav.setOnClickListener(v -> {
            //TO DO fav
            if (currentStorefront.love != null && currentStorefront.love) {
                favStoresRef.child(currentStorefront.chefId).setValue(null);
                currentStorefront.love = false;
            } else if (currentStorefront.love != null && !currentStorefront.love) {
                favStoresRef.child(currentStorefront.chefId).setValue(true);
                currentStorefront.love = true;
            }

            binding.fav.setBackgroundTintList(ColorStateList.valueOf(requireContext().getColor(currentStorefront.love != null && currentStorefront.love ? R.color.red : R.color.white)));
            binding.fav.setImageTintList(ColorStateList.valueOf(requireContext().getColor(currentStorefront.love != null && currentStorefront.love ? R.color.white : R.color.red)));
        });

        binding.menuTab.setOnClickListener(v -> {
            selectedTab = 0;
            changeSelectedTab(binding.menuTab);
        });
        binding.aboutTab.setOnClickListener(v -> {
            selectedTab = 1;
            changeSelectedTab(binding.aboutTab);
        });

        binding.galleryTab.setOnClickListener(v -> {
            selectedTab = 2;
            changeSelectedTab(binding.galleryTab);
        });
        binding.reviewsTab.setOnClickListener(v -> {
            selectedTab = 3;
            changeSelectedTab(binding.reviewsTab);
        });


        //Gallery
        galleryAdapter = new GalleryAdapter(requireContext());
        galleryAdapter.setModels(galleryItems);
        binding.galleryGrid.setAdapter(galleryAdapter);
        binding.galleryGrid.setLayoutManager(new GridLayoutManager(getContext(), 2));
        binding.galleryGrid.addOnItemTouchListener(new RecyclerViewTouchListener(requireContext(), binding.galleryGrid, new RecyclerViewTouchListener.RecyclerViewClickListener() {
            @Override
            public void onClick(View view, int position) {
                if (position == 0 && type.equals("Chef")) {
                    // ➕ Add new image
                    checkPermissionAndOpenImagePicker();
                } else {
                    previewImage(galleryItems.get(position - 1),requireContext());
                }
            }

            @Override
            public void onLongClick(View view, int position) {
                PopupMenu popupMenu = new PopupMenu(requireContext(), view);
                popupMenu.getMenu().add("Delete");
                popupMenu.setOnMenuItemClickListener(item -> {
                    if (item.getTitle().equals("Delete")) {
                        // Show confirmation dialog before deleting
                        new AlertDialog.Builder(requireContext())
                                .setTitle("Delete Image")
                                .setMessage("Are you sure you want to delete this image?")
                                .setPositiveButton("Yes", (dialog, which) -> {
                                    galleryItems.remove(position);  // remove from list
                                    storefrontRef.child("gallery").setValue(galleryItems);  // update Firebase
                                    dialog.dismiss();
                                })
                                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                                .show();

                    }
                    return true;
                });
                popupMenu.show();
            }
        }));
        /////////

        //Reviews
        reviewAdapter = new ReviewAdapter(requireContext());
        reviewAdapter.setModels(reviewItems);
        binding.reviewsRecycler.setAdapter(reviewAdapter);
        binding.reviewsRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.evaluate.setOnClickListener(v -> openReviewDialog());
        ////////


        binding.chefPhone.setOnClickListener(v -> {
            Intent phoneIntent = new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel",
                    currentChef.phone,
                    null));
            startActivity(phoneIntent);
        });

        return binding.getRoot();
    }

    private void initMenuFragment(String chefId) {
        //Menu
        ShowMenuItemsFragment menuFragment = new ShowMenuItemsFragment();
        Bundle bundle = new Bundle();
        bundle.putString("chefId", chefId);
        menuFragment.setArguments(bundle);
        getChildFragmentManager().beginTransaction()
                .replace(R.id.menu_layout, menuFragment)
                .commit();
        //
    }

    void changeSelectedTab(TextView textView) {
        //reset
        resetTab(binding.menuTab);
        resetTab(binding.aboutTab);
        resetTab(binding.galleryTab);
        resetTab(binding.reviewsTab);
        binding.menuLayout.setVisibility(selectedTab == 0 ? VISIBLE : GONE);
        binding.aboutLayout.setVisibility(selectedTab == 1 ? VISIBLE : GONE);
        binding.galleryGrid.setVisibility(selectedTab == 2 ? VISIBLE : GONE);
        binding.reviewsRecycler.setVisibility(selectedTab == 3 ? VISIBLE : GONE);
        binding.totalRateCard.setVisibility(selectedTab == 3 ? VISIBLE : GONE);

        //select
        textView.setBackgroundResource(R.drawable.background_rounded_white);
        textView.setTextColor(requireContext().getColor(R.color.black));
        textView.setTypeface(textView.getTypeface(), Typeface.BOLD);
    }

    void resetTab(TextView textView) {
        textView.setBackground(null);
        textView.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);    }

    void addTags() {
        binding.chips.removeAllViews();
        addChip(requireContext(),binding.chips,String.format(Locale.getDefault(), "%.1f", rate) + " (" + reviewItems.size() + " review" + (reviewItems.size() > 1 ? "s" : "") + ")", R.drawable.ic_star);
        addChip(requireContext(),binding.chips,getServiceTitle(currentStorefront.serviceType), -1);

        for (String tag : currentStorefront.tags) {
            addChip(requireContext(),binding.chips,tag, -1);
        }
    }

    void init() {
        if (currentStorefront.gallery != null && !currentStorefront.gallery.isEmpty()) {
            binding.pageIndicatorView.setCount(currentStorefront.gallery.size());
            binding.pageIndicatorView.setSelection(currentStorefront.pos);
            binding.arrowLeft.setVisibility(currentStorefront.pos > 0 && currentStorefront.gallery.size() > 1 ? VISIBLE : GONE);
            binding.arrowRight.setVisibility(currentStorefront.pos < currentStorefront.gallery.size() - 1 && currentStorefront.gallery.size() > 1 ? VISIBLE : GONE);
            Glide.with(requireContext())
                    .load(currentStorefront.gallery.get(currentStorefront.pos))
                    .diskCacheStrategy(DiskCacheStrategy.DATA)
                    .into(binding.galleryBigImage);

            binding.galleryBigImage.setOnClickListener(v -> previewImage(currentStorefront.gallery.get(currentStorefront.pos),requireContext()));

            binding.arrowRight.setOnClickListener(v -> {
                if (currentStorefront.pos < currentStorefront.gallery.size() - 1)
                    currentStorefront.pos++;
                binding.arrowLeft.setVisibility(currentStorefront.pos > 0 && currentStorefront.gallery.size() > 1 ? VISIBLE : GONE);
                binding.arrowRight.setVisibility(currentStorefront.pos < currentStorefront.gallery.size() - 1 && currentStorefront.gallery.size() > 1 ? VISIBLE : GONE);
                binding.pageIndicatorView.setSelection(currentStorefront.pos);
                Glide.with(requireContext())
                        .load(currentStorefront.gallery.get(currentStorefront.pos))
                        .diskCacheStrategy(DiskCacheStrategy.DATA)
                        .into(binding.galleryBigImage);
            });
            binding.arrowLeft.setOnClickListener(v -> {
                if (currentStorefront.pos > 0)
                    currentStorefront.pos--;
                binding.arrowLeft.setVisibility(currentStorefront.pos > 0 && currentStorefront.gallery.size() > 1 ? VISIBLE : GONE);
                binding.arrowRight.setVisibility(currentStorefront.pos < currentStorefront.gallery.size() - 1 && currentStorefront.gallery.size() > 1 ? VISIBLE : GONE);
                binding.pageIndicatorView.setSelection(currentStorefront.pos);
                Glide.with(requireContext())
                        .load(currentStorefront.gallery.get(currentStorefront.pos))
                        .diskCacheStrategy(DiskCacheStrategy.DATA)
                        .into(binding.galleryBigImage);
            });

        }
        binding.fav.setBackgroundTintList(ColorStateList.valueOf(requireContext().getColor(currentStorefront.love != null && currentStorefront.love ? R.color.red : R.color.white)));
        binding.fav.setImageTintList(ColorStateList.valueOf(requireContext().getColor(currentStorefront.love != null && currentStorefront.love ? R.color.white : R.color.red)));

        binding.title.setText(currentStorefront.title);
        addTags();

        //About
        Glide.with(requireContext())
                .load(currentChef.photo)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(binding.chefImg);
        binding.chefName.setText(currentChef.name);
        binding.chefSpecialty.setText(currentChef.specialty);

        binding.bio.setText(currentStorefront.bio);
        binding.address.setText(currentStorefront.address);

        binding.mapView.onCreate(savedInstanceState);
        binding.mapView.getMapAsync(mapboxMap1 -> {
            mapboxMap = mapboxMap1;
            mapboxMap.setStyle(Style.SATELLITE_STREETS);
            mapboxMap.getUiSettings().setAttributionEnabled(false);
            mapboxMap.getUiSettings().setLogoEnabled(false);
            mapboxMap.getUiSettings().setCompassEnabled(false);
            LatLng currentLatLng = new LatLng(currentStorefront.lat, currentStorefront.lng);
            mapboxMap.addMarker(new MarkerOptions()
                    .position(currentLatLng));

            mapboxMap.animateCamera(CameraUpdateFactory.newCameraPosition(new CameraPosition.Builder().target(currentLatLng).zoom(12).build()), 1000);
            mapboxMap.addOnMapClickListener(point -> {
                for (Marker marker : mapboxMap.getMarkers()) {
                    mapboxMap.removeMarker(marker);
                }
                mapboxMap.addMarker(new MarkerOptions()
                        .position(point));
                return true;
            });
        });

        ////////

        //Gallery
        galleryItems = new ArrayList<>(currentStorefront.gallery);
        galleryAdapter.setModels(galleryItems);
        galleryAdapter.notifyDataSetChanged();
        ////////


    }


    boolean change = false;

    private void openReviewDialog() {
        if (type.equals("Chef")) return;
        View dialogView = requireActivity().getLayoutInflater().inflate(R.layout.dialog_new_review, null);
        AlertDialog dialog = new AlertDialog.Builder(requireContext()).setView(dialogView).create();
        DialogNewReviewBinding binding = DialogNewReviewBinding.bind(dialogView);

        binding.review.setOnRatingBarChangeListener((ratingBar, rating, fromUser) -> {
            if (fromUser) change = true;
            if (rating == 0) change = false;
            Log.w("RATE", "" + rating);
        });

        dialogView.findViewById(R.id.send_review).setOnClickListener(v -> {
            if (!change)
                Toast.makeText(requireContext(), "Select rate first.", Toast.LENGTH_SHORT).show();
            else if (binding.reviewBody.getEditText().getText().toString().trim().isEmpty())
                binding.reviewBody.getEditText().setError(getString(R.string.empty));
            else {
                Review newReviewItem = new Review();
                newReviewItem.id = (evaluationsRef.push().getKey());
                newReviewItem.userId = (firebaseUser.getUid());
                newReviewItem.reviewBody = (binding.reviewBody.getEditText().getText().toString().trim());
                newReviewItem.review = ((double) binding.review.getRating());
                newReviewItem.reviewDate = (System.currentTimeMillis());
                evaluationsRef.child(newReviewItem.id).setValue(newReviewItem);
                reviewItems.add(newReviewItem);

                NotificationSender.sendNotification(
                        requireContext(),
                        currentChef.token,
                        firebaseUser.getDisplayName() + " Evaluates you!",
                        newReviewItem.reviewBody
                );

                ////////////////////////////////////////////////////////////////////////////////////
                ////////////////////////////////////////////////////////////////////////////////////

                currentStorefront.rateCount = (currentStorefront.rateCount + 1);
                storefrontRef.child("rateCount").setValue(currentStorefront.rateCount);

                Double rate = 0.0;
                for (Review item : reviewItems) {
                    rate += item.review;
                }
                if (rate != 0)
                    rate /= reviewItems.size();
                else
                    rate = ((double) binding.review.getRating());
                currentStorefront.rate = (rate);
                storefrontRef.child("rate").setValue(currentStorefront.rate);
                ////////////////////////////////////////////////////////////////////////////////////
                ////////////////////////////////////////////////////////////////////////////////////
                Toast.makeText(requireContext(), "your review has been successfully sent.", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        });
        dialog.show();
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    }



    String getServiceTitle(String type) {
        switch (type) {
            case "Delivery":
                return "Delivery Only";
            case "Pickup":
                return "Pickup Only";
            case "Both":
            default:
                return "Delivery & Pickup";
        }
    }

    private void getChef() {
        // Read from the database
        chefsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                currentChef = snapshot.getValue(Chef.class);
                if (currentChef == null) return;
                currentStorefront = currentChef.storefront;

                isStoreFavorite();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    ArrayList<String> favIds = new ArrayList<>();

    private void isStoreFavorite() {
        // Read from the database
        Log.w("Ref",""+favStoresRef.toString());
        favStoresRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                favIds = new ArrayList<>();
                Log.w("snapshot",""+snapshot.getChildrenCount());
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Log.w("dataSnapshot",""+dataSnapshot.getValue());
                    String id = dataSnapshot.getKey();
                    assert id != null;
                    favIds.add(id);
                }

                Log.w("favIds", "#" + favIds);
                Log.w("currentStorefront.chefId", "#" + currentStorefront.chefId);
                currentStorefront.love = (favIds.contains(currentStorefront.chefId));
                getClients();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    Map<String, Client> clientMap = new HashMap<>();

    private void getClients() {
        // Read from the database
        clientsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                clientMap = new HashMap<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Client item = dataSnapshot.getValue(Client.class);
                    assert item != null;
                    clientMap.put(item.id, item);
                }

                init();
                getReviews();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    Double rate = 0.0,
            star1 = 0.0,
            star2 = 0.0,
            star3 = 0.0,
            star4 = 0.0,
            star5 = 0.0;

    private void getReviews() {
        // Read from the database
        evaluationsRef.addValueEventListener(new ValueEventListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                reviewItems = new ArrayList<>();
                tempReviewItems = new ArrayList<>();
                rate = 0.0;
                star1 = 0.0;
                star2 = 0.0;
                star3 = 0.0;
                star4 = 0.0;
                star5 = 0.0;

                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Review item = dataSnapshot.getValue(Review.class);
                    assert item != null;
                    item.user = clientMap.get(item.userId);
                    reviewItems.add(item);
                    rate += item.review;

                    int r = (int) Math.round(item.review);
                    if (r == 1) star1++;
                    else if (r == 2) star2++;
                    else if (r == 3) star3++;
                    else if (r == 4) star4++;
                    else if (r == 5) star5++;
                }
                star1 = star1 * 100 / reviewItems.size();
                star2 = star2 * 100 / reviewItems.size();
                star3 = star3 * 100 / reviewItems.size();
                star4 = star4 * 100 / reviewItems.size();
                star5 = star5 * 100 / reviewItems.size();

                if (rate != 0)
                    rate /= reviewItems.size();
                else
                    rate = 0.0;

                reviewItems.sort((o1, o2) -> o2.reviewDate.compareTo(o1.reviewDate));
                tempReviewItems.addAll(reviewItems);
                reviewAdapter.setModels(tempReviewItems);
                reviewAdapter.notifyDataSetChanged();
//                binding.emptyStates.setVisibility(tempReviewItems.isEmpty() ? View.VISIBLE : View.GONE);

                binding.totalRate.setText(String.format(Locale.getDefault(), "%.1f", rate) + " out of 5");
                binding.rating.setRating(rate.floatValue());
                binding.ratingsNum.setText(reviewItems.size() + " clients ratings");

                binding.star1Progress.setProgress(star1.intValue());
                binding.star2Progress.setProgress(star2.intValue());
                binding.star3Progress.setProgress(star3.intValue());
                binding.star4Progress.setProgress(star4.intValue());
                binding.star5Progress.setProgress(star5.intValue());

                binding.star1ProgressText.setText((star1 < 10 ? " " : "") + star1.intValue() + "%");
                binding.star2ProgressText.setText((star2 < 10 ? " " : "") + star2.intValue() + "%");
                binding.star3ProgressText.setText((star3 < 10 ? " " : "") + star3.intValue() + "%");
                binding.star4ProgressText.setText((star4 < 10 ? " " : "") + star4.intValue() + "%");
                binding.star5ProgressText.setText((star5 < 10 ? " " : "") + star5.intValue() + "%");
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }


    //Adding Gallery Item
    private void checkPermissionAndOpenImagePicker() {
        pickPhotoMedia.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    ActivityResultLauncher<PickVisualMediaRequest> pickPhotoMedia =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    preUploadImageToGallery(uri);
                } else
                    Toast.makeText(requireContext(), "NULL", Toast.LENGTH_SHORT).show();
            });

    void preUploadImageToGallery(Uri uri) {
        if (uri == null) return;

        // Inflate a simple layout with ImageView for preview
        ImageView imageView = new ImageView(requireContext());
        imageView.setImageURI(uri);
        imageView.setAdjustViewBounds(true);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);

        // Show dialog
        new AlertDialog.Builder(requireContext())
                .setTitle("Add Image to Gallery")
                .setView(imageView)
                .setPositiveButton("Add", (dialog, which) -> {
                    // Upload image to Firebase Storage
                    String fileName = new Random().nextInt() + "_media";
                    StorageReference imageRef = storefrontsStorageRef.child(currentStorefront.chefId).child(fileName);

                    imageRef.putFile(uri)
                            .addOnSuccessListener(taskSnapshot -> {
                                // Get download URL
                                imageRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                                    // Add to local list
                                    galleryItems.add(downloadUri.toString());

                                    // Update Realtime Database
                                    storefrontRef.child("gallery").setValue(galleryItems)
                                            .addOnSuccessListener(aVoid -> Toast.makeText(requireContext(), "Image added to gallery", Toast.LENGTH_SHORT).show())
                                            .addOnFailureListener(e -> {
                                                Toast.makeText(requireContext(), "Failed to update gallery", Toast.LENGTH_SHORT).show();
                                            });
                                }).addOnFailureListener(e -> {
                                    Toast.makeText(requireContext(), "Failed to get download URL", Toast.LENGTH_SHORT).show();
                                });
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(requireContext(), "Failed to upload image", Toast.LENGTH_SHORT).show();
                            });

                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }
}