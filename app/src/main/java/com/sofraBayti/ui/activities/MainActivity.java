package com.sofraBayti.ui.activities;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import static com.sofraBayti.ui.fragments.LauncherFragment.type;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.nex3z.flowlayout.FlowLayout;
import com.sofraBayti.R;
import com.sofraBayti.databinding.BottomSheetOneMenuItemBinding;
import com.sofraBayti.databinding.DialogNewReviewBinding;
import com.sofraBayti.databinding.DialogShowOneMediaBinding;
import com.sofraBayti.databinding.DialogUserBlockedBinding;
import com.sofraBayti.pojo.CartItem;
import com.sofraBayti.pojo.MenuItem;
import com.sofraBayti.pojo.Review;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends AppCompatActivity {


    public static final char space = ' ';

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        setContentView(R.layout.activity_main);

        // for offline mode
        DatabaseReference reference = FirebaseDatabase.getInstance().getReference();
        reference.keepSynced(true);

        if (getSupportActionBar() != null)
            getSupportActionBar().hide();

        checkNotificationPermissionForAndroid13AndAbove();
    }

    private void checkNotificationPermissionForAndroid13AndAbove() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(new String[]{Manifest.permission.POST_NOTIFICATIONS});
            }
        }
    }

    ActivityResultLauncher<String[]> requestPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            permissions -> {
                AtomicBoolean b = new AtomicBoolean(true);
                permissions.forEach((key, value) -> {
                    if (!value) b.set(false);
                });
            });

    public static ArrayList<Review> reviewItems = new ArrayList<>();
    public static void showMenuItemBottomSheet(Context context, MenuItem menuItem) {
        if (context == null || menuItem == null) return;

        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        DatabaseReference evaluationsRef = FirebaseDatabase.getInstance().getReference("Evaluations").child(menuItem.id),
                menuItemsRef = FirebaseDatabase.getInstance().getReference("MenuItems").child(menuItem.chefId).child(menuItem.id);
        evaluationsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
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
        // Inflate layout with ViewBinding
        BottomSheetOneMenuItemBinding binding = BottomSheetOneMenuItemBinding.inflate(
                LayoutInflater.from(context)
        );

        // Create BottomSheetDialog
        BottomSheetDialog bottomSheetDialog =
                new BottomSheetDialog(context, R.style.TransparentBottomSheetDialog);
        bottomSheetDialog.setContentView(binding.getRoot());
        // Make the container background transparent
        binding.getRoot().setBackgroundColor(Color.TRANSPARENT);

        // Optional: expand by default
        View parent = (View) binding.getRoot().getParent();
        if (parent != null) {
            BottomSheetBehavior<?> behavior = BottomSheetBehavior.from(parent);
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
        }

        // Fill data
        binding.title.setText(menuItem.name);
        binding.description.setText(menuItem.description);
        binding.ingredients.setText(menuItem.ingredients);
        binding.chips.removeAllViews();
        addChip(context, binding.chips, menuItem.category, -1);
        addChip(context, binding.chips, menuItem.cuisine, -1);

        // Price
        binding.price.setText(formatPrice(menuItem.price));

        // Dynamic Buy Now text
        String[] ctaTemplates = {
                "Buy %s Now",
                "Order %s Now",
                "Get %s Today",
                "Grab %s Now",
                "Enjoy %s Now",
                "Try %s Today",
                "Taste %s Now",
                "Have %s Tonight",
                "Add %s to Cart",
                "Craving %s? Order Now",
                "Treat Yourself to %s",
                "Start with %s",
                "Don't Miss %s",
                "Fresh %s, Order Now",
                "Make It %s Tonight"
        };
        String template = ctaTemplates[new Random().nextInt(ctaTemplates.length)];
        binding.buyNow.setText(String.format(template, menuItem.name));

        // Rating
        binding.rate.setText(String.format(Locale.getDefault(), "%.1f", menuItem.rate));

        // Allergens chips
        binding.allergens.removeAllViews();
        if (menuItem.allergens != null) {
            for (String allergen : menuItem.allergens) {
                Chip chip = new Chip(context);
                chip.setText(allergen);
                chip.setCheckable(false);
                chip.setChipBackgroundColorResource(R.color.light_gray);
                chip.setTextColor(ContextCompat.getColor(context, R.color.black));
                binding.allergens.addView(chip);
            }
        }

        // Photos gallery (if you use your gallery_big_image and arrows)
        binding.pageIndicatorView.setCount(menuItem.photos.size());
        binding.pageIndicatorView.setSelection(menuItem.pos);
        binding.arrowLeft.setVisibility(menuItem.pos > 0 && menuItem.photos.size() > 1 ? VISIBLE : GONE);
        binding.arrowRight.setVisibility(menuItem.pos < menuItem.photos.size() - 1 && menuItem.photos.size() > 1 ? VISIBLE : GONE);
        Glide.with(context)
                .load(menuItem.photos.get(menuItem.pos))
                .diskCacheStrategy(DiskCacheStrategy.DATA)
                .into(binding.galleryBigImage);

        binding.galleryBigImage.setOnClickListener(v -> previewImage(menuItem.photos.get(menuItem.pos), context));

        binding.arrowRight.setOnClickListener(v -> {
            if (menuItem.pos < menuItem.photos.size() - 1)
                menuItem.pos++;
            binding.arrowLeft.setVisibility(menuItem.pos > 0 && menuItem.photos.size() > 1 ? VISIBLE : GONE);
            binding.arrowRight.setVisibility(menuItem.pos < menuItem.photos.size() - 1 && menuItem.photos.size() > 1 ? VISIBLE : GONE);
            binding.pageIndicatorView.setSelection(menuItem.pos);
            Glide.with(context)
                    .load(menuItem.photos.get(menuItem.pos))
                    .diskCacheStrategy(DiskCacheStrategy.DATA)
                    .into(binding.galleryBigImage);
        });
        binding.arrowLeft.setOnClickListener(v -> {
            if (menuItem.pos > 0)
                menuItem.pos--;
            binding.arrowLeft.setVisibility(menuItem.pos > 0 && menuItem.photos.size() > 1 ? VISIBLE : GONE);
            binding.arrowRight.setVisibility(menuItem.pos < menuItem.photos.size() - 1 && menuItem.photos.size() > 1 ? VISIBLE : GONE);
            binding.pageIndicatorView.setSelection(menuItem.pos);
            Glide.with(context)
                    .load(menuItem.photos.get(menuItem.pos))
                    .diskCacheStrategy(DiskCacheStrategy.DATA)
                    .into(binding.galleryBigImage);
        });


        // Favorite toggle
        boolean loved = menuItem.love != null && menuItem.love;

        binding.fav.setBackgroundTintList(
                ColorStateList.valueOf(
                        context.getColor(loved ? R.color.red : R.color.white)));

        binding.fav.setImageTintList(
                ColorStateList.valueOf(
                        context.getColor(loved ? R.color.white : R.color.red)));
        binding.fav.setOnClickListener(v -> {
            // Toggle love status
            if (!type.equals("Client")) return;

            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            DatabaseReference ref = FirebaseDatabase.getInstance()
                    .getReference("Favorites")
                    .child("MenuItem")
                    .child(user.getUid());

            if (menuItem.love != null && menuItem.love) {
                ref.child(menuItem.id).setValue(null);
                menuItem.love = false;
            } else {
                ref.child(menuItem.id).setValue(true);
                menuItem.love = true;
            }

            boolean isLoved = menuItem.love != null && menuItem.love;

            binding.fav.setBackgroundTintList(
                    ColorStateList.valueOf(
                            context.getColor(isLoved ? R.color.red : R.color.white)));

            binding.fav.setImageTintList(
                    ColorStateList.valueOf(
                            context.getColor(isLoved ? R.color.white : R.color.red)));
        });

        // Cart button click
        binding.cart.setOnClickListener(v -> {

            if (!type.equals("Client")) return;

            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

            DatabaseReference cartRef =
                    FirebaseDatabase.getInstance()
                            .getReference("Cart")
                            .child(user.getUid())
                            .child(menuItem.chefId);
            menuItem.quantity = (menuItem.quantity == null ? 1 : menuItem.quantity + 1);
            CartItem cartItem = new CartItem(
                    menuItem.id,
                    menuItem.chefId,
                    menuItem.chefName,
                    menuItem.name,
                    menuItem.discountPercent,
                    menuItem.price,
                    menuItem.quantity,
                    menuItem.photos.get(0)
            );

            cartRef.child(menuItem.id).updateChildren(cartItem.getMap());
            Toast.makeText(context, "Added to cart\n" + menuItem.name + ": " + menuItem.quantity + "x", Toast.LENGTH_SHORT).show();
        });

        // Evaluate / rate button
        binding.evaluate.setOnClickListener(vv -> {
            if (type.equals("Chef")) return;
            final boolean[] change = {false};
            View dialogView = ((Activity) context).getLayoutInflater().inflate(R.layout.dialog_new_review, null);
            AlertDialog dialog = new AlertDialog.Builder(context).setView(dialogView).create();
            DialogNewReviewBinding reviewBinding = DialogNewReviewBinding.bind(dialogView);

            reviewBinding.review.setOnRatingBarChangeListener((ratingBar, rating, fromUser) -> {
                if (fromUser) change[0] = true;
                if (rating == 0) change[0] = false;
                Log.w("RATE", "" + rating);
            });

            dialogView.findViewById(R.id.send_review).setOnClickListener(v -> {
                if (!change[0])
                    Toast.makeText(context, "Select rate first.", Toast.LENGTH_SHORT).show();
                else if (reviewBinding.reviewBody.getEditText().getText().toString().trim().isEmpty())
                    reviewBinding.reviewBody.getEditText().setError(context.getString(R.string.empty));
                else {
                    Review newReviewItem = new Review();
                    newReviewItem.id = (evaluationsRef.push().getKey());
                    newReviewItem.userId = (firebaseUser.getUid());
                    newReviewItem.reviewBody = (reviewBinding.reviewBody.getEditText().getText().toString().trim());
                    newReviewItem.review = ((double) reviewBinding.review.getRating());
                    newReviewItem.reviewDate = (System.currentTimeMillis());
                    reviewItems.add(newReviewItem);
                    evaluationsRef.child(newReviewItem.id).setValue(newReviewItem);

//                    sendNotificationWithToken(menuItem.chef.token,
//                            firebaseUser.getDisplayName() + " Evaluates you!",
//                            newReviewItem.reviewBody
//                    );

                    ////////////////////////////////////////////////////////////////////////////////////
                    ////////////////////////////////////////////////////////////////////////////////////

                    menuItem.rateCount = (menuItem.rateCount + 1);
                    menuItemsRef.child("rateCount").setValue(menuItem.rateCount);

                    Double rate = 0.0;
                    for (Review item : reviewItems) {
                        rate += item.review;
                    }
                    if (rate != 0)
                        rate /= reviewItems.size();
                    else
                        rate = ((double) reviewBinding.review.getRating());
                    menuItem.rate = (rate);
                    menuItemsRef.child("rate").setValue(menuItem.rate);
                    ////////////////////////////////////////////////////////////////////////////////////
                    ////////////////////////////////////////////////////////////////////////////////////
                    Toast.makeText(context, "your review has been successfully sent.", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                }
            });
            dialog.show();
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        });

        // Show bottom sheet
        bottomSheetDialog.show();
    }

    public static void addChip(Context context, FlowLayout chips, String text, int icon) {
        Chip chip = new Chip(context);
        if (icon != -1)
            chip.setChipIconResource(icon);
        chip.setText(text);
        chip.setTextColor(context.getColor(R.color.black));
        chip.setChipBackgroundColor(ColorStateList.valueOf(context.getColor(R.color.white)));
        chip.setCheckable(false);  // make it selectable
        chip.setClickable(false);

        // Convert 4dp to pixels
        int margin = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                4,
                context.getResources().getDisplayMetrics()
        );

        // Create LayoutParams with margins
        ViewGroup.MarginLayoutParams params = new ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(margin, 0, margin, 0); // left, top, right, bottom

        chip.setLayoutParams(params);
        chips.addView(chip);
    }

    public static void sendNotificationWithToken(String token, String title, String message) {
//        FCM_ApiClient.getINSTANCE()
//                .pushNotification(new PushNotification(new PushNotification.NotificationData(
//                        title, message
//                ), token)).enqueue(new Callback<JsonObject>() {
//                    @Override
//                    public void onResponse(@NonNull Call<JsonObject> call, @NonNull Response<JsonObject> response) {
//                        if (response.isSuccessful()) {
//                            Log.w("Success", "" + response.body() + "\n\n" + response.message());
//                        } else {
//                            Log.w("Not Success", "" + response.message() + " , " + response.errorBody().toString() + " , " + response.body());
//                        }
//                    }
//
//                    @Override
//                    public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
//                        Log.w("Error", "" + t.getMessage());
//                    }
//                });
    }


    public static String formatPrice(Double price) {
        if (price == null)
            return "$null";
//        if (price.intValue() == price)
//            return "$" + new DecimalFormat("###,###").format(price.intValue());
        return ("$" + new DecimalFormat("###,###.##").format(price));
    }

    public static   double getDiscountedPrice(double price, double discountPercent) {
        return price - (price * discountPercent / 100);
    }

    public static void showBlockedDialog(Activity activity) {
        View vv = activity.getLayoutInflater().inflate(R.layout.dialog_user_blocked, null);
        AlertDialog dialog = new AlertDialog.Builder(activity).setView(vv).create();
        DialogUserBlockedBinding binding = DialogUserBlockedBinding.bind(vv);
        binding.logout.setOnClickListener(v -> logout(activity));
        dialog.show();
        dialog.setCanceledOnTouchOutside(false);
        dialog.setCancelable(false);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    }

    public static void logout(Context context) {
        View vv = ((Activity) context).getLayoutInflater().inflate(R.layout.dialog_logout, null);
        AlertDialog dialog = new AlertDialog.Builder(context).setView(vv).create();

        vv.findViewById(R.id.cancel).setOnClickListener(v2 -> {
            dialog.dismiss();
        });

        vv.findViewById(R.id.confirm).setOnClickListener(v2 -> {
            FirebaseAuth.getInstance().signOut();
            new Handler().postDelayed(() -> restartApp(((Activity) context)), 1000);
            dialog.dismiss();
        });

        dialog.show();
        dialog.setCanceledOnTouchOutside(false);
        dialog.setCancelable(false);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    }

    public static void previewImage(String src, Context context) {
        View view = ((Activity) context).getLayoutInflater().inflate(R.layout.dialog_show_one_media, null);
        DialogShowOneMediaBinding dialogBinding = DialogShowOneMediaBinding.bind(view);
        AlertDialog dialog = new AlertDialog.Builder(context).setView(view).create();
        dialogBinding.img.setVisibility(VISIBLE);
        Glide.with(context)
                .load(src)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(dialogBinding.img);
        dialog.show();
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    }

    public static void restartApp(Activity activity) {
        Intent restartIntent = activity.getBaseContext()
                .getPackageManager()
                .getLaunchIntentForPackage(activity.getBaseContext().getPackageName());
        assert restartIntent != null;
        restartIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        restartIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        activity.startActivity(restartIntent);
        activity.finish();
    }

    public static void openKeyboard(EditText textInputLayout, Activity activity) {
        textInputLayout.requestFocus();     // editText.requestFocus();
        InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);     // Context.INPUT_METHOD_SERVICE
        assert imm != null;
        imm.showSoftInput(textInputLayout, InputMethodManager.SHOW_IMPLICIT); //    first param -> editText
    }


    public static void closeKeyboard(Activity activity) {
        View view = activity.getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);     // Context.INPUT_METHOD_SERVICE
            assert imm != null;
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    public static int dpToPx(int dp) {
        return (int) (dp * Resources.getSystem().getDisplayMetrics().density);
    }

    public static int pxToDp(int px) {
        return (int) (px / Resources.getSystem().getDisplayMetrics().density);
    }

    public static String[] categories = {
            "Main Dishes",
            "Appetizers",
            "Side Dishes",
            "Soups",
            "Salads",
            "Sandwiches",
            "Pasta",
            "Pizza",
            "Grill & BBQ",
            "Seafood",
            "Chicken Dishes",
            "Meat Dishes",
            "Vegetarian",
            "Vegan",
            "Breakfast",
            "Brunch",
            "Street Food",
            "Desserts",
            "Cakes & Bakery",
            "Sweets",
            "Ice Cream",
            "Drinks",
            "Fresh Juices",
            "Hot Beverages",
            "Cold Beverages",
            "Healthy Meals",
            "Kids Meals",
            "Special Offers",
            "Chef Specials"
    };

    public static String[] cuisines = {
            "Egyptian",
            "Italian",
            "French",
            "American",
            "Mexican",
            "Asian",
            "Chinese",
            "Japanese",
            "Korean",
            "Indian",
            "Thai",
            "Lebanese",
            "Syrian",
            "Turkish",
            "Greek",
            "Spanish",
            "Moroccan",
            "Tunisian",
            "Gulf",
            "African",
            "Seafood",
            "Mediterranean",
            "International"
    };

    public static String[] allergens = {
            "Gluten",
            "Wheat",
            "Milk",
            "Dairy",
            "Eggs",
            "Peanuts",
            "Tree Nuts",
            "Almonds",
            "Walnuts",
            "Cashews",
            "Hazelnuts",
            "Pistachios",
            "Soy",
            "Soybeans",
            "Fish",
            "Shellfish",
            "Shrimp",
            "Crab",
            "Lobster",
            "Sesame",
            "Mustard",
            "Celery",
            "Lupin",
            "Sulphites",
            "Corn",
            "Oats",
            "Barley",
            "Rye"
    };
}