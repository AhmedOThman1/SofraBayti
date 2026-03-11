package com.sofraBayti.adapters;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;

import com.sofraBayti.ui.fragments.manager.users.tab.ManagerUsersTabFragment;

public class UsersPagerAdapter extends FragmentPagerAdapter {
    public UsersPagerAdapter(@NonNull FragmentManager fm) {
        super(fm);
    }

    @NonNull
    @Override
    public Fragment getItem(int position) {
        Fragment fragment = null;
        switch (position) {
            case 0:
                fragment = new ManagerUsersTabFragment(0);
                break;
            case 1:
                fragment = new ManagerUsersTabFragment(1);
                break;

        }
        return fragment;
    }

    @Override
    public int getCount() {
        return 2;
    }

    @Nullable
    @Override
    public CharSequence getPageTitle(int position) {
        return (position == 0 ? "Chefs" :"Clients");
    }

}
