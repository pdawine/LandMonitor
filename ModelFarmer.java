package com.google.codelab.mlkit;

public class ModelFarmer {

    // Farmer model
    private String farmer_id, farmer_firstname, farmer_surname;
    private byte[] farmer_photo;
    private String farmer_sex, farmer_age, farmer_hh, farmer_cin, farmer_production, farmer_commerce, farmer_tel, quantized_vec, biometric_sha, biometric_hmac, farmer_enumerator, farmer_created_at, farmer_updated_at, farmer_sync_status, farmer_update_status;

    public ModelFarmer(String farmer_id, String farmer_firstname, String farmer_surname, byte[] farmer_photo, String farmer_sex, String farmer_age, String farmer_hh, String farmer_cin, String farmer_production, String farmer_commerce, String farmer_tel, String quantized_vec, String biometric_sha, String biometric_hmac, String farmer_enumerator, String farmer_created_at, String farmer_updated_at, String farmer_sync_status, String farmer_update_status) {
        this.farmer_id = farmer_id;
        this.farmer_firstname = farmer_firstname;
        this.farmer_surname = farmer_surname;
        this.farmer_photo = farmer_photo;
        this.farmer_sex = farmer_sex;
        this.farmer_age = farmer_age;
        this.farmer_hh = farmer_hh;
        this.farmer_cin = farmer_cin;
        this.farmer_production = farmer_production;
        this.farmer_commerce = farmer_commerce;
        this.farmer_tel = farmer_tel;
        this.quantized_vec = quantized_vec;
        this.biometric_sha = biometric_sha;
        this.biometric_hmac = biometric_hmac;
        this.farmer_enumerator = farmer_enumerator;
        this.farmer_created_at = farmer_created_at;
        this.farmer_updated_at = farmer_updated_at;
        this.farmer_sync_status = farmer_sync_status;
        this.farmer_update_status = farmer_update_status;
    }

    public String getFarmer_id() {
        return farmer_id;
    }

    public void setFarmer_id(String farmer_id) {
        this.farmer_id = farmer_id;
    }

    public String getFarmer_firstname() {
        return farmer_firstname;
    }

    public void setFarmer_firstname(String farmer_firstname) {
        this.farmer_firstname = farmer_firstname;
    }

    public String getFarmer_surname() {
        return farmer_surname;
    }

    public void setFarmer_surname(String farmer_surname) {
        this.farmer_surname = farmer_surname;
    }

    public byte[] getFarmer_photo() {
        return farmer_photo;
    }

    public void setFarmer_photo(byte[] farmer_photo) {
        this.farmer_photo = farmer_photo;
    }

    public String getFarmer_sex() {
        return farmer_sex;
    }

    public void setFarmer_sex(String farmer_sex) {
        this.farmer_sex = farmer_sex;
    }

    public String getFarmer_age() {
        return farmer_age;
    }

    public void setFarmer_age(String farmer_age) {
        this.farmer_age = farmer_age;
    }

    public String getFarmer_hh() {
        return farmer_hh;
    }

    public void setFarmer_hh(String farmer_hh) {
        this.farmer_hh = farmer_hh;
    }

    public String getFarmer_cin() {
        return farmer_cin;
    }

    public void setFarmer_cin(String farmer_cin) {
        this.farmer_cin = farmer_cin;
    }

    public String getFarmer_production() {
        return farmer_production;
    }

    public void setFarmer_production(String farmer_production) {
        this.farmer_production = farmer_production;
    }

    public String getFarmer_commerce() {
        return farmer_commerce;
    }

    public void setFarmer_commerce(String farmer_commerce) {
        this.farmer_commerce = farmer_commerce;
    }

    public String getFarmer_tel() {
        return farmer_tel;
    }

    public void setFarmer_tel(String farmer_tel) {
        this.farmer_tel = farmer_tel;
    }

    public String getQuantized_vec() {
        return quantized_vec;
    }

    public void setQuantized_vec(String quantized_vec) {
        this.quantized_vec = quantized_vec;
    }

    public String getBiometric_sha() {
        return biometric_sha;
    }

    public void setBiometric_sha(String biometric_sha) {
        this.biometric_sha = biometric_sha;
    }

    public String getBiometric_hmac() {
        return biometric_hmac;
    }

    public void setBiometric_hmac(String biometric_hmac) {
        this.biometric_hmac = biometric_hmac;
    }

    public String getFarmer_enumerator() {
        return farmer_enumerator;
    }

    public void setFarmer_enumerator(String farmer_enumerator) {
        this.farmer_enumerator = farmer_enumerator;
    }

    public String getFarmer_created_at() {
        return farmer_created_at;
    }

    public void setFarmer_created_at(String farmer_created_at) {
        this.farmer_created_at = farmer_created_at;
    }

    public String getFarmer_updated_at() {
        return farmer_updated_at;
    }

    public void setFarmer_updated_at(String farmer_updated_at) {
        this.farmer_updated_at = farmer_updated_at;
    }

    public String getFarmer_sync_status() {
        return farmer_sync_status;
    }

    public void setFarmer_sync_status(String farmer_sync_status) {
        this.farmer_sync_status = farmer_sync_status;
    }

    public String getFarmer_update_status() {
        return farmer_update_status;
    }

    public void setFarmer_update_status(String farmer_update_status) {
        this.farmer_update_status = farmer_update_status;
    }
}
