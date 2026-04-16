package com.sofraBayti.ui.fragments.chef.payment;

import static android.graphics.Color.BLACK;
import static com.sofraBayti.ui.activities.MainActivity.formatPrice;
import static com.sofraBayti.ui.activities.MainActivity.showMenuItemBottomSheet;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.util.Pair;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.AxisBase;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.interfaces.datasets.IBarDataSet;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;
import com.github.mikephil.charting.utils.Utils;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.sofraBayti.R;
import com.sofraBayti.adapters.PaymentAdapter;
import com.sofraBayti.databinding.FragmentChefPaymentBinding;
import com.sofraBayti.pojo.Chef;
import com.sofraBayti.pojo.ChefInsights;
import com.sofraBayti.pojo.Client;
import com.sofraBayti.pojo.MenuItem;
import com.sofraBayti.pojo.Order;
import com.sofraBayti.pojo.Payment;
import com.sofraBayti.ui.fragments.chef.insights.ChefInsightEngine;
import com.sofraBayti.ui.fragments.chef.main.ChefMainFragment;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ChefPaymentStatisticsFragment extends Fragment {
    FragmentChefPaymentBinding binding;

    FirebaseUser firebaseUser;
    FirebaseDatabase database;
    DatabaseReference paymentsRef, clientsRef, ordersRef, chefsRef, menuItemsRef;

    ArrayList<Payment> payments = new ArrayList<>();
    ArrayList<Payment> tempPayments = new ArrayList<>();

    PaymentAdapter paymentAdapter;


    @SuppressLint("ClickableViewAccessibility")
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        binding = FragmentChefPaymentBinding.inflate(inflater, container, false);

        ChefMainFragment.mainToolbar.setTitle(getString(R.string.dashboard));
        ChefMainFragment.bottomNavigation.setSelectedItemId(R.id.nav_payment);

        firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        database = FirebaseDatabase.getInstance();
        paymentsRef = database.getReference("Payments");
        clientsRef = database.getReference("Clients");
        chefsRef = database.getReference("Chefs").child(firebaseUser.getUid());
        ordersRef = database.getReference("Orders");
        menuItemsRef = database.getReference("MenuItems").child(firebaseUser.getUid());

        binding.mostItemCard.setOnClickListener(v -> {
            if (mostOrderedItem != null)
                showMenuItemBottomSheet(requireContext(), mostOrderedItem);
        });

        paymentAdapter = new PaymentAdapter(requireContext());
        paymentAdapter.setModels(payments);
        binding.notificationsRecycler.setAdapter(paymentAdapter);
        binding.notificationsRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));

        binding.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                payments = new ArrayList<>();
                String query = s.toString().trim().toLowerCase();
                if (query.isEmpty()) {
                    payments = new ArrayList<>();
                    payments.addAll(tempPayments);
                } else
                    for (int i = 0; i < tempPayments.size(); i++) {
                        if (tempPayments.get(i).client.name.toLowerCase().contains(query))
                            payments.add(tempPayments.get(i));
                    }

                binding.noResultDesign.noResultDesign.setVisibility(payments.isEmpty() && !tempPayments.isEmpty() ? View.VISIBLE : View.GONE);

                paymentAdapter.setModels(payments);
                paymentAdapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        });


        binding.lineChart.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_MOVE:
                    binding.scroll.requestDisallowInterceptTouchEvent(true);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    binding.scroll.requestDisallowInterceptTouchEvent(false);
                    break;
            }
            return binding.lineChart.onTouchEvent(event);
        });

        binding.barChart.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_MOVE:
                    binding.scroll.requestDisallowInterceptTouchEvent(true);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    binding.scroll.requestDisallowInterceptTouchEvent(false);
                    break;
            }
            return binding.barChart.onTouchEvent(event);
        });

        getClients();

        return binding.getRoot();
    }


    Map<String, Client> clientItemMap;

    private void getClients() {
        // Read from the database
        clientsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                clientItemMap = new HashMap<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Client item = dataSnapshot.getValue(Client.class);
                    assert item != null;
                    clientItemMap.put(item.id, item);
                }
                getMenuItems();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    Map<String, MenuItem> menuItemMap;

    private void getMenuItems() {
        // Read from the database
        menuItemsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                menuItemMap = new HashMap<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    MenuItem item = dataSnapshot.getValue(MenuItem.class);
                    assert item != null;
                    menuItemMap.put(item.id, item);
                }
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
                assert chef != null;
                getPayments();
                getOrders();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private void getOrders() {
        // Read from the database
        ordersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Order> orders = new ArrayList<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Order order = dataSnapshot.getValue(Order.class);
                    if (order != null && order.chefId.equals(firebaseUser.getUid())) {
                        orders.add(order);
                    }
                }

                ChefInsights insights = ChefInsightEngine.generateInsights(orders);

                displayInsights(insights);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    MenuItem mostOrderedItem;

    private void displayInsights(ChefInsights insights) {

        mostOrderedItem = menuItemMap.get(insights.mostOrderedItemId);
        if (mostOrderedItem != null)
            binding.mostItemName.setText(mostOrderedItem.name);
        else
            binding.mostItemName.setText("No Item yet");
        binding.bestCategory.setText(insights.bestCategory);

        binding.avgOrder.setText(
                formatPrice(insights.averageOrderValue)
        );

        binding.peakTime.setText(insights.peakTime);
    }

    double totalIncome = 0, thisMonthIncome = 0;
    Map<Long, Double> doubleMap = new HashMap<>();
    ArrayList<Long> dates = new ArrayList<>();
    ArrayList<Entry> entries = new ArrayList<>();
    ArrayList<BarEntry> barEntries = new ArrayList<>();

    private void getPayments() {
        // Read from the database
        paymentsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                payments = new ArrayList<>();
                tempPayments = new ArrayList<>();
                entries = new ArrayList<>();
                barEntries = new ArrayList<>();
                dates = new ArrayList<>();
                doubleMap = new HashMap<>();

                totalIncome = 0;
                thisMonthIncome = 0;
                Calendar today = Calendar.getInstance();

                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Payment item = dataSnapshot.getValue(Payment.class);
                    assert item != null;
                    if (item.ignore != null && item.ignore) continue;
                    if (!item.chefId.equals(firebaseUser.getUid())) continue;
                    item.chef = chef;
                    item.client = clientItemMap.get(item.clientId);
                    tempPayments.add(item);
                }

                tempPayments.sort(Comparator.comparing(p -> p.date));


                for (Payment item : tempPayments) {

                    totalIncome += (item.totalPrice - item.moneyThatManagerEarned);

                    Calendar calendar = Calendar.getInstance();
                    calendar.setTimeInMillis(item.date);
                    calendar.set(Calendar.HOUR_OF_DAY, 0);
                    calendar.set(Calendar.MINUTE, 0);
                    calendar.set(Calendar.SECOND, 0);
                    calendar.set(Calendar.MILLISECOND, 0);


                    doubleMap.putIfAbsent(calendar.getTimeInMillis(), 0.0);
                    doubleMap.put(calendar.getTimeInMillis(), doubleMap.get(calendar.getTimeInMillis()) + (item.totalPrice - item.moneyThatManagerEarned));

                    if (calendar.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                            calendar.get(Calendar.MONTH) == today.get(Calendar.MONTH)) {
                        thisMonthIncome += (item.totalPrice - item.moneyThatManagerEarned);
                    }


                }


                binding.thisMonthIncome.setText(formatPrice(thisMonthIncome));
                binding.totalIncome.setText(formatPrice(totalIncome));


                ArrayList<Pair<Long, Double>> pairs = new ArrayList<>();
                for (Map.Entry<Long, Double> entry : doubleMap.entrySet()) {
                    pairs.add(new Pair<>(entry.getKey(), entry.getValue()));
                }

                pairs.sort(Comparator.comparing(p -> p.first));

                for (Pair<Long, Double> pair : pairs) {
                    dates.add(pair.first);
                    entries.add(new BarEntry(dates.size() - 1, pair.second.floatValue()));
                    barEntries.add(new BarEntry(dates.size() - 1, pair.second.floatValue()));
                }


                if (!entries.isEmpty() && entries.size() > 1) {
                    binding.barChart.setVisibility(View.GONE);
                    binding.lineChart.setVisibility(View.VISIBLE);
                    setupChart(binding.lineChart, entries);
                } else if (entries.size() == 1) {
                    binding.barChart.setVisibility(View.VISIBLE);
                    binding.lineChart.setVisibility(View.GONE);
                    setupChart(binding.barChart, barEntries);
                }

                Collections.reverse(tempPayments);
                payments.addAll(tempPayments);
                paymentAdapter.setModels(payments);
                paymentAdapter.notifyDataSetChanged();
                binding.search.setVisibility(payments.isEmpty() ? View.INVISIBLE : View.VISIBLE);
                binding.emptyStates.setVisibility(payments.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    private void setupChart(LineChart chart, ArrayList<Entry> chartList) {
        chart.setBackgroundColor(Color.TRANSPARENT);
        chart.getDescription().setEnabled(false);
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);


        /////////////////
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM_INSIDE);
        xAxis.setDrawAxisLine(true);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);

//        xAxis.setCenterAxisLabels(true);
//        xAxis.setGranularityEnabled(true);
//        xAxis.setAvoidFirstLastClipping(true);
        xAxis.setLabelCount(chartList.size());
        xAxis.setTextColor(BLACK);
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getAxisLabel(float value, AxisBase axis) {

                Log.w("VAL", "" + value);
                int index = ((int) value);
                if (index >= 0 && index < dates.size())
                    return new SimpleDateFormat("d MMM", Locale.getDefault()).format(new Date(dates.get(index)));
                else return "";
            }
        });


        YAxis yAxis = chart.getAxisLeft();
        yAxis.setPosition(YAxis.YAxisLabelPosition.OUTSIDE_CHART);
        yAxis.setTextColor(BLACK);
        yAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getAxisLabel(float value, AxisBase axis) {
                return new DecimalFormat("$#,###.##")
                        .format(value);
            }

            @Override
            public String getBarLabel(BarEntry barEntry) {
                return new DecimalFormat("$#,###.##")
                        .format(barEntry.getY());
            }

            @Override
            public String getFormattedValue(float value) {
                return new DecimalFormat("$#,###.##")
                        .format(value);
            }
        });

        chart.getAxisRight().setEnabled(false);

        chart.animateXY(2000, 1500);
        /////////

        chart.getLegend().setTextColor(BLACK);
        chart.getDescription().setTextColor(BLACK);

        LineDataSet set1;
        if (chart.getData() != null &&
                chart.getData().getDataSetCount() > 0) {
            set1 = (LineDataSet) chart.getData().getDataSetByIndex(0);
            set1.setValues(chartList);
            set1.notifyDataSetChanged();
            chart.getLineData().notifyDataChanged();
            chart.getData().notifyDataChanged();
            chart.notifyDataSetChanged();
        } else {
            // create a dataset and give it a type
            set1 = new LineDataSet(chartList, "Total payments");
            set1.setValueTextColor(BLACK);
            set1.setDrawIcons(false);
            //////////////////////////////////////////////////////////////////////////////////////
            //////////////////////////////////////////////////////////////////////////////////////
            //////////////////////////////////////////////////////////////////////////////////////
            //////////////////////////////////////////////////////////////////////////////////////
            //////////////////////////////////////////////////////////////////////////////////////
            //////////////////////////////////////////////////////////////////////////////////////

            // draw dashed line
//            set1.enableDashedLine(10f, 5f, 0f);

            // black lines and points
            set1.setColor(requireContext().getResources().getColor(R.color.colorPrimary));
            set1.setCircleColor(requireContext().getResources().getColor(R.color.colorPrimary));

            // line thickness and point size
            set1.setLineWidth(1f);
            set1.setCircleRadius(1f);

            // draw points as solid circles
            set1.setDrawCircleHole(false);

            // customize legend entry
            set1.setFormLineWidth(1f);
//            set1.setFormLineDashEffect(new DashPathEffect(new float[]{10f, 5f}, 0f));
            set1.setFormSize(15.f);

            // text size of values
            set1.setValueTextSize(9f);

            // draw selection line as dashed
//            set1.enableDashedHighlightLine(10f, 5f, 0f);

            // set the filled area
            set1.setDrawFilled(true);
            // set color of filled area
            if (Utils.getSDKInt() >= 18) {
                // drawables only supported on api level 18 and above
                Drawable drawable = ContextCompat.getDrawable(requireContext(), android.R.color.transparent);
                set1.setFillDrawable(drawable);
            } else {
                set1.setFillColor(requireActivity().getResources().getColor(R.color.shimmer));
            }


            set1.setMode(LineDataSet.Mode.CUBIC_BEZIER);

            ArrayList<ILineDataSet> dataSets = new ArrayList<>();
            dataSets.add(set1); // add the data sets


            // create a data object with the data sets
            LineData data = new LineData(dataSets);
            // set data
            data.setValueTextSize(10f);
            data.setValueTextColor(BLACK);
            xAxis.setAxisMinimum(data.getXMin() - .5f);
            xAxis.setAxisMaximum(data.getXMax() + .5f);
            data.setValueFormatter(new ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    return new DecimalFormat("$#,###.##")
                            .format(value);
                }
            });
            chart.setData(data);
            //////////////////////////////////////////////////////////////////////////////////////
            //////////////////////////////////////////////////////////////////////////////////////
            //////////////////////////////////////////////////////////////////////////////////////
            //////////////////////////////////////////////////////////////////////////////////////
            //////////////////////////////////////////////////////////////////////////////////////
            //////////////////////////////////////////////////////////////////////////////////////

        }
    }

    private void setupChart(BarChart chart, ArrayList<BarEntry> chartList) {
        chart.setBackgroundColor(Color.TRANSPARENT);
        chart.getDescription().setEnabled(false);
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);


        /////////////////
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM_INSIDE);
        xAxis.setDrawAxisLine(true);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);

//        xAxis.setCenterAxisLabels(true);
//        xAxis.setGranularityEnabled(true);
//        xAxis.setAvoidFirstLastClipping(true);
        xAxis.setLabelCount(chartList.size());
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getAxisLabel(float value, AxisBase axis) {

                Log.w("VAL", "" + value);
                int index = ((int) value);
                if (index >= 0 && index < dates.size())
                    return new SimpleDateFormat("d MMM", Locale.getDefault()).format(new Date(dates.get(index)));
                else return "";
            }
        });


        YAxis yAxis = chart.getAxisLeft();
        yAxis.setPosition(YAxis.YAxisLabelPosition.OUTSIDE_CHART);
        yAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getAxisLabel(float value, AxisBase axis) {
                return new DecimalFormat("$#,###.##")
                        .format(value);
            }

            @Override
            public String getBarLabel(BarEntry barEntry) {
                return new DecimalFormat("$#,###.##")
                        .format(barEntry.getY());
            }

            @Override
            public String getFormattedValue(float value) {
                return new DecimalFormat("$#,###.##")
                        .format(value);
            }
        });

        chart.getAxisRight().setEnabled(false);

        chart.animateY(1500);
        /////////

        BarDataSet set1;
        if (chart.getData() != null &&
                chart.getData().getDataSetCount() > 0) {
            set1 = (BarDataSet) chart.getData().getDataSetByIndex(0);
            set1.setValues(chartList);
            set1.notifyDataSetChanged();
            chart.getBarData().notifyDataChanged();
            chart.getData().notifyDataChanged();
            chart.notifyDataSetChanged();
        } else {
            // create a dataset and give it a type
            set1 = new BarDataSet(chartList, "Total sales");

            set1.setDrawIcons(false);

            // draw dashed line
//            set1.enableDashedLine(10f, 5f, 0f);

            // black lines and points
            set1.setColor(requireContext().getResources().getColor(R.color.colorPrimary));

            ArrayList<IBarDataSet> dataSets = new ArrayList<>();
            dataSets.add(set1); // add the data sets

            // create a data object with the data sets
            BarData data = new BarData(dataSets);
            data.setValueTextSize(10f);
            data.setBarWidth(0.5f);
            xAxis.setAxisMinimum(data.getXMin() - .5f);
            xAxis.setAxisMaximum(data.getXMax() + .5f);
            data.setValueFormatter(new ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    return new DecimalFormat("$#,###.##")
                            .format(value);
                }
            });
            // set data
            chart.setData(data);
        }
    }

    /// /////////////////////////////////////////////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////
    /// /////////////////////////////////////////////////////////////////////////////////////////////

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
                else
                    Navigation.findNavController(requireActivity(), R.id.nav_chef_host_fragment).popBackStack();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(this, callback);
    }
}
