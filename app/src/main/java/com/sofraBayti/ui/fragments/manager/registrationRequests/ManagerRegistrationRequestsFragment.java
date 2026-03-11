package com.sofraBayti.ui.fragments.manager.registrationRequests;

import static com.sofraBayti.ui.fragments.manager.main.ManagerMainFragment.mainToolbar;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.sofraBayti.R;
import com.sofraBayti.adapters.RegistrationsAdapter;
import com.sofraBayti.models.RecyclerViewTouchListener;
import com.sofraBayti.ui.fragments.manager.main.ManagerMainFragment;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.gson.Gson;
import com.sofraBayti.pojo.Chef;

import java.util.ArrayList;

public class ManagerRegistrationRequestsFragment extends Fragment {

    View view;
    FirebaseDatabase database;
    DatabaseReference chefsRef;
    ArrayList<Chef> requestsItems = new ArrayList<>();
    ArrayList<Chef> tempRequestsItems = new ArrayList<>();
    RegistrationsAdapter registrationAdapter;

    EditText search;

    public ManagerRegistrationRequestsFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        view = inflater.inflate(R.layout.fragment_manager_registration_requests, container, false);

        mainToolbar.setTitle("Registration Requests");
        ManagerMainFragment.bottomNavigation.setSelectedItemId(R.id.nav_requests);

        database = FirebaseDatabase.getInstance();
        chefsRef = database.getReference("Chefs");
        RecyclerView registration_requests_recycler = view.findViewById(R.id.registration_requests_recycler);
        search = view.findViewById(R.id.search);

        registrationAdapter = new RegistrationsAdapter(requireContext());
        registrationAdapter.setModels(requestsItems);
        registration_requests_recycler.setAdapter(registrationAdapter);
        registration_requests_recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        registration_requests_recycler.addOnItemTouchListener(new RecyclerViewTouchListener(requireContext(), registration_requests_recycler, new RecyclerViewTouchListener.RecyclerViewClickListener() {
            @Override
            public void onClick(View view, int position) {
                Bundle bundle = new Bundle();
                bundle.putString("item", new Gson().toJson(tempRequestsItems.get(position)));//TO DO
                Navigation.findNavController(requireActivity(), R.id.nav_manager_host_fragment)
                        .navigate(R.id.action_managerRegistrationRequestsFragment_to_managerOnePendingRequestFragment, bundle);
            }

            @Override
            public void onLongClick(View view, int position) {

            }
        }));


        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tempRequestsItems = new ArrayList<>();
                String query = s.toString().trim().toLowerCase();
                if (query.isEmpty()) {
                    tempRequestsItems = new ArrayList<>();
                    tempRequestsItems.addAll(requestsItems);
                } else for (int i = 0; i < requestsItems.size(); i++) {
                    if (requestsItems.get(i).name.toLowerCase().contains(query) ||
                            requestsItems.get(i).phone.toLowerCase().contains(query))
                        tempRequestsItems.add(requestsItems.get(i));
                }


                view.findViewById(R.id.no_result_design).setVisibility(tempRequestsItems.isEmpty() && !requestsItems.isEmpty() ? View.VISIBLE : View.GONE);

                registrationAdapter.setModels(tempRequestsItems);
                registrationAdapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        });

        getChefs();

        return view;
    }


    private void getChefs() {
        // Read from the database
        chefsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                requestsItems = new ArrayList<>();
                tempRequestsItems = new ArrayList<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Chef item = dataSnapshot.getValue(Chef.class);
                    assert item != null;
                    if (item.managerAcceptance == null && item.storefront!=null)
                        requestsItems.add(item);
                }
                tempRequestsItems.addAll(requestsItems);
                view.findViewById(R.id.empty_states).setVisibility(tempRequestsItems.isEmpty() ? View.VISIBLE : View.GONE);
                search.setVisibility(tempRequestsItems.isEmpty() ? View.GONE : View.VISIBLE);
                registrationAdapter.setModels(tempRequestsItems);
                registrationAdapter.notifyDataSetChanged();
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
                if (!search.getText().toString().trim().isEmpty())
                    search.setText("");
                else
                    Navigation.findNavController(requireActivity(), R.id.nav_manager_host_fragment).popBackStack();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(this, callback);

    }
}