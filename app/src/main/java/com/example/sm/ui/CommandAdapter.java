package com.example.sm.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sm.R;
import com.example.sm.model.CommandAction;
import com.example.sm.model.CommandTrigger;
import com.example.sm.model.QuickCommand;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class CommandAdapter extends RecyclerView.Adapter<CommandAdapter.CommandViewHolder> {

    public interface Listener {
        void onOpen(QuickCommand command);
        void onSaveEdit(QuickCommand oldCommand, String newTitle, String newPhrase);
        void onDelete(QuickCommand command);
        void onValidationError();
    }

    private final Listener listener;
    private final List<QuickCommand> commands = new ArrayList<>();
    private int editingPosition = RecyclerView.NO_POSITION;

    public CommandAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<QuickCommand> items) {
        commands.clear();
        if (items != null) {
            commands.addAll(items);
        }
        if (editingPosition >= commands.size()) {
            editingPosition = RecyclerView.NO_POSITION;
        }
        notifyDataSetChanged();
    }

    public QuickCommand getItemAt(int position) {
        return commands.get(position);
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
        QuickCommand item = commands.remove(fromPosition);
        commands.add(toPosition, item);
        notifyItemMoved(fromPosition, toPosition);
        if (editingPosition == fromPosition) {
            editingPosition = toPosition;
        }
    }

    public List<QuickCommand> getItemsSnapshot() {
        return new ArrayList<>(commands);
    }

    @NonNull
    @Override
    public CommandViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_command_editable, parent, false);
        return new CommandViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CommandViewHolder holder, int position) {
        holder.bind(commands.get(position), position == editingPosition);
    }

    @Override
    public int getItemCount() {
        return commands.size();
    }

    class CommandViewHolder extends RecyclerView.ViewHolder {
        private final MaterialCardView cardView;
        private final View displayGroup;
        private final View editGroup;
        private final android.widget.TextView titleView;
        private final android.widget.TextView phraseView;
        private final android.widget.TextView actionsView;
        private final android.widget.TextView triggerView;
        private final TextInputEditText titleInput;
        private final TextInputEditText phraseInput;

        CommandViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = (MaterialCardView) itemView;
            displayGroup = itemView.findViewById(R.id.commandDisplayGroup);
            editGroup = itemView.findViewById(R.id.commandEditGroup);
            titleView = itemView.findViewById(R.id.commandTitleView);
            phraseView = itemView.findViewById(R.id.commandPhraseView);
            actionsView = itemView.findViewById(R.id.commandActionsView);
            triggerView = itemView.findViewById(R.id.commandTriggerView);
            titleInput = itemView.findViewById(R.id.commandTitleInputInline);
            phraseInput = itemView.findViewById(R.id.commandPhraseInputInline);

            itemView.setOnClickListener(v -> {
                if (getBindingAdapterPosition() != RecyclerView.NO_POSITION && editingPosition == RecyclerView.NO_POSITION) {
                    listener.onOpen(commands.get(getBindingAdapterPosition()));
                }
            });

            itemView.findViewById(R.id.cancelCommandEditButton).setOnClickListener(v -> cancelEditing());
            itemView.findViewById(R.id.saveCommandEditButton).setOnClickListener(v -> saveEditing());
        }

        void bind(QuickCommand command, boolean isEditing) {
            cardView.setCardBackgroundColor(ContextCompat.getColor(itemView.getContext(), surfaceColor(command)));
            titleView.setText(command.getTitle());
            phraseView.setText(command.getPhrase());
            actionsView.setText(command.getActionSummary());
            triggerView.setText(CommandTrigger.labelFor(command.getTriggerId()));
            titleInput.setText(command.getTitle());
            phraseInput.setText(command.getPhrase());
            displayGroup.setVisibility(isEditing ? View.GONE : View.VISIBLE);
            editGroup.setVisibility(isEditing ? View.VISIBLE : View.GONE);
        }

        private int surfaceColor(QuickCommand command) {
            List<String> actionIds = command.getActionIds();
            if (actionIds.contains(CommandAction.PREPARE_REMINDER)) {
                return R.color.shortcutOrangeSurface;
            }
            if (actionIds.contains(CommandAction.OPEN_MUSIC) || actionIds.contains(CommandAction.OPEN_CAMERA)) {
                return R.color.shortcutPinkSurface;
            }
            if (actionIds.contains(CommandAction.SHOW_TRAVEL)) {
                return R.color.shortcutGreenSurface;
            }
            if (CommandTrigger.APP_START.equals(command.getTriggerId())) {
                return R.color.shortcutPurpleSurface;
            }
            return R.color.shortcutBlueSurface;
        }

        private int accentColor(QuickCommand command) {
            List<String> actionIds = command.getActionIds();
            if (actionIds.contains(CommandAction.PREPARE_REMINDER)) {
                return R.color.shortcutOrangeAccent;
            }
            if (actionIds.contains(CommandAction.OPEN_MUSIC) || actionIds.contains(CommandAction.OPEN_CAMERA)) {
                return R.color.shortcutPinkAccent;
            }
            if (actionIds.contains(CommandAction.SHOW_TRAVEL)) {
                return R.color.shortcutGreenAccent;
            }
            if (CommandTrigger.APP_START.equals(command.getTriggerId())) {
                return R.color.shortcutPurpleAccent;
            }
            return R.color.shortcutBlueAccent;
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
            String newTitle = titleInput.getText() == null ? "" : titleInput.getText().toString().trim();
            String newPhrase = phraseInput.getText() == null ? "" : phraseInput.getText().toString().trim();
            if (newTitle.isEmpty() || newPhrase.isEmpty()) {
                listener.onValidationError();
                return;
            }
            editingPosition = RecyclerView.NO_POSITION;
            listener.onSaveEdit(commands.get(position), newTitle, newPhrase);
        }
    }
}
