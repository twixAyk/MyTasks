package com.example.sm.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sm.R;
import com.example.sm.model.AutomationStep;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class AutomationStepAdapter extends RecyclerView.Adapter<AutomationStepAdapter.StepViewHolder> {

    public interface Listener {
        void onEdit(int position);
        void onRemove(int position);
        void onMove(int fromPosition, int toPosition);
    }

    private final Listener listener;
    private final List<AutomationStep> steps = new ArrayList<>();

    public AutomationStepAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<AutomationStep> items) {
        steps.clear();
        if (items != null) {
            steps.addAll(items);
        }
        notifyDataSetChanged();
    }

    public void moveItem(int fromPosition, int toPosition) {
        if (fromPosition < 0 || toPosition < 0 || fromPosition >= steps.size() || toPosition >= steps.size()) {
            return;
        }
        AutomationStep item = steps.remove(fromPosition);
        steps.add(toPosition, item);
        notifyItemMoved(fromPosition, toPosition);
        listener.onMove(fromPosition, toPosition);
    }

    @NonNull
    @Override
    public StepViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_command_step, parent, false);
        return new StepViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StepViewHolder holder, int position) {
        holder.bind(steps.get(position), position);
    }

    @Override
    public int getItemCount() {
        return steps.size();
    }

    class StepViewHolder extends RecyclerView.ViewHolder {
        private final MaterialCardView cardView;
        private final View accentView;
        private final TextView indexView;
        private final TextView typeBadgeView;
        private final TextView titleView;
        private final TextView subtitleView;
        private final View branchContainer;
        private final TextView thenBranchView;
        private final TextView elseBranchView;

        StepViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.stepCardView);
            accentView = itemView.findViewById(R.id.stepAccentView);
            indexView = itemView.findViewById(R.id.stepIndexView);
            typeBadgeView = itemView.findViewById(R.id.stepTypeBadgeView);
            titleView = itemView.findViewById(R.id.stepTitleView);
            subtitleView = itemView.findViewById(R.id.stepSubtitleView);
            branchContainer = itemView.findViewById(R.id.stepBranchContainer);
            thenBranchView = itemView.findViewById(R.id.thenBranchView);
            elseBranchView = itemView.findViewById(R.id.elseBranchView);
            itemView.findViewById(R.id.editStepButton).setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    listener.onEdit(position);
                }
            });
            itemView.findViewById(R.id.removeStepButton).setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    listener.onRemove(position);
                }
            });
            itemView.findViewById(R.id.moveStepUpButton).setVisibility(View.GONE);
            itemView.findViewById(R.id.moveStepDownButton).setVisibility(View.GONE);
        }

        void bind(AutomationStep step, int position) {
            indexView.setText(String.valueOf(position + 1));
            typeBadgeView.setText(typeLabel(step));
            titleView.setText(step.getTitle());
            subtitleView.setText(step.getDescription());
            cardView.setCardBackgroundColor(ContextCompat.getColor(itemView.getContext(), surfaceColor(step)));
            accentView.setBackgroundColor(ContextCompat.getColor(itemView.getContext(), accentColor(step)));
            typeBadgeView.setTextColor(ContextCompat.getColor(itemView.getContext(), accentColor(step)));
            typeBadgeView.getBackground().setTint(ContextCompat.getColor(itemView.getContext(), surfaceColor(step)));
            indexView.getBackground().setTint(ContextCompat.getColor(itemView.getContext(), surfaceColor(step)));
            indexView.setTextColor(ContextCompat.getColor(itemView.getContext(), accentColor(step)));
            if (AutomationStep.TYPE_IF_BLOCK.equals(step.getType())) {
                branchContainer.setVisibility(View.VISIBLE);
                thenBranchView.setText("ЕСЛИ ДА: " + step.getThenSummary());
                elseBranchView.setText("ИНАЧЕ: " + step.getElseSummary());
            } else if (AutomationStep.TYPE_REPEAT.equals(step.getType())) {
                branchContainer.setVisibility(View.VISIBLE);
                thenBranchView.setText("ПОВТОР: " + step.getRepeatSummary());
                elseBranchView.setVisibility(View.GONE);
            } else {
                branchContainer.setVisibility(View.GONE);
                elseBranchView.setVisibility(View.VISIBLE);
            }
            if (!AutomationStep.TYPE_REPEAT.equals(step.getType())) {
                elseBranchView.setVisibility(AutomationStep.TYPE_IF_BLOCK.equals(step.getType()) ? View.VISIBLE : View.GONE);
            }
        }

        private String typeLabel(AutomationStep step) {
            switch (step.getType()) {
                case AutomationStep.TYPE_IF_BLOCK:
                    return "УСЛОВИЕ";
                case AutomationStep.TYPE_REPEAT:
                    return "ПОВТОР";
                case AutomationStep.TYPE_WAIT:
                    return "ПАУЗА";
                case AutomationStep.TYPE_SET_VARIABLE:
                    return "ПЕРЕМЕННАЯ";
                case AutomationStep.TYPE_TEMPLATE_TEXT:
                    return "ТЕКСТ";
                case AutomationStep.TYPE_OPEN_APP:
                case AutomationStep.TYPE_SHARE_TO_APP:
                    return "ПРИЛОЖЕНИЕ";
                case AutomationStep.TYPE_RUN_COMMAND:
                    return "СЦЕНАРИЙ";
                case AutomationStep.TYPE_ACTION:
                default:
                    return "ДЕЙСТВИЕ";
            }
        }

        private int surfaceColor(AutomationStep step) {
            switch (step.getType()) {
                case AutomationStep.TYPE_IF_BLOCK:
                    return R.color.shortcutPurpleSurface;
                case AutomationStep.TYPE_REPEAT:
                    return R.color.shortcutOrangeSurface;
                case AutomationStep.TYPE_WAIT:
                    return R.color.shortcutGreenSurface;
                case AutomationStep.TYPE_SET_VARIABLE:
                    return R.color.shortcutPinkSurface;
                case AutomationStep.TYPE_TEMPLATE_TEXT:
                    return R.color.shortcutBlueSurface;
                case AutomationStep.TYPE_OPEN_APP:
                case AutomationStep.TYPE_SHARE_TO_APP:
                case AutomationStep.TYPE_RUN_COMMAND:
                    return R.color.shortcutGreenSurface;
                case AutomationStep.TYPE_ACTION:
                default:
                    return R.color.shortcutBlueSurface;
            }
        }

        private int accentColor(AutomationStep step) {
            switch (step.getType()) {
                case AutomationStep.TYPE_IF_BLOCK:
                    return R.color.shortcutPurpleAccent;
                case AutomationStep.TYPE_REPEAT:
                    return R.color.shortcutOrangeAccent;
                case AutomationStep.TYPE_WAIT:
                    return R.color.shortcutGreenAccent;
                case AutomationStep.TYPE_SET_VARIABLE:
                    return R.color.shortcutPinkAccent;
                case AutomationStep.TYPE_TEMPLATE_TEXT:
                    return R.color.shortcutBlueAccent;
                case AutomationStep.TYPE_OPEN_APP:
                case AutomationStep.TYPE_SHARE_TO_APP:
                case AutomationStep.TYPE_RUN_COMMAND:
                    return R.color.shortcutGreenAccent;
                case AutomationStep.TYPE_ACTION:
                default:
                    return R.color.shortcutBlueAccent;
            }
        }
    }
}
