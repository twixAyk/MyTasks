package com.example.sm.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sm.R;

import java.util.ArrayList;
import java.util.List;

public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {

    public interface Listener {
        void onOpen(String note);
        void onSaveEdit(String oldText, String newText);
        void onDelete(String note);
        void onValidationError();
    }

    private final Listener listener;
    private final List<String> notes = new ArrayList<>();
    private int editingPosition = RecyclerView.NO_POSITION;

    public NoteAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<String> items) {
        notes.clear();
        if (items != null) {
            notes.addAll(items);
        }
        if (editingPosition >= notes.size()) {
            editingPosition = RecyclerView.NO_POSITION;
        }
        notifyDataSetChanged();
    }

    public String getItemAt(int position) {
        return notes.get(position);
    }

    public void startEditingAt(int position) {
        int previous = editingPosition;
        editingPosition = position;
        if (previous != RecyclerView.NO_POSITION) {
            notifyItemChanged(previous);
        }
        if (position != RecyclerView.NO_POSITION) {
            notifyItemChanged(position);
        }
    }

    public void moveItem(int fromPosition, int toPosition) {
        if (fromPosition == toPosition) {
            return;
        }
        String item = notes.remove(fromPosition);
        notes.add(toPosition, item);
        notifyItemMoved(fromPosition, toPosition);
        if (editingPosition == fromPosition) {
            editingPosition = toPosition;
        }
    }

    public List<String> getItemsSnapshot() {
        return new ArrayList<>(notes);
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_note_editable, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        holder.bind(notes.get(position), position == editingPosition);
    }

    @Override
    public int getItemCount() {
        return notes.size();
    }

    class NoteViewHolder extends RecyclerView.ViewHolder {
        private final View displayGroup;
        private final View editGroup;
        private final TextView noteTitleView;
        private final TextView notePreviewView;
        private final TextView noteDateView;
        private final EditText noteEditInput;

        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            displayGroup = itemView.findViewById(R.id.noteDisplayGroup);
            editGroup = itemView.findViewById(R.id.noteEditGroup);
            noteTitleView = itemView.findViewById(R.id.noteTitleView);
            notePreviewView = itemView.findViewById(R.id.notePreviewView);
            noteDateView = itemView.findViewById(R.id.noteDateView);
            noteEditInput = itemView.findViewById(R.id.noteEditInput);

            itemView.setOnClickListener(v -> {
                if (getBindingAdapterPosition() != RecyclerView.NO_POSITION && editingPosition == RecyclerView.NO_POSITION) {
                    listener.onOpen(notes.get(getBindingAdapterPosition()));
                }
            });

            itemView.findViewById(R.id.cancelNoteEditButton).setOnClickListener(v -> cancelEditing());
            itemView.findViewById(R.id.saveNoteEditButton).setOnClickListener(v -> saveEditing());
        }

        void bind(String note, boolean isEditing) {
            noteTitleView.setText(titleFor(note));
            notePreviewView.setText(previewFor(note));
            noteDateView.setText("Сегодня");
            noteEditInput.setText(note);
            displayGroup.setVisibility(isEditing ? View.GONE : View.VISIBLE);
            editGroup.setVisibility(isEditing ? View.VISIBLE : View.GONE);
        }

        private String titleFor(String note) {
            String cleaned = note == null ? "" : note.trim();
            if (cleaned.isEmpty()) {
                return "Новая заметка";
            }
            String[] lines = cleaned.split("\\R+", 2);
            String firstLine = lines[0].trim();
            if (firstLine.length() > 48) {
                return firstLine.substring(0, 48).trim();
            }
            return firstLine;
        }

        private String previewFor(String note) {
            String cleaned = note == null ? "" : note.trim();
            if (cleaned.isEmpty()) {
                return "";
            }
            String[] lines = cleaned.split("\\R+", 2);
            if (lines.length > 1 && !lines[1].trim().isEmpty()) {
                return lines[1].trim();
            }
            return "";
        }

        private void cancelEditing() {
            int previous = editingPosition;
            editingPosition = RecyclerView.NO_POSITION;
            if (previous != RecyclerView.NO_POSITION) {
                notifyItemChanged(previous);
            }
        }

        private void saveEditing() {
            int position = getBindingAdapterPosition();
            if (position == RecyclerView.NO_POSITION) {
                return;
            }
            String oldText = notes.get(position);
            String newText = noteEditInput.getText() == null ? "" : noteEditInput.getText().toString().trim();
            if (newText.isEmpty()) {
                listener.onValidationError();
                return;
            }
            editingPosition = RecyclerView.NO_POSITION;
            listener.onSaveEdit(oldText, newText);
        }
    }
}
