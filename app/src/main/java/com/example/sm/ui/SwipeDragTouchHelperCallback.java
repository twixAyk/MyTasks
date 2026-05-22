package com.example.sm.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sm.R;

public class SwipeDragTouchHelperCallback extends ItemTouchHelper.SimpleCallback {

    private static final float ACTION_WIDTH = 220f;

    public interface Listener {
        boolean onMove(int fromPosition, int toPosition);
        void onEdit(int position);
        void onDelete(int position);
        void onDragFinished();
    }

    private enum ButtonsState {
        GONE,
        RIGHT_VISIBLE
    }

    private final Listener listener;
    private final Paint backgroundPaint = new Paint();
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable deleteIcon;
    private final Drawable editIcon;
    private final int deleteColor;
    private final int editColor;

    private RecyclerView recyclerView;
    private ButtonsState buttonsState = ButtonsState.GONE;
    private int swipedPosition = RecyclerView.NO_POSITION;
    private RectF editButtonRegion;
    private RectF deleteButtonRegion;

    public SwipeDragTouchHelperCallback(Context context, Listener listener) {
        super(ItemTouchHelper.UP | ItemTouchHelper.DOWN | ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT, ItemTouchHelper.LEFT);
        this.listener = listener;
        this.deleteIcon = ContextCompat.getDrawable(context, android.R.drawable.ic_menu_delete);
        this.editIcon = ContextCompat.getDrawable(context, android.R.drawable.ic_menu_edit);
        this.deleteColor = Color.parseColor("#E96B6B");
        this.editColor = ContextCompat.getColor(context, R.color.brandPrimary);
        this.textPaint.setColor(Color.WHITE);
        this.textPaint.setTextSize(30f);
        this.textPaint.setFakeBoldText(true);
    }

    @Override
    public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
        return listener.onMove(viewHolder.getBindingAdapterPosition(), target.getBindingAdapterPosition());
    }

    @Override
    public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
        int adapterPosition = viewHolder.getBindingAdapterPosition();
        if (swipedPosition != RecyclerView.NO_POSITION && swipedPosition != adapterPosition) {
            recoverSwipedItem();
        }
        swipedPosition = adapterPosition;
        buttonsState = ButtonsState.RIGHT_VISIBLE;
        if (recyclerView != null) {
            setTouchListener();
        }
    }

    @Override
    public void clearView(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
        super.clearView(recyclerView, viewHolder);
        listener.onDragFinished();
    }

    @Override
    public int convertToAbsoluteDirection(int flags, int layoutDirection) {
        if (buttonsState != ButtonsState.GONE) {
            return 0;
        }
        return super.convertToAbsoluteDirection(flags, layoutDirection);
    }

    @Override
    public void onChildDraw(
            @NonNull Canvas canvas,
            @NonNull RecyclerView recyclerView,
            @NonNull RecyclerView.ViewHolder viewHolder,
            float dX,
            float dY,
            int actionState,
            boolean isCurrentlyActive
    ) {
        this.recyclerView = recyclerView;
        if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
            float limitedDx = dX;
            if (buttonsState == ButtonsState.RIGHT_VISIBLE && swipedPosition == viewHolder.getBindingAdapterPosition()) {
                limitedDx = -getButtonsWidth();
            } else if (dX < 0f) {
                limitedDx = Math.max(dX, -getButtonsWidth());
            }
            drawSwipeActions(canvas, viewHolder.itemView, limitedDx);
            super.onChildDraw(canvas, recyclerView, viewHolder, limitedDx, dY, actionState, isCurrentlyActive);
            return;
        }
        super.onChildDraw(canvas, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
    }

    private void drawSwipeActions(Canvas canvas, android.view.View itemView, float dX) {
        editButtonRegion = null;
        deleteButtonRegion = null;
        if (dX >= 0f) {
            return;
        }

        float revealWidth = Math.min(-dX, getButtonsWidth());
        float right = itemView.getRight();
        float top = itemView.getTop();
        float bottom = itemView.getBottom();
        float left = right - revealWidth;

        float deleteLeft = Math.max(right - ACTION_WIDTH, left);
        float editRight = deleteLeft;

        if (editRight > left) {
            backgroundPaint.setColor(editColor);
            canvas.drawRect(left, top, editRight, bottom, backgroundPaint);
            editButtonRegion = new RectF(left, top, editRight, bottom);
            drawAction(canvas, editButtonRegion, editIcon, "Редактировать");
        }

        backgroundPaint.setColor(deleteColor);
        canvas.drawRect(deleteLeft, top, right, bottom, backgroundPaint);
        deleteButtonRegion = new RectF(deleteLeft, top, right, bottom);
        drawAction(canvas, deleteButtonRegion, deleteIcon, "Удалить");
    }

    private void drawAction(Canvas canvas, RectF area, Drawable icon, String text) {
        if (icon == null || area.width() <= 0f) {
            return;
        }

        float centerX = area.centerX();
        float spacing = 16f;
        String[] lines = buildTextLines(text, area.width() - 24f);
        Paint.FontMetrics fontMetrics = textPaint.getFontMetrics();
        float lineHeight = fontMetrics.descent - fontMetrics.ascent;
        float totalTextHeight = lines.length * lineHeight;
        float contentHeight = icon.getIntrinsicHeight() + spacing + totalTextHeight;
        float contentTop = area.centerY() - contentHeight / 2f;

        int iconLeft = (int) (centerX - icon.getIntrinsicWidth() / 2f);
        int iconTop = Math.round(contentTop);
        int iconRight = iconLeft + icon.getIntrinsicWidth();
        int iconBottom = iconTop + icon.getIntrinsicHeight();
        icon.setBounds(iconLeft, iconTop, iconRight, iconBottom);
        icon.setTint(Color.WHITE);
        icon.draw(canvas);

        float textTop = iconBottom + spacing - fontMetrics.ascent;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            float textX = centerX - textPaint.measureText(line) / 2f;
            float textY = textTop + (i * lineHeight);
            canvas.drawText(line, textX, textY, textPaint);
        }
    }

    private String[] buildTextLines(String text, float maxWidth) {
        if (textPaint.measureText(text) <= maxWidth) {
            return new String[]{text};
        }
        if ("Редактировать".equals(text)) {
            return new String[]{"Редакти", "ровать"};
        }
        if ("Удалить".equals(text)) {
            return new String[]{"Удалить"};
        }
        int middle = text.length() / 2;
        return new String[]{text.substring(0, middle), text.substring(middle)};
    }

    private void setTouchListener() {
        recyclerView.setOnTouchListener((v, event) -> {
            if (buttonsState == ButtonsState.GONE) {
                recyclerView.setOnTouchListener(null);
                return false;
            }

            if (event.getAction() == MotionEvent.ACTION_UP) {
                if (deleteButtonRegion != null && deleteButtonRegion.contains(event.getX(), event.getY())) {
                    listener.onDelete(swipedPosition);
                } else if (editButtonRegion != null && editButtonRegion.contains(event.getX(), event.getY())) {
                    listener.onEdit(swipedPosition);
                }
                recoverSwipedItem();
            }
            return true;
        });
    }

    private void recoverSwipedItem() {
        int previousPosition = swipedPosition;
        buttonsState = ButtonsState.GONE;
        swipedPosition = RecyclerView.NO_POSITION;
        editButtonRegion = null;
        deleteButtonRegion = null;
        if (recyclerView != null) {
            recyclerView.setOnTouchListener(null);
        }
        if (previousPosition != RecyclerView.NO_POSITION && recyclerView != null && recyclerView.getAdapter() != null) {
            recyclerView.getAdapter().notifyItemChanged(previousPosition);
        }
    }

    private float getButtonsWidth() {
        return ACTION_WIDTH * 2f;
    }
}
