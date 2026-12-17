
package com.example.okonomi.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.okonomi.R;
import com.example.okonomi.data.entity.BinderEntity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BinderSelectAdapter
        extends RecyclerView.Adapter<BinderSelectAdapter.BinderViewHolder> {

    private final List<BinderEqntity> binderList;
    private final Set<String> selectedBinderIds = new HashSet<>();

    public BinderSelectAdapter(List<BinderEntity> binderList) {
        this.binderList = new ArrayList<>(binderList);
    }

    @NonNull
    @Override
    public BinderViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_binder_select, parent, false);

        return new BinderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull BinderViewHolder holder, int position) {

        BinderEntity binder = binderList.get(position);

        holder.txtBinderTitle.setText(binder.title);

        holder.checkBinder.setOnCheckedChangeListener(null);

        holder.checkBinder.setChecked(
                selectedBinderIds.contains(binder.id)
        );

        holder.checkBinder.setOnCheckedChangeListener(
                (buttonView, isChecked) -> {
                    if (isChecked) {
                        selectedBinderIds.add(binder.id);
                    } else {
                        selectedBinderIds.remove(binder.id);
                    }
                }
        );
    }

    @Override
    public int getItemCount() {
        return binderList.size();
    }

    // 選択されたバインダーIDを取得
    public Set<String> getSelectedBinderIds() {
        return new HashSet<>(selectedBinderIds);
    }
    // 表示するバインダー一覧を更新する（初期読み込み・検索絞り込み用）
    public void updateBinders(List<BinderEntity> newBinders) {
        binderList.clear();
        if (newBinders != null) {
            binderList.addAll(newBinders);
        }
        notifyDataSetChanged();
    }

    static class BinderViewHolder extends RecyclerView.ViewHolder {

        TextView txtBinderTitle;
        CheckBox checkBinder;

        public BinderViewHolder(@NonNull View itemView) {
            super(itemView);

            txtBinderTitle = itemView.findViewById(R.id.txtBinderTitle);
            checkBinder = itemView.findViewById(R.id.checkBinder);
        }
    }
}
