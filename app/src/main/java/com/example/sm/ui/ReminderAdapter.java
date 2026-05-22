package com.example.sm.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sm.R;
import com.example.sm.model.ReminderEntry;

import java.util.ArrayList;
import java.util.List;

public class ReminderAdapter extends RecyclerView.Adapter<ReminderAdapter.ReminderViewHolder> {

    private final List<ReminderEntry> reminders = new ArrayList<>();

    public void submitList(List<ReminderEntry> items) {
        reminders.clear();
        if (items != null) {
            reminders.addAll(items);
        }
        notifyDataSetChanged();
    }

    public ReminderEntry getItemAt(int position) {
        return position >= 0 && position < reminders.size() ? reminders.get(position) : null;
    }

    public void addItem(ReminderEntry item) {
        if (item == null) {
            return;
        }
        reminders.add(0, item);
        notifyItemInserted(0);
    }

    public void removeItem(int position) {
        if (position < 0 || position >= reminders.size()) {
            return;
        }
        reminders.remove(position);
        notifyItemRemoved(position);
    }

    public void updateItem(int position, ReminderEntry item) {
        if (position < 0 || position >= reminders.size() || item == null) {
            return;
        }
        reminders.set(position, item);
        notifyItemChanged(position);
    }

    @NonNull
    @Override
    public ReminderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_reminder_card, parent, false);
        return new ReminderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReminderViewHolder holder, int position) {
        holder.bind(reminders.get(position));
    }

    @Override
    public int getItemCount() {
        return reminders.size();
    }

    static class ReminderViewHolder extends RecyclerView.ViewHolder {
        private final TextView titleView;
        private final TextView subtitleView;

        ReminderViewHolder(@NonNull View itemView) {
            super(itemView);
            titleView = itemView.findViewById(R.id.reminderCardTitle);
            subtitleView = itemView.findViewById(R.id.reminderCardSubtitle);
        }

        void bind(ReminderEntry reminder) {
            titleView.setText(reminder.getTitle());
            subtitleView.setText(android.text.format.DateFormat.format("dd.MM.yyyy HH:mm", reminder.getTimeMillis()));
        }
    }
}
