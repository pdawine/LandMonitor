package com.google.codelab.mlkit;

public class ModelUser {

    // Store model
    private String email, fullname, group_user, password;
    private byte[] register_signature;
    private String created_on, last_updated, isCurrentUser, isBilledUser, sync_status, update_status;

    public ModelUser(String email, String fullname, String group_user, String password, byte[] register_signature, String created_on, String last_updated, String isCurrentUser, String isBilledUser, String sync_status, String update_status) {
        this.email = email;
        this.fullname = fullname;
        this.group_user = group_user;
        this.password = password;
        this.register_signature = register_signature;
        this.created_on = created_on;
        this.last_updated = last_updated;
        this.isCurrentUser = isCurrentUser;
        this.isBilledUser = isBilledUser;
        this.sync_status = sync_status;
        this.update_status = update_status;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFullname() {
        return fullname;
    }

    public void setFullname(String fullname) {
        this.fullname = fullname;
    }

    public String getGroup_user() {
        return group_user;
    }

    public void setGroup_user(String group_user) {
        this.group_user = group_user;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public byte[] getRegister_signature() {
        return register_signature;
    }

    public void setRegister_signature(byte[] register_signature) {
        this.register_signature = register_signature;
    }

    public String getCreated_on() {
        return created_on;
    }

    public void setCreated_on(String created_on) {
        this.created_on = created_on;
    }

    public String getLast_updated() {
        return last_updated;
    }

    public void setLast_updated(String last_updated) {
        this.last_updated = last_updated;
    }

    public String getIsCurrentUser() {
        return isCurrentUser;
    }

    public void setIsCurrentUser(String isCurrentUser) {
        this.isCurrentUser = isCurrentUser;
    }

    public String getIsBilledUser() {
        return isBilledUser;
    }

    public void setIsBilledUser(String isBilledUser) {
        this.isBilledUser = isBilledUser;
    }

    public String getSync_status() {
        return sync_status;
    }

    public void setSync_status(String sync_status) {
        this.sync_status = sync_status;
    }

    public String getUpdate_status() {
        return update_status;
    }

    public void setUpdate_status(String update_status) {
        this.update_status = update_status;
    }
}
