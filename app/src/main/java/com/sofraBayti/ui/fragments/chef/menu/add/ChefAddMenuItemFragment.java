package com.sofraBayti.ui.fragments.chef.menu.add;

import static com.sofraBayti.ui.activities.MainActivity.categories;
import static com.sofraBayti.ui.activities.MainActivity.closeKeyboard;
import static com.sofraBayti.ui.activities.MainActivity.cuisines;
import static com.sofraBayti.ui.activities.MainActivity.openKeyboard;

import android.annotation.SuppressLint;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.gson.Gson;
import com.sofraBayti.R;
import com.sofraBayti.adapters.AddMediaAdapter;
import com.sofraBayti.databinding.FragmentChefAddMenuItemBinding;
import com.sofraBayti.models.RecyclerViewTouchListener;
import com.sofraBayti.pojo.MenuItem;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Random;

public class ChefAddMenuItemFragment extends Fragment {

    FragmentChefAddMenuItemBinding binding;
    FirebaseUser firebaseUser;
    FirebaseDatabase database;
    DatabaseReference menuItemsRef;

    StorageReference menuItemsStorageRef;

    int editPos = -1;
    ArrayList<String> mediaItems = new ArrayList<>();
    AddMediaAdapter mediaAdapter;
    MenuItem editItem;

    ArrayList<String> allergens = new ArrayList<>();
    boolean isSpace = false;


    @SuppressLint("SetTextI18n")
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentChefAddMenuItemBinding.inflate(inflater, container, false);


        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();

        menuItemsRef = database.getReference("MenuItems").child(firebaseUser.getUid());
        menuItemsStorageRef = FirebaseStorage.getInstance().getReference("MenuItems").child(firebaseUser.getUid());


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

        binding.allergens.setOnClickListener(v -> {
            binding.addAllergen.requestFocus();
            openKeyboard(binding.addAllergen, requireActivity());
        });

        binding.addAllergen.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                String s = charSequence.toString();
                if (!s.trim().isEmpty() && s.charAt(s.length() - 1) == ' ')
                    isSpace = true;
            }

            @Override
            public void afterTextChanged(Editable editable) {
                if (isSpace) {
                    String keyword = editable.toString().trim();
                    Log.w("KEY", "" + keyword);
                    allergens.add(keyword);

                    LinearLayout view = (LinearLayout) getLayoutInflater().inflate(R.layout.one_edit_keyword_item, binding.allergens, false);
                    TextView textView = view.findViewById(R.id.keyword);
                    textView.setText(keyword);
                    view.findViewById(R.id.remove_keyword).setOnClickListener(v -> {
                        Log.w("HEEREREE", "" + textView.getText());
                        String title = textView.getText().toString();
                        allergens.remove(title);
                        binding.allergens.removeView(view);
                    });
                    binding.allergens.addView(view, binding.allergens.getChildCount() - 1);
                    isSpace = false;
                    editable.clear();
                }
            }
        });


        Bundle args = getArguments();
        if (args != null) {
            String json = args.getString("item", "");
            if (!json.isEmpty()) {
                editItem = new Gson().fromJson(json, MenuItem.class);

                mediaItems = new ArrayList<>(editItem.photos);
                mediaAdapter.setModels(mediaItems);
                mediaAdapter.notifyDataSetChanged();

                binding.title.getEditText().setText(editItem.name.trim());
                binding.description.getEditText().setText(editItem.description.trim());
                ((AutoCompleteTextView) binding.category.getEditText()).setText(editItem.category.trim(), false);
                ((AutoCompleteTextView) binding.cuisine.getEditText()).setText(editItem.cuisine.trim(), false);
                binding.ingredients.getEditText().setText(editItem.ingredients.trim());
                binding.price.getEditText().setText(String.valueOf(editItem.price));

                allergens.clear();
                allergens.addAll(editItem.allergens);
                for (int i = 0; i < binding.allergens.getChildCount(); i++) {
                    if (binding.allergens.getChildAt(i).getId() != R.id.add_allergen)
                        binding.allergens.removeView(binding.allergens.getChildAt(i));
                }
                for (String keyword : allergens) {
                    LinearLayout view = (LinearLayout) getLayoutInflater().inflate(R.layout.one_edit_keyword_item, binding.allergens, false);
                    TextView textView = view.findViewById(R.id.keyword);
                    textView.setText(keyword);
                    view.findViewById(R.id.remove_keyword).setOnClickListener(v -> {
                        Log.w("HEEREREE", "" + textView.getText());
                        String title = textView.getText().toString();
                        allergens.remove(title);
                        binding.allergens.removeView(view);
                    });
                    binding.allergens.addView(view, binding.allergens.getChildCount() - 1);
                }

                binding.create.setText("Edit");
            }

        }


        binding.create.setOnClickListener(v -> {
            if (mediaItems.isEmpty()) {
                Toast.makeText(requireContext(), "Pick dish photo first", Toast.LENGTH_SHORT).show();
            } else if (binding.title.getEditText().getText().toString().trim().isEmpty()) {
                binding.title.setError(getString(R.string.empty));
                binding.title.requestFocus();
                openKeyboard(binding.title.getEditText(), requireActivity());
            } else if (binding.description.getEditText().getText().toString().trim().isEmpty()) {
                binding.title.setError(null);
                binding.description.setError(getString(R.string.empty));
                binding.description.requestFocus();
                openKeyboard(binding.description.getEditText(), requireActivity());
            } else if (binding.category.getEditText().getText().toString().trim().isEmpty()) {
                binding.title.setError(null);
                binding.description.setError(null);
                binding.category.setError(getResources().getString(R.string.empty));
                binding.category.requestFocus();
                openKeyboard(binding.category.getEditText(), requireActivity());
            } else if (binding.cuisine.getEditText().getText().toString().trim().isEmpty()) {
                binding.title.setError(null);
                binding.description.setError(null);
                binding.category.setError(null);
                binding.cuisine.setError(getResources().getString(R.string.empty));
                binding.cuisine.requestFocus();
                openKeyboard(binding.cuisine.getEditText(), requireActivity());
            } else if (binding.price.getEditText().getText().toString().trim().isEmpty()) {
                binding.title.setError(null);
                binding.description.setError(null);
                binding.category.setError(null);
                binding.cuisine.setError(null);
                binding.price.setError(getResources().getString(R.string.empty));
                binding.price.requestFocus();
                openKeyboard(binding.price.getEditText(), requireActivity());
            } else if (binding.ingredients.getEditText().getText().toString().trim().isEmpty()) {
                binding.title.setError(null);
                binding.description.setError(null);
                binding.category.setError(null);
                binding.cuisine.setError(null);
                binding.price.setError(null);
                binding.ingredients.setError(getResources().getString(R.string.empty));
                binding.ingredients.requestFocus();
                openKeyboard(binding.ingredients.getEditText(), requireActivity());
            } else if (allergens.isEmpty()) {
                binding.title.setError(null);
                binding.description.setError(null);
                binding.category.setError(null);
                binding.cuisine.setError(null);
                binding.price.setError(null);
                binding.addAllergen.setError(getResources().getString(R.string.empty));
                binding.addAllergen.requestFocus();
                openKeyboard(binding.addAllergen, requireActivity());
            } else {
                binding.title.setError(null);
                binding.description.setError(null);
                binding.category.setError(null);
                binding.cuisine.setError(null);
                binding.price.setError(null);
                binding.addAllergen.setError(null);

                closeKeyboard(requireActivity());
                binding.create.setEnabled(false);
                binding.loading.setVisibility(View.VISIBLE);
                id = editItem==null?menuItemsRef.push().getKey():editItem.id;
                uploadDocs();
            }

        });

        initCategoriesAndCuisines();

        return binding.getRoot();
    }

    private void initCategoriesAndCuisines() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                categories
        );
        ((AutoCompleteTextView) binding.category.getEditText()).setAdapter(adapter);



        ArrayAdapter<String> adapter2 = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                cuisines
        );
        ((AutoCompleteTextView) binding.cuisine.getEditText()).setAdapter(adapter2);
    }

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

                if (editItem != null && editItem.photos.contains(mediaItems.get(i))) {
                    media.add(mediaItems.get(i));
                    if (media.size() == mediaItems.size()) {
                        addMenuItem();
                    }
                } else
                    menuItemsStorageRef.child(id).child(rand + "_media").putFile(Uri.parse(mediaItems.get(i))).addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            menuItemsStorageRef.child(id).child(rand + "_media").getDownloadUrl().addOnSuccessListener(uri -> {
                                Log.w("DoCs", ",NO_PDF," + finalI);
                                media.add(uri.toString());
                                if (media.size() == mediaItems.size()) {
                                    addMenuItem();
                                }
                            }).addOnFailureListener(e -> {
                                Toast.makeText(
                                        requireContext(),
                                        "Failed to upload ! Try again." + e.getMessage(),
                                        Toast.LENGTH_LONG
                                ).show();
                                binding.loading.setVisibility(View.GONE);
                                binding.create.setEnabled(true);
                            });
                        }
                    }).addOnProgressListener(snapshot -> {
                        binding.loading.setVisibility(View.VISIBLE);
                        String progress = String.format(Locale.getDefault(), "%.1f", ((100.0 * snapshot.getBytesTransferred()) / snapshot.getTotalByteCount()));
                        binding.create.setText("Media #" + (finalI + 1) + " -> " + progress + "%");
                    }).continueWith(task -> {
                        binding.loading.setVisibility(View.GONE);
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
            addMenuItem();
        }
    }


    @SuppressLint("SetTextI18n")
    private void addMenuItem() {
        binding.create.setText("Creating Menu Item");
        MenuItem item = new MenuItem();
        item.id = id;
        item.chefId = firebaseUser.getUid();
        item.chefName = firebaseUser.getDisplayName();
        item.name = (binding.title.getEditText().getText().toString().trim());
        item.description = (binding.description.getEditText().getText().toString().trim());
        item.category = (binding.category.getEditText().getText().toString().trim());
        item.cuisine = (binding.cuisine.getEditText().getText().toString().trim());
        item.ingredients = (binding.ingredients.getEditText().getText().toString().trim());
        item.price = Double.parseDouble(binding.price.getEditText().getText().toString().trim());
        item.allergens = allergens;
        item.photos = media;
        item.available = true;
        menuItemsRef.child(id).updateChildren(MenuItem.getMap(item));

        //////////////////////////////////////////////////////
        Toast.makeText(
                requireContext(),
                "Uploaded Successfully!",
                Toast.LENGTH_LONG
        ).show();

        binding.loading.setVisibility(View.GONE);
        //TO DO nav to dashboard
        Navigation.findNavController(requireActivity(), R.id.nav_chef_host_fragment).popBackStack();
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


}