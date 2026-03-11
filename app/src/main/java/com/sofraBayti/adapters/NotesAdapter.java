package com.sofraBayti.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.sofraBayti.R;
import com.sofraBayti.databinding.OneNoteItemBinding;
import com.sofraBayti.pojo.Note;

import java.util.List;

public class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.NoteViewHolder> {

    private List<Note> notes;

    public NotesAdapter(List<Note> notes) {
        this.notes = notes;
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.one_note_item, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        holder.binding.commentBody.setText(notes.get(position).note);
        holder.binding.userName.setText(notes.get(position).user.name);
        Glide.with(holder.itemView.getContext())
                .load(notes.get(position).user.photo)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(holder.binding.commentUserImage);
    }

    @Override
    public int getItemCount() {
        return notes.size();
    }

    static class NoteViewHolder extends RecyclerView.ViewHolder {
        OneNoteItemBinding binding;

        public NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            binding = OneNoteItemBinding.bind(itemView);
        }
    }
}