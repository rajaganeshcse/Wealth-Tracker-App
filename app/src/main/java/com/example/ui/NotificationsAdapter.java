package com.example.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.R;
import com.example.data.entity.NotificationItem;
import com.google.android.material.card.MaterialCardView;
import java.util.List;

public class NotificationsAdapter extends RecyclerView.Adapter<NotificationsAdapter.NotificationViewHolder> {

    private final List<NotificationItem> items;

    public NotificationsAdapter(List<NotificationItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new NotificationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        NotificationItem item = items.get(position);
        holder.bind(item);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class NotificationViewHolder extends RecyclerView.ViewHolder {
        private final MaterialCardView cardView;
        private final FrameLayout iconLayout;
        private final TextView tvEmoji;
        private final TextView tvTitle;
        private final TextView tvDesc;

        public NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.card_notification);
            iconLayout = itemView.findViewById(R.id.layout_icon_container);
            tvEmoji = itemView.findViewById(R.id.tv_noti_emoji);
            tvTitle = itemView.findViewById(R.id.tv_noti_title);
            tvDesc = itemView.findViewById(R.id.tv_noti_desc);
        }

        public void bind(NotificationItem item) {
            tvTitle.setText(item.getTitle());
            tvDesc.setText(item.getDescription());
            tvEmoji.setText(item.getIconEmoji());

            Context context = itemView.getContext();

            // Set dynamic background, stroke, and icon colors based on notification level/type
            GradientDrawable circleBg = new GradientDrawable();
            circleBg.setShape(GradientDrawable.OVAL);

            if ("critical".equalsIgnoreCase(item.getType())) {
                // Critical Alert Style (Red accent)
                cardView.setCardBackgroundColor(ContextCompat.getColor(context, R.color.white));
                cardView.setStrokeColor(ContextCompat.getColor(context, R.color.expense));
                cardView.setStrokeWidth(3);

                circleBg.setColor(ContextCompat.getColor(context, R.color.expense_light));
                iconLayout.setBackground(circleBg);
            } else if ("warning".equalsIgnoreCase(item.getType())) {
                // Warning Alert Style (Amber accent)
                cardView.setCardBackgroundColor(ContextCompat.getColor(context, R.color.white));
                cardView.setStrokeColor(ContextCompat.getColor(context, R.color.budget_warning));
                cardView.setStrokeWidth(3);

                // Light Amber code instead of hardcoding or if color is missing, let's use #FEF3C7
                circleBg.setColor(Color.parseColor("#FEF3C7"));
                iconLayout.setBackground(circleBg);
            } else if ("status".equalsIgnoreCase(item.getType())) {
                // Soft green success style
                cardView.setCardBackgroundColor(ContextCompat.getColor(context, R.color.primary_light));
                cardView.setStrokeColor(ContextCompat.getColor(context, R.color.primary));
                cardView.setStrokeWidth(2);

                circleBg.setColor(ContextCompat.getColor(context, R.color.income_light));
                iconLayout.setBackground(circleBg);
            } else {
                // Default / Tip Style (Executive Blue accents)
                cardView.setCardBackgroundColor(ContextCompat.getColor(context, R.color.white));
                cardView.setStrokeColor(ContextCompat.getColor(context, R.color.divider));
                cardView.setStrokeWidth(2);

                circleBg.setColor(ContextCompat.getColor(context, R.color.secondary_light));
                iconLayout.setBackground(circleBg);
            }
        }
    }
}
