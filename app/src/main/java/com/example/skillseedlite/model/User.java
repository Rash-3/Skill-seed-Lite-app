package com.example.skillseedlite.model;

public class User {
    private String username;
    private String password;
    private String gender;
    private String address;
    private String phone;

    public User() {}

    public User(String username, String password, String gender, String address, String phone) {
        this.username = username;
        this.password = password;
        this.gender = gender;
        this.address = address;
        this.phone = phone;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
