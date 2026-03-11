package com.sofraBayti.adapters;

import static com.sofraBayti.ui.fragments.LauncherFragment.type;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.sofraBayti.R;
import com.sofraBayti.databinding.OneFoodItemBinding;
import com.sofraBayti.pojo.CartItem;
import com.sofraBayti.pojo.Note;
import com.sofraBayti.pojo.Order;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class OrderItemsAdapter extends RecyclerView.Adapter<OrderItemsAdapter.ItemViewHolder> {

    final Context context;
    private List<CartItem> items;
    Order order;
    public OrderItemsAdapter(Context context,Order order) {
        this.context = context;
        this.order = order;
    }

    public void setItems(List<CartItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.one_food_item, parent, false);
        return new ItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
        CartItem item = items.get(position);

        holder.binding.productName.setText(item.name);
        holder.binding.productQuantity.setText( item.quantity + "x");

        Glide.with(context)
                .load(item.imageUrl)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(holder.binding.productImage);

        holder.binding.checkDone.setEnabled(type.equals("Chef"));
        holder.binding.checkDone.setChecked(item.done);
        holder.binding.checkDone.setOnClickListener(v -> {
            if (type.equals("Chef")) {
                item.done = !item.done;
                DatabaseReference orderRef = FirebaseDatabase.getInstance().getReference("Orders").child(order.id);
                orderRef.child("items").child(item.menuItemId).child("done").setValue(item.done);
                notifyItemChanged(position);
            }
        });

        // nested notes recycler
            if (item.notes != null && !item.notes.isEmpty()) {
                holder.binding.notesRecycler.setVisibility(View.VISIBLE);
                holder.binding.notesRecycler.setLayoutManager(new LinearLayoutManager(holder.itemView.getContext()));
                ArrayList<Note> notes = new ArrayList<>(item.notes.values());
                notes.sort(Comparator.comparingLong(o -> o.createdAt));
                NotesAdapter notesAdapter = new NotesAdapter(notes);
                holder.binding.notesRecycler.setAdapter(notesAdapter);
            } else {
                holder.binding.notesRecycler.setVisibility(View.GONE);
            }


        // add note click
        holder.binding.addNote.setOnClickListener(v -> {
            // TO DO: open dialog to add note
            Context context = holder.itemView.getContext();

            EditText input = new EditText(context);
            input.setHint("Write note...");
            input.setMinLines(2);
            input.setMaxLines(4);
            input.setPadding(40,30,40,30);

            new MaterialAlertDialogBuilder(context)
                    .setTitle("Add note to \"" + item.name + "\"")
                    .setView(input)
                    .setPositiveButton("Add", (dialog, which) -> {

                        String text = input.getText().toString().trim();
                        if(text.isEmpty()) return;

                       FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
                        DatabaseReference orderRef =
                                FirebaseDatabase.getInstance()
                                        .getReference("Orders")
                                        .child(order.id);

                        Note note = new Note();
                        note.id = orderRef.push().getKey();
                        note.userId = firebaseUser.getUid();
                        note.orderId = order.id;
                        note.note = text;
                        note.createdAt = System.currentTimeMillis();
                        note.user = type.equals("Chef") ? order.chef : order.client;


                        orderRef.child("items")
                                .child(item.menuItemId)
                                .child("notes")
                                .child(note.id)
                                .setValue(note);

                        item.notes.put(note.id, note);
                        notifyItemChanged(position);
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ItemViewHolder extends RecyclerView.ViewHolder {
        OneFoodItemBinding binding;

        public ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            binding = OneFoodItemBinding.bind(itemView);
        }
    }
}