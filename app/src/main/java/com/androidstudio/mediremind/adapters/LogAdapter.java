package com.androidstudio.mediremind.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.androidstudio.mediremind.R;
import com.androidstudio.mediremind.models.MedicineLog;
import com.androidstudio.mediremind.utils.DateUtils;
import java.util.ArrayList;
import java.util.List;

public class LogAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_LOG    = 1;

    // Each item is either a String (date header) or MedicineLog (log row)
    private final List<Object> items = new ArrayList<>();

    public void setLogs(List<MedicineLog> logs) {
        items.clear();
        if (logs == null || logs.isEmpty()) {
            notifyDataSetChanged();
            return;
        }

        // Logs are ordered by date DESC from DB query
        // Insert a date-header row whenever the date changes
        String lastDate = null;
        for (MedicineLog log : logs) {
            String date = log.getScheduledDate();
            if (date == null) date = "";
            if (!date.equals(lastDate)) {
                items.add(date); // date header (String)
                lastDate = date;
            }
            items.add(log); // log row (MedicineLog)
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return (items.get(position) instanceof String) ? TYPE_HEADER : TYPE_LOG;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_HEADER) {
            View v = inf.inflate(R.layout.item_log_header, parent, false);
            return new HeaderHolder(v);
        } else {
            View v = inf.inflate(R.layout.item_log, parent, false);
            return new LogHolder(v);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
        if (holder instanceof HeaderHolder) {
            String dateStr = (String) items.get(pos);
            String display = DateUtils.formatDisplay(dateStr);

            // Add day name for recent dates, year for older ones
            String dayName = DateUtils.getDayName(dateStr);
            String label   = dayName.isEmpty()
                    ? display
                    : dayName + "  ·  " + display;

            ((HeaderHolder) holder).tvDate.setText(label);

        } else if (holder instanceof LogHolder) {
            LogHolder h  = (LogHolder) holder;
            MedicineLog log = (MedicineLog) items.get(pos);
            boolean isSummary = (log.getMedicineId() == -1);

            h.tvName.setText(log.getMedicineName());
            h.tvDate.setText(""); // date shown in header

            if (isSummary) {
                h.tvEmoji.setText("📊");
                h.tvEmoji.setBackgroundResource(R.drawable.bg_med_icon);
            } else {
                // Reset: a recycled summary row would otherwise keep bg_med_icon.
                h.tvEmoji.setBackgroundResource(R.drawable.bg_log_icon_taken);
            }

            if (isSummary) {
                h.tvTime.setText(log.getDosage()); // summary text in dosage field
            } else {
                h.tvTime.setText(DateUtils.formatTime12h(log.getScheduledTime())
                        + "  ·  " + log.getDosage());
            }

            String status = log.getStatus() != null ? log.getStatus() : "pending";
            switch (status) {
                case "taken":
                    if (!isSummary) h.tvEmoji.setText("✅");
                    h.tvStatus.setText(isSummary ? "All Done" : "Taken");
                    h.tvStatus.setBackgroundResource(R.drawable.badge_taken);
                    h.tvStatus.setTextColor(
                            h.tvStatus.getContext().getColor(R.color.color_green));
                    break;
                case "missed":
                    if (!isSummary) h.tvEmoji.setText("❌");
                    h.tvStatus.setText(isSummary ? "Has Missed" : "Missed");
                    h.tvStatus.setBackgroundResource(R.drawable.badge_missed);
                    h.tvStatus.setTextColor(
                            h.tvStatus.getContext().getColor(R.color.color_red));
                    break;
                default:
                    if (!isSummary) h.tvEmoji.setText("⏳");
                    h.tvStatus.setText(isSummary ? "Partial" : "Pending");
                    h.tvStatus.setBackgroundResource(R.drawable.badge_pending);
                    h.tvStatus.setTextColor(
                            h.tvStatus.getContext().getColor(R.color.color_amber));
            }
        }
    }

    @Override
    public int getItemCount() { return items.size(); }

    // ── ViewHolders ───────────────────────────────────────
    static class HeaderHolder extends RecyclerView.ViewHolder {
        TextView tvDate;
        HeaderHolder(View v) {
            super(v);
            tvDate = v.findViewById(R.id.tv_header_date);
        }
    }

    static class LogHolder extends RecyclerView.ViewHolder {
        TextView tvEmoji, tvName, tvTime, tvDate, tvStatus;
        LogHolder(View v) {
            super(v);
            tvEmoji  = v.findViewById(R.id.tv_log_emoji);
            tvName   = v.findViewById(R.id.tv_log_name);
            tvTime   = v.findViewById(R.id.tv_log_time);
            tvDate   = v.findViewById(R.id.tv_log_date);
            tvStatus = v.findViewById(R.id.tv_log_status);
        }
    }
}
