package com.sofraBayti.ui.fragments.manager.users.tab;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.sofraBayti.R;
import com.sofraBayti.adapters.UsersAdapter;
import com.sofraBayti.databinding.FragmentManagerUsersTabBinding;
import com.sofraBayti.models.RecyclerViewTouchListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.sofraBayti.pojo.Client;
import com.sofraBayti.pojo.Chef;
import com.sofraBayti.ui.fragments.manager.main.ManagerMainFragment;

import java.util.ArrayList;

public class ManagerUsersTabFragment extends Fragment {

    FragmentManagerUsersTabBinding binding;
    FirebaseDatabase database;
    DatabaseReference clientsRef, chefsRef;
    ArrayList<Chef> userItems = new ArrayList<>();
    ArrayList<Chef> tempUserItems = new ArrayList<>();
    UsersAdapter usersAdapter;

    int type;

    public ManagerUsersTabFragment(int type) {
        this.type = type;
    }

    public ManagerUsersTabFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentManagerUsersTabBinding.inflate(inflater, container, false);

        database = FirebaseDatabase.getInstance();
        chefsRef = database.getReference("Chefs");
        clientsRef = database.getReference("Clients");

        usersAdapter = new UsersAdapter(requireContext());
        usersAdapter.setModels(userItems);
        binding.usersRecycler.setAdapter(usersAdapter);

        binding.usersRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.usersRecycler.addOnItemTouchListener(new RecyclerViewTouchListener(requireContext(), binding.usersRecycler, new RecyclerViewTouchListener.RecyclerViewClickListener() {
            @Override
            public void onClick(View view, int position) {

            }

            @Override
            public void onLongClick(View view, int position) {
                PopupMenu popupMenu = new PopupMenu(requireContext(), view);
                if (tempUserItems.get(position).accountBanned == null)
                    popupMenu.getMenu().add("Block");
                else
                    popupMenu.getMenu().add("Unblock");

                popupMenu.setOnMenuItemClickListener(item -> {
                    if (item.getTitle().equals("Block")) {
                        new AlertDialog.Builder(requireContext())
                                .setTitle("Block " + (type == 0 ? "Chef" : "Client"))
                                .setMessage("Are you sure you want to block this " + (type == 0 ? "chef" : "client") + "?")
                                .setPositiveButton("Block", (dialog1, which) -> {
                                    tempUserItems.get(position).accountBanned = (true);
                                    (type == 0 ? chefsRef : clientsRef)
                                            .child(tempUserItems.get(position).id)
                                            .child("accountBanned").setValue(true);
                                    Toast.makeText(requireContext(), "Blocked successfully!", Toast.LENGTH_SHORT).show();
                                }).setNegativeButton("Cancel", null).show();
                    } else if (item.getTitle().equals("Unblock")) {
                        new AlertDialog.Builder(requireContext())
                                .setTitle("Unblock " + (type == 0 ? "Chef" : "Client"))
                                .setMessage("Are you sure you want to unblock this " + (type == 0 ? "chef" : "client") + "?")
                                .setPositiveButton("Unblock", (dialog1, which) -> {
                                    tempUserItems.get(position).accountBanned = (null);
                                    (type == 0 ? chefsRef : clientsRef)
                                            .child(tempUserItems.get(position).id)
                                            .child("accountBanned").setValue(null);
                                    Toast.makeText(requireContext(), "Unblocked successfully!", Toast.LENGTH_SHORT).show();
                                }).setNegativeButton("Cancel", null).show();
                    }
                    return true;
                });
                popupMenu.show();
            }
        }));


        binding.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tempUserItems = new ArrayList<>();
                String query = s.toString().trim().toLowerCase();
                if (query.isEmpty()) {
                    tempUserItems = new ArrayList<>();
                    tempUserItems.addAll(userItems);
                } else for (int i = 0; i < userItems.size(); i++) {
                    if (userItems.get(i).name.toLowerCase().contains(query) ||
                            userItems.get(i).phone.toLowerCase().contains(query))
                        tempUserItems.add(userItems.get(i));
                }


                binding.noResultDesign.noResultDesign.setVisibility(tempUserItems.isEmpty() && !userItems.isEmpty() ? View.VISIBLE : View.GONE);

                usersAdapter.setModels(tempUserItems);
                usersAdapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        });

        if (type == 0)
            getChefs();
        else
            getClients();

        binding.registrationRequestsCard.setOnClickListener(v ->
                Navigation.findNavController(requireActivity(), R.id.nav_manager_host_fragment)
                        .navigate(R.id.managerRegistrationRequestsFragment));

        return binding.getRoot();
    }


    private void getChefs() {
        // Read from the database
        chefsRef.addValueEventListener(new ValueEventListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                userItems = new ArrayList<>();
                tempUserItems = new ArrayList<>();
                int requests = 0;
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Chef item = dataSnapshot.getValue(Chef.class);
                    assert item != null;
                    if (item.managerAcceptance!=null&&item.managerAcceptance == true)
                        userItems.add(item);
                    else if (item.managerAcceptance == null && item.storefront != null)
                        requests++;
                }
                tempUserItems.addAll(userItems);
                binding.emptyStates.setVisibility(tempUserItems.isEmpty() ? View.VISIBLE : View.GONE);
                binding.emptyStatesTitle.setText(R.string.there_are_no_chefs_here_yet);
                binding.search.setVisibility(tempUserItems.isEmpty() ? View.GONE : View.VISIBLE);
                binding.registrationRequestsCard.setVisibility(requests == 0 ? View.GONE : View.VISIBLE);
                binding.registrationRequests.setText("There are " + requests + " new registration request" + (requests > 1 ? "s" : "") + ".");

                if (requests > 0) {
                    ManagerMainFragment.bottomNavigation.getOrCreateBadge(R.id.nav_requests)
                            .setNumber(requests);
                    ManagerMainFragment.bottomNavigation.getOrCreateBadge(R.id.nav_requests)
                            .setMaxCharacterCount(2);
                } else
                    ManagerMainFragment.bottomNavigation.removeBadge(R.id.nav_requests);

                usersAdapter.setModels(tempUserItems);
                usersAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private void getClients() {
        // Read from the database
        clientsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                userItems = new ArrayList<>();
                tempUserItems = new ArrayList<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Chef item = dataSnapshot.getValue(Chef.class);
                    assert item != null;
                    userItems.add(item);
                }
                tempUserItems.addAll(userItems);
                binding.emptyStates.setVisibility(tempUserItems.isEmpty() ? View.VISIBLE : View.GONE);
                binding.emptyStatesTitle.setText(R.string.there_are_no_clients_here_yet);
                binding.search.setVisibility(tempUserItems.isEmpty() ? View.GONE : View.VISIBLE);
                usersAdapter.setModels(tempUserItems);
                usersAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }


    @SuppressLint("SetTextI18n")
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // This callback will only be called when MyFragment is at least Started.
        OnBackPressedCallback callback = new OnBackPressedCallback(true /* enabled by default */) {
            @Override
            public void handleOnBackPressed() {
                // Handle the back button event
                if (!binding.search.getText().toString().trim().isEmpty())
                    binding.search.setText("");
                else if (type == 0)
                    requireActivity().finish();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(this, callback);
    }
}