package com.example.appbctn.utils;

import android.content.Context;
import android.widget.TextView;
import com.example.appbctn.R;
import com.github.mikephil.charting.components.MarkerView;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.utils.MPPointF;

public class CustomMarkerView extends MarkerView {
    private final TextView tvContent;
    private final String unit;

    public CustomMarkerView(Context context, int layoutResource, String unit) {
        super(context, layoutResource);
        tvContent = findViewById(R.id.tvContent);
        this.unit = unit;
    }

    @Override
    public void refreshContent(Entry e, Highlight highlight) {
        tvContent.setText(String.format("%.0f %s", e.getY(), unit));
        super.refreshContent(e, highlight);
    }

    @Override
    public MPPointF getOffset() {
        return new MPPointF(-(getWidth() / 2f), -getHeight() - 10);
    }
}
