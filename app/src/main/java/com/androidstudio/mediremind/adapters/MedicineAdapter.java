package com.androidstudio.mediremind.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.androidstudio.mediremind.R;
import com.androidstudio.mediremind.models.Medicine;
import com.androidstudio.mediremind.utils.DateUtils;
import java.util.ArrayList;
import java.util.List;

public class MedicineAdapter extends RecyclerView.Adapter<MedicineAdapter.ViewHolder> {

    public interface OnMedicineClickListener {
        void onEdit(Medicine medicine);
        void onDelete(Medicine medicine);
        void onClick(Medicine medicine);
    }

    private List<Medicine> medicines = new ArrayList<>();
    private final OnMedicineClickListener listener;

    public MedicineAdapter(OnMedicineClickListener listener) {
        this.listener = listener;
    }

    public void setMedicines(List<Medicine> list) {
        this.medicines = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_medicine, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
        Medicine m = medicines.get(pos);

        h.tvEmoji.setText(m.getTypeEmoji());
        h.tvName.setText(m.getName());
        h.tvDosage.setText(m.getDosage() + " · " + m.getType());

        // Build reminder times string
        StringBuilder times = new StringBuilder();
        if (m.getReminderTimes() != null) {
            for (String t : m.getReminderTimes()) {
                if (times.length() > 0) times.append("  ");
                times.append(DateUtils.formatTime12h(t));
            }
        }
        h.tvTimes.setText(times.length() > 0 ? times.toString() : "No reminders set");

        // Date range
        // Visibility must be reset both ways: ViewHolders are recycled.
        if (m.getStartDate() != null && m.getEndDate() != null) {
            h.tvDates.setVisibility(View.VISIBLE);
            h.tvDates.setText(DateUtils.formatDisplay(m.getStartDate())
                    + " → " + DateUtils.formatDisplay(m.getEndDate()));
        } else {
            h.tvDates.setVisibility(View.GONE);
        }

        h.btnEdit.setOnClickListener(v -> listener.onEdit(m));
        h.btnDelete.setOnClickListener(v -> listener.onDelete(m));
        h.itemView.setOnClickListener(v -> listener.onClick(m));
    }

    @Override
    public int getItemCount() { return medicines.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvEmoji, tvName, tvDosage, tvTimes, tvDates;
        ImageButton btnEdit, btnDelete;

        ViewHolder(View v) {
            super(v);
            tvEmoji  = v.findViewById(R.id.tv_emoji);
            tvName   = v.findViewById(R.id.tv_name);
            tvDosage = v.findViewById(R.id.tv_dosage);
            tvTimes  = v.findViewById(R.id.tv_times);
            tvDates  = v.findViewById(R.id.tv_dates);
            btnEdit  = v.findViewById(R.id.btn_edit);
            btnDelete = v.findViewById(R.id.btn_delete);
        }
    }
}