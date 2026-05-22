package com.example.sm.ui;

import android.app.Activity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.sm.R;
import com.example.sm.model.ReminderEntry;
import com.google.android.material.card.MaterialCardView;

public class CardListRenderer {

    private final Activity activity;

    public CardListRenderer(Activity activity) {
        this.activity = activity;
    }

    public void renderInfoActions(LinearLayout container) {
        container.removeAllViews();
        addCard(container, "Новости", "Поиск по текущей заметке и свежей повестке");
        addCard(container, "Маршрут", "Билеты, транспорт и варианты дороги");
        addCard(container, "Вопрос", "Быстрый ответ по тексту заметки");
    }

    public void renderReminderCard(LinearLayout container, String title, String subtitle) {
        MaterialCardView cardView = inflateCard(container);
        setCardText(cardView, "Alarm: " + title, subtitle);
        container.addView(cardView, 0);
    }

    public MaterialCardView renderReminderCard(LinearLayout container, ReminderEntry reminder) {
        MaterialCardView cardView = inflateCard(container);
        setCardText(cardView, "Alarm: " + reminder.getTitle(), formatReminderDate(reminder.getTimeMillis()));
        cardView.findViewById(R.id.cardActionsRow).setVisibility(View.VISIBLE);
        container.addView(cardView, 0);
        return cardView;
    }

    private String formatReminderDate(long timeMillis) {
        return android.text.format.DateFormat.format("dd.MM.yyyy HH:mm", timeMillis).toString();
    }

    private void addCard(LinearLayout container, String title, String subtitle) {
        MaterialCardView cardView = inflateCard(container);
        setCardText(cardView, title, subtitle);
        container.addView(cardView);
    }

    private MaterialCardView inflateCard(LinearLayout parent) {
        return (MaterialCardView) activity.getLayoutInflater().inflate(R.layout.item_simple_card, parent, false);
    }

    private void setCardText(MaterialCardView cardView, String title, String subtitle) {
        ((TextView) cardView.findViewById(R.id.cardTitle)).setText(title);
        ((TextView) cardView.findViewById(R.id.cardSubtitle)).setText(subtitle);
    }
}
