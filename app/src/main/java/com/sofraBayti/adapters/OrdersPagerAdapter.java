package com.sofraBayti.adapters;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;

import com.sofraBayti.ui.fragments.common.orders.tab.ShowOrdersTabFragment;

public class OrdersPagerAdapter extends FragmentPagerAdapter {
    public OrdersPagerAdapter(@NonNull FragmentManager fm) {
        super(fm);
    }

    @NonNull
    @Override
    public Fragment getItem(int position) {
        Fragment fragment = null;
        switch (position) {
            case 0:
                fragment = new ShowOrdersTabFragment(0);
                break;
            case 1:
                fragment = new ShowOrdersTabFragment(1);
                break;
            case 2:
                fragment = new ShowOrdersTabFragment(2);
                break;

        }
        return fragment;
    }

    @Override
    public int getCount() {
        return 3;
    }

    @Nullable
    @Override
    public CharSequence getPageTitle(int position) {
        return (position == 0 ? "Pending" :
                position == 1 ? "Current" :
                "Done");
    }

}
