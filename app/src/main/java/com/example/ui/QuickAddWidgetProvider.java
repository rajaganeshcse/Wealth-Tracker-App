package com.example.ui;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import com.example.R;
import com.example.data.AppDatabase;

import java.util.Locale;
import java.util.concurrent.Executors;

public class QuickAddWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        // Run update logic for all instances of this widget
        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
    }

    public static void updateAppWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.quick_add_widget);

        // Bind pending intents for starting QuickAddActivity for Expense
        Intent intentExpense = new Intent(context, QuickAddActivity.class);
        intentExpense.putExtra("TX_TYPE", "EXPENSE");
        intentExpense.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent piExpense = PendingIntent.getActivity(context, 101, intentExpense,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.btn_widget_add_expense, piExpense);

        // Bind pending intents for starting QuickAddActivity for Income
        Intent intentIncome = new Intent(context, QuickAddActivity.class);
        intentIncome.putExtra("TX_TYPE", "INCOME");
        intentIncome.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent piIncome = PendingIntent.getActivity(context, 102, intentIncome,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.btn_widget_add_income, piIncome);

        // Bind pending intents for opening full application dashboard (starts with LoginActivity for session check)
        Intent intentApp = new Intent(context, LoginActivity.class);
        intentApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent piApp = PendingIntent.getActivity(context, 103, intentApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.btn_widget_open_app, piApp);
        views.setOnClickPendingIntent(R.id.lay_widget_title_group, piApp);

        // Retrieve background finance data on secondary background executor thread
        Executors.newSingleThreadExecutor().execute(() -> {
            int userId = context.getSharedPreferences("smart_tracker_prefs", Context.MODE_PRIVATE)
                    .getInt("current_user_id", -1);

            double balance = 0.0;
            String symbol = "$"; // default dynamic formatting fallback

            if (userId != -1) {
                try {
                    AppDatabase db = AppDatabase.getInstance(context);
                    double income = db.transactionDao().getTotalIncomeSync(userId);
                    double expense = db.transactionDao().getTotalExpenseSync(userId);
                    balance = income - expense;
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            // Set dynamic formatted balance string
            String balanceText = String.format(Locale.getDefault(), "%s%.2f", symbol, balance);
            if (balance < 0) {
                balanceText = String.format(Locale.getDefault(), "-%s%.2f", symbol, Math.abs(balance));
            } else if (balance > 0) {
                balanceText = String.format(Locale.getDefault(), "+%s%.2f", symbol, balance);
            }

            views.setTextViewText(R.id.tv_widget_balance, balanceText);

            // Notify Widget Manager about modifications
            appWidgetManager.updateAppWidget(appWidgetId, views);
        });
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        // Force fully reload list elements and stats when updates are dispatched manually
        if (intent != null) {
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            ComponentName cn = new ComponentName(context, QuickAddWidgetProvider.class);
            onUpdate(context, mgr, mgr.getAppWidgetIds(cn));
        }
    }

    /**
     * Helper static method to broadcast updates to the widget in runtime from elsewhere (like inside QuickAddActivity or MainActivity)
     */
    public static void forceWidgetUpdate(Context context) {
        Intent intent = new Intent(context, QuickAddWidgetProvider.class);
        intent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        int[] ids = AppWidgetManager.getInstance(context).getAppWidgetIds(new ComponentName(context, QuickAddWidgetProvider.class));
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
        context.sendBroadcast(intent);
    }
}
