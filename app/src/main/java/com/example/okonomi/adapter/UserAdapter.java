
package com.example.okonomi.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.okonomi.R;
import com.example.okonomi.model.UserData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {

    private final List<UserData> userList;
    private final Set<String> selectedUserIds = new HashSet<>();

    public UserAdapter(List<UserData> userList) {
        this.userList = new ArrayList<>(userList);
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user, parent, false);

        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        UserData user = userList.get(position);

        holder.txtUserName.setText(user.userName);
        holder.txtUserId.setText(user.userId);

        // 再利用されたViewの状態を正しく設定する
        holder.checkUser.setOnCheckedChangeListener(null);
        holder.checkUser.setChecked(selectedUserIds.contains(user.userId));

        holder.checkUser.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                selectedUserIds.add(user.userId);
            } else {
                selectedUserIds.remove(user.userId);
            }
        });
    }

    @Override
    public int getItemCount() {
        return userList.size();
    }

    // 選択されているユーザーIDを取得
    public Set<String> getSelectedUserIds() {
        return new HashSet<>(selectedUserIds);
    }

    // 検索結果を一覧に追加する
    public void addUsers(List<UserData> newUsers) {

        for (UserData newUser : newUsers) {

            boolean alreadyExists = false;

            // すでに一覧にいるユーザーか確認
            for (UserData user : userList) {
                if (user.userId.equals(newUser.userId)) {
                    alreadyExists = true;
                    break;
                }
            }

            // まだいなければ追加
            if (!alreadyExists) {
                userList.add(newUser);
            }
        }

        // RecyclerViewの表示を更新
        notifyDataSetChanged();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {

        TextView txtUserName;
        TextView txtUserId;
        CheckBox checkUser;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);

            txtUserName = itemView.findViewById(R.id.txtUserName);
            txtUserId = itemView.findViewById(R.id.txtUserId);
            checkUser = itemView.findViewById(R.id.checkUser);
        }
    }
}
