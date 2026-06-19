package com.example.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.Nullable;
import com.example.data.entity.Transaction;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class LineGraphView extends View {

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    
    private final Paint incomeLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint incomeFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint incomePointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint expenseLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint expenseFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint expensePointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint balanceLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint balanceFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint balancePointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private List<Transaction> transactions = new ArrayList<>();
    private final List<DataPoint> incomePoints = new ArrayList<>();
    private final List<DataPoint> expensePoints = new ArrayList<>();
    private final List<DataPoint> balancePoints = new ArrayList<>();
    
    private float paddingLeft = 90f;
    private float paddingRight = 30f;
    private float paddingTop = 40f;
    private float paddingBottom = 60f;

    public LineGraphView(Context context) {
        super(context);
        init();
    }

    public LineGraphView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public LineGraphView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        // Grid setup
        gridPaint.setColor(Color.parseColor("#E0E0E0"));
        gridPaint.setStrokeWidth(2f);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setPathEffect(new DashPathEffect(new float[]{10f, 10f}, 0));

        // Axis Text setup
        axisTextPaint.setColor(Color.parseColor("#757575"));
        axisTextPaint.setTextSize(26f);
        axisTextPaint.setTextAlign(Paint.Align.RIGHT);

        // Income Paints (Green)
        incomeLinePaint.setColor(Color.parseColor("#2E7D32")); // Material Green
        incomeLinePaint.setStrokeWidth(6f);
        incomeLinePaint.setStyle(Paint.Style.STROKE);
        incomeLinePaint.setStrokeCap(Paint.Cap.ROUND);
        incomeLinePaint.setStrokeJoin(Paint.Join.ROUND);

        incomeFillPaint.setStyle(Paint.Style.FILL);

        incomePointPaint.setColor(Color.parseColor("#2E7D32"));
        incomePointPaint.setStyle(Paint.Style.FILL);

        // Expense Paints (Red)
        expenseLinePaint.setColor(Color.parseColor("#C62828")); // Material Red
        expenseLinePaint.setStrokeWidth(6f);
        expenseLinePaint.setStyle(Paint.Style.STROKE);
        expenseLinePaint.setStrokeCap(Paint.Cap.ROUND);
        expenseLinePaint.setStrokeJoin(Paint.Join.ROUND);

        expenseFillPaint.setStyle(Paint.Style.FILL);

        expensePointPaint.setColor(Color.parseColor("#C62828"));
        expensePointPaint.setStyle(Paint.Style.FILL);

        // Balance Paints (Accent Navy Blue)
        balanceLinePaint.setColor(Color.parseColor("#1565C0")); // Material Blue
        balanceLinePaint.setStrokeWidth(7f);
        balanceLinePaint.setStyle(Paint.Style.STROKE);
        balanceLinePaint.setStrokeCap(Paint.Cap.ROUND);
        balanceLinePaint.setStrokeJoin(Paint.Join.ROUND);

        balanceFillPaint.setStyle(Paint.Style.FILL);

        balancePointPaint.setColor(Color.parseColor("#1565C0"));
        balancePointPaint.setStyle(Paint.Style.FILL);
    }

    public void setTransactions(List<Transaction> transactionList) {
        if (transactionList == null) {
            this.transactions = new ArrayList<>();
        } else {
            this.transactions = new ArrayList<>(transactionList);
        }
        processTransactionTrends();
        invalidate();
    }

    private void processTransactionTrends() {
        incomePoints.clear();
        expensePoints.clear();
        balancePoints.clear();

        if (transactions.isEmpty()) return;

        // Sort transactions chronologically (oldest first)
        List<Transaction> chronSorted = new ArrayList<>(transactions);
        Collections.sort(chronSorted, new Comparator<Transaction>() {
            @Override
            public int compare(Transaction o1, Transaction o2) {
                return Long.compare(o1.getTimestamp(), o2.getTimestamp());
            }
        });

        // Compute cumulative stats over time
        double runningIncome = 0;
        double runningExpense = 0;

        // Group or iterate to project up to 10 timeline increments
        int totalItems = chronSorted.size();
        
        // If data volume is huge, downsample/step so the chart remains readable
        int numNodes = Math.min(totalItems, 12);
        float step = (float) totalItems / numNodes;

        for (int i = 0; i < numNodes; i++) {
            int targetIdx = Math.min((int) (i * step), totalItems - 1);
            
            // Re-aggregate cumulative up to this point
            runningIncome = 0;
            runningExpense = 0;
            for (int k = 0; k <= targetIdx; k++) {
                Transaction t = chronSorted.get(k);
                if ("INCOME".equalsIgnoreCase(t.getType())) {
                    runningIncome += t.getAmount();
                } else if ("EXPENSE".equalsIgnoreCase(t.getType())) {
                    runningExpense += t.getAmount();
                }
            }

            Transaction repTx = chronSorted.get(targetIdx);
            String label = getFormattedDate(repTx.getTimestamp());

            incomePoints.add(new DataPoint(label, runningIncome));
            expensePoints.add(new DataPoint(label, runningExpense));
            balancePoints.add(new DataPoint(label, runningIncome - runningExpense));
        }
        
        // Always include the latest full state as the very final element to be precise
        if (totalItems > 0 && numNodes > 0) {
            runningIncome = 0;
            runningExpense = 0;
            for (Transaction t : chronSorted) {
                if ("INCOME".equalsIgnoreCase(t.getType())) {
                    runningIncome += t.getAmount();
                } else if ("EXPENSE".equalsIgnoreCase(t.getType())) {
                    runningExpense += t.getAmount();
                }
            }
            Transaction lastTx = chronSorted.get(totalItems - 1);
            String finalLabel = getFormattedDate(lastTx.getTimestamp());
            
            // Overwrite or append final node
            incomePoints.set(incomePoints.size() - 1, new DataPoint(finalLabel, runningIncome));
            expensePoints.set(expensePoints.size() - 1, new DataPoint(finalLabel, runningExpense));
            balancePoints.set(balancePoints.size() - 1, new DataPoint(finalLabel, runningIncome - runningExpense));
        }
    }

    private String getFormattedDate(long timestamp) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd", Locale.getDefault());
            return sdf.format(new Date(timestamp));
        } catch (Exception e) {
            return "";
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();

        if (incomePoints.isEmpty() || width <= 0 || height <= 0) {
            drawEmptyPlaceholder(canvas, width, height);
            return;
        }

        float graphWidth = width - paddingLeft - paddingRight;
        float graphHeight = height - paddingTop - paddingBottom;

        // Determine min and max Y across all lines to scale properly
        double maxY = Double.MIN_VALUE;
        double minY = Double.MAX_VALUE;

        for (DataPoint dp : incomePoints) {
            if (dp.val > maxY) maxY = dp.val;
            if (dp.val < minY) minY = dp.val;
        }
        for (DataPoint dp : expensePoints) {
            if (dp.val > maxY) maxY = dp.val;
            if (dp.val < minY) minY = dp.val;
        }
        for (DataPoint dp : balancePoints) {
            if (dp.val > maxY) maxY = dp.val;
            if (dp.val < minY) minY = dp.val;
        }

        // Add padding margins to top/bottom values of axes
        if (minY > 0) minY = 0; // standard baseline is 0
        if (maxY <= minY) {
            maxY = minY + 1000;
        }
        maxY = maxY * 1.15; // 15% head room

        double rangeY = maxY - minY;

        // 1. Draw dashed gridlines and horizontal y-axis labels
        int numGridlines = 4;
        for (int i = 0; i <= numGridlines; i++) {
            float ratio = (float) i / numGridlines;
            float y = paddingTop + graphHeight * (1 - ratio);
            double value = minY + rangeY * ratio;

            // Draw line
            canvas.drawLine(paddingLeft, y, width - paddingRight, y, gridPaint);

            // Draw label
            String valStr = formatCurrencyValue(value);
            canvas.drawText(valStr, paddingLeft - 12f, y + 8f, axisTextPaint);
        }

        // Draw curves
        drawTrendLine(canvas, incomePoints, graphWidth, graphHeight, minY, rangeY, incomeLinePaint, incomeFillPaint, incomePointPaint, Color.parseColor("#44A5F5E3"), Color.parseColor("#00A5F5E3"));
        drawTrendLine(canvas, expensePoints, graphWidth, graphHeight, minY, rangeY, expenseLinePaint, expenseFillPaint, expensePointPaint, Color.parseColor("#44FFCDD2"), Color.parseColor("#00FFCDD2"));
        drawTrendLine(canvas, balancePoints, graphWidth, graphHeight, minY, rangeY, balanceLinePaint, balanceFillPaint, balancePointPaint, Color.parseColor("#44BBDEFB"), Color.parseColor("#00BBDEFB"));

        // Draw horizontal X timeline dates labels at step intervals
        int xCount = incomePoints.size();
        if (xCount > 1) {
            int stepInterval = Math.max(1, xCount / 4);
            axisTextPaint.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < xCount; i += stepInterval) {
                float x = paddingLeft + (i * (graphWidth / (xCount - 1)));
                String label = incomePoints.get(i).label;
                canvas.drawText(label, x, height - 12f, axisTextPaint);
            }
            // Always draw very last label
            if ((xCount - 1) % stepInterval != 0) {
                float x = paddingLeft + graphWidth;
                String label = incomePoints.get(xCount - 1).label;
                canvas.drawText(label, x, height - 12f, axisTextPaint);
            }
        }
    }

    private void drawTrendLine(Canvas canvas, List<DataPoint> points, float graphWidth, float graphHeight, double minY, double rangeY, Paint strokePaint, Paint fillPaint, Paint pointPaint, int gradientStartColor, int gradientEndColor) {
        int count = points.size();
        if (count == 0) return;

        float stepX = (count > 1) ? (graphWidth / (count - 1)) : graphWidth;

        Path strokePath = new Path();
        Path fillPath = new Path();

        float firstX = paddingLeft;
        float firstY = (float) (paddingTop + graphHeight * (1.0 - ((points.get(0).val - minY) / rangeY)));

        strokePath.moveTo(firstX, firstY);
        fillPath.moveTo(firstX, paddingTop + graphHeight); // bottom start
        fillPath.lineTo(firstX, firstY);

        for (int i = 1; i < count; i++) {
            float x = paddingLeft + i * stepX;
            float y = (float) (paddingTop + graphHeight * (1.0 - ((points.get(i).val - minY) / rangeY)));

            // smooth bezier controls optionally, or direct clean lines for performance & crispness
            strokePath.lineTo(x, y);
            fillPath.lineTo(x, y);
        }

        // Close fill path
        float lastX = paddingLeft + (count - 1) * stepX;
        fillPath.lineTo(lastX, paddingTop + graphHeight);
        fillPath.close();

        // Apply Linear Gradient to Fill Paint
        fillPaint.setShader(new LinearGradient(paddingLeft, paddingTop, paddingLeft, paddingTop + graphHeight,
                gradientStartColor, gradientEndColor, Shader.TileMode.CLAMP));

        // Draw filled region block
        canvas.drawPath(fillPath, fillPaint);

        // Draw actual path stroke line
        canvas.drawPath(strokePath, strokePaint);

        // Draw rounded dot nodes at each step
        for (int i = 0; i < count; i++) {
            float x = paddingLeft + i * stepX;
            float y = (float) (paddingTop + graphHeight * (1.0 - ((points.get(i).val - minY) / rangeY)));
            canvas.drawCircle(x, y, 9f, pointPaint);
            
            // Draw a tiny white interior to node for professional look
            Paint whiteCore = new Paint(Paint.ANTI_ALIAS_FLAG);
            whiteCore.setColor(Color.WHITE);
            whiteCore.setStyle(Paint.Style.FILL);
            canvas.drawCircle(x, y, 4f, whiteCore);
        }
    }

    private void drawEmptyPlaceholder(Canvas canvas, int w, int h) {
        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.parseColor("#B0BEC5"));
        textPaint.setTextSize(32f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("Cumulative Balance Analytics Loading...", w / 2f, h / 2f, textPaint);
    }

    private String formatCurrencyValue(double val) {
        if (Math.abs(val) >= 1000000) {
            return String.format(Locale.getDefault(), "%.1fM", val / 1000000.0);
        } else if (Math.abs(val) >= 1000) {
            return String.format(Locale.getDefault(), "%.1fk", val / 1000.0);
        } else {
            return String.format(Locale.getDefault(), "%.0f", val);
        }
    }

    private static class DataPoint {
        final String label;
        final double val;

        DataPoint(String label, double val) {
            this.label = label;
            this.val = val;
        }
    }
}
