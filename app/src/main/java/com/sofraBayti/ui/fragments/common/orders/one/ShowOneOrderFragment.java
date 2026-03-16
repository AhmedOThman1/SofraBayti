package com.sofraBayti.ui.fragments.common.orders.one;

import static com.sofraBayti.ui.fragments.LauncherFragment.type;

import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.gson.Gson;
import com.mapbox.mapboxsdk.Mapbox;
import com.mapbox.mapboxsdk.annotations.MarkerOptions;
import com.mapbox.mapboxsdk.camera.CameraPosition;
import com.mapbox.mapboxsdk.camera.CameraUpdateFactory;
import com.mapbox.mapboxsdk.geometry.LatLng;
import com.mapbox.mapboxsdk.maps.MapboxMap;
import com.mapbox.mapboxsdk.maps.Style;
import com.sofraBayti.NewFCM.NotificationSender;
import com.sofraBayti.R;
import com.sofraBayti.adapters.OrderItemsAdapter;
import com.sofraBayti.databinding.FragmentShowOneOrderBinding;
import com.sofraBayti.pojo.CartItem;
import com.sofraBayti.pojo.Chef;
import com.sofraBayti.pojo.Client;
import com.sofraBayti.pojo.Note;
import com.sofraBayti.pojo.Order;
import com.sofraBayti.pojo.Review;
import com.sofraBayti.ui.activities.MainActivity;
import com.sofraBayti.ui.fragments.chef.main.ChefMainFragment;
import com.sofraBayti.ui.fragments.client.main.ClientMainFragment;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class ShowOneOrderFragment extends Fragment {

    private FragmentShowOneOrderBinding binding;

    FirebaseUser firebaseUser;
    FirebaseDatabase database;
    DatabaseReference storefrontRef, evaluationsRef, ordersRef, clientsRef, chefsRef;
    private Order order;

    MapboxMap mapboxMap;
    Bundle savedInstanceState;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Mapbox.getInstance(requireContext(), getString(R.string.mapbox_access_token));
        this.savedInstanceState = savedInstanceState;
        binding = FragmentShowOneOrderBinding.inflate(inflater, container, false);
        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();
        ordersRef = database.getReference("Orders");

        (type.equals("Chef") ? ChefMainFragment.mainToolbar : ClientMainFragment.mainToolbar).setTitle("Order Details");
        // Read Order from arguments
        if (getArguments() != null && getArguments().containsKey("item")) {
            String orderJson = getArguments().getString("item");
            order = new Gson().fromJson(orderJson, Order.class);

            for (CartItem item : order.items.values()) {
                for (Note note : item.notes.values()) {
                    note.user = note.userId.equals(order.client.id) ? order.client : order.chef;
                }
            }
            storefrontRef = database.getReference("Chefs").child(order.chefId).child("storefront");
            evaluationsRef = database.getReference("Evaluations").child(order.chefId);
            clientsRef = database.getReference("Clients").child(order.clientId);
            chefsRef = database.getReference("Chefs").child(order.chefId);
        }

        getClient();
        getReviews();

        initUI();

        return binding.getRoot();
    }

    boolean isInitialized = false;

    void initUI() {
        setupHeader();
        setupOrderItems();
        setupMapCard();
        setupReviewCards();
        isInitialized = true;
    }

    private void setupHeader() {
        // Date & Service type
        binding.dateServiceType.setText(formatDate(order.createdAt) + " - " + order.serviceType);

        // Name & photo
        binding.name.setText(type.equals("Client") ? order.chef.storefront.title : order.client.name);
        Glide.with(this)
                .load(type.equals("Client") ? order.chef.storefront.gallery.get(0) : order.client.photo)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(binding.photo);

        // Status chip
        binding.status.setText(order.status.name());
        applyStatusColor(order.status);
        if (!isInitialized)
            binding.status.setOnClickListener(v -> {
                if (type.equals("Chef")) {
                    // TO DO: Add click listener for chef to change status

                    PopupMenu popup = new PopupMenu(requireContext(), binding.status);

                    popup.getMenu().add("Preparing");
                    popup.getMenu().add("Ready");
                    popup.getMenu().add("Out For Delivery");
                    popup.getMenu().add("Completed");

                    popup.setOnMenuItemClickListener(item -> {

                        String selected = item.getTitle().toString();

                        Order.OrderStatus newStatus = null;
                        switch (selected) {
                            case "Preparing":
                                newStatus = Order.OrderStatus.Preparing;
                                break;
                            case "Ready":
                                newStatus = Order.OrderStatus.Ready;
                                break;
                            case "Out For Delivery":
                                newStatus = Order.OrderStatus.OutForDelivery;
                                break;
                            case "Completed":
                                newStatus = Order.OrderStatus.Completed;
                                break;
                        }

                        if (newStatus == null) return false;
                        order.status = newStatus;

                        binding.status.setText(order.status.name());
                        applyStatusColor(order.status);
                        DatabaseReference ref = FirebaseDatabase.getInstance()
                                .getReference("Orders")
                                .child(order.id)
                                .child("status");

                        ref.setValue(order.status.name());

                        //send notification to client
                        NotificationSender.sendNotification(
                                requireContext(),
                                order.client.token,
                                order.chef.name,
                                "Order from " + order.chef.storefront.title + " is " + order.status.name()
                        );
                        return true;
                    });

                    popup.show();
                }
            });
    }

    private void applyStatusColor(Order.OrderStatus status) {

        int color;

        switch (status) {
            case Preparing:
                color = Color.parseColor("#FF9800");
                break; // orange
            case Ready:
                color = Color.parseColor("#4CAF50");
                break; // green
            case OutForDelivery:
                color = Color.parseColor("#2196F3");
                break; // blue
            case Completed:
                color = Color.parseColor("#9E9E9E");
                break; // gray
            default:
                color = Color.GRAY;
        }

        binding.status.setChipBackgroundColor(ColorStateList.valueOf(color));
    }

    private void setupOrderItems() {
        OrderItemsAdapter adapter = new OrderItemsAdapter(requireContext(), order);
        adapter.setItems(new ArrayList<>(order.items.values()));
        binding.itemsRecycler.setAdapter(adapter);
        binding.itemsRecycler.setLayoutManager(new LinearLayoutManager(getContext()));
    }

    private void setupMapCard() {
        if ("Delivery".equals(order.serviceType)) {
            binding.mapCard.setVisibility(View.VISIBLE);
            binding.address.setText(order.address != null ? order.address : "");

            if (!isInitialized)
                binding.mapView.onCreate(savedInstanceState);
            if (!isInitialized)
                binding.mapView.getMapAsync(mapboxMap1 -> {
                    mapboxMap = mapboxMap1;
                    mapboxMap.setStyle(Style.SATELLITE_STREETS);
                    mapboxMap.getUiSettings().setAttributionEnabled(false);
                    mapboxMap.getUiSettings().setLogoEnabled(false);
                    mapboxMap.getUiSettings().setCompassEnabled(false);
                    LatLng currentLatLng = new LatLng(order.lat, order.lng);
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
                });

            if (!isInitialized)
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

        } else {
            binding.mapCard.setVisibility(View.GONE);
        }
    }

    boolean change = false;

    private void setupReviewCards() {
        if (type.equals("Client") && order.status == Order.OrderStatus.Completed) {
            if (order.evaluated != null && order.evaluated) {
                binding.writeReviewCard.setVisibility(View.GONE);
                binding.reviewCard.setVisibility(View.VISIBLE);
                // TO DO: fill existing review data

                binding.reviewBody2.setText(order.reviewBody);

                binding.rate.setRating(order.review.floatValue());
                binding.rate.setIsIndicator(true);

                binding.reviewWriterName.setText(order.client.name);

                Glide.with(requireActivity())
                        .load(order.client.photo)
                        .diskCacheStrategy(DiskCacheStrategy.DATA)
                        .into(binding.userImg);

                long days = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - order.reviewDate);
                long hours = TimeUnit.MILLISECONDS.toHours(System.currentTimeMillis() - order.reviewDate);
                long minutes = TimeUnit.MILLISECONDS.toMinutes(System.currentTimeMillis() - order.reviewDate);

                Calendar calendar = Calendar.getInstance();
                calendar.setTimeInMillis(order.reviewDate);
                String temp = days < 1 ? (hours < 1 ?
                        (minutes < 1 ? "Just now" : minutes + " minutes ago") : hours + " hours ago") :
                        days == 1 ? "Yesterday" :
                                days < 5 ? days + " days ago" :
                                        days < 300 ?
                                                new SimpleDateFormat("d MMMM", Locale.getDefault()).format(calendar.getTimeInMillis())
                                                : new SimpleDateFormat("d MMM yy", Locale.getDefault()).format(calendar.getTimeInMillis());

                binding.reviewDate.setText(temp);
            } else {
                binding.writeReviewCard.setVisibility(View.VISIBLE);
                binding.reviewCard.setVisibility(View.GONE);
                if (!isInitialized)
                    binding.review.setOnRatingBarChangeListener((ratingBar, rating, fromUser) -> {
                        if (fromUser) change = true;
                        if (rating == 0) change = false;
                        Log.w("RATE", "" + rating);
                    });
                if (!isInitialized)
                    binding.sendReview.setOnClickListener(v -> {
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

                            order.evaluated = true;
                            order.review = newReviewItem.review;
                            order.reviewBody = newReviewItem.reviewBody;
                            order.reviewDate = System.currentTimeMillis();
                            ordersRef.child(order.id).updateChildren(new HashMap<String, Object>() {{
                                put("evaluated", order.evaluated);
                                put("review", order.review);
                                put("reviewBody", order.reviewBody);
                                put("reviewDate", order.reviewDate);
                            }});

                            NotificationSender.sendNotification(
                                    requireContext(),
                                    order.chef.token,
                                    firebaseUser.getDisplayName() + " Evaluates you!",
                                    newReviewItem.reviewBody
                            );

                            ////////////////////////////////////////////////////////////////////////////////////
                            ////////////////////////////////////////////////////////////////////////////////////

                            order.chef.storefront.rateCount = (order.chef.storefront.rateCount + 1);
                            storefrontRef.child("rateCount").setValue(order.chef.storefront.rateCount);

                            Double rate = 0.0;
                            for (Review item : reviewItems) {
                                rate += item.review;
                            }
                            if (rate != 0)
                                rate /= reviewItems.size();
                            else
                                rate = ((double) binding.review.getRating());
                            order.chef.storefront.rate = (rate);
                            storefrontRef.child("rate").setValue(order.chef.storefront.rate);
                            ////////////////////////////////////////////////////////////////////////////////////
                            ////////////////////////////////////////////////////////////////////////////////////
                            Toast.makeText(requireContext(), "your review has been successfully sent.", Toast.LENGTH_SHORT).show();
                        }
                        // TO DO: send review to Firebase
                    });
            }
        } else {
            binding.writeReviewCard.setVisibility(View.GONE);
            binding.reviewCard.setVisibility(View.GONE);
        }
    }

    Client client;

    private void getClient() {
        // Read from the database
        clientsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                client = snapshot.getValue(Client.class);
                getChef();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    Chef chef;

    private void getChef() {
        // Read from the database
        chefsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                chef = snapshot.getValue(Chef.class);
                getOrders();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private void getOrders() {
        // Read from the database
        ordersRef.child(order.id).addValueEventListener(new ValueEventListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                order = snapshot.getValue(Order.class);
                order.chef = chef;
                order.client = client;
                for (CartItem item : order.items.values()) {
                    for (Note note : item.notes.values()) {
                        note.user = note.userId.equals(client.id) ? client : chef;
                    }
                }
                initUI();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }


    ArrayList<Review> reviewItems = new ArrayList<>();

    private void getReviews() {
        // Read from the database
        evaluationsRef.addValueEventListener(new ValueEventListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                reviewItems = new ArrayList<>();

                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Review item = dataSnapshot.getValue(Review.class);
                    assert item != null;
                    reviewItems.add(item);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private String formatDate(long timestamp) {
        // Simple date formatting
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault());
        return sdf.format(new java.util.Date(timestamp));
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
    public void onDestroyView() {
        super.onDestroyView();
        binding.mapView.onDestroy();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        binding.mapView.onLowMemory();
    }
}