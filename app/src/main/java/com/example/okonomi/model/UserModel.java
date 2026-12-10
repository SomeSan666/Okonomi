
package com.example.okonomi.model;

public class UserModel {

    private String userId;
    private String userName;

    // Firestore用の空コンストラクタ
    public UserModel() {
    }

    public UserModel(String userId, String userName) {
        this.userId = userId;
        this.userName = userName;
    }

    public String getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }
}
