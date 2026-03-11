package com.sofraBayti.ui.fragments.auth;

import static com.sofraBayti.ui.activities.MainActivity.closeKeyboard;
import static com.sofraBayti.ui.activities.MainActivity.openKeyboard;
import static com.sofraBayti.ui.activities.MainActivity.showBlockedDialog;

import android.os.Bundle;
import android.transition.TransitionInflater;
import android.util.Log;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.sofraBayti.R;
import com.sofraBayti.databinding.FragmentLoginBinding;
import com.sofraBayti.pojo.Chef;
import com.sofraBayti.pojo.Client;
import com.sofraBayti.ui.fragments.LauncherFragment;


public class LoginFragment extends Fragment {


    private FragmentLoginBinding binding;
    private FirebaseAuth mAuth;
    private DatabaseReference clientsRef, chefsRef;
    private FirebaseUser firebaseUser;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        initializeFirebase();

        setupLoginButton();
        setupAccountCreationButton();

        return binding.getRoot();
    }

    private void initializeFirebase() {
        mAuth = FirebaseAuth.getInstance();
        FirebaseDatabase database = FirebaseDatabase.getInstance();
        clientsRef = database.getReference("Clients");
        chefsRef = database.getReference("Chefs");
    }

    private void setupLoginButton() {
        binding.login.setOnClickListener(v -> {
            if (isEmailFieldEmpty() || !isEmailValid() || isPasswordFieldEmpty()) {
                return;
            }

            clearErrors();
            disableLoginButton();
            login(binding.email.getEditText().getText().toString(),
                    binding.password.getEditText().getText().toString());
        });
    }

    private boolean isEmailFieldEmpty() {
        String email = binding.email.getEditText().getText().toString().trim();
        if (email.isEmpty()) {
            binding.email.setError(getResources().getString(R.string.empty));
            binding.email.requestFocus();
            openKeyboard(binding.email.getEditText(), requireActivity());
            return true;
        }
        return false;
    }

    private boolean isEmailValid() {
        String email = binding.email.getEditText().getText().toString().trim();
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.email.setError(getResources().getString(R.string.email_not_valid));
            binding.email.requestFocus();
            openKeyboard(binding.email.getEditText(), requireActivity());
            return false;
        }
        return true;
    }

    private boolean isPasswordFieldEmpty() {
        String password = binding.password.getEditText().getText().toString().trim();
        if (password.isEmpty()) {
            binding.email.setError(null);
            binding.password.setError(getResources().getString(R.string.empty));
            binding.password.requestFocus();
            openKeyboard(binding.password.getEditText(), requireActivity());
            return true;
        }
        return false;
    }

    private void clearErrors() {
        binding.email.setError(null);
        binding.password.setError(null);
    }

    private void disableLoginButton() {
        binding.loading.setVisibility(View.VISIBLE);
        binding.login.setEnabled(false);
    }

    private void login(String email, String password) {
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(requireActivity(), task -> {
                    if (task.isSuccessful()) {
                        closeKeyboard(requireActivity());
                        firebaseUser = mAuth.getCurrentUser();
                        if (firebaseUser != null && firebaseUser.getEmail() != null &&
                                firebaseUser.getEmail().contains("@manager."))
                            handleManagerLogin();
                        else
                            getChef();
                    } else {
                        handleLoginFailure(task);
                    }
                });
    }

    private void handleLoginFailure(Task<AuthResult> task) {
        binding.loading.setVisibility(View.GONE);
        binding.login.setEnabled(true);
        Log.w("Login", "signInWithEmail:failure", task.getException());
        Toast.makeText(requireContext(), "Email or password is incorrect.", Toast.LENGTH_SHORT).show();
    }

    private void setupAccountCreationButton() {
        binding.donTHaveAnAccount.setOnClickListener(v -> showAccountCreationMenu(v));
    }

    private void showAccountCreationMenu(View view) {
        PopupMenu popupMenu = new PopupMenu(requireContext(), view);
        popupMenu.getMenu().add(R.string.chef_sign_up);
        popupMenu.getMenu().add(R.string.client_sign_up);
        popupMenu.setOnMenuItemClickListener(menuItem -> {
            handleAccountCreationMenuItem(menuItem);
            return false;
        });
        popupMenu.show();
    }

    private void handleAccountCreationMenuItem(MenuItem menuItem) {
        if (menuItem.getTitle().equals(getString(R.string.chef_sign_up)))
            navigateToChefSignUp();
        else if (menuItem.getTitle().equals(getString(R.string.client_sign_up)))
            navigateToClientSignUp();
    }

    private void navigateToChefSignUp() {
        Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                .navigate(R.id.action_loginFragment_to_chefSignUpFragment);
    }


    private void navigateToClientSignUp() {
        Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                .navigate(R.id.action_loginFragment_to_clientSignUpFragment);
    }


    private void getChef() {
        // Read from the database
        chefsRef.child(firebaseUser.getUid()).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                Chef chef = snapshot.getValue(Chef.class);
                if (chef == null) {
                    getClient();
                } else if (chef.storefront == null) {
                    //TO DO BLOCKED
                    Toast.makeText(requireContext(), "Add your storefront data first!", Toast.LENGTH_SHORT).show();
                    navigateToChefCreateStorefrontFragment();
                } else if (chef.managerAcceptance == null) {
                    navigateToChefWaitingFragment();
                } else if (chef.accountBanned != null) {
                    showBlockedDialog(requireActivity());
                } else {
                    handleChefLogin();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private void handleManagerLogin() {
        LauncherFragment.type = "Manager";
        navigateToManagerMainFragment();
    }

    private void navigateToChefCreateStorefrontFragment() {
        LauncherFragment.type = "Chef";
        Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                .navigate(R.id.action_loginFragment_to_chefCreateStorefrontFragment);
    }

    private void navigateToChefWaitingFragment() {
        LauncherFragment.type = "Chef";
        Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                .navigate(R.id.action_loginFragment_to_chefWaitingFragment);
    }

    private void navigateToManagerMainFragment() {
        Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                .navigate(R.id.action_loginFragment_to_managerMainFragment);
    }

    private void handleChefLogin() {
        LauncherFragment.type = "Chef";
        navigateToChefMainFragment();
    }


    private void getClient() {
        // Read from the database
        clientsRef.child(firebaseUser.getUid()).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                Client client = snapshot.getValue(Client.class);
                if (client == null) {
                    handleFailedAccountData();
                } else if (client.accountBanned != null) {
                    showBlockedDialog(requireActivity());
                } else {
                    handleClientLogin();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }


    private void handleFailedAccountData() {
        Toast.makeText(requireContext(), "Failed to get the account data!", Toast.LENGTH_SHORT).show();
    }

    private void handleClientLogin() {
        LauncherFragment.type = "Client";
        navigateToClientMainFragment();
    }

    private void navigateToChefMainFragment() {//TO DO
        Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                .navigate(R.id.action_loginFragment_to_chefMainFragment);
    }

    private void navigateToClientMainFragment() {//TO DO
        Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                .navigate(R.id.action_loginFragment_to_clientMainFragment);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setSharedElementEnterTransition(TransitionInflater.from(requireContext()).inflateTransition(android.R.transition.move));
    }

}
